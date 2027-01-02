# Contributing to OpenFlow

Thanks for helping! Bug reports, ideas and pull requests are all welcome.

## Reporting a bug

Open an [issue](https://github.com/PremKishore27/openflow/issues/new/choose) and include:

1. The app version (**Settings → About**), your phone model and Android or iOS version.
2. Which speech engine you used on Android: **Whisper Small**, **Whisper Base**, **Parakeet** or the phone's built-in recognizer.
3. What you did, what you expected, and what happened. A screenshot helps.

> 🔒 **Privacy:** don't paste anything personal (names, messages, API keys). Describe the problem instead.

## Suggesting a feature

Open an issue with the *Feature request* template. Say what you were trying to do, not only the solution you have in mind.

## Building and testing

**Android:** JDK 17, Android SDK 35, and `bash` with `curl`. Run these inside the `android/` folder. The first build downloads the pinned sherpa-onnx library.

```bash
cd android
./gradlew test            # unit tests
./gradlew assembleDebug   # builds app/build/outputs/apk/debug/app-debug.apk
```

**iPhone and iPad:** a Mac with Xcode 26. Edit `ios/project.yml`, run `xcodegen generate`, open `ios/OpenFlow.xcodeproj`.

GitHub Actions builds both on pushes to `main` and on version tags. Version tags (`v*`) publish a release with the signed APK and the unsigned `.ipa`.

## Where things are

| Folder | What is in it |
|---|---|
| `android/` | The Android app (a Gradle project) |
| `ios/` | The iPhone and iPad app, its keyboard, and shared Swift code |
| `shared-tests/` | Text-formatting examples that both apps are checked against |
| `docs/` | Install pages, user guides and pictures |
| `scripts/` | Library fetch, signing-secret upload, icon generator, Swift check |

Main Android files, under `android/app/src/main/java/com/openflow/android/`:

| Files | Role |
|---|---|
| `OpenFlowService.kt` · `BubbleView.kt` · `BubbleGesture.kt` | The accessibility service and the floating bubble (drawn by `BubblePill.kt`, movement rules in `BubbleMotion.kt`); writes text into the focused field |
| `Dictation.kt` · `LocalDictation.kt` · `LocalSpeech.kt` · `Segmenter.kt` · `TranscriptQueue.kt` · `Models.kt` | Speech: the phone's recognizer, plus on-device models with verified downloads |
| `Cleanup.kt` · `Formatting.kt` · `Layout.kt` · `Styles.kt` · `ContextFit.kt` · `Versions.kt` | Text cleanup, lists, email layout, styles, capitals/spacing and the swap versions (matched in Swift under `ios/Shared`) |
| `Llm.kt` · `CloudAi.kt` · `Privacy.kt` | Optional Groq or Anthropic features, and the sentence saying what leaves the phone |
| `History.kt` · `Stats.kt` · `Updates.kt` | On-phone history and numbers; update check against GitHub releases |
| `SettingsActivity.kt` · `*Screen.kt` · `Kit.kt` · `Prefs.kt` | The app's tabs and setup screen, shared view parts, stored settings |

Main iPhone and iPad files, under `ios/`:

| Files | Role |
|---|---|
| `OpenFlowKeyboard/KeyboardViewController.swift` · `KeysView.swift` · `TopRow.swift` | The keyboard: typing, the keys, and the dictation row above them |
| `OpenFlowKeyboard/WebAudioCapture.swift` | The keyboard's microphone. iOS refuses a keyboard the normal one, so a hidden built-in web page records |
| `OpenFlow/DictationSession.swift` · `DictationBar.swift` | Recording and recognition, and the capsule with the voice bars. Used by the app and the keyboard |
| `OpenFlow/*View.swift` · `OpenFlow/Onboarding/` | The app's tabs, its own recorder, and the setup guide |
| `Shared/` | Text rules (the same as Android's), versions, and the settings the app and keyboard share |

## Code guidelines

- **Keep logic out of views.** Cleanup, capitals/spacing, update checks and model handling are plain code with unit tests. Views only draw and call them.
- **Keep Android and iPhone in sync.** The text rules (`Cleanup`, `Formatting`, `Layout`, `Styles`, `ContextFit`, `Versions`) exist in Kotlin and in Swift under `ios/Shared` and should behave the same; port changes to both. Add examples to `shared-tests/formatting-cases.tsv`; on a Mac, `bash scripts/check-swift.sh` checks the Swift side.
- **Privacy first.** The accessibility service reads only the focused text box and never password fields. No analytics, trackers or accounts.
- **No new libraries without a good reason.** sherpa-onnx is the one exception, for on-device speech. Open an issue to discuss before adding another.
- **Never commit** signing keys, model files, API keys or the downloaded `android/app/libs` folder.
- Keep user-facing text short and in plain language.
- **Keep the guides true.** When a button, step or behaviour changes, update `docs/INSTALL-*.md`, `docs/GUIDE-*.md`, `README.md` and the changelog in the same change. Say whether a picture is a computer render, a simulator screenshot or a phone screenshot.

## Pull requests

1. Fork, create a branch, make your change with tests.
2. Describe what changed and why. Use the pull request template.
3. Be kind in reviews: see the [Code of Conduct](CODE_OF_CONDUCT.md).
