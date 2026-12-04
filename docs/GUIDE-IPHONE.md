# OpenFlow user guide for iPhone and iPad

A walk through everything you can do, one procedure at a time. Not installed yet? Start with **[Install on iPhone](INSTALL-IPHONE.md)**. Using Android? See the [Android guide](GUIDE-ANDROID.md).

> The pictures are from the **iPhone 17 Pro Simulator**. Dictation, typing from the keyboard and Undo were checked there. OpenFlow **has not yet been tried on a real iPhone or iPad**.

**Contents**

1. [How it works](#1-how-it-works)
2. [Dictate into any app](#2-dictate-into-any-app)
3. [The keyboard](#3-the-keyboard)
4. [Get good punctuation](#4-get-good-punctuation)
5. [Fix a mistake while you talk](#5-fix-a-mistake-while-you-talk)
6. [Lists and email](#6-lists-and-email)
7. [Choose a writing style](#7-choose-a-writing-style)
8. [Teach it your words](#8-teach-it-your-words)
9. [History and your numbers](#9-history-and-your-numbers)
10. [Settings](#10-settings)
11. [Privacy](#11-privacy)
12. [When something goes wrong](#when-something-goes-wrong)

---

## 1. How it works

iOS does not let a keyboard use the microphone, and does not allow a floating bubble over other apps. So there are two parts:

- the **OpenFlow keyboard**, which types your text, and
- the **OpenFlow app**, which listens.

You tap the keyboard, speak in the app, and go back.

## 2. Dictate into any app

1. Open an app with a text box, such as Notes or Messages, and tap the box.
2. Touch and hold the **globe** key and choose **OpenFlow**.
3. Tap **Tap to dictate**. The OpenFlow app opens and starts listening.
4. **Speak.** Your words appear on screen.

   <img src="assets/iphone-listening.png" width="260" alt="Simulator screenshot: listening, with live text, voice bars, timer, cancel and yellow tick">

5. Tap the **yellow tick**. (Tap **✕** to throw the dictation away.)

   <img src="assets/iphone-done.png" width="260" alt="Simulator screenshot: Done, switch back to your app, with a Copy button">

6. **Go back to your app:** tap **◀** with the app's name at the top left, or swipe right along the bottom edge of the screen.
7. The keyboard types your text where the cursor is.

**Go back within two minutes.** After that the keyboard no longer inserts the text, but you can still copy it from **Home → Recent**.

**Without the keyboard:** open OpenFlow, tap the round disc on Home, speak, tap the tick, then tap **Copy** and paste anywhere.

## 3. The keyboard

<img src="assets/iphone-keyboard.png" width="260" alt="Simulator screenshot: the OpenFlow keyboard, shown here before Allow Full Access is switched on">

| Key | What it does |
|---|---|
| **Tap to dictate** | Opens OpenFlow and starts listening |
| **Undo** | Appears after your text is typed. Removes it, if it is still just before the cursor |
| **space** · **⌫** · **return** | Ordinary typing keys |
| **globe** | Switches back to your normal keyboard |

The picture shows the message you see until **Allow Full Access** is on.

## 4. Get good punctuation

Apple's speech recognizer does the listening. **When you pause, it often leaves out the full stop**, and the next words may simply start with a capital.

For tidy text:

1. Say each sentence in one go.
2. Say the punctuation where it matters: "comma", "full stop" (or "period"), "question mark", "exclamation mark", "colon", "semicolon", "new line", "new paragraph".
3. Keep **Settings → Spoken punctuation** on.
4. Read the text before you send it.

You can also say "bullet point", "open bracket" … "close bracket" and "open quote" … "close quote".

## 5. Fix a mistake while you talk

| You say | You get |
|---|---|
| "Meet at 3. Scratch that. Meet at 4." | Meet at 4. |
| "Send it to John, no wait, to Mike." | Send it to Mike. |
| "at 4 pm, actually 3 pm" | at 3 pm |

"Um", "uh" and stuttered words are removed. These work when the recognizer writes the words and punctuation as shown.

## 6. Lists and email

OpenFlow uses the same text rules as on Android:

| You say | You get |
|---|---|
| "First, call Sam. Second, book the room. Lastly, send the invite." | 1. Call Sam<br>2. Book the room<br>3. Send the invite |
| "I need three things: milk, eggs and bread." | I need three things:<br>1. Milk<br>2. Eggs<br>3. Bread |

**On iPhone, lists form less reliably**, because they need the commas and full stops that the recognizer may leave out. If a list doesn't form, say "full stop" or "comma" between the items.

**Email layout:**

1. Open OpenFlow → **Style** and switch on **Lay out as email**.
2. Dictate a greeting, your message and a sign-off.
3. The greeting and sign-off go on their own lines.

A message with both a greeting and a formal sign-off ("regards", "sincerely") is laid out even with the switch off.

## 7. Choose a writing style

1. Open OpenFlow → **Style**.
2. Choose **As spoken**, **Formal**, **Casual** or **Very casual**.
3. Check the **Example** below.

<img src="assets/iphone-style.png" width="260" alt="Simulator screenshot: the Style tab with four writing styles, email layout and an example">

One style applies everywhere, because iOS doesn't tell a keyboard which app it is in.

## 8. Teach it your words

1. Open OpenFlow → **Words**.
2. **Dictionary**, one per line: a word to spell your way (`Kubernetes`), or a fix (`open flow = OpenFlow`).
3. **Snippets**, one per line: `my email = you@example.com`. Say "my email" and the address is typed.

<img src="assets/iphone-words.png" width="260" alt="Simulator screenshot: the Words tab with dictionary and snippets">

## 9. History and your numbers

<img src="assets/iphone-home.png" width="260" alt="Simulator screenshot: Home with numbers and recent dictations">

1. Open OpenFlow → **Home**.
2. **Your numbers** shows words dictated, speed and days in a row.
3. Under **Recent**, **tap** an entry to copy it. **Hold** it for **Copy what was heard**.
4. Switch **Keep history** off to stop saving new ones, or tap **Clear history**.

## 10. Settings

<img src="assets/iphone-settings.png" width="260" alt="Simulator screenshot: the Settings tab">

| Setting | What it does |
|---|---|
| **Microphone and speech** | Shows whether both are allowed |
| **Allow microphone** | Asks for them |
| **Open iOS Settings** | Opens OpenFlow's page in Settings, for the keyboard and Full Access |
| **Show the setup guide again** | Replays the first-run guide |
| **Spoken punctuation** | Turns "comma", "full stop", "new line" into symbols |
| **Check for updates** | Asks GitHub for the newest version |
| **Source code and releases** | Opens the project page |

## 11. Privacy

- Speech is recognised **on your device when iOS supports that for your language**. Otherwise **Apple processes the audio**.
- History, words and settings stay on your device.
- The keyboard sends nothing over the internet.
- OpenFlow contacts GitHub only when you tap **Check for updates**.
- No account, no ads, no analytics, no cloud AI on iPhone.

## When something goes wrong

| What you see | What to do |
|---|---|
| The keyboard says "Turn on Allow Full Access" | **Settings → General → Keyboard → Keyboards → OpenFlow → Allow Full Access** |
| **Tap to dictate** doesn't open the app | Open OpenFlow from the Home Screen, tap the disc, speak, tap the tick, then go back to your app |
| Nothing is typed when you come back | Check you tapped the **yellow tick**, came back within two minutes, and Full Access is on. Or copy it from **Home → Recent** |
| "Didn't catch that" | Check **Settings → Microphone and speech** says **On**, then speak again, closer to the phone |
| No full stops | See [section 4](#4-get-good-punctuation) |
| Some apps show the normal keyboard only | Apple blocks other keyboards in password and some secure boxes |
| The app stopped opening after a week | Free Apple ID limit. [Install it again](INSTALL-IPHONE.md) |

Still stuck? [Open an issue](https://github.com/PremKishore27/openflow-android/issues/new/choose) and say your device, iOS version and OpenFlow version. Don't include private text.

**Not on iPhone yet:** the floating bubble (iOS doesn't allow it), on-device Whisper or Parakeet models, cloud AI, "press enter", and a different style per app.
