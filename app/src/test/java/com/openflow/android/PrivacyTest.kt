package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivacyTest {
    private fun s(
        onDevice: Boolean = false, online: Boolean = true, provider: AiProvider = AiProvider.OFF, key: Boolean = false,
        polish: Boolean = false, context: Boolean = false, cloudTx: Boolean = false
    ) = Privacy.State(onDevice, online, provider, key, polish, context, cloudTx)

    @Test fun defaultsWithNoModelSendVoiceToGoogle() {
        // Fresh install: no model downloaded, Google's online recognizer allowed (the default).
        assertEquals(
            "Your voice goes to Google's speech recognizer while no speech model is in use. No text goes to an AI service.",
            Privacy.summary(s())
        )
        assertFalse(Privacy.nothingLeaves(s()))
    }

    @Test fun modelReadyAndNoAiMeansNothingLeaves() {
        assertEquals("Your voice is turned into text on this phone. No text goes to an AI service.",
            Privacy.summary(s(onDevice = true)))
        assertTrue(Privacy.nothingLeaves(s(onDevice = true)))
    }

    @Test fun offlineRecognizerOnly() {
        assertEquals("Your voice goes to your phone's own recognizer, asked to stay offline (some phones may still use the internet). No text goes to an AI service.",
            Privacy.summary(s(online = false)))
    }

    @Test fun providerWithoutKeySendsNothing() {
        assertTrue(Privacy.summary(s(onDevice = true, provider = AiProvider.GROQ)).endsWith("No text goes to an AI service."))
    }

    @Test fun providerWithKeySendsVoiceEditsEvenWithNoSwitches() {
        assertEquals(
            "Your voice is turned into text on this phone. When you select text and change it by voice, " +
                "the selected text and what you said go to Groq.",
            Privacy.summary(s(onDevice = true, provider = AiProvider.GROQ, key = true))
        )
        assertFalse(Privacy.nothingLeaves(s(onDevice = true, provider = AiProvider.GROQ, key = true)))
    }

    @Test fun everythingOn() {
        assertEquals(
            "Your voice is turned into text on this phone, and your recordings also go to Groq. " +
                "Each dictation's text goes to Groq to be polished, with up to 300 characters before the cursor. " +
                "When you select text and change it by voice, the selected text and what you said go to Groq.",
            Privacy.summary(s(onDevice = true, provider = AiProvider.GROQ, key = true, polish = true, context = true, cloudTx = true))
        )
    }

    @Test fun cloudTranscriptionNeedsGroqAndAModel() {
        // Switch left on but no model in use: the recording is not sent (the service only sends with a model).
        assertFalse(Privacy.summary(s(online = false, provider = AiProvider.GROQ, key = true, cloudTx = true)).contains("recordings"))
        assertFalse(Privacy.summary(s(onDevice = true, provider = AiProvider.ANTHROPIC, key = true, cloudTx = true)).contains("recordings"))
    }

    @Test fun contextOnlyCountsWithPolish() {
        assertFalse(Privacy.summary(s(onDevice = true, provider = AiProvider.ANTHROPIC, key = true, context = true)).contains("cursor"))
        assertTrue(Privacy.summary(s(onDevice = true, provider = AiProvider.ANTHROPIC, key = true, polish = true)).contains("go to Anthropic to be polished") ||
            Privacy.summary(s(onDevice = true, provider = AiProvider.ANTHROPIC, key = true, polish = true)).contains("goes to Anthropic to be polished"))
    }
}
