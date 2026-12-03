package com.openflow.android

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

class CloudAiTest {
    private class FakeTransport(val code: Int, val body: String, val fail: Boolean = false) : Transport {
        var url = ""
        var headers = emptyMap<String, String>()
        var sent = ByteArray(0)
        override fun post(url: String, headers: Map<String, String>, body: ByteArray): HttpReply {
            this.url = url; this.headers = headers; sent = body
            if (fail) throw IOException("no network")
            return HttpReply(code, this.body)
        }
    }

    // ---------- provider setting ----------
    @Test fun existingAnthropicUsersStayOnAnthropic() {
        assertEquals(AiProvider.ANTHROPIC, AiProvider.resolve(stored = null, polish = true, anthropicKey = "sk-ant-x"))
        assertEquals(AiProvider.ANTHROPIC, AiProvider.resolve(stored = null, polish = false, anthropicKey = "sk-ant-x"))
        assertEquals(AiProvider.OFF, AiProvider.resolve(stored = null, polish = true, anthropicKey = ""))
        assertEquals(AiProvider.GROQ, AiProvider.resolve(stored = "groq", polish = true, anthropicKey = "sk-ant-x"))
        assertEquals(AiProvider.OFF, AiProvider.resolve(stored = "nonsense", polish = false, anthropicKey = ""))
    }

    // ---------- Groq chat ----------
    @Test fun groqChatRequest() {
        val t = FakeTransport(200, """{"choices":[{"message":{"role":"assistant","content":" Hello. "}}]}""")
        val r = Groq(t).chat("gsk_test", "be brief", "hello", 0.2)
        assertEquals(CloudResult.Ok("Hello."), r)
        assertEquals("https://api.groq.com/openai/v1/chat/completions", t.url)
        assertEquals("Bearer gsk_test", t.headers["Authorization"])
        val body = JSONObject(String(t.sent))
        assertEquals("openai/gpt-oss-20b", body.getString("model"))
        val msgs = body.getJSONArray("messages")
        assertEquals("system", msgs.getJSONObject(0).getString("role"))
        assertEquals("be brief", msgs.getJSONObject(0).getString("content"))
        assertEquals("hello", msgs.getJSONObject(1).getString("content"))
    }

    @Test fun chatParsingIgnoresReasoningAndRejectsEmpty() {
        assertEquals("Hi", Groq.parseChat("""{"choices":[{"message":{"content":"Hi","reasoning":"thinking..."}}]}"""))
        assertNull(Groq.parseChat("""{"choices":[{"message":{"content":""}}]}"""))
        assertNull(Groq.parseChat("not json"))
    }

    // ---------- Groq transcription ----------
    @Test fun groqTranscriptionRequestIsMultipartWav() {
        val t = FakeTransport(200, """{"text":" Hello world. "}""")
        val r = Groq(t).transcribe("gsk_test", FloatArray(16_000) { 0.1f })
        assertEquals(CloudResult.Ok("Hello world."), r)
        assertEquals("https://api.groq.com/openai/v1/audio/transcriptions", t.url)
        assertTrue(t.headers.getValue("Content-Type").startsWith("multipart/form-data; boundary="))
        val text = String(t.sent, Charsets.ISO_8859_1)
        assertTrue(text.contains("name=\"model\"\r\n\r\nwhisper-large-v3-turbo\r\n"))
        assertTrue(text.contains("filename=\"audio.wav\""))
        assertTrue(text.contains("Content-Type: audio/wav"))
        assertTrue(text.contains("RIFF"))
        assertTrue(text.contains("WAVE"))
    }

    @Test fun wavIs16kMono16Bit() {
        val wav = Wav.encode(FloatArray(100) { 0.5f })
        assertEquals(44 + 200, wav.size)
        assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        assertEquals(1, wav[22].toInt())                                  // mono
        assertEquals(16_000, (wav[24].toInt() and 0xff) or ((wav[25].toInt() and 0xff) shl 8) or
            ((wav[26].toInt() and 0xff) shl 16))                          // sample rate
        assertEquals(16, wav[34].toInt())                                 // bits per sample
    }

    @Test fun audioOver25MegabytesStaysOnDevice() {
        assertTrue(CloudAi.canUpload(16_000 * 60 * 10))                   // 10 minutes ≈ 19 MB
        assertFalse(CloudAi.canUpload(16_000 * 60 * 14))                  // 14 minutes ≈ 27 MB
    }

    // ---------- failures fall back ----------
    @Test fun rateLimitIsRecognised() =
        assertEquals(CloudResult.RateLimited, Groq(FakeTransport(429, "{}")).transcribe("k", FloatArray(16_000)))

    @Test fun badKeyAndServerErrorsAreFailures() {
        assertTrue(Groq(FakeTransport(401, "{}")).chat("bad", "s", "u", 0.2) is CloudResult.Failed)
        assertTrue(Groq(FakeTransport(503, "{}")).chat("k", "s", "u", 0.2) is CloudResult.Failed)
    }

    @Test fun noNetworkIsAFailure() =
        assertTrue(Groq(FakeTransport(0, "", fail = true)).transcribe("k", FloatArray(16_000)) is CloudResult.Failed)

    @Test fun fallbackDecisions() {
        assertEquals("cloud" to null, CloudAi.choose("local", CloudResult.Ok("cloud")))
        assertEquals("local" to "Free limit reached, used on-device", CloudAi.choose("local", CloudResult.RateLimited))
        assertEquals("local" to "Cloud AI unavailable, used on-device", CloudAi.choose("local", CloudResult.Failed("x")))
        assertEquals("local" to null, CloudAi.choose("local", CloudResult.Ok("  ")))
    }

    // ---------- Anthropic keeps working ----------
    @Test fun anthropicRequestAndParsing() {
        val t = FakeTransport(200, """{"content":[{"type":"text","text":"Fine."}]}""")
        val r = Anthropic(t).complete("sk-ant-x", "claude-haiku-5-5", "sys", "user", 0.2)
        assertEquals(CloudResult.Ok("Fine."), r)
        assertEquals("https://api.anthropic.com/v1/messages", t.url)
        assertEquals("sk-ant-x", t.headers["x-api-key"])
        assertEquals("claude-haiku-5-5", JSONObject(String(t.sent)).getString("model"))
    }

    @Test fun anthropicRateLimitIsRecognised() =
        assertEquals(CloudResult.RateLimited, Anthropic(FakeTransport(429, "{}"), retryDelayMs = 0).complete("k", "m", "s", "u", 0.2))
}
