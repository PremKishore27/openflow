### New in 0.17

- **A full keyboard (iPhone and iPad):** normal keys for typing, with **Tap to dictate** in the row above them.
- **Dictate without leaving your app (iPhone and iPad):** the keyboard listens and types in place. It no longer sends you to the OpenFlow app and back.
- **Pick the version (iPhone and iPad):** swap the dictated text for **Exact**, **Clean**, **Formal** or **Chill**, or undo it.
- **Android: the bubble answers every tap.** A slightly slow or sliding tap no longer stops at once or just moves the bubble.
- **Android setup asks for the speech model.** It is more accurate than the phone's recognizer and keeps your voice on the phone. You can still skip it.
- **New look:** the logo's voice bars are now the app's own yellow.

**Tested:** automated tests, Apple's Simulator, one real Android phone (the bubble, setup and the speech model), and typing and dictation on one real iPad (iPadOS 27). Not yet tried on a real iPhone, or installed with Sideloadly or AltStore.

Known limits: the iPhone and iPad keyboard has no autocorrect, word suggestions, swipe typing or emoji yet. Dictating inside a keyboard is not officially supported by iOS, so a future iOS could stop it; the keyboard then opens the app to record. Lists and email layout follow set phrases, and the speech model can still mishear words. Full list: [CHANGELOG](https://github.com/PremKishore27/openflow/blob/main/CHANGELOG.md).

### Installing (read this first)

**Android 8.0+:** download `OpenFlow-Android.apk` below on your phone and open it. Allow your browser to *install unknown apps* if asked, and tap **Install anyway** if Play Protect warns (it does that for any app outside the Play Store).
Then open OpenFlow and do the four setup steps **in order**: 1) allow the microphone, 2) open Accessibility (Android says *Restricted setting*, which is expected), 3) **App info → ⋮ → Allow restricted settings**, 4) turn on OpenFlow. Then tap step 5, **Download the speech model** (375 MB, use Wi-Fi). You can change it later under *Settings → Speech*.
*(The ⋮ entry only appears after step 2 has been blocked once.)* Guide: [docs/INSTALL-ANDROID.md](https://github.com/PremKishore27/openflow/blob/main/docs/INSTALL-ANDROID.md)

**Updating:** *Settings → About → Check for updates*, then install over the old version. *Coming from 0.10 or older? Uninstall once first (those builds used a temporary key).*

**iPhone / iPad (iOS 17+):** install `OpenFlow-iOS-unsigned.ipa` with Sideloadly or AltStore using your Apple ID. Guide: [docs/INSTALL-IPHONE.md](https://github.com/PremKishore27/openflow/blob/main/docs/INSTALL-IPHONE.md)

> Independent, free and open source. Not affiliated with Wispr or Wispr Flow.
