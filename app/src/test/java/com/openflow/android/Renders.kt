package com.openflow.android

import android.Manifest
import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.view.ViewGroup
import android.widget.ScrollView
import org.robolectric.RuntimeEnvironment
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import java.io.File
import java.io.RandomAccessFile
import java.time.LocalDate

/**
 * Helpers for the render tests: they draw real screens with Robolectric's native graphics and save PNGs.
 * These are computer renders with made-up sample data, not phone screenshots.
 * Output: app/build/renders (or the folder in the "openflow.renders" system property).
 */
object Renders {
    val dir: File by lazy {
        File(System.getProperty("openflow.renders") ?: "build/renders").also { it.mkdirs() }
    }

    fun save(bmp: Bitmap, name: String) {
        File(dir, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** What the screen shows now, at phone size. */
    fun viewport(v: View, name: String) {
        val bmp = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        v.draw(Canvas(bmp))
        save(bmp, name)
    }

    /** The whole scrolling page, top to bottom, on the page colour. */
    fun fullPage(scroll: ScrollView, name: String, background: Int) {
        val child = scroll.getChildAt(0)
        val w = scroll.width
        child.measure(View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        child.layout(0, 0, child.measuredWidth, child.measuredHeight)
        val bmp = Bitmap.createBitmap(w, child.measuredHeight.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(background)
        child.draw(c)
        save(bmp, name)
    }

    /** A view on its own (the bubble), measured to fit, on a backdrop colour, with some margin. */
    fun standalone(v: View, name: String, backdrop: Int, widthPx: Int, heightPx: Int, busy: Boolean = false) {
        v.measure(View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.AT_MOST), View.MeasureSpec.makeMeasureSpec(heightPx, View.MeasureSpec.AT_MOST))
        v.layout(0, 0, v.measuredWidth, v.measuredHeight)
        val bmp = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(backdrop)
        if (busy) {   // lines of text behind, to judge how much shows through
            val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF1B1B1F.toInt(); textSize = heightPx / 14f }
            var y = ink.textSize
            while (y < heightPx) { c.drawText("The quick brown fox jumps over the lazy dog", 8f, y, ink); y += ink.textSize * 1.5f }
        }
        c.translate((widthPx - v.measuredWidth) / 2f, (heightPx - v.measuredHeight) / 2f)
        v.draw(c)
        save(bmp, name)
    }

    fun idle() = shadowOf(Looper.getMainLooper()).idle()

    /** Lets background threads (history loading) finish and their results reach the screen. */
    fun settle() {
        repeat(5) { Thread.sleep(60); idle() }
    }

    // ---------- sample data ----------
    fun ctx(): Context = RuntimeEnvironment.getApplication()

    fun setupDone(done: Boolean) {
        val app = RuntimeEnvironment.getApplication()
        if (done) shadowOf(app).grantPermissions(Manifest.permission.RECORD_AUDIO)
        else shadowOf(app).denyPermissions(Manifest.permission.RECORD_AUDIO)
        // Asked from the app, so it also matches the preview build's package name.
        Settings.Secure.putString(app.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,
            if (done) ComponentName(app, OpenFlowService::class.java).flattenToString() else "")
    }

    fun phoneMemory(bytes: Long) {
        val am = ctx().getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        shadowOf(am).setMemoryInfo(ActivityManager.MemoryInfo().apply { totalMem = bytes; availMem = bytes / 3 })
    }

    /** Makes a model look downloaded: files of the right size (sparse, so nothing is really written). */
    fun fakeDownloaded(spec: ModelSpec) {
        for (f in spec.files) {
            val file = Models.file(ctx(), spec, f)
            file.parentFile?.mkdirs()
            RandomAccessFile(file, "rw").use { it.setLength(f.bytes) }
        }
    }

    fun sampleData() {
        val prefs = Prefs(ctx())
        val today = LocalDate.now()
        prefs.saveStats(StatsState(words = 12_480, seconds = 88 * 60.0, lastDay = today.toEpochDay(), streak = 5))
        val now = System.currentTimeMillis()
        val h = History.open(ctx())
        h.clear()
        listOf(
            HistoryEntry(now - 3 * 86_400_000L, "Thanks for the update. I'll review the draft tomorrow morning and send my notes by noon.", "com.google.android.gm", 9.0),
            HistoryEntry(now - 26 * 3_600_000L, "Shopping list:\n1. Milk\n2. Eggs\n3. Coffee beans", "com.google.android.keep", 6.5),
            HistoryEntry(now - 2 * 3_600_000L, "Can we move the call to 3:30? Something came up at 3.", "com.Slack", 5.2),
            HistoryEntry(now - 12 * 60_000L, "running late, be there in 10", "com.whatsapp", 2.4)
        ).forEach { h.add(it) }
    }

    fun launch(): SettingsActivity {
        val a = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
        settle()
        return a
    }

    fun contentScroll(a: SettingsActivity): ScrollView? {
        fun find(v: View): ScrollView? {
            if (v is ScrollView && v.isShown) return v
            if (v is ViewGroup) for (i in 0 until v.childCount) find(v.getChildAt(i))?.let { return it }
            return null
        }
        return find(a.window.decorView)
    }
}
