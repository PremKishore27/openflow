<p align="center">
  <img src="docs/assets/logo.png" alt="OpenFlow logo: five yellow voice bars on near-black" width="112">
</p>

<h1 align="center">OpenFlow</h1>

<p align="center"><b>Talk. Tap ✓. It's typed.</b><br>Free, open-source voice typing for Android and iPhone. No subscription, no account, no cap.</p>

<p align="center">
  <a href="https://github.com/PremKishore27/openflow/actions/workflows/build-apk.yml"><img alt="Build" src="https://github.com/PremKishore27/openflow/actions/workflows/build-apk.yml/badge.svg"></a>
  <a href="https://github.com/PremKishore27/openflow/releases/latest"><img alt="Latest release" src="https://img.shields.io/github/v/release/PremKishore27/openflow?label=latest&color=F2C230"></a>
  <a href="https://github.com/PremKishore27/openflow/releases"><img alt="Downloads" src="https://img.shields.io/github/downloads/PremKishore27/openflow/total?color=F2C230"></a>
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-F2C230"></a>
</p>

OpenFlow turns your voice into clean text, and your messy "um, meet at 3, no wait, 4" into *"Meet at 4."* It's an independent, free take on the voice-typing idea you might know from tools like Wispr Flow.

<p align="center">
  <img src="docs/assets/openflow-video.gif" width="720" alt="OpenFlow demo: a messy spoken sentence becomes clean text, then one tap makes it formal or chill"><br>
  <a href="https://github.com/PremKishore27/openflow/raw/main/docs/assets/openflow-video.mp4">Download the video with sound</a> (19 seconds, 1.5 MB)<br>
  <sub>Drawn by the Android app's own code on a computer, not a phone recording.</sub>
</p>

## Get it

Pick your device and follow the two pages in order.

| Your device | Download | 1. Install | 2. Use |
|---|---|---|---|
| 🤖 **Android 8.0+** | [**OpenFlow-Android.apk**](https://github.com/PremKishore27/openflow/releases/latest/download/OpenFlow-Android.apk) | [Install on Android](docs/INSTALL-ANDROID.md) | [Android user guide](docs/GUIDE-ANDROID.md) |
| 🍎 **iPhone / iPad (iOS 17+)** | [**OpenFlow-iOS-unsigned.ipa**](https://github.com/PremKishore27/openflow/releases/latest/download/OpenFlow-iOS-unsigned.ipa) | [Install on iPhone](docs/INSTALL-IPHONE.md) (needs a computer) | [iPhone user guide](docs/GUIDE-IPHONE.md) |

<sub>[All releases](https://github.com/PremKishore27/openflow/releases) · [What's new](CHANGELOG.md) · 💬 [Open an issue](https://github.com/PremKishore27/openflow/issues/new/choose) · ☕ [Support on Ko-fi](https://ko-fi.com/premboii) · 🤖 [Built with AI assistance](#about-this-project)</sub>

## How it works on each

| | 🤖 Android | 🍎 iPhone and iPad |
|---|---|---|
| Where you talk | A see-through bubble over any app: tap it or hold it | The OpenFlow keyboard: normal keys, with **Tap to dictate** in the row above them. You stay in your app |
| Speech recognition | Free on-device models (English Whisper or Parakeet), or the phone's recognizer | Apple's recognizer |
| Install | Open the downloaded file. Android asks you to allow *restricted settings* once | Sideload from a computer with your own Apple ID. With a free one, reinstall every 7 days |
| Tested | Automated tests; tried on few phones | Typing and dictation tried on one real iPad (iPadOS 27). **Not yet on a real iPhone** |

### Android

<p>
  <img src="docs/assets/android-home.png" width="32%" alt="Home tab: ready status on a yellow band, usage numbers, a try-it box and recent dictations">
  <img src="docs/assets/android-bubble-listening.png" width="32%" alt="Listening: live text above a see-through bar with cancel button, waveform, timer and yellow done button">
  <img src="docs/assets/android-settings.png" width="32%" alt="Settings tab in dark mode: what leaves the phone, and the choice of speech model">
</p>

<sub>Drawn by the app's own code on a computer with made-up sample data, not phone screenshots.</sub>

### iPhone and iPad

> The full keyboard below is in the code and comes with **version 0.17, which is not released yet**. The current download (0.16) still opens the app to record.

<p>
  <img src="docs/assets/iphone-keyboard.png" width="32%" alt="The OpenFlow keyboard in a text box: letter keys with Tap to dictate above them">
  <img src="docs/assets/iphone-keyboard-versions.png" width="32%" alt="After dictating: Exact, Clean, Formal and Chill buttons above the keys">
  <img src="docs/assets/iphone-home.png" width="32%" alt="Home: numbers and recent dictations">
</p>

<sub>Screenshots from the iPhone 17 Pro Simulator.</sub>

## What it does

| | Feature | Details |
|---|---|---|
| 🧹 | **Clean text** | Tidies punctuation and capitals, removes fillers and stutters, follows "no wait" and "scratch that", and takes "comma", "new line" or "bullet point" |
| 📋 | **Smart layout** | Numbered and bulleted lists from set spoken patterns, and email greetings and sign-offs on their own lines |
| 📖 | **Your words** | A dictionary for names, and snippets that turn "my email" into your address |
| 🎭 | **Writing styles** | Formal, casual or very casual. Android can choose per app |
| 🔀 | **Pick the version** | After dictating, one tap swaps the text: Exact, Clean, Formal or Chill. Offline and free |
| 🏠 | **History and numbers** | Kept on your phone, and you can switch it off |
| ✨ | **Optional cloud AI (Android)** | Off by default. Your own [Groq](https://console.groq.com) or Anthropic key adds polishing and editing by voice |

## Privacy

- 🎙️ **With a model downloaded and in use, and cloud AI off, your voice never leaves your Android phone.** Without a model (or if it fails to load), Android's built-in recognizer may send audio to Google. You can switch that off in the app. The top of the Settings tab says what leaves your phone right now.
- 🍎 **iPhone and iPad use Apple's speech recognizer.** Speech stays on the device when iOS supports that for your language; otherwise the audio goes to Apple.
- ⌨️ **The OpenFlow keyboard on iPhone and iPad** looks at the text around your cursor to match capitals and spacing. It does not store or send what you type. It needs *Allow Full Access* to use the microphone and your settings.
- ☁️ **Cloud AI is off unless you add your own key.** Then: polish sends each dictation's text; editing selected text by voice sends that text and what you said; Groq cloud transcription (its own switch) sends your recording.
- 👀 **The Android accessibility permission reads only the focused text box**, to type for you and match capitals. It skips password fields. What it reads is not stored, and is sent only if you use cloud AI (the text you edit by voice, or the optional "text before the cursor" with polish).
- 🗂️ **History** of your own dictations (the typed text and what the speech model heard) is kept on the phone or iPhone (newest 200). You can switch it off and clear it.
- 🌐 **The only network calls:** model downloads from Hugging Face, an anonymous *Check for updates* request to GitHub, and Groq or Anthropic if you turn them on.
- 🚫 **No accounts, no ads, no analytics.** Your API keys and settings stay in the app's private storage.
- 🔑 **Verify your download:** Android releases are signed with one permanent key. The certificate SHA-256 is `12:FC:F9:4B:20:B8:A9:13:83:98:B1:66:B3:7B:71:BD:D8:D2:49:7D:5E:A4:45:CC:84:2E:8E:F9:B2:37:A7:26`. Check with `apksigner verify --print-certs OpenFlow-Android.apk`.

## Limits

- **English only** for now. Android's on-device models need a 64-bit phone and a one-time 160–661 MB download.
- Lists and email layout form only from set phrases, and the speech model can mishear words.
- **iPhone:** no floating bubble, no cloud AI and no "press enter". The keyboard has no autocorrect, word suggestions, swipe typing or emoji yet. Dictating inside a keyboard uses a workaround, because iOS doesn't officially support it, so a future iOS could stop it; the keyboard then opens the app to record. After a pause, Apple's recognizer often leaves out punctuation.
- Some apps with custom text boxes (games, canvas editors) ignore text typed by accessibility tools.

## Help and FAQ

Something not working? See **When something goes wrong** in the [Android guide](docs/GUIDE-ANDROID.md#when-something-goes-wrong) or the [iPhone guide](docs/GUIDE-IPHONE.md#when-something-goes-wrong), or [open an issue](https://github.com/PremKishore27/openflow/issues/new/choose).

- **Is this Wispr Flow?** No. It's an independent project and isn't affiliated with Wispr.
- **Is it on the Play Store or App Store?** Not yet. Releases live here on GitHub.
- **Do I need an API key?** No. A key only adds the optional cloud features.

## Next

- [x] Test on a real iPad
- [ ] Test on a real iPhone
- [ ] Autocorrect and suggestions in the iPhone keyboard
- [ ] Real Android phone screenshots (yours are welcome)
- [ ] Whisper and Parakeet on iPhone and iPad
- [ ] More languages
- [ ] F-Droid / IzzyOnDroid listing

## Build it yourself

The Android app is in [`android/`](android) and the iPhone app in [`ios/`](ios). Build steps and a map of the code are in [CONTRIBUTING.md](CONTRIBUTING.md).

## About this project

OpenFlow is made by one person, [PremKishore27](https://github.com/PremKishore27), in their free time. **It is developed with the help of an AI assistant, Claude (by Anthropic):** the AI writes much of the code, tests and documentation under my direction. I decide what the app does, try the builds, and choose what gets released. Automated tests run on each change. If you find a bug, please [open an issue](https://github.com/PremKishore27/openflow/issues/new/choose).

## Support

OpenFlow is free and always will be. If it saves you time, you can [buy me a coffee on Ko-fi](https://ko-fi.com/premboii) ☕. It's never required, and nothing is locked behind it. Starring the repo and telling a friend helps just as much ⭐

## License and credits

[MIT](LICENSE). Uses [sherpa-onnx](https://github.com/k2-fsa/sherpa-onnx) (Apache-2.0), OpenAI's Whisper models (MIT) and NVIDIA's [Parakeet TDT 0.6B v2](https://huggingface.co/nvidia/parakeet-tdt-0.6b-v2) (CC-BY-4.0). The iPhone keyboard's microphone code is adapted from [ios-keyboard-dictation](https://github.com/stephancill/ios-keyboard-dictation) (MIT). See [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md). Please read the [Code of Conduct](CODE_OF_CONDUCT.md) and, for security problems, [SECURITY.md](SECURITY.md).

---

<sub>OpenFlow is an independent project and is not affiliated with, endorsed or sponsored by Wispr or Wispr Flow. Android, Google, Apple, iPhone and other names are trademarks of their owners.</sub>
