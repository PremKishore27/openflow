package com.openflow.android

import android.content.Context
import android.text.InputType
import java.io.File

/** Is this a password box? The dots can be turned off ("show password"), so the input type is checked too. */
object Passwords {
    fun isSecret(isPassword: Boolean, inputType: Int): Boolean {
        if (isPassword) return true
        val variation = inputType and InputType.TYPE_MASK_VARIATION
        return when (inputType and InputType.TYPE_MASK_CLASS) {
            InputType.TYPE_CLASS_TEXT -> variation == InputType.TYPE_TEXT_VARIATION_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD ||
                variation == InputType.TYPE_TEXT_VARIATION_WEB_PASSWORD
            InputType.TYPE_CLASS_NUMBER -> variation == InputType.TYPE_NUMBER_VARIATION_PASSWORD
            else -> false
        }
    }
}

/** SpeechRecognizer's error numbers in words a person can act on. */
object SpeechErrors {
    fun message(code: Int): String = when (code) {
        1, 2 -> "No internet for the phone's recognizer"            // network timeout, network
        3 -> "Couldn't record. Is another app using the mic?"       // audio
        4, 11 -> "The phone's speech service failed. Try again"     // server, server disconnected
        10 -> "Too many tries. Wait a moment"                       // too many requests
        12, 13 -> "English isn't available in the phone's recognizer" // language not supported, unavailable
        else -> "The phone's recognizer stopped (code $code)"
    }
}

/**
 * The last crash, kept on the phone so the user can copy it into a bug report. Nothing is ever sent.
 * Only error types and code lines are written, never messages, because a message can quote what was said.
 */
object CrashLog {
    private const val FILE = "last-crash.txt"
    @Volatile private var installed = false

    fun format(t: Throwable, version: String, device: String): String {
        val out = StringBuilder("OpenFlow $version · $device\n")
        var e: Throwable? = t
        var depth = 0
        while (e != null && depth++ < 5) {
            out.append(if (depth == 1) "" else "Caused by: ").append(e.javaClass.name).append('\n')
            for (f in e.stackTrace.take(25)) out.append("  at ").append(f.toString()).append('\n')
            e = e.cause
        }
        return out.toString()
    }

    @Synchronized
    fun install(context: Context) {
        if (installed) return
        installed = true
        val app = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, t ->
            try {
                val version = app.packageManager.getPackageInfo(app.packageName, 0).versionName ?: "?"
                val device = "${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}, Android ${android.os.Build.VERSION.RELEASE}"
                File(app.filesDir, FILE).writeText(format(t, version, device))
            } catch (_: Throwable) {}
            previous?.uncaughtException(thread, t)
        }
    }

    fun read(context: Context): String? =
        try { File(context.filesDir, FILE).takeIf { it.exists() }?.readText() } catch (_: Exception) { null }

    fun clear(context: Context) { File(context.filesDir, FILE).delete() }
}
