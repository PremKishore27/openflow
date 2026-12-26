### New in 0.16

- **Pick the version (Android):** after typing, buttons above the bubble swap the text in place: **Exact** (as heard), **Clean**, **Formal** or **Chill**. Works offline; you can switch it off in Settings.
- **Knows when to speak (Android):** the bubble says "Starting…", then buzzes and says "Listening…" once the microphone is open.
- **Fewer lost words (Android):** if an app refuses the text, the network is slow or the microphone stops, you get your text or an offer to copy it.
- **Safer spoken corrections (Android, iPhone and iPad):** ordinary sentences containing "delete that", "I mean" or "period" are no longer cut. These commands now need a pause or punctuation around them.
- **Parakeet download fixed (Android):** in 0.15 the Parakeet speech model downloaded and was then rejected. Update and download it again. Setup now offers a speech model as step 5.

**Tested:** automated tests and a virtual Android phone; the new Android features are not yet tried on a real phone. The iPhone and iPad app has only been checked in Apple's Simulator, not on a real device.

Known limits: lists and email layout follow set phrases, and the speech model can still mishear words. On iPhone, punctuation is often missing after a pause. iOS does not allow a floating bubble over other apps. Full list: [CHANGELOG](https://github.com/PremKishore27/openflow/blob/main/CHANGELOG.md).

### Installing (read this first)

**Android 8.0+:** download `OpenFlow-Android.apk` below on your phone and open it. Allow your browser to *install unknown apps* if asked, and tap **Install anyway** if Play Protect warns (it does that for any app outside the Play Store).
Then open OpenFlow and do the four setup steps **in order**: 1) allow the microphone, 2) open Accessibility (Android says *Restricted setting*, which is expected), 3) **App info → ⋮ → Allow restricted settings**, 4) turn on OpenFlow. Then tap step 5, **Keep speech on this phone**, to download the speech model (or later under *Settings → Speech*).
*(The ⋮ entry only appears after step 2 has been blocked once.)* Guide: [docs/INSTALL-ANDROID.md](https://github.com/PremKishore27/openflow/blob/main/docs/INSTALL-ANDROID.md)

**Updating:** *Settings → About → Check for updates*, then install over the old version. *Coming from 0.10 or older? Uninstall once first (those builds used a temporary key).*

**iPhone / iPad (iOS 17+):** install `OpenFlow-iOS-unsigned.ipa` with Sideloadly or AltStore using your Apple ID. Guide: [docs/INSTALL-IPHONE.md](https://github.com/PremKishore27/openflow/blob/main/docs/INSTALL-IPHONE.md)

> Independent, free and open source. Not affiliated with Wispr or Wispr Flow.
