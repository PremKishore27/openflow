package com.openflow.android

import android.content.Context
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OfflineModelConfig
import com.k2fsa.sherpa.onnx.OfflineRecognizer
import com.k2fsa.sherpa.onnx.OfflineRecognizerConfig
import com.k2fsa.sherpa.onnx.OfflineTransducerModelConfig
import com.k2fsa.sherpa.onnx.OfflineWhisperModelConfig
import kotlin.math.abs

/**
 * On-device speech recognition (English) through sherpa-onnx: Whisper or Parakeet.
 * Loaded once and kept for fast repeat dictations. [transcribe] and [release] share one lock, so the model
 * is never released in the middle of a decode.
 */
object LocalSpeech {
    private const val SAMPLE_RATE = 16_000
    private const val MAX_CHUNK = 28 * SAMPLE_RATE      // Whisper works on up to 30 s at a time
    private const val RUNTIME_PREFS = "openflow_runtime"
    private const val KEY_LOADING = "loadingModel"

    private var recognizer: OfflineRecognizer? = null
    private var loadedId: String? = null

    private fun runtime(ctx: Context) = ctx.applicationContext.getSharedPreferences(RUNTIME_PREFS, Context.MODE_PRIVATE)

    /**
     * True when the app was killed while loading this model last time (usually: not enough memory).
     * Background preloading then stays off for this model until a load the user started succeeds,
     * or [clearLoadCrash] is called (for example from a "Try again" button).
     */
    fun loadCrashed(ctx: Context, spec: ModelSpec): Boolean =
        !LoadGuard.shouldPreload(runtime(ctx).getString(KEY_LOADING, null), spec.id)

    fun clearLoadCrash(ctx: Context) {
        runtime(ctx).edit().remove(KEY_LOADING).commit()
    }

    /** Loads the model in the background unless loading it crashed the app last time. */
    fun preload(ctx: Context, spec: ModelSpec) {
        if (loadCrashed(ctx, spec)) return
        Thread { try { get(ctx, spec) } catch (_: Throwable) {} }.start()
    }

    @Synchronized
    fun get(ctx: Context, spec: ModelSpec): OfflineRecognizer {
        recognizer?.let { if (loadedId == spec.id) return it }
        release()
        // Written synchronously: if the process dies while loading, the flag is still there at the next start.
        runtime(ctx).edit().putString(KEY_LOADING, spec.id).commit()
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
            return OfflineRecognizer(config = config).also {
                recognizer = it
                loadedId = spec.id
            }
        } finally {
            // Reached when loading succeeded or threw: the process is alive, so this was not a crash.
            runtime(ctx).edit().remove(KEY_LOADING).commit()
        }
    }

    private fun threads() = Runtime.getRuntime().availableProcessors().coerceIn(2, 4)

    @Synchronized
    fun release() {
        recognizer?.release()
        recognizer = null
        loadedId = null
    }

    /** Blocking. Call from a background thread. Returns "" for silence. Quiet speech is made louder first. */
    @Synchronized
    fun transcribe(ctx: Context, spec: ModelSpec, samples: FloatArray): String {
        if (samples.size < SAMPLE_RATE / 3) return ""          // shorter than 0.33 s
        if (peak(samples) < 0.008f) return ""                  // silence: Whisper would invent words
        val rec = get(ctx, spec)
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
        return parts.joinToString(" ").trim()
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
