package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Test

class VersionsTest {
    private fun texts(raw: String, clean: String) = Versions.of(raw, clean).associate { it.version to it.text }

    @Test fun offersAllFourWhenTheyDiffer() {
        val v = texts("um I'm gonna be late", "I'm gonna be late.")
        assertEquals("um I'm gonna be late", v[Version.EXACT])
        assertEquals("I'm gonna be late.", v[Version.CLEAN])
        assertEquals("I am going to be late.", v[Version.FORMAL])
    }

    @Test fun chillLowersSentenceStartsAndDropsTheLastStop() {
        assertEquals("see you there", texts("um see you there", "See you there.")[Version.CHILL])
    }

    @Test fun aButtonThatWouldGiveTheSameTextIsLeftOut() {
        assertEquals(listOf(Version.CLEAN), Versions.of("5!", "5!").map { it.version })
    }

    @Test fun cleanIsKeptEvenWhenItEqualsExact() {
        assertEquals(listOf(Version.CLEAN, Version.FORMAL, Version.CHILL),
            Versions.of("We can't stay.", "We can't stay.").map { it.version })
    }

    @Test fun formalLeavesNegativesAloneInQuestions() {
        assertEquals("Why don't you come?", Versions.formal("Why don't you come?"))
        assertEquals("Isn't the meeting today?", Versions.formal("Isn't the meeting today?"))
        assertEquals("I do not know. Isn't it late?", Versions.formal("I don't know. Isn't it late?"))
    }

    @Test fun formalExpandsOnlyUnambiguousForms() {
        assertEquals("We cannot go and we will not. It's Sam's.", Versions.formal("We can’t go and we won't. It's Sam's."))
    }

    @Test fun theFitStepAppliesToEveryVersionAndRemovesNewDuplicates() {
        val v = Versions.of("Hello!", "hello!") { " " + it.lowercase() }
        assertEquals(listOf(Version.CLEAN), v.map { it.version })
        assertEquals(" hello!", v.single().text)
    }

    @Test fun swapChangesOnlyTheDictatedPart() {
        assertEquals("Hi. see you later", Versions.swap("Hi. See you. later", 4, "See you.", "see you"))
    }

    @Test fun swapRefusesTextThatWasEditedSince() {
        assertEquals(null, Versions.swap("Hi. See yo", 4, "See you.", "see you"))
        assertEquals(null, Versions.swap("", 0, "See you.", "see you"))
        assertEquals(null, Versions.swap("See you.", -1, "See you.", "see you"))
    }

    @Test fun nothingHeardOffersNoExactButton() {
        assertEquals(false, Versions.of("  ", "Hi.").any { it.version == Version.EXACT })
    }
}
