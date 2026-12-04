package com.openflow.android

import android.content.Context
import org.json.JSONObject
import java.io.File

/**
 * One past dictation: what was typed, when (ms since 1970), into which app, how long the user spoke, and
 * [heard], the speech model's raw text ("" when unknown).
 */
data class HistoryEntry(val time: Long, val text: String, val app: String, val seconds: Double, val heard: String = "")

/**
 * Dictation history: a private file in the app's own storage, never sent anywhere.
 * Newest first, at most [max] entries. One JSON object per line, so a damaged line loses only itself.
 */
class History(private val file: File, private val max: Int = MAX) {
    companion object {
        const val MAX = 200
        fun open(ctx: Context) = History(File(ctx.applicationContext.filesDir, "history.jsonl"))

        /** One lock for every History object: the service and the settings screen each make their own. */
        private val LOCK = Any()
    }

    fun all(): List<HistoryEntry> = synchronized(LOCK) { readLocked() }

    private fun readLocked(): List<HistoryEntry> {
        if (!file.isFile) return emptyList()
        return file.readLines().mapNotNull { line ->
            try {
                val o = JSONObject(line)
                HistoryEntry(o.getLong("time"), o.getString("text"), o.optString("app"), o.optDouble("seconds", 0.0),
                    o.optString("heard"))
            } catch (_: Exception) { null }
        }
    }

    fun add(e: HistoryEntry) = synchronized(LOCK) {
        val kept = (listOf(e) + readLocked()).take(max)
        val tmp = File(file.path + ".tmp")
        tmp.writeText(kept.joinToString("") { encode(it) + "\n" })
        if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
    }

    fun clear() = synchronized(LOCK) {
        file.delete()
        File(file.path + ".tmp").delete()
        Unit
    }

    private fun encode(e: HistoryEntry) = JSONObject()
        .put("time", e.time).put("text", e.text).put("app", e.app).put("seconds", e.seconds)
        .put("heard", e.heard).toString()
}
