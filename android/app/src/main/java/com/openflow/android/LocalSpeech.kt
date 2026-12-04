package com.openflow.android

import android.content.Context
import android.os.Process
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import kotlin.math.abs

/**
 * On-device speech recognition (English) through sherpa-onnx: Whisper or Parakeet.
 * Loaded once and kept for fast repeat dictations. Loading and decoding run inside [ModelSlot], so the model is
 * never released in the middle of a decode, and [release] never makes the caller (often the main thread) wait.
 */
object LocalSpeech {
    private const val SAMPLE_RATE = 16_000
    private const val MAX_CHUNK = 28 * SAMPLE_RATE      // Whisper works on up to 30 s at a time
    private const val RUNTIME_PREFS = "openflow_runtime"
    private const val KEY_LOADING = "loadingModel"

    private val slot = ModelSlot<OfflineRecognizer> { it.release() }

    private fun runtime(ctx: Context) = ctx.applicationContext.getSharedPreferences(RUNTIME_PREFS, Context.MODE_PRIVATE)

    /**
     * True when an earlier run of the app died while loading this model (usually: not enough memory).
     * A load that is still running in this process does not count. Background preloading stays off for this
     * model, and dictation uses the phone's recognizer, until a load succeeds or [clearLoadCrash] is called
     * (for example from a "Try again" button).
     */
    fun loadCrashed(ctx: Context, spec: ModelSpec): Boolean =
        LoadGuard.crashed(runtime(ctx).getString(KEY_LOADING, null), spec.id, Process.myPid())

    fun clearLoadCrash(ctx: Context) {
        runtime(ctx).edit().remove(KEY_LOADING).commit()
    }

    /** Loads the model in the background unless loading it crashed the app last time. */
    fun preload(ctx: Context, spec: ModelSpec) {
        if (loadCrashed(ctx, spec)) return
        Thread { try { get(ctx, spec) } catch (_: Throwable) {} }.start()
    }

    /** Loads the model now if needed (blocking; background thread). */
    fun get(ctx: Context, spec: ModelSpec) {
        slot.use(spec.id, { load(ctx, spec) }) { }
    }

    /** Runs [block] with the model released and no load or decode running (used to delete model files). */
    fun <R> exclusive(block: () -> R): R = slot.exclusive(block)

    private fun load(ctx: Context, spec: ModelSpec): OfflineRecognizer {
        // Files missing or half-deleted: fail cleanly, before the crash marker and before native code reads them.
        if (!Models.isReady(ctx, spec)) throw IllegalStateException("${spec.title} isn't downloaded")
        // Written synchronously, with this process id: if the process dies while loading, the next run sees a
        // marker from another process and knows the load crashed.
        runtime(ctx).edit().putString(KEY_LOADING, LoadGuard.marker(spec.id, Process.myPid())).commit()
        val model = when (spec.kind) {
            ModelKind.WHISPER -> OfflineModelConfig(
                whisper = OfflineWhisperModelConfig(
                    encoder = Models.file(ctx, spec, spec.encoder).path,
                    decoder = Models.file(ctx, spec, spec.decoder).path,
                    language = "en",
                    task = "transcribe"
                ),
                tokens = Models.file(ctx, spec, spec.tokens).path,
                numThreads = threads(),
                debug = false,
                provider = "cpu",
                modelType = "whisper"
            )
            ModelKind.NEMO_TRANSDUCER -> OfflineModelConfig(
                transducer = OfflineTransducerModelConfig(
                    encoder = Models.file(ctx, spec, spec.encoder).path,
                    decoder = Models.file(ctx, spec, spec.decoder).path,
                    joiner = Models.file(ctx, spec, spec.joiner ?: error("Parakeet needs a joiner file")).path
                ),
                tokens = Models.file(ctx, spec, spec.tokens).path,
                numThreads = threads(),
                debug = false,
                provider = "cpu",
                modelType = "nemo_transducer"
            )
        }
        val config = OfflineRecognizerConfig(
            featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
            modelConfig = model,
            decodingMethod = "greedy_search"
        )
        try {
            return OfflineRecognizer(config = config)
        } finally {
            // The load returned or threw, so this process survived it: not a crash.
            runtime(ctx).edit().remove(KEY_LOADING).commit()
        }
    }

    private fun threads() = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

    /** Frees the model's memory now, or right after the decode that is running. Never waits. */
    fun release() {
        slot.releaseSoon()
    }

    /**
     * Blocking. Call from a background thread. Returns "" for silence, and for pieces with less than a quarter
     * second of speech (a silent tail is not boosted into invented words). Quiet speech is made louder first.
     */
    fun transcribe(ctx: Context, spec: ModelSpec, samples: FloatArray): String {
        if (samples.size < SAMPLE_RATE / 3) return ""          // shorter than 0.33 s
        if (peak(samples) < 0.008f) return ""                  // silence: Whisper would invent words
        if (!Gain.hasSpeech(samples, SAMPLE_RATE)) return ""   // clicks or hum, no real speech
        return slot.use(spec.id, { load(ctx, spec) }) { rec ->
            val parts = ArrayList<String>()
            for (chunk in split(samples)) {
                val stream = rec.createStream()
                try {
                    stream.acceptWaveform(Gain.normalise(chunk), SAMPLE_RATE)
                    rec.decode(stream)
                    val text = rec.getResult(stream).text.trim()
                    if (text.isNotEmpty()) parts.add(text)
                } finally {
                    stream.release()
                }
            }
            parts.joinToString(" ").trim()
        }
    }

    private fun peak(a: FloatArray): Float {
        var p = 0f
        for (v in a) { val x = abs(v); if (x > p) p = x }
        return p
    }

    /** Splits long audio into chunks of at most 28 s, cutting at the quietest moment near the end of each. */
    fun split(samples: FloatArray): List<FloatArray> {
        if (samples.size <= MAX_CHUNK) return listOf(samples)
        val out = ArrayList<FloatArray>()
        var start = 0
        while (start < samples.size) {
            var end = minOf(start + MAX_CHUNK, samples.size)
            if (end < samples.size) end = Segmenter.quietestCut(samples, end - 4 * SAMPLE_RATE, end, SAMPLE_RATE)
            out.add(samples.copyOfRange(start, end))
            start = end
        }
        return out
    }
}
