package com.openflow.android

/**
 * What leaves the phone with the current settings, in plain words. Plain code, unit tested, so the sentences in
 * the app stay true in every combination of settings (they mirror what OpenFlowService actually sends).
 */
object Privacy {
    data class State(
        /** An on-device model is switched on, downloaded and loads (dictation uses it). */
        val onDeviceInUse: Boolean,
        /** The phone's recognizer may use Google's online service (used when no on-device model is in use). */
        val onlineSpeech: Boolean,
        val provider: AiProvider,
        /** The chosen provider has a key. */
        val keySet: Boolean,
        val polish: Boolean,
        val sendContext: Boolean,
        val cloudTranscription: Boolean
    )

    private fun name(p: AiProvider) = if (p == AiProvider.GROQ) "Groq" else "Anthropic"

    fun summary(s: State): String {
        val out = mutableListOf<String>()
        val ai = s.provider != AiProvider.OFF && s.keySet
        val recordings = ai && s.provider == AiProvider.GROQ && s.cloudTranscription && s.onDeviceInUse
        out += when {
            s.onDeviceInUse && recordings -> "Your voice is turned into text on this phone, and your recordings also go to Groq."
            s.onDeviceInUse -> "Your voice is turned into text on this phone."
            s.onlineSpeech -> "Your voice goes to Google's speech recognizer while no speech model is in use."
            else -> "Your voice goes to your phone's own recognizer, asked to stay offline (some phones may still use the internet)."
        }
        if (!ai) {
            out += "No text goes to an AI service."
        } else {
            val n = name(s.provider)
            if (s.polish) {
                out += "Each dictation's text goes to $n to be polished" +
                    (if (s.sendContext) ", with up to 300 characters before the cursor." else ".")
            }
            out += "When you select text and change it by voice, the selected text and what you said go to $n."
        }
        return out.joinToString(" ")
    }

    fun nothingLeaves(s: State): Boolean =
        (s.onDeviceInUse || !s.onlineSpeech) && !(s.provider != AiProvider.OFF && s.keySet)

    /** The state of this phone's settings. */
    fun of(ctx: android.content.Context, prefs: Prefs): State {
        val spec = Models.byId(prefs.localModel)
        val onDevice = prefs.useLocal && Models.isReady(ctx, spec) && !LocalSpeech.loadCrashed(ctx, spec)
        return State(onDevice, prefs.onlineSpeech, prefs.aiProvider, prefs.aiKey().isNotBlank(),
            prefs.polish, prefs.sendContext, prefs.cloudTranscription)
    }
}
