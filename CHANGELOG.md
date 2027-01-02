# Changelog

Newest first. The latest build is always on the [Releases](https://github.com/PremKishore27/openflow/releases) page.

## 0.17.0 (not released yet)

### iPhone and iPad: a full keyboard you can talk to
- The OpenFlow keyboard now has normal keys: letters, capitals, numbers, symbols, hold to delete, and double space for a full stop. It follows light and dark mode.
- **Dictate without leaving your app.** Tap **Tap to dictate** above the keys, speak, tap the yellow tick. If iOS refuses the keyboard the microphone, it opens the OpenFlow app to record, as before.
- **Pick the version**, as on Android: swap the dictated text for **Exact**, **Clean**, **Formal** or **Chill**, or undo it.
- Fixed: the keyboard could not open the OpenFlow app on recent iOS versions.
- Setup, privacy and permission texts updated, because the keyboard now listens itself.
- Typing and dictation tried on one real iPad (iPadOS 27). Not yet on a real iPhone.
- Not included yet: autocorrect, word suggestions, swipe typing and emoji.

### New look
- The logo's five voice bars are now the app's own yellow, on the same near-black: app icons, in-app logo, Android bubble and the project page. Themed icons on Android 13+ still take your wallpaper's colours.

### Android: the bubble answers every tap
- Fixed: a slightly slow tap started and stopped at once ("Didn't catch that"). Lift your finger within a second and it keeps listening; hold longer to talk while holding, as before.
- Fixed: a tap where the finger slid a little moved the bubble instead of starting it.
- Fixed: the second half of a double tap could end the dictation, and a tap on a bubble that was fading out could record with no bubble on screen.
- The bubble shrinks slightly under your finger, so you can see the touch landed.
- Tried on a virtual phone and on one real phone (Motorola, Android 17).

### Android: setup asks for the speech model
- Once the bubble is on, setup's main button downloads the speech model (Whisper Small, 375 MB). Before, it was an optional step that was easy to miss, and the less accurate phone recognizer was used instead. You can still skip it.
- If the model is missing and you have not skipped it, setup opens again and carries on with the download. Home shows the progress.

## 0.16.0

- The repository is now called **openflow**. Old links are forwarded by GitHub.
- The Android app moved into the `android/` folder, beside `ios/`. Build it from inside that folder.
- Shorter front page; build steps and the code map moved to CONTRIBUTING.
- The release build keeps the files its tests download and tries the tests again if a download fails.

### Android: pick the version
- After typing, buttons above the bubble swap the text in place: **Exact** (as heard), **Clean**, **Formal** or **Chill**. They work offline and can be switched off in Settings.
- The bubble says "Starting…" until the microphone is open, then buzzes and says "Listening…", so you know when to speak.

### Android: reliability
- Words are no longer lost when an app refuses the text, when speech recognition fails part-way, on a slow network, or when the microphone stops. You get the text, or an offer to copy it. (If the speech model fails before writing anything down, that recording is lost.)
- Recording ends by itself at 10 minutes, when the screen goes off, or when a call or other audio takes over (the last one with a downloaded model).
- Cleanup no longer deletes parts of ordinary sentences that contain "delete that", "forget that", "I mean", "no wait" or "period". These commands now need a pause or punctuation around them.
- Password boxes are skipped even with "show password" on.
- A voice edit no longer overwrites text if you moved the selection while the AI was working.
- The Parakeet speech model downloads again. In 0.15 it was rejected after downloading, because the file on the server had changed.
- Model downloads: a fully downloaded file is no longer stuck, files are fixed to one checked version, and the space check counts only what is left.
- Setup now offers the speech model download as step 5.
- Screen readers announce the bubble's messages; control borders are easier to see.
- A refused microphone permission opens the right settings page. A crash report (code lines only) can be copied from Settings.
- App data is excluded from phone-to-phone transfer and cloud backup.

### iPhone and iPad
- The same safer cleanup: "delete that", "forget that", "I mean", "no wait" and "period" inside ordinary sentences are kept.

### Releases
- A release can no longer be signed with a temporary key, and tests run without access to the signing key.

## 0.15.0

### Android
- **Bubble:** see-through, and it grows and shrinks in one movement instead of jumping. It fades in and out, and a yellow ripple shows while your words are written.
- **Smart formatting:** "first, … then, … finally, …" and "step one" lists; lists from "I need three things: …", "the following …" and "shopping list: …"; greeting and sign-off on their own lines in email.
- **Changed:** list items no longer end with a full stop, a sentence that announces a list ends with a colon, and a leading "So," before a list is dropped.

### iPhone and iPad
- Home, Words, Style and Settings tabs in the new look.
- A see-through dictation bar with cancel, voice bars, timer and tick, and an Undo key on the keyboard.
- History and numbers, snippets, one writing style, email layout, and the same text rules as Android.
- Setup guide: the microphone page can be skipped, and offers Settings if you refused before.
- **Fixed:** words said before a pause are no longer lost.
- Settings asks for speech recognition as well as the microphone, and the permission message no longer promises that speech always stays on the iPhone.
- Dictation, typing from the keyboard and Undo were checked in the iPhone simulator. Not yet run on a real iPhone.

### Fixed on Android
- A missing space in the text of setup step 2.

### Guides
- Separate step-by-step install pages and user guides for Android and for iPhone and iPad, with iPhone Simulator screenshots.
- Two iPhone setup screens reworded: how the keyboard is described, and that it is the keyboard that sends nothing over the internet.

### Known limits on iPhone
- After a pause, punctuation is often missing, so lists form less reliably.

## 0.14.0

A new look and new features on Android. The iPhone and iPad app has the new version number but no other changes.

### Added
- **New app design** with Home, Words, Style and Settings tabs and a first-run setup screen, light and dark.
- **Hold to talk**, drawn cancel and done buttons, live text with a timer, and **hide the bubble for an hour** by dragging it to the bottom edge.
- **Parakeet TDT 0.6B v2** (NVIDIA, CC-BY-4.0) as a third on-device model.
- Dictations are transcribed at your pauses while you keep talking. Up to 28 seconds is then heard once more in one go.
- Numbered lists (from "number one", "one, … two, …" or "first, … second, …"), "at 4, actually 3" corrections, a repeat after "uh" said once, spoken brackets, quotes and bullets, optional "press enter".
- Hold a history entry to copy what the speech model heard.
- Writing styles per kind of app, and vocabulary words in the dictionary.
- History and usage numbers, kept on the phone.
- Optional **Groq** support with your own free-tier key: polish, voice edits, cloud transcription. Off by default.

### Fixed
- Text from a slow dictation can no longer be typed into a different box or a password box.
- The microphone stops if a speech model fails while you are talking.

### Known limits
- Numbered lists need one of the spoken patterns above; other ways of listing stay as one paragraph.
- The speech model can still mishear words.

## 0.13.0

### Fixed
- **"Message" typed before your text in WhatsApp** (and similar hints in other apps). Empty boxes show grey hint text, and Android sometimes passes it to OpenFlow as if it were real text, so OpenFlow typed after it. OpenFlow now recognises these hints and treats the box as empty.

### Added
- **Placeholder text to ignore** in the app's settings: a short list (Message, Type a message, Reply, Search and a few more) that you can edit to add the hint your own app shows.

## 0.12.0

### Added
- **Minimal monochrome icon.** Same five voice bars, now flat white on near-black, on Android (including the themed icon on Android 13+), iPhone and the floating overlay icon.
- A proper GitHub page: new README, community files (contributing guide, code of conduct, security policy, issue and pull request templates), release notes on every release, and a social preview image.
- `scripts/make-icons.swift` draws the icon art, so the colours are easy to change.

## 0.11.0

### Changed
- **Releases are signed with one permanent key**, so updates install over the previous version. Android builds are now proper release builds, not debuggable ones. **If you have 0.10 or older, uninstall once before installing 0.11.**

## 0.10.0

### Added
- **Silence microphone beeps** (Android): mutes the phone recognizer's start and stop beeps while you dictate, then restores your volume. The overlay's own click sounds are off.
- **Check for updates** on Android and iPhone: asks GitHub for the newest release.

## 0.9.0

### Added
- **iPhone and iPad guided setup**, in the style of Wispr Flow's: what you type, three infographic pages, add the keyboard and Full Access, allow the microphone, try it.
- A big **🎙 Tap to dictate** key on the iPhone keyboard, and a full-screen recorder when the keyboard opens the app.

## 0.8.0
### Added
- **Drag the floating icon anywhere.** It remembers its spot for keyboard open and closed. *Reset icon position* is in settings.

## 0.7.0
### Added
- **On-device Whisper (English)** on Android: Whisper Small (375 MB) or Base (160 MB), free and offline, with a verified download. Option to use Google's online recognizer as a fallback.

## 0.6.0
### Changed
- The floating icon is the OpenFlow logo itself. One tap starts listening; ✕ and ✓ appear on the same icon.

## 0.5.0
### Changed
- One small overlay instead of two widgets. Guided four-step setup (microphone, Accessibility, restricted settings, overlay) in the app and on GitHub.

## 0.4.0
### Added
- iPhone and iPad app: keyboard and app, built as an unsigned `.ipa` on GitHub for Sideloadly or AltStore.

## 0.3.0
### Added
- Apple-style settings screen, new icon, step-by-step Android install guide, releases published from version tags.
