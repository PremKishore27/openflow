package com.openflow.android

import android.content.Context
import org.json.JSONObject
import java.io.File

/** One past dictation: what was typed, when (ms since 1970), into which app, and how long the user spoke. */
data class HistoryEntry(val time: Long, val text: String, val app: String, val seconds: Double)

/**
 * Dictation history: a private file in the app's own storage, never sent anywhere.
 * Newest first, at most [max] entries. One JSON object per line, so a damaged line loses only itself.
 */
class History(private val file: File, private val max: Int = MAX) {
    companion object {
        const val MAX = 200
        fun open(ctx: Context) = History(File(ctx.applicationContext.filesDir, "history.jsonl"))
    }

    @Synchronized
    fun all(): List<HistoryEntry> {
        if (!file.isFile) return emptyList()
        return file.readLines().mapNotNull { line ->
            try {
                val o = JSONObject(line)
                HistoryEntry(o.getLong("time"), o.getString("text"), o.optString("app"), o.optDouble("seconds", 0.0))
            } catch (_: Exception) { null }
        }
    }

    @Synchronized
    fun add(e: HistoryEntry) {
        val kept = (listOf(e) + all()).take(max)
        val tmp = File(file.path + ".tmp")
        tmp.writeText(kept.joinToString("") { encode(it) + "\n" })
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    @Synchronized
    fun clear() {
        file.delete()
        File(file.path + ".tmp").delete()
    }

    private fun encode(e: HistoryEntry) = JSONObject()
        .put("time", e.time).put("text", e.text).put("app", e.app).put("seconds", e.seconds).toString()
}
