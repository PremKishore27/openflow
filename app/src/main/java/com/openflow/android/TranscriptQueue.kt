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
 * Protects against a crash loop: if the app died while loading a model (for example out of memory),
 * the background preload does not try that model again until the user does.
 */
object LoadGuard {
    fun shouldPreload(pendingLoadId: String?, specId: String) = pendingLoadId != specId
}
