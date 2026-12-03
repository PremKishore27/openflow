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
        assertEquals(ModelFile("tokens.txt", 9_384L, null), p.tokens)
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
}
