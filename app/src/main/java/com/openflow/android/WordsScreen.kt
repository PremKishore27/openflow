package com.openflow.android

import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

/** Words: the dictionary (words to spell your way, and fixes) and snippets. Saved when you leave the screen. */
class WordsScreen(a: SettingsActivity) : Screen(a) {
    private val top = screenTitle(kit, "Words", "Teach OpenFlow the words you use.")
    private val dictionary = kit.field("OpenFlow\nopen flow = OpenFlow", prefs.dictionaryText, 5)
    private val snippets = kit.field("my email = you@example.com", prefs.snippetsText, 4)

    override val view: View = build()

    private fun build(): View {
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, kit.dp(32)) }
        col.addView(top)

        col.addView(kit.section("Dictionary"))
        col.addView(kit.text(
            "One per line. Write a word to always spell it your way, like OpenFlow or Kubernetes. " +
                "Or write heard = written to fix a word it keeps getting wrong.",
            Role.SMALL, p.sub
        ).apply { setPadding(kit.dp(24), 0, kit.dp(24), kit.dp(12)) })
        col.addView(dictionary, kit.cardParams())

        col.addView(kit.section("Snippets"))
        col.addView(kit.text(
            "Say a short phrase, get longer text. One per line: what you say = what gets typed.",
            Role.SMALL, p.sub
        ).apply { setPadding(kit.dp(24), 0, kit.dp(24), kit.dp(12)) })
        col.addView(snippets, kit.cardParams())

        col.addView(kit.note("Saved by itself when you leave this screen. In the dictionary, a line starting with # is a note and is ignored."))
        return ScrollView(a).apply {
            setBackgroundColor(p.ground)
            isFillViewport = true
            addView(col)
        }
    }

    override fun applyInsets(top: Int) {
        this.top.setPadding(kit.dp(24), top + kit.dp(28), kit.dp(24), kit.dp(4))
    }

    override fun onLeave() {
        // Write only what changed, so leaving the tab never rewrites lists the user did not touch.
        dictionary.text.toString().let { if (it != prefs.dictionaryText) prefs.dictionaryText = it }
        snippets.text.toString().let { if (it != prefs.snippetsText) prefs.snippetsText = it }
    }
}

/** The big title block every tab except Home starts with. */
fun screenTitle(kit: Kit, title: String, intro: String): LinearLayout = LinearLayout(kit.ctx).apply {
    orientation = LinearLayout.VERTICAL
    addView(kit.text(title, Role.DISPLAY).apply { accessibilityHeading() })
    addView(kit.text(intro, Role.BODY, kit.p.sub), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(6) })
}
