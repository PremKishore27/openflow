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
    }
) {
    @Volatile private var cancelled = false
    @Volatile private var failed = false
    private val parts = ArrayList<String>()    // only touched on the worker thread

    /** A finished piece while the user is still talking. */
    fun submit(segment: FloatArray) = enqueue(segment, last = false)

    /** The user stopped: transcribe the tail, then deliver everything with onFinal. */
    fun finish(tail: FloatArray) {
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
            post(Runnable { if (!cancelled) onError(msg) })
            return
        }
        if (cancelled) return
        if (text.isNotEmpty()) parts.add(text)
        val joined = parts.joinToString(" ")
        when {
            last -> post(Runnable { if (!cancelled) onFinal(joined) })
            text.isNotEmpty() -> post(Runnable { if (!cancelled) onPartial(joined) })
        }
    }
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
