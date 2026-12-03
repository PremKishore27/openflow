package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ModelSlotTest {
    private class Res(val id: String) { var closed = false }

    @Test fun loadsOnceAndSwitchesModels() {
        val closed = ArrayList<String>()
        val slot = ModelSlot<Res> { it.closed = true; closed.add(it.id) }
        var loads = 0
        val a = slot.use("a", { loads++; Res("a") }) { it }
        assertEquals(a, slot.use("a", { loads++; Res("a") }) { it })
        assertEquals(1, loads)
        slot.use("b", { loads++; Res("b") }) { }
        assertEquals(listOf("a"), closed)
    }

    @Test fun releaseNeverWaitsForADecodeAndHappensRightAfterIt() {
        val slot = ModelSlot<Res> { it.closed = true }
        val inside = CountDownLatch(1)
        val finish = CountDownLatch(1)
        var used: Res? = null
        val t = Thread {
            slot.use("a", { Res("a") }) { r -> used = r; inside.countDown(); finish.await(5, TimeUnit.SECONDS) }
        }
        t.start()
        assertTrue(inside.await(5, TimeUnit.SECONDS))
        val start = System.nanoTime()
        assertFalse(slot.releaseSoon())                       // busy: only marked
        assertTrue(System.nanoTime() - start < 100_000_000L)  // returned at once
        assertFalse(used!!.closed)                            // not released under the decode
        finish.countDown()
        t.join(5000)
        assertTrue(used!!.closed)                             // released when the decode ended
        assertFalse(slot.isLoaded)
    }

    @Test fun releaseWhenIdleIsImmediate() {
        val slot = ModelSlot<Res> { it.closed = true }
        val r = slot.use("a", { Res("a") }) { it }
        assertTrue(slot.releaseSoon())
        assertTrue(r.closed)
    }
}
