package com.openflow.android

/**
 * Identifies one text box: its window, app package, node (AccessibilityNodeInfo.hashCode, which Android builds from
 * the node's source id and window id) and whether it is a password field.
 */
data class FieldRef(val windowId: Int, val pkg: String, val nodeKey: Int, val password: Boolean)

enum class WriteVerdict { OK, STALE, FIELD_CHANGED, PASSWORD }

data class Refusal(val message: String, val keepInHistory: Boolean, val offerCopy: Boolean)

/**
 * "May this result still be written here?" Checked before reading the field for context and before every write.
 * [generation] is the dictation the result belongs to; [currentGeneration] goes up with every new dictation and
 * every cancel, so a late result from a background thread is dropped silently.
 */
object WriteGuard {
    fun check(generation: Int, currentGeneration: Int, expected: FieldRef?, now: FieldRef?): WriteVerdict = when {
        generation != currentGeneration -> WriteVerdict.STALE
        now != null && now.password -> WriteVerdict.PASSWORD
        expected == null || now == null -> WriteVerdict.FIELD_CHANGED
        now.windowId != expected.windowId || now.pkg != expected.pkg || now.nodeKey != expected.nodeKey ->
            WriteVerdict.FIELD_CHANGED
        else -> WriteVerdict.OK
    }

    fun message(v: WriteVerdict): String? = when (v) {
        WriteVerdict.FIELD_CHANGED -> "The text box changed, so nothing was typed"
        WriteVerdict.PASSWORD -> "OpenFlow doesn't type into password fields"
        else -> null
    }

    /**
     * What to do when a finished dictation can't be typed (the box changed, or it's a password box): keep what
     * the user SAID (never anything read from a field) in history if history is on, and offer it to copy.
     * Null for OK, and for STALE (the user cancelled or started again: drop it).
     */
    fun refusal(v: WriteVerdict, historyEnabled: Boolean): Refusal? = when (v) {
        WriteVerdict.FIELD_CHANGED ->
            Refusal("The text box changed, nothing typed. Tap to copy what you said", historyEnabled, true)
        WriteVerdict.PASSWORD ->
            Refusal("That's a password box, nothing typed. Tap to copy what you said", historyEnabled, true)
        else -> null
    }

    /** For undo: the same box as where the text went, and not a password box. */
    fun sameField(expected: FieldRef?, now: FieldRef?): Boolean = check(0, 0, expected, now) == WriteVerdict.OK

    /** After "press enter": null when it worked, otherwise a short reason. */
    fun enterMessage(sdk: Int, pressed: Boolean): String? = when {
        pressed -> null
        sdk < 30 -> "Press enter needs Android 11 or newer"
        else -> "Couldn't press enter in this app"
    }
}
