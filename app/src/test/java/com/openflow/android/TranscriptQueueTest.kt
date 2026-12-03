package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class TranscriptQueueTest {
    private val events = Collections.synchronizedList(ArrayList<String>())
    private val finished = CountDownLatch(1)

    private fun queue(transcribe: (FloatArray) -> String) = TranscriptQueue(
        transcribe = transcribe,
        post = { it.run() },
        onPartial = { events.add("partial:$it") },
        onFinal = { events.add("final:$it"); finished.countDown() },
        onError = { events.add("error:$it"); finished.countDown() }
    )

    private fun seg(id: Int) = FloatArray(1) { id.toFloat() }

    @Test fun segmentsAreTranscribedInOrderAndTheTailFinishes() {
        val q = queue { "w${it[0].toInt()}" }
        q.submit(seg(1))
        q.submit(seg(2))
        q.finish(seg(3))
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        assertEquals(listOf("partial:w1", "partial:w1 w2", "final:w1 w2 w3"), events.toList())
    }

    @Test fun emptyResultsAreSkipped() {
        val q = queue { if (it[0] == 2f) "" else "w${it[0].toInt()}" }
        q.submit(seg(1)); q.submit(seg(2)); q.finish(seg(3))
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        assertEquals("final:w1 w3", events.last())
    }

    @Test fun cancelWhileASegmentIsDecodingDeliversNothing() {
        val decoding = CountDownLatch(1)
        val release = CountDownLatch(1)
        val done = CountDownLatch(1)
        val q = queue {
            decoding.countDown()
            release.await(5, TimeUnit.SECONDS)
            done.countDown()
            "late"
        }
        q.submit(seg(1))
        q.submit(seg(2))
        q.finish(seg(3))
        assertTrue(decoding.await(5, TimeUnit.SECONDS))
        q.cancel()
        release.countDown()
        assertTrue(done.await(5, TimeUnit.SECONDS))
        Thread.sleep(200)
        assertEquals(emptyList<String>(), events.toList())
    }

    @Test fun anErrorIsReportedOnceAndNothingElse() {
        val q = queue { throw IllegalStateException("boom") }
        q.submit(seg(1)); q.submit(seg(2)); q.finish(seg(3))
        assertTrue(finished.await(5, TimeUnit.SECONDS))
        Thread.sleep(200)
        assertEquals(1, events.size)
        assertTrue(events[0].startsWith("error:"))
    }

    @Test fun aFailureStopsTheRecordingStraightAway() {
        val stopped = CountDownLatch(1)
        val q = TranscriptQueue(
            transcribe = { throw OutOfMemoryError("model") },
            post = { it.run() },
            onPartial = {}, onFinal = {}, onError = { events.add("error") },
            onFailure = { stopped.countDown() }
        )
        q.submit(seg(1))
        assertTrue(stopped.await(5, TimeUnit.SECONDS))
    }

    @Test fun onlyALoadMarkerLeftByAnotherProcessIsACrash() {
        val id = "parakeet-tdt-0.6b-v2"
        assertTrue(!LoadGuard.crashed(marker = null, specId = id, myPid = 100))
        assertTrue(!LoadGuard.crashed(LoadGuard.marker(id, 100), id, myPid = 100))   // still loading in this process
        assertTrue(LoadGuard.crashed(LoadGuard.marker(id, 99), id, myPid = 100))     // died while loading
        assertTrue(!LoadGuard.crashed(LoadGuard.marker("base.en", 99), id, myPid = 100))
        assertTrue(!LoadGuard.crashed("garbage", id, myPid = 100))
    }
}
