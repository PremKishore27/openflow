### New in 0.15

- **Android bubble:** see-through and smoother, with a yellow ripple while your words are written.
- **Smart formatting:** more spoken list patterns, and email greetings and sign-offs on their own lines.
- **iPhone and iPad:** Home, Words and Style tabs, history, snippets, writing style, a new dictation bar and Undo. Words said before a pause are no longer lost.
- **New guides:** separate step-by-step pages for [Android](https://github.com/PremKishore27/openflow-android/blob/main/docs/GUIDE-ANDROID.md) and [iPhone and iPad](https://github.com/PremKishore27/openflow-android/blob/main/docs/GUIDE-IPHONE.md).

**iPhone and iPad status:** checked in Apple's Simulator, not yet on a real device.

Known limits: lists and email layout follow set phrases, and the speech model can still mishear words. On iPhone, punctuation is often missing after a pause. iOS does not allow a floating bubble over other apps. Full list: [CHANGELOG](https://github.com/PremKishore27/openflow-android/blob/main/CHANGELOG.md).

### Installing (read this first)

**Android 8.0+:** download `OpenFlow-Android.apk` below on your phone and open it. Allow your browser to *install unknown apps* if asked, and tap **Install anyway** if Play Protect warns (it does that for any app outside the Play Store).
Then open OpenFlow and do the four setup steps **in order**: 1) allow the microphone, 2) open Accessibility (Android says *Restricted setting*, which is expected), 3) **App info → ⋮ → Allow restricted settings**, 4) turn on OpenFlow. Then download **Whisper Small** under *Settings → Speech* for much better accuracy.
*(The ⋮ entry only appears after step 2 has been blocked once.)* Guide: [docs/INSTALL-ANDROID.md](https://github.com/PremKishore27/openflow-android/blob/main/docs/INSTALL-ANDROID.md)

**Updating:** *Settings → About → Check for updates*, then install over the old version. *Coming from 0.10 or older? Uninstall once first (those builds used a temporary key).*

**iPhone / iPad (iOS 17+):** install `OpenFlow-iOS-unsigned.ipa` with Sideloadly or AltStore using your Apple ID. Guide: [docs/INSTALL-IPHONE.md](https://github.com/PremKishore27/openflow-android/blob/main/docs/INSTALL-IPHONE.md)

> Independent, free and open source. Not affiliated with Wispr or Wispr Flow.
