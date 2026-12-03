package com.openflow.android

import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** An HTTP reply: status code and body text. */
data class HttpReply(val code: Int, val body: String)

/** Sends one POST. Throws on network failure. Swapped for a fake in tests. */
fun interface Transport {
    fun post(url: String, headers: Map<String, String>, body: ByteArray): HttpReply
}

/** The real transport (HttpURLConnection). Blocking: call from a background thread. */
object HttpTransport : Transport {
    override fun post(url: String, headers: Map<String, String>, body: ByteArray): HttpReply {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 30_000
            doOutput = true
            for ((k, v) in headers) setRequestProperty(k, v)
        }
        try {
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            return HttpReply(code, text)
        } finally {
            conn.disconnect()
        }
    }
}

/** Optional cloud AI. Off by default; only used with the user's own key. */
enum class AiProvider(val key: String) {
    OFF("off"), ANTHROPIC("anthropic"), GROQ("groq");

    companion object {
        /**
         * [stored] is the saved setting (null before 0.14). Upgrades: anyone who had an Anthropic key stays on
         * Anthropic, so both "Polish" and "edit the selection" keep working as before.
         */
        fun resolve(stored: String?, polish: Boolean, anthropicKey: String): AiProvider {
            if (stored != null) return values().firstOrNull { it.key == stored } ?: OFF
            return if (anthropicKey.isNotBlank()) ANTHROPIC else OFF
        }
    }
}

/** The outcome of one cloud request. Anything but [Ok] means: use the on-device result. */
sealed class CloudResult {
    data class Ok(val text: String) : CloudResult()
    object RateLimited : CloudResult() { override fun toString() = "RateLimited" }
    data class Failed(val reason: String) : CloudResult()
}

private fun classify(code: Int, body: String, parse: (String) -> String?): CloudResult = when {
    code == 429 -> CloudResult.RateLimited
    code !in 200..299 -> CloudResult.Failed("HTTP $code")
    else -> parse(body)?.let { CloudResult.Ok(it) } ?: CloudResult.Failed("empty reply")
}

/**
 * Groq's OpenAI-compatible API (free tier, user's own key). Free limits checked 2026-12-03:
 * whisper-large-v3-turbo 20 requests/min, 2000/day, 28800 audio seconds/day;
 * openai/gpt-oss-20b 30 requests/min, 1000/day, 8000 tokens/min, 200000 tokens/day. Over a limit: HTTP 429.
 */
class Groq(private val transport: Transport = HttpTransport) {
    companion object {
        const val BASE = "https://api.groq.com/openai/v1"
        const val TRANSCRIBE_MODEL = "whisper-large-v3-turbo"
        const val CHAT_MODEL = "openai/gpt-oss-20b"

        fun chatBody(system: String, user: String, temperature: Double): String = JSONObject()
            .put("model", CHAT_MODEL)
            .put("temperature", temperature)
            .put("max_completion_tokens", 2048)
            .put("reasoning_effort", "low")
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", user)))
            .toString()

        /** The answer text only; the model's "reasoning" field is ignored. */
        fun parseChat(json: String): String? = try {
            JSONObject(json).getJSONArray("choices").getJSONObject(0).getJSONObject("message")
                .optString("content").trim().ifEmpty { null }
        } catch (_: Exception) { null }

        fun parseTranscription(json: String): String? = try {
            JSONObject(json).optString("text").trim().ifEmpty { null }
        } catch (_: Exception) { null }

        /** multipart/form-data with the WAV file and the fields Groq needs. */
        fun transcriptionBody(wav: ByteArray, boundary: String): ByteArray {
            val out = ByteArrayOutputStream()
            fun w(s: String) = out.write(s.toByteArray(Charsets.UTF_8))
            for ((name, value) in listOf("model" to TRANSCRIBE_MODEL, "language" to "en",
                    "response_format" to "json", "temperature" to "0")) {
                w("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n")
            }
            w("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"audio.wav\"\r\n")
            w("Content-Type: audio/wav\r\n\r\n")
            out.write(wav)
            w("\r\n--$boundary--\r\n")
            return out.toByteArray()
        }
    }

    fun chat(key: String, system: String, user: String, temperature: Double): CloudResult = try {
        val r = transport.post("$BASE/chat/completions",
            mapOf("Authorization" to "Bearer $key", "Content-Type" to "application/json"),
            chatBody(system, user, temperature).toByteArray(Charsets.UTF_8))
        classify(r.code, r.body, ::parseChat)
    } catch (e: Exception) {
        CloudResult.Failed(e.javaClass.simpleName)
    }

    /** [samples]: 16 kHz mono. Check [CloudAi.canUpload] first. */
    fun transcribe(key: String, samples: FloatArray): CloudResult = try {
        val boundary = "openflow-" + UUID.randomUUID().toString()
        val r = transport.post("$BASE/audio/transcriptions",
            mapOf("Authorization" to "Bearer $key", "Content-Type" to "multipart/form-data; boundary=$boundary"),
            transcriptionBody(Wav.encode(samples), boundary))
        classify(r.code, r.body, ::parseTranscription)
    } catch (e: Exception) {
        CloudResult.Failed(e.javaClass.simpleName)
    }
}

/** Anthropic Messages API (user's own key). Retries once on rate limits and server errors, as before. */
class Anthropic(private val transport: Transport = HttpTransport, private val retryDelayMs: Long = 800) {
    companion object {
        const val ENDPOINT = "https://api.anthropic.com/v1/messages"

        fun body(model: String, system: String, user: String, temperature: Double): String = JSONObject()
            .put("model", model)
            .put("max_tokens", 2048)
            .put("temperature", temperature)
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
            .toString()

        fun parse(json: String): String? = try {
            val content = JSONObject(json).getJSONArray("content")
            val sb = StringBuilder()
            for (i in 0 until content.length()) sb.append(content.getJSONObject(i).optString("text"))
            sb.toString().trim().ifEmpty { null }
        } catch (_: Exception) { null }
    }

    fun complete(key: String, model: String, system: String, user: String, temperature: Double): CloudResult {
        var last: CloudResult = CloudResult.Failed("no attempt")
        repeat(2) { attempt ->
            last = try {
                val r = transport.post(ENDPOINT,
                    mapOf("content-type" to "application/json", "x-api-key" to key, "anthropic-version" to "2023-06-01"),
                    body(model, system, user, temperature).toByteArray(Charsets.UTF_8))
                classify(r.code, r.body, ::parse).also { res ->
                    val retry = res is CloudResult.RateLimited || r.code >= 500
                    if (!retry || attempt == 1) return res
                }
            } catch (e: Exception) {
                return CloudResult.Failed(e.javaClass.simpleName)
            }
            if (retryDelayMs > 0) Thread.sleep(retryDelayMs)
        }
        return last
    }
}

/** 16-bit PCM mono WAV. */
object Wav {
    fun encode(samples: FloatArray, rate: Int = 16_000): ByteArray {
        val dataLen = samples.size * 2
        val b = ByteArray(44 + dataLen)
        fun str(at: Int, s: String) { for (i in s.indices) b[at + i] = s[i].code.toByte() }
        fun i32(at: Int, v: Int) { for (i in 0..3) b[at + i] = (v shr (8 * i)).toByte() }
        fun i16(at: Int, v: Int) { b[at] = v.toByte(); b[at + 1] = (v shr 8).toByte() }
        str(0, "RIFF"); i32(4, 36 + dataLen); str(8, "WAVE")
        str(12, "fmt "); i32(16, 16); i16(20, 1); i16(22, 1); i32(24, rate); i32(28, rate * 2); i16(32, 2); i16(34, 16)
        str(36, "data"); i32(40, dataLen)
        for (i in samples.indices) i16(44 + 2 * i, (samples[i].coerceIn(-1f, 1f) * 32767f).toInt())
        return b
    }
}

/** Decisions around the optional cloud step. Every failure keeps the on-device result. */
object CloudAi {
    /** Groq's upload limit is 25 MB; longer recordings stay on the phone. */
    const val MAX_UPLOAD_BYTES = 25_000_000L
    const val RATE_LIMIT_MESSAGE = "Free limit reached, used on-device"
    const val FAILED_MESSAGE = "Cloud AI unavailable, used on-device"

    fun canUpload(samples: Int): Boolean = 44L + 2L * samples <= MAX_UPLOAD_BYTES

    /** The text to use and an optional short message for the bubble. */
    fun choose(local: String, result: CloudResult): Pair<String, String?> = when (result) {
        is CloudResult.Ok -> if (result.text.isBlank()) local to null else result.text to null
        CloudResult.RateLimited -> local to RATE_LIMIT_MESSAGE
        is CloudResult.Failed -> local to FAILED_MESSAGE
    }
}
