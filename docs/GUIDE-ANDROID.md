# OpenFlow user guide for Android

A walk through everything you can do, one procedure at a time. Not installed yet? Start with **[Install on Android](INSTALL-ANDROID.md)**. Using an iPhone or iPad? See the [iPhone guide](GUIDE-IPHONE.md).

> The pictures on this page are **drawn by the app's own code on a computer** with made-up sample data. They are not phone screenshots.

**Contents**

1. [Your first dictation](#1-your-first-dictation)
2. [Control the bubble](#2-control-the-bubble)
3. [Say punctuation and symbols](#3-say-punctuation-and-symbols)
4. [Fix a mistake while you talk](#4-fix-a-mistake-while-you-talk)
5. [Make a list](#5-make-a-list)
6. [Write an email](#6-write-an-email)
7. [Choose a writing style](#7-choose-a-writing-style)
8. [Teach it your words](#8-teach-it-your-words)
9. [History and your numbers](#9-history-and-your-numbers)
10. [Optional: cloud AI with your own key](#10-optional-cloud-ai-with-your-own-key)
11. [All the settings](#11-all-the-settings)
12. [What leaves your phone](#12-what-leaves-your-phone)
13. [When something goes wrong](#when-something-goes-wrong)

---

## 1. Your first dictation

1. Open any app and tap a text box. The keyboard opens.
2. Find the **bubble**: a round, see-through dark disc with white sound bars, just above the keyboard.

   <img src="assets/android-bubble-idle.png" width="360" alt="Computer render of the floating bubble resting over text">

3. **Tap the bubble.** It says "Starting…", then buzzes and says "Listening…": now speak. It grows into a bar with a grey **cancel** button, moving sound bars, a timer and a yellow **done** button.
4. **Talk normally.** Your words appear above the bar. With a downloaded model they arrive a piece at a time, at your pauses.

   <img src="assets/android-bubble-listening.png" width="360" alt="Computer render of the listening bar with live text, timer and done button">

5. Tap the yellow **done** button. A yellow ripple runs while your words are written.

   <img src="assets/android-bubble-writing.png" width="360" alt="Computer render of the bar with a yellow ripple while text is written">

6. Your text is typed where the cursor is. To take it back, tap **Typed. Tap to undo** (it stays for about 10 seconds while the version buttons show, otherwise 6).
   To change how it reads, tap a button above the bubble: **Exact** (your words as heard), **Clean** (what OpenFlow normally types), **Formal** (contractions and slang written out) or **Chill** (lower-case starts, no final full stop). A button that would change nothing is left out.

   <img src="assets/android-bubble-undo.png" width="360" alt="Computer render of the undo note after typing">

## 2. Control the bubble

| To do this | Steps |
|---|---|
| Talk hands-free | Tap the bubble, talk, tap **done** |
| Hold to talk | Press and hold the bubble until you feel a short buzz, talk, let go |
| Cancel | Tap the grey **cancel** button, also while the ripple runs. Nothing is typed |
| Move the bubble | Drag it. It remembers one spot with the keyboard open and one with it closed |
| Put it back by the keyboard | OpenFlow → **Settings → Bubble → Put the bubble back by the keyboard** |
| Hide it for an hour | Drag it to the bottom edge of the screen and let go when you see **Let go to hide for an hour** |
| Bring it back early | OpenFlow → **Home → Show it again** |

The bubble never appears over password boxes.

## 3. Say punctuation and symbols

Keep **Settings → Typing → Spoken punctuation** on (it is on by default).

| Say | You get |
|---|---|
| "comma" | , |
| "full stop" or "period" | . |
| "question mark" | ? |
| "exclamation mark" | ! |
| "colon" · "semicolon" | : · ; |
| "new line" | starts a new line |
| "new paragraph" | leaves a blank line |
| "bullet point" | starts a line with "- " |
| "open bracket" … "close bracket" | ( … ) |
| "open quote" … "close quote" | " … " |

When a word is clearly meant as a word, as in "a period of time", it stays a word.

**Send by voice:** switch on **Settings → Typing → Say “press enter” to send**, then end your message with "press enter". It needs Android 11 or newer.

## 4. Fix a mistake while you talk

| You say | You get |
|---|---|
| "Meet at 3. Scratch that. Meet at 4." | Meet at 4. |
| "Send it to John, no wait, to Mike." | Send it to Mike. |
| "at 4 pm, actually 3 pm" | at 3 pm |

"Um", "uh" and stuttered words are removed automatically.

## 5. Make a list

OpenFlow makes a list only from clear patterns. If it is unsure, your text stays as you said it.

| You say | You get |
|---|---|
| "So, here is my plan. First, call the bank. Second, buy groceries." | Here is my plan:<br>1. Call the bank<br>2. Buy groceries |
| "First, open the settings. Then, tap about. Finally, check for updates." | 1. Open the settings<br>2. Tap about<br>3. Check for updates |
| "I need three things: milk, eggs and bread." | I need three things:<br>1. Milk<br>2. Eggs<br>3. Bread |
| "Shopping list: milk, eggs, brown bread, and coffee." | Shopping list:<br>- Milk<br>- Eggs<br>- Brown bread<br>- Coffee |

These examples show the text rules. The speech model has to hear the commas and full stops for a pattern to match; if a list doesn't form, say "comma" or "full stop" out loud.

## 6. Write an email

1. Tap into the message box in your email app (Gmail, Outlook, Proton Mail and others).
2. Tap the bubble and say, for example: "Hi Priya, thanks for the update. I will check it today. Best regards, Sam."
3. Tap **done**.

**You get:**

```text
Hi Priya,

Thanks for the update. I will check it today.

Best regards,
Sam
```

In other apps, this layout is used only when your message has both a greeting and a formal sign-off such as "regards" or "sincerely".

## 7. Choose a writing style

1. Open OpenFlow → **Style**.
2. For each group (**Personal messages**, **Work messages**, **Email**, **Other apps**), choose one:

   | Style | What changes |
   |---|---|
   | **As spoken** | Tidied up, otherwise as you said it |
   | **Formal** | Full words ("going to", not "gonna") and a full stop at the end |
   | **Casual** | No full stop on a one-line message |
   | **Very casual** | Small letters, no full stop |

3. Check the example under each group. It changes as you choose.

**One app with its own style:** under **One app, its own style**, add a line such as `com.whatsapp = formal`.

## 8. Teach it your words

Open OpenFlow → **Words**. Changes are saved when you leave the screen.

**Dictionary**, one entry per line:

1. A word to always spell your way: `Kubernetes`
2. A fix for something it keeps getting wrong: `open flow = OpenFlow`

**Snippets**, a short phrase that types longer text:

1. Add a line: `my email = you@example.com`
2. Later, say "my email" and the address is typed.

<img src="assets/android-words.png" width="300" alt="Computer render of the Words tab with dictionary and snippets">

## 9. History and your numbers

<img src="assets/android-home.png" width="300" alt="Computer render of the Home tab with numbers and recent dictations">

1. Open OpenFlow → **Home** to see words dictated, speaking speed, time saved and your streak.
2. Under **Recent**, **tap** an entry to copy it.
3. **Hold** an entry to also copy what the speech model heard (with an on-device model).
4. Switch **Keep history** off to stop saving new ones. Tap **Clear** to delete the old ones.

History stays on your phone.

## 10. Optional: cloud AI with your own key

OpenFlow works fully without this. It adds polishing of your sentences and editing by voice. Your key is stored only on your phone. **Never share a key with anyone.**

**Set it up with Groq (has a free tier, with Groq's own limits):**

1. On any device, sign in at [console.groq.com](https://console.groq.com) and create an API key.
2. In OpenFlow, open **Settings → Cloud AI (optional)**.
3. Under **Send to**, tap **Groq**.
4. Paste the key into the key box.
5. Switch on only what you want:
   - **Polish my words:** sends each dictation's text.
   - **Also send the text before the cursor:** up to 300 characters.
   - **Cloud transcription:** sends your recording. Needs a downloaded model as backup.

**Anthropic** works the same way with your own paid key (no cloud transcription).

**Edit text by voice:**

1. Select some text in any app.
2. Tap the bubble.
3. Say how to change it, for example "make this more formal".
4. Tap **done**. The selected text and what you said are sent to the service you chose.

**To turn it all off:** under **Send to**, tap **Nobody**.

## 11. All the settings

<img src="assets/android-settings.png" width="300" alt="Computer render of the Settings tab in dark mode">

| Section | Setting | What it does |
|---|---|---|
| Speech | Use on-device speech | Uses your downloaded model |
| Speech | Download or delete a model | Adds or frees 160 to 661 MB |
| Speech | Allow Google's online recognizer | Used only when no model is ready; sends your voice to Google |
| Cloud AI | Send to | Nobody, Groq or Anthropic |
| Typing | Spoken punctuation | Turns "comma" and friends into symbols |
| Typing | Say “press enter” to send | Sends the message (Android 11+) |
| Typing | Pick the version | Shows the Exact, Clean, Formal and Chill buttons after typing. On by default |
| Typing | Silence microphone beeps | Mutes the phone recognizer's beeps while you dictate |
| Grey hint text to ignore | one per line | Stops grey hints such as "Message" being typed before your text |
| Bubble | Hide for an hour · Put back by the keyboard | Controls the bubble |
| Privacy | Keep history · Clear history · Reset numbers | Controls what is kept |
| Setup | Setup steps | Shows the setup steps again |
| About | Check for updates · Source code and releases · Credits | |

## 12. What leaves your phone

The top of the **Settings** tab always says this in one sentence for your current settings. In short:

| Your setup | What is sent |
|---|---|
| Model downloaded, cloud AI off | Your voice and text stay on the phone |
| No model | Android's recognizer may send your voice to Google |
| Cloud AI on | Whatever you switched on in section 10, to Groq or Anthropic |
| Check for updates | A request to GitHub for the newest version |
| Downloading a model | A download from Hugging Face |

There is no account, no ads and no analytics.

## When something goes wrong

| What you see | What to do |
|---|---|
| The bubble never appears | Open OpenFlow. Home should say **Ready**. If it offers **Finish setup** or **Show it again**, tap it. Use a normal text box, not a password box |
| "Microphone not allowed" | OpenFlow → **Settings → Setup steps**, step 1 |
| Words are often wrong | Download a speech model, and add names to **Words** |
| Dictation is slow | Switch to **Whisper Base** |
| A model "didn't load last time" | Tap **Try again**, or pick a smaller model |
| Nothing gets typed | Check Home says **Ready**. Some apps with custom text boxes ignore typed text |
| "Message" appears before your text | Add the grey hint your app shows under **Settings → Grey hint text to ignore** |
| Beeps when you start and stop | Switch on **Silence microphone beeps** |

Still stuck? [Open an issue](https://github.com/PremKishore27/openflow/issues/new/choose) and say your phone model, Android version and OpenFlow version. Don't include private text or keys.
