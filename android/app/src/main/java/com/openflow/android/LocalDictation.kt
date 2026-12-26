package com.openflow.android

import android.content.Context
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import kotlin.math.sqrt

/**
 * Records from the microphone and transcribes on the phone (Whisper or Parakeet).
 * While you talk, finished pieces (cut at pauses by [Segmenter]) are transcribed one by one on a worker
 * thread and shown through onPartial. When you tap ✓, a recording of up to [WHOLE_LIMIT] that was cut into
 * pieces is also heard again in one go (see [Heard]); longer ones only have the last piece left to do.
 * Cancel drops everything. [recorded] is a copy of the audio, held in memory only.
 */
class LocalDictation(
    private val ctx: Context,
    private val cb: Dictation.Callback,
    private val spec: ModelSpec
) : SpeechEngine {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var recording = false
    @Volatile private var cancelled = false
    private var recorder: Thread? = null
    private val segmenter = Segmenter()
    private var queue: TranscriptQueue? = null
    private var total = 0

    // 16-bit, half the memory of floats: 10 minutes is about 19 MB.
    private var audio = ShortArray(0)
    private var audioCount = 0

    /** All recorded audio (16 kHz mono 16-bit). Copies: call off the main thread. */
    @Synchronized
    fun recorded(): ShortArray = audio.copyOf(audioCount)

    override fun start() {
        cancelled = false
        recording = true
        total = 0
        audioCount = 0
        queue = TranscriptQueue(
            transcribe = { LocalSpeech.transcribe(ctx, spec, it) },
            post = { main.post(it) },
            onPartial = { cb.onPartial(it) },
            onFinal = { cb.onFinal(it) },
            onError = { cb.onError(it) },
            onFailure = { recording = false },  // the model failed: turn the microphone off at once
            onHeard = { pieces, whole -> cb.onHeard(Heard.report(pieces, whole)) },
            onCutShort = { text, reason -> dropFocus(); queue?.cancel(); cb.onCutShort(text, reason) }
        )
        takeFocus()
        // Load the model while the user is still talking, so transcription starts right away.
        Thread { try { LocalSpeech.get(ctx, spec) } catch (_: Throwable) {} }.start()
        recorder = Thread { record() }.also { it.start() }
    }

    private fun record() {
        val rate = 16_000
        val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        val bufSize = maxOf(minBuf, rate / 2)
        val rec = try {
            AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT, bufSize)
        } catch (e: SecurityException) {   // the microphone permission was taken away
            main.post { if (!cancelled) cb.onError("Microphone not allowed") }
            return
        } catch (e: Exception) {
            main.post { if (!cancelled) cb.onError("Couldn't open the microphone") }
            return
        }
        if (rec.state != AudioRecord.STATE_INITIALIZED) {
            rec.release()
            main.post { if (!cancelled) cb.onError("Couldn't open the microphone") }
            return
        }
        val buf = ShortArray(rate / 10)   // 100 ms
        val limit = rate * 60 * 10        // keep at most 10 minutes
        try {
            rec.startRecording()
            // Another app or a call can hold the microphone: then recording never starts.
            if (rec.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                autoStop("The microphone is busy")
                return
            }
            var empty = 0
            var ready = false
            while (recording) {
                val n = rec.read(buf, 0, buf.size)
                if (n <= 0) {
                    // A dead microphone returns errors at once: stop, rather than spin and pretend to listen.
                    if (n < 0 || ++empty > 50) { autoStop("The microphone stopped"); break }
                    Thread.sleep(20)
                    continue
                }
                empty = 0
                if (!ready) { ready = true; main.post { if (recording && !cancelled) cb.onReady() } }
                var sum = 0.0
                val take = minOf(n, limit - total).coerceAtLeast(0)
                val chunk = FloatArray(take)
                for (i in 0 until n) {
                    val v = buf[i] / 32768f
                    sum += v * v
                    if (i < take) chunk[i] = v
                }
                total += take
                if (take > 0) {
                    keep(buf, take)
                    val done = synchronized(segmenter) { segmenter.feed(chunk) }
                    for (s in done) queue?.submit(s)
                }
                val level = (sqrt(sum / n).toFloat() * 8f).coerceIn(0f, 1f)
                main.post { if (recording && !cancelled) cb.onLevel(level) }
                if (total >= limit) { autoStop("10 minute limit reached"); break }
            }
        } catch (_: Throwable) {   // out of memory included: keep what was captured, don't crash the bubble
            autoStop("Recording failed")
        } finally {
            try { rec.stop() } catch (_: Exception) {}
            rec.release()
        }
    }

    @Synchronized
    private fun keep(chunk: ShortArray, n: Int) {
        // Grows by doubling but never past the 10-minute recording limit (about 19 MB).
        if (audioCount + n > audio.size) audio = audio.copyOf(Capacity.grow(audio.size, audioCount + n, 16_000 * 60 * 10))
        chunk.copyInto(audio, audioCount, 0, n)
        audioCount += n
    }

    /** The recording has to end without the user asking: what was captured is still written. */
    private fun autoStop(reason: String) {
        main.post { if (!cancelled && recording) cb.onAutoStop(reason) }
    }

    // Audio focus pauses music (which the mic would hear) and tells us when a call or alarm takes over.
    private val audioManager = ctx.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var focus: AudioFocusRequest? = null

    private fun takeFocus() {
        try {
            val request = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE)
                .setOnAudioFocusChangeListener({ change ->
                    if (change == AudioManager.AUDIOFOCUS_LOSS || change == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT) {
                        autoStop("Interrupted by a call or other audio")
                    }
                }, main)
                .build()
            focus = request
            audioManager.requestAudioFocus(request)
        } catch (_: Exception) {}
    }

    private fun dropFocus() {
        val request = focus ?: return
        focus = null
        try { audioManager.abandonAudioFocusRequest(request) } catch (_: Exception) {}
    }

    override fun stop() {
        recording = false
        dropFocus()
        val q = queue
        Thread {
            recorder?.join(2000)
            if (cancelled) return@Thread
            val tail = synchronized(segmenter) { segmenter.flush() }
            val short = synchronized(this) { audioCount } <= WHOLE_LIMIT
            q?.finish(tail, if (short) ({ floats(recorded()) }) else null)
        }.start()
    }

    override fun cancel() {
        cancelled = true
        recording = false
        dropFocus()
        queue?.cancel()
    }

    private fun floats(a: ShortArray) = FloatArray(a.size) { a[it] / 32768f }

    private companion object {
        /** 28 s at 16 kHz: what Whisper can hear in one go. */
        const val WHOLE_LIMIT = 28 * 16_000
    }
}
