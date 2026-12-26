package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModelsTest {
    @Test fun parakeetHasTheExactPublishedFiles() {
        val p = Models.PARAKEET
        assertEquals("csukuangfj/sherpa-onnx-nemo-parakeet-tdt-0.6b-v2-int8", p.repo)
        assertEquals(ModelKind.NEMO_TRANSDUCER, p.kind)
        assertEquals(ModelFile("encoder.int8.onnx", 652_282_309L, "92a10bd9c23936ea0566c29f963bc57c2a5df4261b6a8921c39abea66557ca8b"), p.encoder)
        assertEquals(ModelFile("decoder.int8.onnx", 7_257_753L, "4d097bae3bac5c96018d5293ba39f1b657296102b142affda40378f38b020f41"), p.decoder)
        assertEquals(ModelFile("joiner.int8.onnx", 1_739_080L, "77a29f3e5ac7d37074e0af465391b80f314015d5b97f0f90c6c7767f1d56f428"), p.joiner)
        assertEquals(ModelFile("tokens.txt", 9_384L, "ec182b70dd42113aff6c5372c75cac58c952443eb22322f57bbd7f53977d497d"), p.tokens)
        assertEquals(4, p.files.size)
        assertEquals(652_282_309L + 7_257_753L + 1_739_080L + 9_384L, p.totalBytes)
        assertEquals("CC-BY-4.0", p.license)
        assertNotNull(p.attribution)
    }

    @Test fun whisperModelsAreUnchanged() {
        assertEquals(3, Models.SMALL.files.size)
        assertEquals(ModelKind.WHISPER, Models.SMALL.kind)
        assertEquals("MIT", Models.SMALL.license)
    }

    @Test fun defaultStaysWhisperSmall() {
        assertEquals(Models.SMALL, Models.DEFAULT)
        assertEquals(Models.SMALL, Models.byId("no-such-model"))
        assertEquals(Models.PARAKEET, Models.byId(Models.PARAKEET.id))
        assertTrue(Models.PARAKEET in Models.all)
    }

    @Test fun parakeetWarnsOnPhonesWithLessThanSixGigabytes() {
        assertEquals(MemoryAdvice.WARN, Models.memoryAdvice(Models.PARAKEET, 3_700_000_000L))   // a 4 GB phone
        assertEquals(MemoryAdvice.OK, Models.memoryAdvice(Models.PARAKEET, 5_600_000_000L))     // a 6 GB phone
        assertEquals(MemoryAdvice.OK, Models.memoryAdvice(Models.PARAKEET, 7_500_000_000L))     // an 8 GB phone
    }

    @Test fun whisperNeverWarns() {
        assertEquals(MemoryAdvice.OK, Models.memoryAdvice(Models.SMALL, 2_000_000_000L))
        assertEquals(MemoryAdvice.OK, Models.memoryAdvice(Models.BASE, 2_000_000_000L))
    }

    @Test fun unknownRamMeansNoWarning() =
        assertEquals(MemoryAdvice.OK, Models.memoryAdvice(Models.PARAKEET, 0L))

    @Test fun everyDownloadIsPinnedAndChecksummed() {
        for (spec in Models.all) {
            assertTrue(spec.id, spec.revision.matches(Regex("[0-9a-f]{40}")))
            for (f in spec.files) {
                assertTrue(f.name, f.sha256.matches(Regex("[0-9a-f]{64}")))
                assertEquals("https://huggingface.co/${spec.repo}/resolve/${spec.revision}/${f.name}", spec.url(f))
            }
        }
    }

    @Test fun aCompletePartFileIsOnlyVerified() {
        assertEquals(DownloadRules.Start.VERIFY, DownloadRules.start(100L, 100L))
        assertEquals(DownloadRules.Start.RESUME, DownloadRules.start(40L, 100L))
        assertEquals(DownloadRules.Start.FRESH, DownloadRules.start(0L, 100L))
        assertEquals(DownloadRules.Start.FRESH, DownloadRules.start(101L, 100L))
    }

    @Test fun serverAnswers() {
        assertEquals(DownloadRules.Reply.WRITE_FROM_START, DownloadRules.reply(200, 0L))
        assertEquals(DownloadRules.Reply.WRITE_FROM_START, DownloadRules.reply(200, 40L))
        assertEquals(DownloadRules.Reply.APPEND, DownloadRules.reply(206, 40L))
        assertEquals(DownloadRules.Reply.RESTART, DownloadRules.reply(416, 40L))
        assertEquals(DownloadRules.Reply.FAIL, DownloadRules.reply(416, 0L)) // never restarts twice
        assertEquals(DownloadRules.Reply.FAIL, DownloadRules.reply(206, 0L))
        assertEquals(DownloadRules.Reply.FAIL, DownloadRules.reply(404, 0L))
    }

    @Test fun onlyTheRemainingBytesNeedSpace() {
        assertEquals(100L, DownloadRules.remaining(100L, 0L, 0L))
        assertEquals(60L, DownloadRules.remaining(100L, 0L, 40L))
        assertEquals(0L, DownloadRules.remaining(100L, 0L, 100L))
        assertEquals(0L, DownloadRules.remaining(100L, 100L, 0L))
        assertEquals(100L, DownloadRules.remaining(100L, 0L, 101L))
        assertEquals(0L, DownloadRules.spaceNeeded(0L))
        assertEquals(60L + DownloadRules.SPACE_MARGIN, DownloadRules.spaceNeeded(60L))
    }

    @Test fun errorsAreReadable() {
        val secret = "java.internal.detail"
        val errors = listOf(
            java.net.UnknownHostException(secret), java.net.SocketTimeoutException(secret),
            javax.net.ssl.SSLException(secret), java.io.IOException(secret), IllegalStateException(secret)
        ).map { DownloadRules.errorFor(it) }
        assertTrue(errors.none { secret in it || "Exception" in it })
        assertTrue("internet" in errors[0])
        assertTrue("storage" in DownloadRules.errorFor(java.io.IOException("write failed: ENOSPC (No space left on device)")))
        assertTrue("404" in DownloadRules.httpError(404))
    }
}
