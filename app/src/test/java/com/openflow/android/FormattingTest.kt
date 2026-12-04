package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FormattingTest {
    // ---------- numbered lists ----------
    @Test fun digitListBecomesLines() =
        assertEquals("1. Apples\n2. Bananas\n3. Oranges", Cleanup.clean("1. apples 2. bananas 3. oranges"))

    @Test fun spokenNumberListBecomesLines() =
        assertEquals("1. Apples\n2. Bananas\n3. Oranges",
            Cleanup.clean("number one apples number two bananas number three oranges"))

    @Test fun listKeepsItsIntroOnItsOwnLine() =
        assertEquals("Shopping list:\n1. Apples\n2. Bananas", Cleanup.clean("shopping list: 1. apples 2. bananas"))

    @Test fun recognizerPunctuationBetweenItemsIsDropped() =
        assertEquals("1. Apples\n2. Bananas\n3. Oranges\nSee you soon.",
            Cleanup.clean("1. Apples, 2. Bananas, 3. Oranges. See you soon."))

    @Test fun noListItemEndsInAFullStop() {
        assertEquals("1. Apples\n2. Bananas", Cleanup.clean("1. apples, 2. bananas."))
        assertEquals("1. Wait?\n2. Go!", Cleanup.clean("1. wait? 2. go!"))
    }

    @Test fun listMarkersMidSentenceAreNotAList() {
        assertEquals("We're number one in sales and number two in support.",
            Cleanup.clean("We're number one in sales and number two in support."))
        assertEquals("Read chapter 1. Then chapter 2. After that rest.",
            Cleanup.clean("Read chapter 1. Then chapter 2. After that rest."))
        assertEquals("Shopping list 1. Apples 2. Bananas", Cleanup.clean("shopping list 1. apples 2. bananas"))
    }

    @Test fun listAfterASentenceIsStillAList() =
        assertEquals("I need three things:\n1. Milk\n2. Eggs\n3. Bread",
            Cleanup.clean("I need three things. Number one milk, number two eggs, number three bread"))

    @Test fun oneAsAWordBeforePeriodIsPunctuation() =
        assertEquals("Lunch is at one.", Cleanup.clean("lunch is at one period"))

    @Test fun ordinarySentencesWithNumberWordsStayUnchanged() {
        assertEquals("I have one idea and two doubts", Cleanup.clean("I have one idea and two doubts"))
        assertEquals("That is our number one priority", Cleanup.clean("that is our number one priority"))
        assertEquals("I'm number one and you're number two", Cleanup.clean("I'm number one and you're number two"))
        assertEquals("It costs 2. Then we go.", Cleanup.clean("It costs 2. Then we go."))
    }

    @Test fun listMustStartAtOne() =
        assertEquals("2. Apples 3. Bananas", Cleanup.clean("2. apples 3. bananas"))

    // ---------- like-for-like self-correction ----------
    @Test fun timeCorrection() = assertEquals("Let's meet at 3 pm", Cleanup.clean("let's meet at 4 pm, actually 3 pm"))

    @Test fun dayCorrection() = assertEquals("See you Tuesday.", Cleanup.clean("See you Monday, actually Tuesday."))

    @Test fun numberCorrection() = assertEquals("I have 3 kids", Cleanup.clean("I have 2, actually 3 kids"))

    @Test fun actuallyInOrdinarySpeechStays() {
        assertEquals("Actually I think so", Cleanup.clean("actually I think so"))
        assertEquals("Meet at 4, actually Tuesday", Cleanup.clean("meet at 4, actually Tuesday"))
        assertEquals("It was 5 actually and fine", Cleanup.clean("it was 5 actually and fine"))
    }

    @Test fun aPeriodOfTimeIsNotPunctuation() {
        assertEquals("A period of time", Cleanup.clean("a period of time"))
        assertEquals("The new line of phones", Cleanup.clean("the new line of phones"))
        assertEquals("Done.", Cleanup.clean("done period"))
    }

    // ---------- spoken brackets, quotes, bullets ----------
    @Test fun spokenParentheses() =
        assertEquals("Call me (after 5) tomorrow",
            Cleanup.clean("call me open parenthesis after 5 close parenthesis tomorrow"))

    @Test fun spokenQuotes() =
        assertEquals("He said \"hello\" to me", Cleanup.clean("he said open quote hello close quote to me"))

    @Test fun spokenBullets() =
        assertEquals("Groceries\n- Milk\n- Eggs", Cleanup.clean("groceries bullet point milk bullet point eggs"))

    @Test fun spokenCommandsOffLeavesWords() =
        assertEquals("Groceries bullet point milk", Cleanup.clean("groceries bullet point milk", spoken = false))

    // ---------- recognizer artefacts ----------
    @Test fun artefactsRemoved() {
        assertEquals("Hello world", Cleanup.clean("[BLANK_AUDIO] hello (music) world [silence]"))
        assertEquals("", Cleanup.clean("[BLANK_AUDIO]"))
        assertEquals("", Cleanup.clean(" (Music) "))
    }

    @Test fun ordinaryBracketsStay() =
        assertEquals("Call me (after 5)", Cleanup.clean("call me (after 5)"))

    // ---------- vocabulary ----------
    @Test fun vocabularyLinesAreTheOnesWithoutEquals() =
        assertEquals(listOf("Kubernetes", "GraphQL"),
            Formatting.parseVocabulary("open flow = OpenFlow\nKubernetes\n\n  GraphQL  \n"))

    @Test fun vocabularyFixesCasing() {
        assertEquals("Deploy to Kubernetes", Cleanup.clean("deploy to kubernetes", vocabulary = listOf("Kubernetes")))
        assertEquals("Hi Tovi", Cleanup.clean("hi tovi", vocabulary = listOf("Tovi")))
    }

    @Test fun vocabularyFixesNearMissesOfLongWords() =
        assertEquals("Deploy to Kubernetes", Cleanup.clean("deploy to kubernetis", vocabulary = listOf("Kubernetes")))

    @Test fun vocabularyLeavesShortWordsAndFarMisses() {
        assertEquals("Hi tavi", Cleanup.clean("hi tavi", vocabulary = listOf("Tovi")))
        assertEquals("Deploy to kubernotis", Cleanup.clean("deploy to kubernotis", vocabulary = listOf("Kubernetes")))
    }

    @Test fun vocabularyLeavesOrdinaryWordsAlone() {
        val vocab = listOf("Notion", "Mark")
        assertEquals("The motion passed", Cleanup.clean("the motion passed", vocabulary = vocab))   // other first letter
        assertEquals("A great nation", Cleanup.clean("a great nation", vocabulary = vocab))         // common word
        assertEquals("Mark it as done", Cleanup.clean("mark it as done", vocabulary = vocab))       // sentence start only
        assertEquals("Please mark it", Cleanup.clean("please mark it", vocabulary = vocab))         // common word: no recasing
        assertEquals("The notion that", Cleanup.clean("the notion that", vocabulary = vocab))      // common word
    }

    @Test fun vocabularyLeavesPluralsAndInflectionsAlone() {
        assertEquals("Notions are fine", Cleanup.clean("notions are fine", vocabulary = listOf("Notion")))
        assertEquals("Two dockers", Cleanup.clean("two dockers", vocabulary = listOf("Docker")))
        assertEquals("Kubernetes is up", Cleanup.clean("kubernetis is up", vocabulary = listOf("Kubernetes")))
    }

    @Test fun unusualCasingIsAlwaysApplied() {
        assertEquals("Update iOS today", Cleanup.clean("update ios today", vocabulary = listOf("iOS")))
        assertEquals("I use OpenFlow", Cleanup.clean("I use openflow", vocabulary = listOf("OpenFlow")))
    }

    @Test fun commentLinesAreNotVocabulary() =
        assertEquals(listOf("Kubernetes"), Formatting.parseVocabulary("# names I use\nKubernetes\n  # another"))

    // ---------- press enter ----------
    @Test fun pressEnterAtTheEndSetsSubmit() {
        val r = Cleanup.process("see you soon press enter", pressEnter = true)
        assertEquals("See you soon", r.text)
        assertTrue(r.submit)
    }

    @Test fun pressEnterAloneSubmitsNothingButEnter() {
        val r = Cleanup.process("Press enter.", pressEnter = true)
        assertEquals("", r.text)
        assertTrue(r.submit)
    }

    @Test fun pressEnterOffOrInTheMiddleDoesNothing() {
        val off = Cleanup.process("see you soon press enter", pressEnter = false)
        assertEquals("See you soon press enter", off.text)
        assertFalse(off.submit)
        val mid = Cleanup.process("press enter to continue", pressEnter = true)
        assertEquals("Press enter to continue", mid.text)
        assertFalse(mid.submit)
    }
}
