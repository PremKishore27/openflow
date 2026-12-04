### New in 0.14 (Android)

- **New design:** Home, Words, Style and Settings tabs, a first-run setup screen, light and dark.
- **Bubble:** tap to talk or hold to talk, live text and a timer, drag it to the bottom edge to hide it for an hour.
- **Speech:** NVIDIA Parakeet as a third on-device model (661 MB, wants about 6 GB of memory).
- **Text:** numbered lists when you say "one, … two, …" or "first, … second, …", simple self-corrections, writing styles per kind of app, your own vocabulary words.
- **History and numbers**, kept on your phone. Optional **Groq** cloud features with your own key, off by default.
- **Fixed:** late text can no longer land in a different box or a password box.

Known limits: lists only form from the spoken patterns above, and the speech model can still mishear words. The iPhone and iPad app has no new features in 0.14. Full list: [CHANGELOG](https://github.com/PremKishore27/openflow-android/blob/main/CHANGELOG.md).

### Installing (read this first)

**Android 8.0+:** download `OpenFlow-Android.apk` below on your phone and open it. Allow your browser to *install unknown apps* if asked, and tap **Install anyway** if Play Protect warns (it does that for any app outside the Play Store).
Then open OpenFlow and do the four setup steps **in order**: 1) allow the microphone, 2) open Accessibility (Android says *Restricted setting*, which is expected), 3) **App info → ⋮ → Allow restricted settings**, 4) turn on OpenFlow. Then download **Whisper Small** under *Settings → Speech* for much better accuracy.
*(The ⋮ entry only appears after step 2 has been blocked once.)* Guide: [docs/INSTALL-ANDROID.md](https://github.com/PremKishore27/openflow-android/blob/main/docs/INSTALL-ANDROID.md)

**Updating:** *Settings → About → Check for updates*, then install over the old version. *Coming from 0.10 or older? Uninstall once first (those builds used a temporary key).*

**iPhone / iPad (iOS 17+):** install `OpenFlow-iOS-unsigned.ipa` with Sideloadly or AltStore using your Apple ID. Guide: [docs/INSTALL-IPHONE.md](https://github.com/PremKishore27/openflow-android/blob/main/docs/INSTALL-IPHONE.md)

> Independent, free and open source. Not affiliated with Wispr or Wispr Flow.
