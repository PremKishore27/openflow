package com.openflow.android

import org.json.JSONArray
import org.json.JSONObject
import java.io.BufferedOutputStream
import java.io.ByteArrayOutputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID

/** An HTTP reply: status code and body text. */
data class HttpReply(val code: Int, val body: String)

/** A request body of known [length], written straight to the connection (no extra copy of big uploads). */
class Body(val length: Long, val writeTo: (OutputStream) -> Unit) {
    companion object {
        fun of(bytes: ByteArray) = Body(bytes.size.toLong()) { it.write(bytes) }
    }
}

/** Sends one POST. Throws on network failure. Swapped for a fake in tests. */
fun interface Transport {
    fun post(url: String, headers: Map<String, String>, body: Body): HttpReply
}

/** The real transport (HttpURLConnection). Blocking: call from a background thread. */
object HttpTransport : Transport {
    override fun post(url: String, headers: Map<String, String>, body: Body): HttpReply {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 10_000
            readTimeout = 30_000
            doOutput = true
            setFixedLengthStreamingMode(body.length)
            for ((k, v) in headers) setRequestProperty(k, v)
        }
        try {
            conn.outputStream.use { out -> BufferedOutputStream(out, 64 * 1024).use { body.writeTo(it) } }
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

/** What a chat request is for: polishing dictated text, or editing selected text by voice. */
enum class AiTask { POLISH, EDIT }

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

        fun chatBody(system: String, user: String, temperature: Double, maxTokens: Int): String = JSONObject()
            .put("model", CHAT_MODEL)
            .put("temperature", temperature)
            .put("max_completion_tokens", maxTokens)
            .put("reasoning_effort", "low")
            .put("messages", JSONArray()
                .put(JSONObject().put("role", "system").put("content", system))
                .put(JSONObject().put("role", "user").put("content", user)))
            .toString()

        /** The answer text only; the model's "reasoning" field is ignored. Cut-off replies give null. */
        fun parseChat(json: String): String? = try {
            val choice = JSONObject(json).getJSONArray("choices").getJSONObject(0)
            if (choice.optString("finish_reason") == "length") null
            else choice.getJSONObject("message").optString("content").trim().ifEmpty { null }
        } catch (_: Exception) { null }

        fun parseTranscription(json: String): String? = try {
            JSONObject(json).optString("text").trim().ifEmpty { null }
        } catch (_: Exception) { null }

        /**
         * multipart/form-data with the fields Groq needs and the WAV file, streamed: the audio is converted
         * to WAV bytes while it is written, so no second copy of a long recording is held in memory.
         */
        fun transcriptionBody(samples: ShortArray, boundary: String): Body {
            val head = StringBuilder()
            for ((name, value) in listOf("model" to TRANSCRIBE_MODEL, "language" to "en",
                    "response_format" to "json", "temperature" to "0")) {
                head.append("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n")
            }
            head.append("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"audio.wav\"\r\n")
            head.append("Content-Type: audio/wav\r\n\r\n")
            val headBytes = head.toString().toByteArray(Charsets.UTF_8)
            val tailBytes = "\r\n--$boundary--\r\n".toByteArray(Charsets.UTF_8)
            val length = headBytes.size + Wav.length(samples.size) + tailBytes.size
            return Body(length) { out ->
                out.write(headBytes)
                Wav.writeTo(out, samples)
                out.write(tailBytes)
            }
        }
    }

    fun chat(
        key: String, system: String, user: String, temperature: Double,
        maxTokens: Int = CloudAi.tokensFor(AiTask.POLISH, user.length, reasoning = true)
    ): CloudResult = try {
        val r = transport.post("$BASE/chat/completions",
            mapOf("Authorization" to "Bearer $key", "Content-Type" to "application/json"),
            Body.of(chatBody(system, user, temperature, maxTokens).toByteArray(Charsets.UTF_8)))
        classify(r.code, r.body, ::parseChat)
    } catch (e: Throwable) {
        CloudResult.Failed(e.javaClass.simpleName)
    }

    /** [samples]: 16 kHz mono 16-bit. Check [CloudAi.canUpload] first. */
    fun transcribe(key: String, samples: ShortArray): CloudResult = try {
        val boundary = "openflow-" + UUID.randomUUID().toString()
        val r = transport.post("$BASE/audio/transcriptions",
            mapOf("Authorization" to "Bearer $key", "Content-Type" to "multipart/form-data; boundary=$boundary"),
            transcriptionBody(samples, boundary))
        classify(r.code, r.body, ::parseTranscription)
    } catch (e: Throwable) {
        CloudResult.Failed(e.javaClass.simpleName)
    }
}

/** Anthropic Messages API (user's own key). Retries once on rate limits and server errors, as before. */
class Anthropic(private val transport: Transport = HttpTransport, private val retryDelayMs: Long = 800) {
    companion object {
        const val ENDPOINT = "https://api.anthropic.com/v1/messages"

        fun body(model: String, system: String, user: String, temperature: Double, maxTokens: Int): String = JSONObject()
            .put("model", model)
            .put("max_tokens", maxTokens)
            .put("temperature", temperature)
            .put("system", system)
            .put("messages", JSONArray().put(JSONObject().put("role", "user").put("content", user)))
            .toString()

        /** Cut-off replies (stop_reason max_tokens) give null. */
        fun parse(json: String): String? = try {
            val root = JSONObject(json)
            if (root.optString("stop_reason") == "max_tokens") null else {
                val content = root.getJSONArray("content")
                val sb = StringBuilder()
                for (i in 0 until content.length()) sb.append(content.getJSONObject(i).optString("text"))
                sb.toString().trim().ifEmpty { null }
            }
        } catch (_: Exception) { null }
    }

    fun complete(
        key: String, model: String, system: String, user: String, temperature: Double,
        maxTokens: Int = CloudAi.tokensFor(AiTask.POLISH, user.length, reasoning = false)
    ): CloudResult {
        var last: CloudResult = CloudResult.Failed("no attempt")
        repeat(2) { attempt ->
            last = try {
                val r = transport.post(ENDPOINT,
                    mapOf("content-type" to "application/json", "x-api-key" to key, "anthropic-version" to "2023-06-01"),
                    Body.of(body(model, system, user, temperature, maxTokens).toByteArray(Charsets.UTF_8)))
                classify(r.code, r.body, ::parse).also { res ->
                    val retry = res is CloudResult.RateLimited || r.code >= 500
                    if (!retry || attempt == 1) return res
                }
            } catch (e: Throwable) {
                return CloudResult.Failed(e.javaClass.simpleName)
            }
            if (retryDelayMs > 0) Thread.sleep(retryDelayMs)
        }
        return last
    }
}

/** 16-bit PCM mono WAV, written in pieces so a long recording is never copied whole. */
object Wav {
    fun length(samples: Int): Long = 44L + 2L * samples

    fun header(samples: Int, rate: Int = 16_000): ByteArray {
        val dataLen = samples * 2
        val b = ByteArray(44)
        fun str(at: Int, s: String) { for (i in s.indices) b[at + i] = s[i].code.toByte() }
        fun i32(at: Int, v: Int) { for (i in 0..3) b[at + i] = (v shr (8 * i)).toByte() }
        fun i16(at: Int, v: Int) { b[at] = v.toByte(); b[at + 1] = (v shr 8).toByte() }
        str(0, "RIFF"); i32(4, 36 + dataLen); str(8, "WAVE")
        str(12, "fmt "); i32(16, 16); i16(20, 1); i16(22, 1); i32(24, rate); i32(28, rate * 2); i16(32, 2); i16(34, 16)
        str(36, "data"); i32(40, dataLen)
        return b
    }

    fun writeTo(out: OutputStream, samples: ShortArray, rate: Int = 16_000) {
        out.write(header(samples.size, rate))
        val buf = ByteArray(64 * 1024)
        var i = 0
        while (i < samples.size) {
            val n = minOf(buf.size / 2, samples.size - i)
            for (k in 0 until n) {
                val v = samples[i + k].toInt()
                buf[2 * k] = v.toByte()
                buf[2 * k + 1] = (v shr 8).toByte()
            }
            out.write(buf, 0, 2 * n)
            i += n
        }
    }

    fun encode(samples: ShortArray, rate: Int = 16_000): ByteArray =
        ByteArrayOutputStream(length(samples.size).toInt()).also { writeTo(it, samples, rate) }.toByteArray()
}

/** Decisions around the optional cloud step. Every failure keeps the on-device result. */
object CloudAi {
    /** Groq's upload limit is 25 MB; longer recordings stay on the phone. */
    const val MAX_UPLOAD_BYTES = 25_000_000L
    const val RATE_LIMIT_MESSAGE = "Free limit reached, used on-device"
    const val FAILED_MESSAGE = "Cloud AI unavailable, used on-device"

    fun canUpload(samples: Int): Boolean = Wav.length(samples) <= MAX_UPLOAD_BYTES

    /**
     * Output token limit for a request whose user text has [inputChars] characters: room for twice the input
     * (about 4 characters per token) plus 256, between 512 and 4096; +1024 for a model that also spends tokens
     * thinking (gpt-oss). A reply that still hits the limit is treated as a failure, never inserted cut off.
     */
    /**
     * Polish: [maxOutputTokens]. A voice edit can ask for more text than it was given ("write a reply",
     * "make this longer"), so it gets at least 2048 (+1024 for thinking models).
     */
    fun tokensFor(task: AiTask, inputChars: Int, reasoning: Boolean): Int = when (task) {
        AiTask.POLISH -> maxOutputTokens(inputChars, reasoning)
        AiTask.EDIT -> maxOf(maxOutputTokens(inputChars, reasoning), 2048 + if (reasoning) 1024 else 0)
    }

    fun maxOutputTokens(inputChars: Int, reasoning: Boolean): Int {
        val base = (inputChars / 2L + 256L).coerceIn(512L, 4096L).toInt()
        return if (reasoning) base + 1024 else base
    }

    /** The text to use and an optional short message for the bubble. */
    fun choose(local: String, result: CloudResult): Pair<String, String?> = when (result) {
        is CloudResult.Ok -> if (result.text.isBlank()) local to null else result.text to null
        CloudResult.RateLimited -> local to RATE_LIMIT_MESSAGE
        is CloudResult.Failed -> local to FAILED_MESSAGE
    }
}
