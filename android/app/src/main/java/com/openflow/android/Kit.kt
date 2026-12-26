package com.openflow.android

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.text.InputType
import android.text.TextUtils
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView

/**
 * The app's colours. Vinyl black, sleeve white and one label yellow, which only does jobs: the Home status band,
 * the selected tab and choices, "done" on the bubble. Dark theme is the record itself, not an inverted page.
 */
data class Palette(
    val night: Boolean,
    val ground: Int,
    val surface: Int,
    val field: Int,
    val ink: Int,
    val sub: Int,
    val line: Int,
    val label: Int,
    val onLabel: Int,
    val labelSub: Int,
    val accent: Int,
    val onAccent: Int,
    val good: Int,
    val warn: Int,
    val warnBg: Int,
    val bad: Int
) {
    /** Borders of controls: strong enough to see (3:1), unlike [line], which only separates rows. */
    val edge: Int get() = if (night) 0xFF6E6E76.toInt() else 0xFF8E8D87.toInt()

    companion object {
        const val YELLOW = 0xFFF2C230.toInt()
        const val VINYL = 0xFF0B0B0F.toInt()

        val LIGHT = Palette(
            night = false,
            ground = 0xFFF1F1EE.toInt(), surface = 0xFFFFFFFF.toInt(), field = 0xFFF5F5F2.toInt(),
            ink = 0xFF141416.toInt(), sub = 0xFF5B5B62.toInt(), line = 0xFFDEDDD7.toInt(),
            label = YELLOW, onLabel = 0xFF141416.toInt(), labelSub = 0xFF4A3B0C.toInt(),
            accent = 0xFF141416.toInt(), onAccent = 0xFFFFFFFF.toInt(),
            good = 0xFF1E7A44.toInt(), warn = 0xFF8F4A00.toInt(), warnBg = 0xFFFFF1D6.toInt(), bad = 0xFFB3261E.toInt()
        )
        val DARK = Palette(
            night = true,
            ground = 0xFF0E0E10.toInt(), surface = 0xFF1A1A1D.toInt(), field = 0xFF242428.toInt(),
            ink = 0xFFF1F1EE.toInt(), sub = 0xFFA6A6AE.toInt(), line = 0xFF2E2E33.toInt(),
            label = YELLOW, onLabel = 0xFF141416.toInt(), labelSub = 0xFF4A3B0C.toInt(),
            accent = YELLOW, onAccent = 0xFF141416.toInt(),
            good = 0xFF62CF8C.toInt(), warn = 0xFFF2B35A.toInt(), warnBg = 0xFF2E2513.toInt(), bad = 0xFFFF8A80.toInt()
        )

        fun of(ctx: Context): Palette =
            if ((ctx.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES) DARK
            else LIGHT
    }
}

/** Text roles: one type scale for every screen, in sp so it follows the phone's font size. */
enum class Role(val sp: Float, val face: String, val style: Int) {
    DISPLAY(30f, "sans-serif", Typeface.BOLD),
    TITLE(20f, "sans-serif-medium", Typeface.NORMAL),
    HEADING(17f, "sans-serif-medium", Typeface.NORMAL),
    BODY(16f, "sans-serif", Typeface.NORMAL),
    LEAD(19f, "sans-serif", Typeface.NORMAL),
    SMALL(14f, "sans-serif", Typeface.NORMAL),
    LABEL(13f, "sans-serif-medium", Typeface.NORMAL)
}

/** Small building blocks for screens built in code (no layout files, no extra libraries). */
class Kit(val ctx: Context, val p: Palette = Palette.of(ctx)) {
    fun dp(v: Int) = (v * ctx.resources.displayMetrics.density).toInt()
    fun dpf(v: Float) = v * ctx.resources.displayMetrics.density

    fun typeface(role: Role): Typeface = Typeface.create(role.face, role.style)

    fun text(s: CharSequence, role: Role = Role.BODY, color: Int = p.ink) = TextView(ctx).apply {
        text = s
        textSize = role.sp
        typeface = typeface(role)
        setTextColor(color)
        if (role == Role.BODY || role == Role.SMALL || role == Role.LEAD) setLineSpacing(0f, 1.18f)
    }

    fun rounded(color: Int, radiusDp: Int, strokeColor: Int? = null) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = dpf(radiusDp.toFloat())
        if (strokeColor != null) setStroke(dp(1), strokeColor)
    }

    fun pill(color: Int, strokeColor: Int? = null) = rounded(color, 100, strokeColor)

    /** A pressed-state ripple over [base], clipped to the same shape. */
    fun ripple(base: Drawable?, mask: Drawable? = base ?: ColorDrawable(0xFFFFFFFF.toInt())): Drawable =
        RippleDrawable(ColorStateList.valueOf(if (p.night) 0x33FFFFFF else 0x1F000000), base, mask)

    fun card() = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        background = rounded(p.surface, 16)
        clipToOutline = true
    }

    fun cardParams(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(16), dp(top), dp(16), 0) }

    fun divider(into: LinearLayout, inset: Int = 16) {
        into.addView(View(ctx).apply { setBackgroundColor(p.line) },
            LinearLayout.LayoutParams(-1, maxOf(1, dp(1) / 2)).apply { marginStart = dp(inset) })
    }

    /** A heading between cards: more space above than below. */
    fun section(title: String, top: Int = 28) = text(title, Role.HEADING).apply {
        setPadding(dp(24), dp(top), dp(24), dp(10))
        isFocusable = false
        accessibilityHeading()
    }

    fun note(s: CharSequence) = text(s, Role.SMALL, p.sub).apply { setPadding(dp(24), dp(8), dp(24), 0) }

    /** A list row inside a card. Handles are kept so the text can change live. */
    class Row(val view: LinearLayout, val title: TextView, val subtitle: TextView)

    fun row(title: String, subtitle: String?, trailing: View? = null, leading: View? = null, onClick: (() -> Unit)? = null): Row {
        val t = text(title, Role.BODY).apply { typeface = typeface(Role.HEADING); textSize = Role.BODY.sp }
        val s = text(subtitle ?: "", Role.SMALL, p.sub).apply { visibility = if (subtitle.isNullOrEmpty()) View.GONE else View.VISIBLE }
        val col = LinearLayout(ctx).apply {
            orientation = LinearLayout.VERTICAL
            addView(t)
            addView(s, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(2) })
        }
        val v = LinearLayout(ctx).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            minimumHeight = dp(56)
            setPadding(dp(16), dp(12), dp(16), dp(12))
            // Keep a fixed size the view already asked for (icons and badges have no content to measure).
            fun sized(v: View) = LinearLayout.LayoutParams(v.layoutParams?.width ?: -2, v.layoutParams?.height ?: -2)
            if (leading != null) addView(leading, sized(leading).apply { marginEnd = dp(14) })
            addView(col, LinearLayout.LayoutParams(0, -2, 1f))
            if (trailing != null) addView(trailing, sized(trailing).apply { marginStart = dp(12) })
            if (onClick != null) {
                background = ripple(null, ColorDrawable(0xFFFFFFFF.toInt()))
                isClickable = true
                isFocusable = true
                setOnClickListener { onClick() }
            }
        }
        return Row(v, t, s)
    }

    fun switch(checked: Boolean, onChange: (Boolean) -> Unit) = Switch(ctx).apply {
        isChecked = checked
        val states = arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf(android.R.attr.state_checked), intArrayOf())
        thumbTintList = ColorStateList(states, intArrayOf(
            p.line, p.accent, if (p.night) 0xFFBDBDC4.toInt() else 0xFFFFFFFF.toInt()))
        trackTintList = ColorStateList(states, intArrayOf(
            p.line, (p.accent and 0x00FFFFFF) or 0x80000000.toInt(), if (p.night) 0xFF4A4A50.toInt() else 0xFFB9B8B2.toInt()))
        minimumHeight = dp(48)
        setOnCheckedChangeListener { _, on -> onChange(on) }
    }

    /** A row with a switch; tapping anywhere on the row flips it. The switch carries the row's name for TalkBack. */
    fun switchRow(title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit): Pair<Row, Switch> {
        val sw = switch(checked, onChange).apply { contentDescription = title }
        val r = row(title, subtitle, sw) { sw.toggle() }
        return r to sw
    }

    fun field(hint: String, value: String, lines: Int = 1, secret: Boolean = false) = EditText(ctx).apply {
        this.hint = hint
        setText(value)
        textSize = Role.BODY.sp
        setTextColor(p.ink)
        setHintTextColor(p.sub)
        background = rounded(p.field, 12, p.edge)
        setPadding(dp(14), dp(12), dp(14), dp(12))
        minHeight = dp(48)
        // No contentDescription: TalkBack reads the hint when empty and the text when filled; a description
        // would replace the text.
        when {
            secret -> inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
            lines > 1 -> {
                inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_FLAG_MULTI_LINE or InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
                minLines = lines
                gravity = Gravity.TOP or Gravity.START
                isSingleLine = false
            }
            else -> isSingleLine = true
        }
        typeface = typeface(Role.BODY)   // password boxes otherwise switch to a typewriter font
    }

    enum class ButtonStyle { FILLED, LABEL, OUTLINE, TEXT }

    fun button(label: String, style: ButtonStyle = ButtonStyle.FILLED, onClick: () -> Unit) = TextView(ctx).apply {
        text = label
        textSize = 15f
        typeface = typeface(Role.HEADING)
        gravity = Gravity.CENTER
        minHeight = dp(48)
        minWidth = dp(64)
        setPadding(dp(20), dp(10), dp(20), dp(10))
        val (bg, fg) = when (style) {
            ButtonStyle.FILLED -> pill(p.accent) to p.onAccent
            ButtonStyle.LABEL -> pill(p.label) to p.onLabel
            ButtonStyle.OUTLINE -> pill(0, p.edge) to p.ink
            ButtonStyle.TEXT -> null to p.ink
        }
        setTextColor(fg)
        background = ripple(bg, pill(0xFFFFFFFF.toInt()))
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    /** A choice chip: yellow label when chosen, outlined otherwise. */
    fun chip(label: String, selected: Boolean, onClick: () -> Unit) = TextView(ctx).apply {
        text = label
        textSize = 15f
        typeface = typeface(if (selected) Role.HEADING else Role.BODY)
        gravity = Gravity.CENTER
        minHeight = dp(48)
        maxLines = 2
        ellipsize = TextUtils.TruncateAt.END
        setPadding(dp(12), dp(8), dp(12), dp(8))
        setTextColor(if (selected) p.onLabel else p.ink)
        background = ripple(if (selected) pill(p.label) else pill(0, p.edge), pill(0xFFFFFFFF.toInt()))
        isSelected = selected
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    /** Rows of chips that wrap at [perRow], so long labels and large fonts still fit. */
    fun chipGrid(labels: List<String>, selected: Int, perRow: Int, onPick: (Int) -> Unit): LinearLayout {
        val grid = LinearLayout(ctx).apply { orientation = LinearLayout.VERTICAL }
        labels.chunked(perRow).forEachIndexed { r, chunk ->
            val line = LinearLayout(ctx).apply { orientation = LinearLayout.HORIZONTAL }
            chunk.forEachIndexed { c, label ->
                val i = r * perRow + c
                line.addView(chip(label, i == selected) { onPick(i) },
                    LinearLayout.LayoutParams(0, -2, 1f).apply { if (c > 0) marginStart = dp(8) })
            }
            repeat(perRow - chunk.size) { line.addView(View(ctx), LinearLayout.LayoutParams(0, 0, 1f).apply { marginStart = dp(8) }) }
            grid.addView(line, LinearLayout.LayoutParams(-1, -2).apply { if (r > 0) topMargin = dp(8) })
        }
        return grid
    }

    fun glyphView(kind: Glyph.Kind, color: Int, sizeDp: Int = 24) = View(ctx).apply {
        background = Glyph(kind, color)
        layoutParams = LinearLayout.LayoutParams(dp(sizeDp), dp(sizeDp))
        importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    /** A round badge with a number or a check, for numbered steps. */
    fun stepBadge(n: Int, done: Boolean, current: Boolean): View {
        val size = dp(32)
        return if (done) View(ctx).apply {
            background = android.graphics.drawable.LayerDrawable(arrayOf(
                GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(p.good) },
                // The dark theme's green is light, so its check must be dark to be seen.
                android.graphics.drawable.InsetDrawable(Glyph(Glyph.Kind.CHECK, if (p.night) p.ground else 0xFFFFFFFF.toInt(), 2.6f), dp(6))
            ))
            layoutParams = ViewGroup.LayoutParams(size, size)
        } else text("$n", Role.LABEL, if (current) p.onLabel else p.ink).apply {
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                if (current) setColor(p.label) else setStroke(dp(1), p.sub)
            }
            layoutParams = ViewGroup.LayoutParams(size, size)
        }
    }
}

fun View.accessibilityHeading() {
    if (android.os.Build.VERSION.SDK_INT >= 28) isAccessibilityHeading = true
}
