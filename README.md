<p align="center">
  <img src="docs/assets/logo.png" alt="OpenFlow logo: five white voice bars on near-black" width="112">
</p>

<h1 align="center">OpenFlow</h1>

<p align="center"><b>Talk. Tap ✓. It's typed.</b><br>Free, open-source voice typing for Android and iPhone. No subscription, no account, no cap.</p>

<p align="center">
  <a href="https://github.com/PremKishore27/openflow-android/actions/workflows/build-apk.yml"><img alt="Build" src="https://github.com/PremKishore27/openflow-android/actions/workflows/build-apk.yml/badge.svg"></a>
  <a href="https://github.com/PremKishore27/openflow-android/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/PremKishore27/openflow-android?label=latest&color=0B0B0F"></a>
  <a href="https://github.com/PremKishore27/openflow-android/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/PremKishore27/openflow-android/total?color=0B0B0F"></a>
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-0B0B0F"></a>
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white">
  <img alt="iOS 17+" src="https://img.shields.io/badge/iOS-17%2B-0B0B0F?logo=apple&logoColor=white">
</p>

Welcome in 👋 OpenFlow turns your voice into clean text in **any app**, and your messy "um, meet at 3, no wait, 4" into *"Meet at 4."*

- 🎙️ **One tap (Android).** A tiny see-through bubble sits above your keyboard. Tap it, talk, tap ✓. Or hold it, talk, let go. Your words land where your cursor is. On iPhone and iPad you use the OpenFlow keyboard, which opens the app to record.
- 🧠 **Speech models on your Android phone.** Download a free model once. After that, dictation works offline and, unless you switch on a cloud option, your voice never leaves the device.
- 🔒 **Yours.** No account, no ads, no tracking, no subscription. Open source (MIT).

### ⬇️ Get it

Pick your device and follow the two pages in order.

| Device | Download | 1. Install | 2. Use |
|---|---|---|---|
| 🤖 **Android 8.0+** | [**OpenFlow-Android.apk**](https://github.com/PremKishore27/openflow-android/releases/latest/download/OpenFlow-Android.apk) | [Install on Android](docs/INSTALL-ANDROID.md) | [Android user guide](docs/GUIDE-ANDROID.md) |
| 🍎 **iPhone / iPad (iOS 17+)** | [**OpenFlow-iOS-unsigned.ipa**](https://github.com/PremKishore27/openflow-android/releases/latest/download/OpenFlow-iOS-unsigned.ipa) | [Install on iPhone](docs/INSTALL-IPHONE.md) (needs a computer) | [iPhone user guide](docs/GUIDE-IPHONE.md) |

<sub>All releases: [Releases page](https://github.com/PremKishore27/openflow-android/releases) · [What's new](CHANGELOG.md) · 💬 [Open an issue](https://github.com/PremKishore27/openflow-android/issues/new/choose) · ☕ [Support on Ko-fi](https://ko-fi.com/premboii) · 🤖 [Built with AI assistance](#about-this-project)</sub>

> **Android heads-up:** Android makes you unlock *restricted settings* before the overlay can turn on. It's a one-time thing and the app walks you through it. [Details below](#android).

---

## The vibe

Typing on a phone is slow, and most dictation spits out a raw, messy transcript. OpenFlow keeps the keyboard you already like and adds one gesture: **talk**. It fixes the punctuation, drops the "ums", and follows your corrections, so what you send reads like you wrote it.

It's a free, open-source take on the voice-typing idea you might know from tools like Wispr Flow. No subscription, and you can read every line of code.

## Android

📘 **[Install, step by step](docs/INSTALL-ANDROID.md)** · 📗 **[User guide, step by step](docs/GUIDE-ANDROID.md)**

**Setup in short.** The app shows these four steps in order, with a green check on each one you finish:

1. **Allow the microphone.**
2. **Open Accessibility.** Find OpenFlow. Android says it's a *restricted setting*. That's expected. Don't panic.
3. **Allow restricted settings.** Back in the app, tap it, then **⋮ → Allow restricted settings**. *(That ⋮ entry only shows up after Android has blocked step 2 once.)*
4. **Turn on OpenFlow.** Open Accessibility again, open OpenFlow, switch it on.

Then the glow-up: under **Settings → Speech**, download **Whisper Small** (375 MB, Wi-Fi) for much better accuracy.

**Everyday use:**

| To do this | Steps |
|---|---|
| Dictate | Tap the bubble, talk, tap **✓**. Or press and hold it, talk, let go |
| Cancel | Tap **✕** |
| Move the bubble | Drag it anywhere. It remembers the spot (one for keyboard open, one for closed) |
| Hide it for an hour | Drag it down to the bottom edge. **Show it again** on the app's Home tab brings it back |
| Undo | Tap **Typed. Tap to undo** for 6 seconds after typing |
| Rewrite selected text | Select text, tap the bubble, say "make this more formal" (needs a Groq or Anthropic key of your own) |

**Updating:** *Settings → About → Check for updates*, then install over the old version. **If you're on 0.10 or older, uninstall once first**: those builds used a temporary signing key. From 0.11 on, updates install normally.

**Pictures** (drawn by the app's own code on a computer with made-up sample data, not phone screenshots):

<table>
<tr>
<td width="33%"><img src="docs/assets/android-home.png" alt="Home tab: ready status on a yellow band, usage numbers, a try-it box and recent dictations"></td>
<td width="33%"><img src="docs/assets/android-words.png" alt="Words tab: dictionary and snippets"></td>
<td width="33%"><img src="docs/assets/android-settings.png" alt="Settings tab in dark mode: what leaves the phone, and the choice of speech model"></td>
</tr>
<tr>
<td><img src="docs/assets/android-bubble-idle.png" alt="The floating bubble: a see-through dark disc with five white sound bars, over text"></td>
<td><img src="docs/assets/android-bubble-listening.png" alt="Listening: live text above a see-through bar with cancel button, waveform, timer and yellow done button"></td>
<td><img src="docs/assets/android-bubble-undo.png" alt="After typing: a note offering to undo"></td>
</tr>
<tr>
<td><img src="docs/assets/android-bubble-writing.png" alt="Writing: a see-through bar with a cancel button and a yellow ripple"></td>
<td></td>
<td></td>
</tr>
</table>

Real phone screenshots are on the way. If you have one to share, an [issue or PR](CONTRIBUTING.md) is welcome.

## iPhone and iPad

📘 **[Install, step by step](docs/INSTALL-IPHONE.md)** · 📗 **[User guide, step by step](docs/GUIDE-IPHONE.md)**

> Checked in Apple's iPhone Simulator. **Not yet tried on a real iPhone or iPad.**

**Setup in short:**

1. **Sideload the app** with a free tool (Sideloadly or AltStore) and your own Apple ID, using a computer. iPhone can't install it from a download link.
2. **Add the OpenFlow keyboard** and switch on **Allow Full Access**.
3. **Allow the microphone and speech recognition.**
4. **Try it** in the guide the app shows you.

With a free Apple ID the app expires after 7 days. Reinstall it the same way to refresh.

**Everyday use:**

| To do this | Steps |
|---|---|
| Dictate | Switch to the OpenFlow keyboard, tap **Tap to dictate**, talk, tap the yellow tick, go back to your app |
| Cancel | Tap **✕** |
| Undo | Tap **Undo** on the OpenFlow keyboard |

**Pictures** (iPhone 17 Pro Simulator):

<table>
<tr>
<td width="33%"><img src="docs/assets/iphone-home.png" alt="Home: numbers and recent dictations"></td>
<td width="33%"><img src="docs/assets/iphone-listening.png" alt="Listening, with live text, voice bars, timer, cancel and yellow tick"></td>
<td width="33%"><img src="docs/assets/iphone-done.png" alt="Dictation finished, with a Copy button"></td>
</tr>
<tr>
<td><img src="docs/assets/iphone-words.png" alt="Words tab: dictionary and snippets"></td>
<td><img src="docs/assets/iphone-style.png" alt="Style tab: writing style, email layout and example"></td>
<td><img src="docs/assets/iphone-settings.png" alt="Settings tab"></td>
</tr>
</table>

## What it does

| | Feature | Details |
|---|---|---|
| 🎙️ | **Floating bubble (Android)** | See-through and animated. Tap to talk hands-free, or hold to talk. Live text, a timer, cancel and done, and a moving ripple while your words are written. |
| 🧠 | **On-device speech (Android)** | English Whisper Small or Base, or NVIDIA's Parakeet TDT 0.6B (661 MB, wants about 6 GB of memory). Free and offline. Text appears while you pause; up to 28 seconds is heard once more in one go at the end. Falls back to the phone's recognizer until you download one. |
| 🧹 | **Clean text** | Both apps tidy punctuation and capitals, remove fillers and stutters, follow "no wait", "at 4, actually 3" and "scratch that", and take "comma", "new line" or "bullet point". Android can also "press enter". |
| 📋 | **Smart layout** | Numbered lists from "one, … two, …", "first, … then, … finally, …" or "step one". Lists from "I need three things: …", "the following …" or "shopping list: …". In email, the greeting and the sign-off go on their own lines. |
| 🔤 | **Smart capitals and spacing** (Android and iPhone) | Reads the text before your cursor so a continuation starts in lower case with the right spacing. |
| 📖 | **Your words** | A dictionary fixes how names are written, and snippets turn "my email" into your address. |
| 🎭 | **Writing styles** | Formal, casual or very casual. Android picks by kind of app, with per-app overrides. On iPhone you choose one style. |
| 🏠 | **Home** | Past dictations (kept on your phone, can be switched off), words dictated, speaking speed, time saved and day streak. |
| ✨ | **Optional cloud AI** | Off by default. Bring your own free-tier [Groq](https://console.groq.com) key (polish, voice edits, cloud transcription; Groq's limits apply) or an Anthropic key (polish and voice edits). |
| 🔕 | **Silent mode (Android)** | One switch mutes the phone recognizer's start and stop beeps, then restores your volume. |
| 🔄 | **Update check** | *Check for updates* (under *About*) asks GitHub for the newest release. |
| 🍎 | **iPhone keyboard and setup guide** | A guided setup, a see-through dictation bar with cancel and tick, and an Undo key. Uses Apple's recognizer. |

## Privacy (fr, we don't want your data)

- 🎙️ **With a model downloaded and in use, and cloud AI off, your voice never leaves your Android phone.** Without a model (or if it fails to load), Android's built-in recognizer may send audio to Google. You can switch that off in the app. The top of the Settings tab says what leaves your phone right now.
- 🍎 **iPhone and iPad use Apple's speech recognizer.** Speech stays on the device when iOS supports that for your language; otherwise the audio goes to Apple.
- ☁️ **Cloud AI is off unless you add your own key.** Then: polish sends each dictation's text; editing selected text by voice sends that text and what you said; Groq cloud transcription (its own switch) sends your recording.
- 👀 **The accessibility permission reads only the focused text box**, to type for you and match capitals. It skips password fields. What it reads is not stored, and is sent only if you use cloud AI (the text you edit by voice, or the optional "text before the cursor" with polish).
- 🗂️ **History** of your own dictations (the typed text and what the speech model heard) is kept on the phone or iPhone (newest 200). You can switch it off and clear it.
- 🌐 **The only network calls:** model downloads from Hugging Face, an anonymous *Check for updates* request to GitHub, and Groq or Anthropic if you turn them on.
- 🚫 **No accounts, no ads, no analytics.** Your API keys and settings stay in the app's private storage.
- 🔑 **Verify your download:** Android releases are signed with one permanent key. The certificate SHA-256 is `12:FC:F9:4B:20:B8:A9:13:83:98:B1:66:B3:7B:71:BD:D8:D2:49:7D:5E:A4:45:CC:84:2E:8E:F9:B2:37:A7:26`. Check with `apksigner verify --print-certs OpenFlow-Android.apk`.

## Troubleshooting

| Problem | What to do |
|---|---|
| Android: the OpenFlow switch is greyed out or says *Restricted setting* | Do setup step 3: **App info → ⋮ → Allow restricted settings**, then redo step 4. |
| Android: no *Allow restricted settings* in the ⋮ menu | It only appears after Android blocked the switch once. Try step 2 first, go back, then open the ⋮ menu again. |
| Android: the bubble never shows up | Home should say **Ready**; if it offers **Finish setup** or **Show it again**, tap that. Tap into a normal text box, not a password field. |
| Words are often wrong | Download a speech model under **Settings → Speech**. It's far more accurate than the built-in recognizer. |
| A word like "Message" appears before my text (WhatsApp, etc.) | Update to 0.13 or newer. If another app shows a different grey hint, add it under **Settings → Grey hint text to ignore**. |
| Dictation feels slow | Switch to **Whisper Base**. |
| Beeps when I start and stop | Turn on **Silence microphone beeps** under *Settings → Typing*. |
| iPhone: the keyboard says *Allow Full Access* | Settings → General → Keyboard → Keyboards → OpenFlow → **Allow Full Access**. |
| iPhone: *Tap to dictate* does nothing | Open OpenFlow from the Home Screen, tap the disc, speak, tap the tick, go back. |
| iPhone: no full stops after a pause | Say "full stop" or "comma", or speak a sentence in one go. |
| iPhone: the app stopped opening after a week | Free Apple ID limit. Reinstall with Sideloadly or AltStore. |

Anything else: [open an issue](https://github.com/PremKishore27/openflow-android/issues/new/choose).

## Limits (being real)

- **English only** for now. On-device models need a 64-bit Android phone and a one-time 160–661 MB download.
- On-device text appears a piece at a time, at your pauses, and is typed after you tap ✓.
- **iPhone:** no Whisper yet (it uses Apple's recognizer), you need a computer to sideload, and iOS won't let a keyboard use the mic, so the app opens to record and you swipe back.
- Smart formatting follows set patterns. Lists and email layout form only from phrases like the ones above, and the speech model can mishear words.
- **iPhone:** iOS does not allow a floating bubble over other apps, or tell a keyboard which app it is in. There is no cloud AI and no "press enter" on iPhone.
- **iPhone:** after a pause, Apple's recognizer often leaves out punctuation, so lists form less reliably. It has been checked in the Simulator, not yet on a real device.
- Some apps with custom text boxes (games, canvas editors) ignore text typed by accessibility tools.
- Still new: it has been tried on few phones. If something breaks, tell me.

## FAQ

**Is this the same as Wispr Flow?** No. It's an independent, free, open-source project in the same spirit. It isn't affiliated with Wispr.
**Why does Android make me do all that restricted-settings stuff?** Android blocks apps installed outside the Play Store from using accessibility until you allow it. The overlay needs accessibility to show the icon and type for you.
**Is it on the Play Store or the App Store?** Not yet. Google restricts accessibility apps and Apple needs a paid account, so releases live here on GitHub.
**Do I need an API key?** No. Dictation works without one. A key only adds the optional cloud features.
**Can I use it with my own words and names?** Yes: the **Words** tab.

## Build from source

**Android** (JDK 17, Android SDK 35, `bash` + `curl`; the first build downloads the pinned [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) library by itself):

```bash
git clone https://github.com/PremKishore27/openflow-android.git
cd openflow-android
./gradlew test assembleDebug     # app/build/outputs/apk/debug/app-debug.apk
```

**iPhone and iPad** (Mac with Xcode 26): open `ios/OpenFlow.xcodeproj`, set your Team under *Signing & Capabilities* for both targets, press Run. Details in [the iPhone guide](docs/INSTALL-IPHONE.md).

Pushes to `main` build both apps on GitHub Actions. Version tags (`v*`) publish a [Release](https://github.com/PremKishore27/openflow-android/releases) with the signed APK and the unsigned `.ipa` attached.

<details>
<summary>Project structure</summary>

| File | Role |
|---|---|
| `OpenFlowService.kt` · `BubbleView.kt` · `BubbleGesture.kt` | The accessibility service and the floating bubble (drawn by `BubblePill.kt`, movement rules in `BubbleMotion.kt`): tap, hold, drag; writes text into the focused field |
| `Dictation.kt` · `LocalDictation.kt` · `LocalSpeech.kt` · `Segmenter.kt` · `TranscriptQueue.kt` · `Models.kt` | Speech: the phone's recognizer, plus on-device models with verified downloads |
| `Cleanup.kt` · `Formatting.kt` · `Layout.kt` · `Styles.kt` · `ContextFit.kt` | Text cleanup, lists, email layout, styles and capitals/spacing (matched in Swift under `ios/Shared`, checked by the same examples in `shared-tests/`) |
| `Llm.kt` · `CloudAi.kt` · `Privacy.kt` | Optional Groq or Anthropic features, and the sentence saying what leaves the phone |
| `History.kt` · `Stats.kt` · `Updates.kt` | On-phone history and numbers; update check against GitHub releases |
| `SettingsActivity.kt` · `*Screen.kt` · `Kit.kt` · `Prefs.kt` | The app's tabs and setup screen, shared view parts, stored settings |
| `ios/` | iPhone app (SwiftUI), keyboard extension, shared Swift code |
| `scripts/` | Library fetch, signing-secret upload, icon generator |

</details>

## Roadmap

- [x] One-tap overlay you can drag anywhere
- [x] On-device Whisper on Android
- [x] iPhone app and keyboard with guided setup
- [x] Update checks, permanent signing key
- [x] Minimal monochrome icon
- [x] New Android design, hold to talk, history, writing styles (0.14)
- [x] Parakeet speech model and optional Groq features on Android (0.14)
- [x] Smoother see-through bubble and better smart formatting (0.15)
- [x] History, styles, snippets and the new look on iPhone (0.15)
- [ ] Whisper on iPhone
- [ ] More languages
- [x] Separate step-by-step install pages and user guides for Android and iPhone
- [ ] Test on a real iPhone and iPad
- [ ] Real Android screenshots in this README
- [ ] F-Droid / IzzyOnDroid listing

---

## About this project

OpenFlow is made by one person, [PremKishore27](https://github.com/PremKishore27), in their free time. **It is developed with the help of an AI assistant, Claude (by Anthropic):** the AI writes much of the code, tests and documentation under my direction. I decide what the app does, try the builds, and choose what gets released. Automated tests run on each change. If you find a bug, please [open an issue](https://github.com/PremKishore27/openflow-android/issues/new/choose).

## Support

OpenFlow is free and always will be. If it saves you time, you can [buy me a coffee on Ko-fi](https://ko-fi.com/premboii) ☕. It's never required, and nothing is locked behind it. Starring the repo and telling a friend helps just as much ⭐

## License and credits

[MIT](LICENSE). Uses [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache-2.0), OpenAI's Whisper models (MIT) and NVIDIA's [Parakeet TDT 0.6B v2](https://huggingface.co/nvidia/parakeet-tdt-0.6b-v2) (CC-BY-4.0). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).

## Contributing

Bug reports, ideas and pull requests are welcome: see [CONTRIBUTING.md](CONTRIBUTING.md). Please read the [Code of Conduct](CODE_OF_CONDUCT.md) and, for security problems, [SECURITY.md](SECURITY.md).

---

<sub>OpenFlow is an independent project and is not affiliated with, endorsed or sponsored by Wispr or Wispr Flow. Android, Google, Apple, iPhone and other names are trademarks of their owners.</sub>
