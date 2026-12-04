package com.openflow.android

import java.util.concurrent.locks.ReentrantLock

/**
 * Holds one loaded model. [use] loads it if needed and runs the block under a lock (decodes never overlap).
 * [releaseSoon] never waits: if a decode is running it only marks the model, and it is released as soon as
 * that decode ends. So the main thread is never blocked and a model is never released mid-decode.
 */
class ModelSlot<T : Any>(private val close: (T) -> Unit) {
    private val lock = ReentrantLock()
    private var value: T? = null
    private var key: String? = null
    @Volatile private var releasePending = false

    val isLoaded: Boolean get() = value != null

    fun <R> use(key: String, load: () -> T, block: (T) -> R): R {
        lock.lock()
        try {
            releasePending = false   // a fresh use wins over an older release request
            val v = value?.takeIf { this.key == key } ?: run {
                closeLocked()
                load().also { value = it; this.key = key }
            }
            return block(v)
        } finally {
            if (releasePending) closeLocked()
            lock.unlock()
        }
    }

    /**
     * Runs [block] with nothing loaded and no load or decode running: waits for any that is in progress,
     * closes the model, then runs the block under the lock (e.g. deleting the model files). Blocking:
     * call it off the main thread.
     */
    fun <R> exclusive(block: () -> R): R {
        lock.lock()
        try {
            closeLocked()
            return block()
        } finally {
            lock.unlock()
        }
    }

    /** True when released now; false when a decode is running and the release will follow it. */
    fun releaseSoon(): Boolean {
        if (lock.tryLock()) {
            try { closeLocked() } finally { lock.unlock() }
            return true
        }
        releasePending = true
        // The decode may have finished between the two checks: try once more.
        if (lock.tryLock()) {
            try { if (releasePending) closeLocked() } finally { lock.unlock() }
            return !isLoaded
        }
        return false
    }

    private fun closeLocked() {
        releasePending = false
        value?.let(close)
        value = null
        key = null
    }
}
