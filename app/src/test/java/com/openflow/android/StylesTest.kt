package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Test

class StylesTest {
    @Test fun veryCasualIsLowercaseWithoutTrailingPeriod() {
        assertEquals("hello there. see you", Styles.apply("Hello there. See you.", Styles.VERY_CASUAL))
        assertEquals("I think so", Styles.apply("I think so.", Styles.VERY_CASUAL))
        assertEquals("NASA rocks", Styles.apply("NASA rocks.", Styles.VERY_CASUAL))
        assertEquals("really?", Styles.apply("Really?", Styles.VERY_CASUAL))
    }

    @Test fun formalEndsSentenceAndDropsSlang() {
        assertEquals("I'm going to call you.", Styles.apply("I'm gonna call you", Styles.FORMAL))
        assertEquals("Thanks!", Styles.apply("Thanks!", Styles.FORMAL))
        assertEquals("1. Apples\n2. Bananas", Styles.apply("1. Apples\n2. Bananas", Styles.FORMAL))
    }

    @Test fun formalSlangKeepsGrammarAndCapitals() {
        assertEquals("I've got to go.", Styles.apply("I've gotta go", Styles.FORMAL))
        assertEquals("I have to go.", Styles.apply("I gotta go", Styles.FORMAL))
        assertEquals("Going to be late.", Styles.apply("Gonna be late", Styles.FORMAL))
    }

    @Test fun casualAndDefaultKeepTheirBehaviour() {
        assertEquals("Sounds good", Styles.apply("Sounds good.", Styles.CASUAL))
        assertEquals("Sounds good. See you.", Styles.apply("Sounds good. See you.", Styles.CASUAL))
        assertEquals("Sounds good.", Styles.apply("Sounds good.", Styles.DEFAULT))
    }

    @Test fun builtInCategories() {
        assertEquals(AppCategory.PERSONAL, Styles.categoryOf("com.whatsapp"))
        assertEquals(AppCategory.WORK, Styles.categoryOf("com.Slack"))
        assertEquals(AppCategory.EMAIL, Styles.categoryOf("com.google.android.gm"))
        assertEquals(AppCategory.OTHER, Styles.categoryOf("com.example.notes"))
    }

    @Test fun perAppLineOverridesCategory() {
        val cats = mapOf(AppCategory.PERSONAL to Styles.VERY_CASUAL)
        assertEquals(Styles.FORMAL, Styles.styleFor("com.whatsapp", mapOf("com.whatsapp" to "formal"), cats))
        assertEquals(Styles.VERY_CASUAL, Styles.styleFor("com.whatsapp", emptyMap(), cats))
        assertEquals(Styles.FORMAL, Styles.styleFor("com.google.android.gm", emptyMap(), emptyMap()))
        assertEquals(Styles.DEFAULT, Styles.styleFor("com.example.notes", emptyMap(), emptyMap()))
    }

    @Test fun unknownStyleNameMeansDefault() =
        assertEquals(Styles.DEFAULT, Styles.styleFor("x", mapOf("x" to "shouty"), emptyMap()))

    @Test fun oldDefaultPerAppListIsReplacedByCategories() {
        assertEquals("", Styles.migrateAppStyles(Styles.OLD_DEFAULT_APP_STYLES))
        assertEquals("com.foo = formal", Styles.migrateAppStyles("com.foo = formal"))
    }
}
