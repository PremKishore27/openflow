package com.openflow.android

import android.Manifest
import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowInsets
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

private const val KEY_TAB = "tab"
private const val KEY_SETUP_DISMISSED = "setupDismissed"

/**
 * The OpenFlow app: Home (numbers and past dictations), Words (dictionary and snippets), Style (per kind of
 * app) and Settings, with a bottom bar; plus the four setup steps on first run. Built in code with plain
 * Android views, so the project needs no extra libraries. (The class keeps its old name so launcher
 * shortcuts and the service's "open OpenFlow" keep working.)
 */
class SettingsActivity : Activity() {
    lateinit var prefs: Prefs
    lateinit var kit: Kit
    private val ui = Handler(Looper.getMainLooper())
    private lateinit var content: FrameLayout
    private lateinit var nav: LinearLayout
    private val tabs = mutableListOf<TextView>()
    private val tabGlyphs = mutableListOf<Glyph.Kind>()
    private lateinit var screens: List<Screen>
    private var setup: SetupScreen? = null
    private var current = 0
    /** "Not now" was tapped on setup: don't push it again until OpenFlow is opened afresh. */
    private var setupDismissed = false
    var insetTop = 0; private set
    var insetBottom = 0; private set

    private val tick = object : Runnable {
        override fun run() { active().tick(); ui.postDelayed(this, 500) }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        CrashLog.install(this)
        prefs = Prefs(this)
        kit = Kit(this)
        val p = kit.p
        if (Build.VERSION.SDK_INT < 35) {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                (if (!p.night && Build.VERSION.SDK_INT >= 27) View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR else 0)
        }
        screens = listOf(HomeScreen(this), WordsScreen(this), StyleScreen(this), SettingsScreen(this))

        content = FrameLayout(this)
        nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(p.surface)
        }
        val labels = listOf("Home" to Glyph.Kind.HOME, "Words" to Glyph.Kind.WORDS, "Style" to Glyph.Kind.STYLE, "Settings" to Glyph.Kind.SETTINGS)
        labels.forEachIndexed { i, (label, glyph) ->
            val t = TextView(this).apply {
                text = label
                textSize = 12f
                typeface = kit.typeface(Role.LABEL)
                gravity = Gravity.CENTER
                minHeight = kit.dp(64)
                setPadding(0, kit.dp(10), 0, kit.dp(10))
                compoundDrawablePadding = kit.dp(4)
                contentDescription = label
                isClickable = true
                isFocusable = true
                background = kit.ripple(null, android.graphics.drawable.ColorDrawable(-1))
                setOnClickListener { show(i) }
                tabGlyphs += glyph
            }
            tabs += t
            nav.addView(t, LinearLayout.LayoutParams(0, -2, 1f))
        }
        val line = View(this).apply { setBackgroundColor(p.line) }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(p.ground)
            addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
            addView(line, LinearLayout.LayoutParams(-1, maxOf(1, kit.dp(1) / 2)))
            addView(nav, LinearLayout.LayoutParams(-1, -2))
        }
        root.setOnApplyWindowInsetsListener { v, insets ->
            val top: Int
            val bottom: Int
            val room: KeyboardSpace.Layout
            if (Build.VERSION.SDK_INT >= 30) {
                val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                top = i.top; bottom = i.bottom
                room = KeyboardSpace.layout(navBar = i.bottom, ime = insets.getInsets(WindowInsets.Type.ime()).bottom)
                v.setPadding(i.left, 0, i.right, room.pagePadding)
            } else {
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                room = KeyboardSpace.fromLegacy(insets.systemWindowInsetBottom, insets.stableInsetBottom)
                @Suppress("DEPRECATION")
                bottom = insets.stableInsetBottom
                v.setPadding(0, 0, 0, room.pagePadding)
            }
            insetTop = top
            insetBottom = bottom
            // With the keyboard open the tabs step aside, so the text box being typed in stays above the keyboard.
            nav.visibility = if (room.tabsShown) View.VISIBLE else View.GONE
            line.visibility = nav.visibility
            nav.setPadding(0, 0, 0, room.tabsPadding)
            screens.forEach { it.applyInsets(top) }
            setup?.applyInsets(top, bottom)
            insets
        }
        setContentView(root)
        // Turning the phone or switching dark mode rebuilds this screen: keep the tab, and a setup the user put off.
        setupDismissed = savedInstanceState?.getBoolean(KEY_SETUP_DISMISSED) ?: false
        show(savedInstanceState?.getInt(KEY_TAB)?.coerceIn(0, screens.size - 1) ?: 0)
        if (setupNeeded() && !setupDismissed) showSetup()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putInt(KEY_TAB, current)
        outState.putBoolean(KEY_SETUP_DISMISSED, setupDismissed)
    }

    override fun onResume() {
        super.onResume()
        active().onShow()
        ui.post(tick)
    }

    override fun onPause() {
        ui.removeCallbacks(tick)
        // Save the tab's text boxes even while setup covers it: setup sends you to system screens, and Android
        // may close OpenFlow meanwhile.
        screens[current].onLeave()
        setup?.onLeave()
        super.onPause()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        when {
            setup != null && setupComplete() -> closeSetup()
            setup == null && current != 0 -> show(0)
            else -> @Suppress("DEPRECATION") super.onBackPressed()
        }
    }

    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<out String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        // Refused for good: Android ignores further requests without a word, so go to the app's permission page.
        if (grantResults.firstOrNull() == PackageManager.PERMISSION_DENIED &&
            !shouldShowRequestPermissionRationale(Manifest.permission.RECORD_AUDIO)) {
            toast("Allow the microphone under Permissions")
            openAppInfo()
        }
        active().onShow()
    }

    private fun active(): Screen = setup ?: screens[current]

    /** Switches tabs; text boxes on the screen being left are saved. */
    fun show(i: Int) {
        if (::screens.isInitialized && content.childCount > 0) screens[current].onLeave()
        current = i
        content.removeAllViews()
        content.addView(screens[i].view, FrameLayout.LayoutParams(-1, -1))
        screens[i].onShow()
        tabs.forEachIndexed { j, t ->
            val on = j == i
            val glyph = tabGlyphs[j]
            val icon = Glyph(glyph, if (on) kit.p.onLabel else kit.p.sub).apply { setBounds(0, 0, kit.dp(24), kit.dp(24)) }
            val holder = android.graphics.drawable.LayerDrawable(arrayOf(
                if (on) kit.pill(kit.p.label) else android.graphics.drawable.ColorDrawable(0),
                android.graphics.drawable.InsetDrawable(icon, kit.dp(20), kit.dp(4), kit.dp(20), kit.dp(4))
            )).apply { setBounds(0, 0, kit.dp(64), kit.dp(32)) }
            t.setCompoundDrawables(null, holder, null, null)
            t.setTextColor(if (on) kit.p.ink else kit.p.sub)
            t.typeface = kit.typeface(if (on) Role.HEADING else Role.LABEL)
            t.textSize = 12f
            t.isSelected = on
        }
        statusBarFor(screens[i].bandOnTop)
    }

    /** Dark status bar icons over the yellow band and the light page; light icons over the dark page. */
    private fun statusBarFor(yellowBand: Boolean) {
        val dark = yellowBand || !kit.p.night
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.setSystemBarsAppearance(
                if (dark) android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS else 0,
                android.view.WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS)
        } else {
            @Suppress("DEPRECATION")
            val f = window.decorView.systemUiVisibility
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility =
                if (dark) f or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR else f and View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR.inv()
        }
    }

    fun showSetup() {
        if (setup != null) return
        screens[current].onLeave()   // keep anything typed on the tab that setup now covers
        val s = SetupScreen(this)
        setup = s
        s.applyInsets(insetTop, insetBottom)
        (window.decorView as FrameLayout).addView(s.view, FrameLayout.LayoutParams(-1, -1))
        s.onShow()
        statusBarFor(false)
    }

    fun closeSetup() {
        val s = setup ?: return
        (window.decorView as FrameLayout).removeView(s.view)
        setup = null
        setupDismissed = true
        show(current)
    }

    // ---------- shared actions ----------
    fun micAllowed() = checkSelfPermission(Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    fun serviceOn(): Boolean {
        val service = ComponentName(this, OpenFlowService::class.java).flattenToString()
        return Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?.contains(service) == true
    }

    /** The bubble can work (with the phone's own recognizer if there is no speech model). */
    fun setupComplete() = micAllowed() && serviceOn()

    /** On-device speech is wanted but its model is not on the phone. */
    fun modelMissing() = prefs.useLocal && !Models.isReady(this, Models.byId(prefs.localModel))

    /** Setup opens by itself: a step is missing, or the speech model is and the user has not turned it down. */
    fun setupNeeded() = !setupComplete() || (modelMissing() && !prefs.modelSkipped && !ModelDownloader.running)

    fun askMic() = requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), 1)

    fun openAccessibility() = open(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))

    fun openAppInfo() = open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

    fun open(intent: Intent) {
        try { startActivity(intent) } catch (_: Exception) { toast("Couldn't open that screen") }
    }

    fun openUrl(url: String) {
        try { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) } catch (_: Exception) { toast("No browser found") }
    }

    fun toast(s: String) = Toast.makeText(this, s, Toast.LENGTH_SHORT).show()

    fun copy(text: String) {
        val cm = getSystemService(CLIPBOARD_SERVICE) as android.content.ClipboardManager
        cm.setPrimaryClip(android.content.ClipData.newPlainText("OpenFlow", text))
        if (Build.VERSION.SDK_INT < 33) toast("Copied")   // Android 13+ shows its own copy notice
    }

    fun installedVersion(): String =
        try { packageManager.getPackageInfo(packageName, 0).versionName ?: "?" } catch (_: Exception) { "?" }
}

/** One screen of the app. */
abstract class Screen(val a: SettingsActivity) {
    val kit get() = a.kit
    val p get() = a.kit.p
    val prefs get() = a.prefs
    abstract val view: View
    /** True when the screen starts with the yellow band under the status bar. */
    open val bandOnTop = false
    open fun onShow() {}
    /** Leaving the screen (other tab, app closed): save text boxes here. */
    open fun onLeave() {}
    open fun tick() {}
    open fun applyInsets(top: Int) {}
}
