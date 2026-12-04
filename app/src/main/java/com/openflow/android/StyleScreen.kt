package com.openflow.android

import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

/** Style: how your words are written in each kind of app, with a live example. */
class StyleScreen(a: SettingsActivity) : Screen(a) {
    private val top = screenTitle(kit, "Style", "How your words are written in each kind of app.")
    private val cards = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL }
    private val perApp = kit.field("com.whatsapp = formal", prefs.appStylesText, 3)

    override val view: View = build()

    private fun build(): View {
        val col = LinearLayout(a).apply { orientation = LinearLayout.VERTICAL; setPadding(0, 0, 0, kit.dp(32)) }
        col.addView(top)
        col.addView(cards)
        col.addView(kit.section("One app, its own style"))
        col.addView(kit.text(
            "For an app that should not follow its group. One per line: the app's package name = default, formal, " +
                "casual or very casual. Most people never need this.",
            Role.SMALL, p.sub
        ).apply { setPadding(kit.dp(24), 0, kit.dp(24), kit.dp(12)) })
        col.addView(perApp, kit.cardParams())
        col.addView(kit.note("Saved by itself when you leave this screen."))
        return ScrollView(a).apply {
            setBackgroundColor(p.ground)
            isFillViewport = true
            addView(col)
        }
    }

    override fun applyInsets(top: Int) {
        this.top.setPadding(kit.dp(24), top + kit.dp(28), kit.dp(24), kit.dp(4))
    }

    override fun onShow() = renderCards()

    override fun onLeave() {
        perApp.text.toString().let { if (it != prefs.appStylesText) prefs.appStylesText = it }
    }

    private fun renderCards() {
        cards.removeAllViews()
        for (cat in AppCategory.values()) cards.addView(categoryCard(cat), kit.cardParams(20))
    }

    private fun categoryCard(cat: AppCategory): View {
        val chosen = prefs.categoryStyle(cat)
        val card = kit.card().apply { setPadding(kit.dp(16), kit.dp(16), kit.dp(16), kit.dp(16)) }
        card.addView(kit.text(cat.label, Role.TITLE).apply { accessibilityHeading() })
        card.addView(kit.text(APPS.getValue(cat), Role.SMALL, p.sub), LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(2) })
        val grid = kit.chipGrid(Styles.ALL.map { NAMES.getValue(it) }, Styles.ALL.indexOf(chosen), 2) { i ->
            prefs.setCategoryStyle(cat, Styles.ALL[i])
            renderCards()
        }
        card.addView(grid, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(14) })
        val example = LinearLayout(a).apply {
            orientation = LinearLayout.VERTICAL
            background = kit.rounded(p.field, 12)
            setPadding(kit.dp(14), kit.dp(12), kit.dp(14), kit.dp(12))
            addView(kit.text(HINTS.getValue(chosen), Role.SMALL, p.sub))
            addView(kit.text(Styles.apply(SAMPLES.getValue(cat), chosen), Role.BODY),
                LinearLayout.LayoutParams(-2, -2).apply { topMargin = kit.dp(4) })
        }
        card.addView(example, LinearLayout.LayoutParams(-1, -2).apply { topMargin = kit.dp(14) })
        return card
    }

    companion object {
        val NAMES = mapOf(Styles.DEFAULT to "As spoken", Styles.FORMAL to "Formal", Styles.CASUAL to "Casual", Styles.VERY_CASUAL to "Very casual")
        val HINTS = mapOf(
            Styles.DEFAULT to "Tidied up, otherwise as you said it:",
            Styles.FORMAL to "Full words and a full stop at the end:",
            Styles.CASUAL to "No full stop on a one-line message:",
            Styles.VERY_CASUAL to "Small letters, no full stop:"
        )
        val APPS = mapOf(
            AppCategory.PERSONAL to "WhatsApp, Telegram, Signal, Messages",
            AppCategory.WORK to "Slack, Teams, Google Chat",
            AppCategory.EMAIL to "Gmail, Outlook, Proton Mail",
            AppCategory.OTHER to "Notes, browsers and everything else"
        )
        /** What a cleaned-up dictation might look like before the style is applied. */
        val SAMPLES = mapOf(
            AppCategory.PERSONAL to "Running late, I'm gonna be there at 7.",
            AppCategory.WORK to "Sounds good. I'll send the notes after lunch.",
            AppCategory.EMAIL to "Thanks for the update. I'm gonna review it tomorrow",
            AppCategory.OTHER to "Buy milk and call the plumber."
        )
    }
}
