package com.openflow.android

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** The examples in shared-tests/formatting-cases.tsv. The iPhone code is checked against the same file. */
class SharedCasesTest {
    @Test fun everyExample() {
        val file = listOf("../../shared-tests/formatting-cases.tsv", "../shared-tests/formatting-cases.tsv", "shared-tests/formatting-cases.tsv")
            .map { File(it) }.first { it.exists() }
        val cases = file.readLines().filter { it.isNotBlank() && !it.startsWith("#") }.map { it.split('\t') }
        assertTrue(cases.size > 20)
        val wrong = cases.mapNotNull { (style, email, heard, typed) ->
            val got = Cleanup.clean(heard.unescape(), style = style, email = email == "yes")
            if (got == typed.unescape()) null else "heard: $heard\n  want: $typed\n  got:  ${got.replace("\n", "\\n")}"
        }
        assertEquals("", wrong.joinToString("\n"))
    }

    private fun String.unescape() = replace("\\n", "\n")
}
