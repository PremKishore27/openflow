package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Collections
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Text as it came out on a phone with Whisper Small, compared with the same prompts in Wispr Flow. */
class PhoneTestResultsTest {
    @Test fun mixedWordAndDigitMarkersMakeAList() =
        assertEquals(
            "Here is my plan for tomorrow.\n1. Call the bank\n2. Buy groceries\n3. Send a report\n" +
                "After that I have 2 meetings and 1 phone call",
            Cleanup.clean("Here is my plan for tomorrow. One, call the bank. 2, buy groceries 3, send a report " +
                "After that I have 2 meetings and 1 phone call")
        )

    @Test fun firstSecondMakesAList() =
        assertEquals(
            "Thanks for the update.\n1. I will check the budget\n2. I will confirm the date.\nBest regards.",
            Cleanup.clean("Thanks for the update. First I will check the budget, second I will confirm the date.\nBest regards.")
        )

    @Test fun firstOfAllWithCommasMakesAList() =
        assertEquals("1. Book the room\n2. Bring the slides\n3. Order food.",
            Cleanup.clean("First of all, book the room. Second, bring the slides. Third, order food."))

    @Test fun aParagraphBreakEndsTheList() =
        assertEquals("1. Milk\n2. Eggs\n\nBye",
            Cleanup.clean("First, milk, second, eggs new paragraph bye"))

    @Test fun ordinarySentencesStayAsTheyAre() {
        listOf(
            "The first time was good, second time was bad.",
            "At first I thought so. The second one is mine.",
            "First come, first served.",
            "I have one idea and two doubts.",
            "One, two, three, go.",
            "One, I like it. We have 2, maybe 3.",
            "First, thank you for coming."
        ).forEach { assertEquals(it, Cleanup.clean(it)) }
    }

    @Test fun aRestartAroundAHesitationIsSaidOnce() {
        assertEquals("So let's meet. Can you print the slides?",
            Cleanup.clean("So let's meet. Can you,. Can you print the slides?"))
        assertEquals("Can you bring the slides?", Cleanup.clean("Can you, uh, can you bring the the slides?"))
        assertEquals("I think we should go", Cleanup.clean("I think, um... I think we should go"))
    }

    @Test fun repeatsWithoutAHesitationAreKept() =
        assertEquals("Thank you. Thank you for coming.", Cleanup.clean("Thank you. Thank you for coming."))

    // ---------- whole recording against pieces ----------
    @Test fun wholeRecordingIsPreferred() =
        assertEquals("One two three.", Heard.choose(whole = "One two three.", pieces = "One two. Three"))

    @Test fun piecesWinWhenTheWholePassLostALot() {
        val pieces = "Hi Priya thanks for the update are you free on Monday best regards"
        assertEquals(pieces, Heard.choose(whole = "Are you free on Monday", pieces = pieces))
        assertEquals(pieces, Heard.choose(whole = "", pieces = pieces))
        assertEquals(pieces, Heard.choose(whole = null, pieces = pieces))
    }

    private fun run(finishWhole: (() -> FloatArray)?, submit: Boolean, transcribe: (FloatArray) -> String): List<String> {
        val events = Collections.synchronizedList(ArrayList<String>())
        val done = CountDownLatch(1)
        val q = TranscriptQueue(
            transcribe = transcribe,
            post = { it.run() },
            onPartial = {},
            onFinal = { events.add("final:$it"); done.countDown() },
            onError = { events.add("error:$it"); done.countDown() },
            onHeard = { pieces, whole -> events.add("heard:$pieces|$whole") }
        )
        if (submit) q.submit(floatArrayOf(1f))
        q.finish(floatArrayOf(2f), finishWhole)
        assertTrue(done.await(5, TimeUnit.SECONDS))
        return events.toList()
    }

    @Test fun afterSeveralPiecesTheWholeRecordingIsHeardAgain() =
        assertEquals(listOf("heard:w1 w2|w9 w9", "final:w9 w9"),
            run({ floatArrayOf(9f) }, submit = true) { if (it[0] == 9f) "w9 w9" else "w${it[0].toInt()}" })

    @Test fun aSinglePieceIsNotHeardTwice() =
        assertEquals(listOf("heard:w2|null", "final:w2"),
            run({ error("not needed") }, submit = false) { "w${it[0].toInt()}" })

    @Test fun aFailingSecondPassKeepsThePieces() =
        assertEquals(listOf("heard:w1 w2|null", "final:w1 w2"),
            run({ floatArrayOf(9f) }, submit = true) { if (it[0] == 9f) error("boom") else "w${it[0].toInt()}" })

    @Test fun historyKeepsWhatTheModelHeard() {
        val f = java.io.File.createTempFile("history", ".jsonl").apply { delete(); deleteOnExit() }
        History(f).add(HistoryEntry(1L, "Typed.", "app", 2.0, heard = "typed"))
        assertEquals("typed", History(f).all().single().heard)
    }
}
