package com.openflow.android

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws every app screen, light and dark, to PNG (see [Renders]). Computer renders with sample data, not phone
 * screenshots. Also checks that each screen builds and shows without crashing.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class ScreenRenderTest {
    private val names = listOf("home", "words", "style", "settings")

    private fun theme() = if (Palette.of(RuntimeEnvironment.getApplication()).night) "dark" else "light"

    private fun renderAll() {
        val t = theme()
        Renders.sampleData()
        Renders.setupDone(true)
        Renders.phoneMemory(3_800_000_000L)   // a 4 GB phone: the Parakeet warning shows
        Renders.fakeDownloaded(Models.SMALL)
        val a = Renders.launch()
        a.closeSetup()
        for ((i, name) in names.withIndex()) {
            a.show(i)
            Renders.settle()
            Renders.viewport(a.window.decorView, "$name-$t")
            val scroll = Renders.contentScroll(a)
            assertTrue("$name has a scrolling page", scroll != null)
            Renders.fullPage(scroll!!, "$name-$t-full", a.kit.p.ground)
        }
    }

    private fun renderSetupAndNotices() {
        val t = theme()
        Renders.sampleData()
        Renders.setupDone(false)
        val a = Renders.launch()   // setup shows by itself when steps are missing
        Renders.viewport(a.window.decorView, "setup-$t")
        a.closeSetup()
        a.show(0)
        Renders.settle()
        Renders.viewport(a.window.decorView, "home-setup-missing-$t")

        // A model that crashed while loading, and a hidden bubble.
        Renders.setupDone(true)
        val ctx = RuntimeEnvironment.getApplication()
        ctx.getSharedPreferences("openflow_runtime", 0).edit().putString("loadingModel", "small.en@1").commit()
        Prefs(ctx).bubbleHiddenUntil = System.currentTimeMillis() + 40 * 60_000L
        val b = Renders.launch()
        b.closeSetup()
        b.show(0)
        Renders.settle()
        Renders.viewport(b.window.decorView, "home-notices-$t")
        b.show(3)
        Renders.settle()
        Renders.fullPage(Renders.contentScroll(b)!!, "settings-crash-$t-full", b.kit.p.ground)
    }

    private fun renderEmpty() {
        val t = theme()
        val ctx = RuntimeEnvironment.getApplication()
        History.open(ctx).clear()
        Prefs(ctx).resetStats()
        Prefs(ctx).aiProvider = AiProvider.GROQ
        Renders.setupDone(true)
        val a = Renders.launch()
        a.closeSetup()
        a.show(0)
        Renders.settle()
        Renders.viewport(a.window.decorView, "home-empty-$t")
        a.show(3)
        Renders.settle()
        Renders.fullPage(Renders.contentScroll(a)!!, "settings-groq-$t-full", a.kit.p.ground)
    }

    @Test fun light() = renderAll()
    @Test @Config(qualifiers = "+night") fun dark() = renderAll()
    @Test fun lightSetup() = renderSetupAndNotices()
    @Test @Config(qualifiers = "+night") fun darkSetup() = renderSetupAndNotices()
    @Test fun lightEmpty() = renderEmpty()
    @Test @Config(qualifiers = "+night") fun darkEmpty() = renderEmpty()

    /** With everything else done, setup still opens to ask for the speech model, until it is there or turned down. */
    @Test fun setupAsksForTheSpeechModel() {
        Renders.setupDone(true)
        val a = Renders.launch()
        assertTrue(a.setupNeeded())
        Renders.viewport(a.window.decorView, "setup-model-light")
        a.prefs.modelSkipped = true
        assertFalse(a.setupNeeded())
        a.prefs.modelSkipped = false
        a.prefs.useLocal = false
        assertFalse(a.setupNeeded())
        a.prefs.useLocal = true
        Renders.fakeDownloaded(Models.SMALL)
        assertFalse(a.setupNeeded())
    }

    /** Large font (the phone's biggest common setting) must not break the layout. */
    @Test @Config(qualifiers = "+night", fontScale = 1.5f) fun darkLargeFont() {
        Renders.sampleData()
        Renders.setupDone(true)
        val a = Renders.launch()
        a.closeSetup()
        for ((i, name) in names.withIndex()) {
            a.show(i)
            Renders.settle()
            Renders.viewport(a.window.decorView, "$name-dark-largefont")
        }
    }
}
