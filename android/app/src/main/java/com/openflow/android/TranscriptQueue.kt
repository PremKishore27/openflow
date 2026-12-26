package com.openflow.android

import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException

/**
 * Transcribes finished pieces of audio one after another on ONE worker thread, while the user keeps talking.
 * Results go through [post] (the main thread in the app). After [cancel], nothing more is delivered, even
 * from a piece that was mid-decode: [cancel] and the delivered callbacks run on the same thread, and every
 * delivery checks the flag when it runs. The model itself is never released here.
 */
class TranscriptQueue(
    private val transcribe: (FloatArray) -> String,
    private val post: (Runnable) -> Unit,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
    /** Runs on the worker thread as soon as a piece fails, before onError is posted. */
    private val onFailure: () -> Unit = {},
    private val executor: ExecutorService = Executors.newSingleThreadExecutor { r ->
        Thread(r, "openflow-transcribe").apply { isDaemon = true }
    },
    /** Posted just before onFinal: what the pieces said, and what the whole recording said if heard again. */
    private val onHeard: (pieces: String, whole: String?) -> Unit = { _, _ -> },
    /** A piece failed after others were transcribed: hand those over instead of dropping them. */
    private val onCutShort: (text: String, reason: String) -> Unit = { _, reason -> onError(reason) }
) {
    @Volatile private var cancelled = false
    @Volatile private var failed = false
    private val parts = ArrayList<String>()    // only touched on the worker thread
    @Volatile private var submitted = false
    @Volatile private var wholeAudio: (() -> FloatArray)? = null

    /** A finished piece while the user is still talking. */
    fun submit(segment: FloatArray) {
        submitted = true
        enqueue(segment, last = false)
    }

    /**
     * The user stopped: transcribe the tail, then deliver everything with onFinal. With [whole], a recording
     * that was cut into several pieces is also transcribed in one go, which keeps the sentences' context.
     */
    fun finish(tail: FloatArray, whole: (() -> FloatArray)? = null) {
        wholeAudio = whole
        enqueue(tail, last = true)
        executor.shutdown()
    }

    /** Drop everything: queued pieces are skipped and no callback runs any more. */
    fun cancel() {
        cancelled = true
        executor.shutdown()
    }

    private fun enqueue(segment: FloatArray, last: Boolean) {
        try { executor.execute { work(segment, last) } } catch (_: RejectedExecutionException) {}
    }

    private fun work(segment: FloatArray, last: Boolean) {
        if (cancelled || failed) return
        val text = try {
            transcribe(segment).trim()
        } catch (t: Throwable) {
            failed = true
            try { onFailure() } catch (_: Throwable) {}   // on this worker thread, at once: e.g. stop the microphone
            val msg = "Speech model failed: ${(t.message ?: t.javaClass.simpleName).take(60)}"
            val kept = parts.joinToString(" ")
            post(Runnable { if (!cancelled) { if (kept.isEmpty()) onError(msg) else onCutShort(kept, msg) } })
            return
        }
        if (cancelled) return
        if (text.isNotEmpty()) parts.add(text)
        val joined = parts.joinToString(" ")
        if (!last) {
            if (text.isNotEmpty()) post(Runnable { if (!cancelled) onPartial(joined) })
            return
        }
        // A failure here costs nothing: the pieces are already transcribed.
        val whole = wholeAudio?.takeIf { submitted }?.let { audio ->
            try { transcribe(audio()).trim() } catch (_: Throwable) { null }
        }
        if (cancelled) return
        val chosen = Heard.choose(whole, joined)
        post(Runnable { if (!cancelled) { onHeard(joined, whole); onFinal(chosen) } })
    }
}

/** Picks between the whole-recording transcript and the pieces joined together. */
object Heard {
    private val SPACE = Regex("\\s+")
    private fun words(s: String) = s.split(SPACE).count { it.isNotEmpty() }

    /** The whole recording, unless it came back with under 70% of the words the pieces had. */
    fun choose(whole: String?, pieces: String): String =
        if (!whole.isNullOrBlank() && words(whole) * 10 >= words(pieces) * 7) whole else pieces

    /** What history keeps so a wrong result can be traced: the raw recognizer text, both versions if two. */
    fun report(pieces: String, whole: String?): String =
        if (whole == null) pieces else "In one go: $whole\nIn pieces: $pieces"
}

/**
 * Protects against a crash loop. Before a model load the app saves a marker "model id @ process id"; it is
 * removed when the load returns or throws. A marker left by ANOTHER process means that process died while
 * loading (for example out of memory). A marker from this process only means a load is still running.
 */
object LoadGuard {
    fun marker(specId: String, pid: Int) = "$specId@$pid"

    fun crashed(marker: String?, specId: String, myPid: Int): Boolean {
        val at = marker?.lastIndexOf('@') ?: return false
        if (at <= 0) return false
        val pid = marker.substring(at + 1).toIntOrNull() ?: return false
        return marker.substring(0, at) == specId && pid != myPid
    }
}
