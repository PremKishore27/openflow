# Install OpenFlow on Android

About 5 minutes. You need an Android phone running Android 8.0 or newer.

**Download:** https://github.com/PremKishore27/openflow-android/releases/latest/download/OpenFlow-Android.apk

---

## 1. Download the app

1. Open the link above in **Chrome** on your phone.
2. Tap **Download anyway** if Chrome warns about the file. It's the app you're installing, built from this public source code.
3. When it finishes, tap **Open** in the download bar, or find `OpenFlow-Android.apk` in your **Downloads** folder.

## 2. Allow installing from Chrome (one time)

Android asks you to allow this the first time.

1. Tap **Settings** on the prompt, or go to **Settings → Apps → Special app access → Install unknown apps**.
2. Pick **Chrome** (or **Files** if you opened the file there).
3. Switch on **Allow from this source**.
4. Go back and tap the APK again.

## 3. Install

1. Tap **Install**.
2. If **Play Protect** says the app is unsafe or unrecognised, tap **Install anyway**. Play Protect does this for any app not from the Play Store.
3. Tap **Open** when it finishes.

## 4. Set up OpenFlow: 4 steps, in this order

Open OpenFlow. The first time, it shows **Set up OpenFlow** with the four steps below. Each one opens the right screen for you. The step to do next is yellow; a green check shows when a step is done. You can come back to this list any time: **Settings → Setup steps**, or **Finish setup** on Home.

### Step 1: Allow the microphone
Tap **Allow the microphone** and choose **While using the app** (or **Allow**).

### Step 2: Open Accessibility
Tap **Open Accessibility**. Under **Installed apps** (or **Downloaded apps**), tap **OpenFlow**.

Android will say it's a **restricted setting**, or the switch will be greyed out. **This is expected.** Android blocks apps installed outside the Play Store from using accessibility until you allow it. Don't give up here: go back to OpenFlow and do step 3.

### Step 3: Allow restricted settings
1. Back in OpenFlow, tap **Allow restricted settings**. This opens **App info** for OpenFlow.
2. Tap the **⋮** (three dots) in the top-right corner.
3. Tap **Allow restricted settings** and confirm with your PIN, pattern or fingerprint.

Menu names vary by phone maker (Samsung, Pixel, Xiaomi and others). If you can't find it, search Settings for **restricted** and pick the result for OpenFlow.

> If the ⋮ menu has no "Allow restricted settings" entry, go back to step 2 and tap OpenFlow once more. Android only shows the option after it has blocked the switch once.

### Step 4: Turn on OpenFlow
1. Tap **Turn on OpenFlow**, then open **OpenFlow** under **Installed apps**.
2. Switch **Use OpenFlow** on, and tap **Allow**.
3. Press back. Step 4 now has a green check, and **Done: start using OpenFlow** takes you to Home.

OpenFlow uses the accessibility service only to show its bubble above your keyboard and to type your words. Nothing else is read, and password fields are skipped.

## 5. Download a speech model (recommended: much better accuracy)

Without this step, OpenFlow uses your phone's built-in speech recognizer. It works, but it is less accurate, and
it usually sends your voice to Google (Settings → Speech → **Allow Google's online recognizer** switches that off;
then only the phone's offline recognizer is used, if it has one). An on-device model is free, private and works
offline. The top of the Settings tab always says in one sentence what leaves your phone with your current settings.

1. In the OpenFlow app, open the **Settings** tab. The first card is **Speech**.
2. Pick **Whisper Small** (best accuracy, 375 MB) or **Whisper Base** (faster, 160 MB). **Parakeet TDT 0.6B**
   (661 MB) is fast and very accurate but needs a phone with about 6 GB of memory; OpenFlow warns you first if
   your phone has less. All three are English-only.
3. Tap **Download …**. Use **Wi-Fi**. You can leave the screen while it downloads. The progress shows when you come back.
4. When the model shows **Downloaded**, you're done. Home now says which model dictation uses.

Notes:
- The first dictation after a restart can take a few seconds longer while the model loads.
- If dictation feels slow on an older phone, switch to **Whisper Base**.
- If a model ever fails to load (usually not enough memory), Home shows a message with **Try again**, and
  OpenFlow uses your phone's recognizer meanwhile.
- You can delete the model from the same card to free the space.

## 6. Try it

1. Open **Notes** or any app with a text box.
2. Tap the text box. The keyboard opens and the round **OpenFlow bubble** (a see-through dark disc with white sound bars) appears just above it, on the right.
3. **Tap the bubble.** It starts listening and grows into a small bar: a grey **cancel** button, a live waveform with a timer, and a yellow **done** button.
4. Speak. Your words show above the bar as you talk. Say "comma", "full stop" or "new line" to add punctuation.
5. Tap the yellow **done** button. The bar draws in and a yellow ripple runs while your words are written, then they are typed where your cursor is.

Or **press and hold** the bubble, talk while you hold it, and let go to type. A short buzz tells you it is listening.

| To do this | Do this |
|---|---|
| Cancel without typing anything | Tap the grey **cancel** button (also while the yellow ripple runs) |
| Move the bubble | Drag it anywhere. It stays where you leave it (one spot with the keyboard open, one with it closed) |
| Hide the bubble for an hour | Drag it down to the bottom edge of the screen and let go when the yellow note **Let go to hide for an hour** shows. Bring it back from Home: **Show it again** |
| Put the bubble back by the keyboard | OpenFlow app → Settings → Bubble → **Put the bubble back by the keyboard** |
| Undo what was just typed | Tap **Typed. Tap to undo** above the bubble (shown for 6 seconds) |
| Rewrite selected text | Select text, tap the bubble, say "make this more formal" (needs Cloud AI with your own key; the selected text and what you said go to that service) |
| See or copy past dictations | OpenFlow app → Home → **Recent**. Tap one to copy it, or hold it to copy what the speech model heard too (with an on-device model). History stays on your phone; switch **Keep history** off to stop keeping new ones, and tap **Clear** to delete the old ones |

## Updating OpenFlow

1. Open the OpenFlow app, then **Settings** and scroll to **About**.
2. Tap **Check for updates**. OpenFlow asks GitHub if a newer release exists. It sends nothing about you.
3. If one is available, tap **Download**, then open the downloaded file and tap **Install**. It installs over the old version and keeps your settings and the Whisper model.

**One-time exception:** versions older than 0.11 were signed with a temporary key. If you have one of those, uninstall OpenFlow before installing 0.11 or newer (your settings and the Whisper model are removed, so you download the model again). From 0.11 on, every update installs over the previous one.

## Silence the microphone beeps

Your phone's own speech recognizer beeps when it starts and stops listening. In the OpenFlow app, under **Settings → Typing**, keep **Silence microphone beeps** on. OpenFlow mutes those sounds only while you dictate and restores your volume right after. (With Whisper, there are no beeps to begin with.)

---

## Troubleshooting

| What you see | What to do |
|---|---|
| The bubble never appears | Open OpenFlow: Home says **Ready** when setup is complete, or offers **Finish setup**. If it says the bubble is hidden, tap **Show it again**. Tap into a normal text box, not a password field. |
| "Microphone not allowed" | Do step 1 in the OpenFlow app, then try again. |
| Words are often wrong | Do step 5: download a speech model. It is far more accurate than the built-in recognizer. Add names and unusual words in the **Words** tab. |
| Beeps when I start and stop | Turn on **Silence microphone beeps** under Settings → Typing. |
| A word like "Message" appears before my text (WhatsApp, etc.) | Update to 0.13 or newer. If another app shows a different grey hint, add it under Settings → **Grey hint text to ignore**. |
| Dictation is slow | Choose Whisper Base under Settings → Speech. |
| Nothing gets typed | Open OpenFlow and check Home says **Ready**. Some apps with custom text boxes ignore the insert. |
| The bubble is in the way | Drag it somewhere else, or drag it to the bottom edge to hide it for an hour. |
| OpenFlow is greyed out or says "Restricted setting" | Do step 3: App info → ⋮ → Allow restricted settings. Then redo step 4. |
| Updating to a new version | Download the new APK and tap Install. Your settings are kept. |

## Uninstall

Settings → Apps → OpenFlow → Uninstall. Android also removes the overlay permission then.
