# OpenFlow user guide for iPhone and iPad

A walk through everything you can do, one procedure at a time. Not installed yet? Start with **[Install on iPhone](INSTALL-IPHONE.md)**. Using Android? See the [Android guide](GUIDE-ANDROID.md).

> The pictures are from the **iPhone 17 Pro Simulator**. Typing and dictation with the keyboard have been tried on **one real iPad** (iPadOS 27), **not yet on a real iPhone**.
>
> This guide describes **version 0.17, which is not released yet**. In 0.16, **Tap to dictate** opens the OpenFlow app to record, and you swipe back afterwards.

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

OpenFlow is a **keyboard**. It has ordinary keys for typing, and a row above them for talking. You dictate inside the app you are in, and your words are typed at the cursor.

iOS does not allow a floating bubble over other apps, as on Android. The **OpenFlow app** holds your settings, words and history.

## 2. Dictate into any app

1. Open an app with a text box, such as Notes or Messages, and tap the box.
2. Touch and hold the **globe** key and choose **OpenFlow**.
3. Tap **Tap to dictate** above the keys. Wait for the moving bars.
4. **Speak.**
5. Tap the **yellow tick**. Your text appears. (Tap **✕** to throw the dictation away.)
6. Want it different? Tap **Exact**, **Formal** or **Chill** (see below).

**Without the keyboard:** open OpenFlow, tap the round disc on Home, speak, tap the tick, then tap **Copy** and paste anywhere.

<img src="assets/iphone-listening.png" width="260" alt="Simulator screenshot: recording in the OpenFlow app, with live text, voice bars, timer, cancel and yellow tick"> <img src="assets/iphone-done.png" width="260" alt="Simulator screenshot: Done, with a Copy button">

## 3. The keyboard

<img src="assets/iphone-keyboard.png" width="260" alt="Simulator screenshot: the OpenFlow keyboard with Tap to dictate above the keys"> <img src="assets/iphone-keyboard-versions.png" width="260" alt="Simulator screenshot: version buttons above the keys after a dictation">

**The row above the keys**

| Button | What it does |
|---|---|
| **Tap to dictate** | Starts listening, without leaving your app |
| **Gear** | Opens the OpenFlow app |
| **Exact** · **Clean** · **Formal** · **Chill** | Appear after a dictation and swap the text. *Exact* is what was heard, *Clean* is tidied, *Formal* writes out "I'm" as "I am", *Chill* drops the capital and the full stop. A version that would read the same as another is left out |
| **Undo** (↶) | Removes what you just dictated |
| **Microphone** | Dictates again |

The version buttons go away when you type something.

**The keys**

| Key | What it does |
|---|---|
| **Shift** | One capital. Tap twice for capitals only |
| **Delete** | Hold it to keep deleting |
| **space** | Tap twice for a full stop |
| **123** | Numbers, then **#+=** for more symbols |
| **globe** | Changes keyboard. Hold it to choose one |
| **Hide key** (iPad) | Puts the keyboard away |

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

One style applies everywhere, because iOS doesn't tell a keyboard which app it is in. To change one dictation, use the [version buttons](#3-the-keyboard).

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
- The keyboard looks at the text around your cursor to match capitals and spacing. It does not store or send what you type.
- OpenFlow contacts GitHub only when you tap **Check for updates**.
- No account, no ads, no analytics, no cloud AI on iPhone.

## When something goes wrong

| What you see | What to do |
|---|---|
| The keyboard says "Turn on Allow Full Access" | **Settings → General → Keyboard → Keyboards → OpenFlow → Allow Full Access** |
| The normal keyboard appears instead | Touch and hold the **globe** key and choose **OpenFlow**. iOS often goes back to Apple's keyboard after an update |
| The keyboard says "Microphone is off" | Open OpenFlow → **Settings → Open iOS Settings**, and switch on **Microphone** and **Speech Recognition** |
| **Tap to dictate** opens the OpenFlow app | iOS didn't give the keyboard the microphone. Speak in the app, tap the **yellow tick**, and go back to your app within two minutes: the keyboard types your text |
| Nothing is typed | Check you tapped the **yellow tick** and Full Access is on. Or copy it from **Home → Recent** |
| The keyboard takes a few seconds to appear | Normal the first time after installing or restarting |
| "Didn't catch that" | Check **Settings → Microphone and speech** says **On**, then speak again, closer to the phone |
| No full stops | See [section 4](#4-get-good-punctuation) |
| Some apps show the normal keyboard only | Apple blocks other keyboards in password and some secure boxes |
| The app stopped opening after a week | Free Apple ID limit. [Install it again](INSTALL-IPHONE.md) |

Still stuck? [Open an issue](https://github.com/PremKishore27/openflow/issues/new/choose) and say your device, iOS version and OpenFlow version. Don't include private text.

**Not on iPhone yet:** the floating bubble (iOS doesn't allow it), on-device Whisper or Parakeet models, cloud AI, "press enter", a different style per app, and autocorrect, word suggestions, swipe typing or emoji on the keyboard.
