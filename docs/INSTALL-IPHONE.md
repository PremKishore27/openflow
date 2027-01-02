# Install OpenFlow on iPhone and iPad

Step by step, from download to your first dictation. About 15 minutes the first time.

After installing, read the **[iPhone and iPad user guide](GUIDE-IPHONE.md)**. Using Android? Go to [Install on Android](INSTALL-ANDROID.md).

> **Please read first.** Typing and dictation with the keyboard have been tried on **one real iPad** (iPadOS 27), installed with **Option B**. OpenFlow has **not yet been tried on a real iPhone**, or installed with Option A. If something differs on your device, please [open an issue](https://github.com/PremKishore27/openflow/issues/new/choose).

## Why this takes a computer

iPhone can't install an app from a download link. You download an **unsigned** app file, and a free tool signs it with **your own Apple ID** and puts it on your device. Choose one way:

| | Option A: Sideloadly or AltStore | Option B: Xcode |
|---|---|---|
| Computer | Windows or Mac | Mac only |
| Time | About 15 minutes | About 20 minutes or more |
| Choose it if | You want the shorter way | Option A doesn't work for you |

**Free Apple ID:** the app stops opening after **7 days**. Install it again the same way to refresh it. A paid Apple Developer account avoids this.

**One known risk:** the keyboard needs your Apple ID to give it a shared storage space (an "App Group"). I have not been able to test the sideloading tools with it on a real device. If the keyboard doesn't appear in Settings, or never receives your text, use Option B.

## Before you start

- An iPhone or iPad with **iOS 17 or newer**.
- A computer and a **cable**.
- An **Apple ID**.
- These pages describe **OpenFlow 0.17, which is not released yet**. In 0.16, **Tap to dictate** opens the app to record, and you swipe back afterwards (see **Settings → About** in the app).

---

## Option A: Sideloadly or AltStore

### A1. Prepare the computer
1. Install **[Sideloadly](https://sideloadly.io)** or **[AltStore](https://altstore.io)** and follow its own instructions.
2. Download **[OpenFlow-iOS-unsigned.ipa](https://github.com/PremKishore27/openflow/releases/latest/download/OpenFlow-iOS-unsigned.ipa)**.

### A2. Install the app
The steps below are for Sideloadly. In AltStore, follow its "install .ipa file" instructions.

1. Connect the iPhone with the cable. Unlock it and tap **Trust** if asked.
2. Drag the `.ipa` file into Sideloadly.
3. Choose your iPhone and type your Apple ID. Your password is typed into the tool, not into anything of OpenFlow's.
4. Make sure **Remove app extensions** is **off**. The keyboard is an extension.
5. Click **Start** and wait for **Done**.

### A3. Allow it to open
1. On the iPhone: **Settings → Privacy & Security → Developer Mode → On.** The phone restarts. Confirm when asked.
2. **Settings → General → VPN & Device Management →** your Apple ID **→ Trust**.
3. Open **OpenFlow** from the Home Screen.

**You should see:** "Where do you spend your time typing?" Continue at [the setup guide](#set-up-the-app-follow-the-guide-on-screen).

---

## Option B: Build with Xcode (Mac)

You need **Xcode 26** or newer (free from the Mac App Store) and your Apple ID added under **Xcode → Settings → Accounts**.

### B1. Get the code
```bash
git clone https://github.com/PremKishore27/openflow.git
```
No git? On the repository page choose **Code → Download ZIP** and unzip it.

### B2. Sign the project
1. Open `ios/OpenFlow.xcodeproj`.
2. Click the **OpenFlow** project in the left sidebar.
3. For **both** targets, **OpenFlow** and **OpenFlowKeyboard**, open **Signing & Capabilities**:
   1. Tick **Automatically manage signing**.
   2. Under **Team**, choose your Apple ID (Personal Team).
   3. If Xcode says the bundle ID is taken, change the prefix, for example `com.yourname.openflow` and `com.yourname.openflow.keyboard`.
   4. Check that **App Groups** shows `group.com.openflow.ios`, the same in both targets. If you change the group name, change it in `ios/Shared/SharedStore.swift` too.

### B3. Install on the iPhone
1. Connect the iPhone, unlock it and tap **Trust**.
2. Turn on **Settings → Privacy & Security → Developer Mode**. The phone restarts.
3. In Xcode, choose your iPhone in the device menu, then press **Run** (▶).
4. If the iPhone says **Untrusted Developer**: **Settings → General → VPN & Device Management →** your Apple ID **→ Trust**, then press **Run** again.

**You should see:** "Where do you spend your time typing?"

---

## Set up the app (follow the guide on screen)

The pictures are from the **iPhone 17 Pro Simulator**.

### 1. Say what you type
Pick everything that applies, then tap **Continue**.

<img src="assets/iphone-setup-1-typing.png" width="260" alt="Simulator screenshot: Where do you spend your time typing?">

Three short pages follow that show what OpenFlow does. Tap **Continue** on each.

### 2. Add the keyboard
1. Tap **Open Settings**.
2. Tap **Keyboards**.
3. Switch on **OpenFlow**.
4. Switch on **Allow Full Access**, and tap **Allow** to confirm.
5. Return to OpenFlow.

<img src="assets/iphone-settings-keyboards.png" width="260" alt="Simulator screenshot: the Keyboards page in Settings, with Allow Full Access not yet switched on"> <img src="assets/iphone-setup-2-keyboard.png" width="260" alt="Simulator screenshot: Add the OpenFlow keyboard, showing Keyboard added">

**You should see:** **Keyboard added** with a green check.

**Another way to the same switches:** **Settings → General → Keyboard → Keyboards → Add New Keyboard → OpenFlow**, then tap **OpenFlow** in that list and switch on **Allow Full Access**.

**Is the Keyboards page empty, or OpenFlow missing?** Close Settings completely (swipe it away in the app switcher), open it again and look once more.

**Why Full Access?** It lets the keyboard use the microphone and your OpenFlow settings. OpenFlow does not store or send what you type. If your device can't recognise speech itself, Apple processes the audio. iOS shows a general warning for every keyboard that asks for it.

### 3. Allow the microphone and speech
1. Tap **Allow microphone**.
2. Tap **Allow** (or **OK**) for the microphone.
3. Tap **Allow** (or **OK**) for speech recognition.
4. Tap **Continue**.

<img src="assets/iphone-setup-3-mic.png" width="260" alt="Simulator screenshot: Allow the microphone, showing Microphone and speech allowed">

Said no by mistake? Tap **Open Settings** on this page and switch both on.

### 4. Try it
1. Tap the box.
2. Touch and hold the **globe** key and choose **OpenFlow**.
3. Tap **Tap to dictate** above the keys.
4. Say something, then tap the **yellow tick**. Your text appears in the box.
5. Tap **Finish**, or **Skip, I'll try later**.

You can repeat the guide at any time: **Settings → Show the setup guide again** in the app.

**Next:** the **[iPhone and iPad user guide](GUIDE-IPHONE.md)**.

---

## Updating OpenFlow

1. In OpenFlow, open **Settings** and scroll to **About**.
2. Tap **Check for updates**. OpenFlow asks GitHub whether a newer release exists.
3. If there is one, tap **Open download page** and download `OpenFlow-iOS-unsigned.ipa`.
4. Install it the same way as the first time. Installing over the old app keeps your settings.

With a free Apple ID, reinstalling also restarts the 7 days.

## Installation problems

| What you see | What to do |
|---|---|
| The app won't open: "Untrusted Developer" | **Settings → General → VPN & Device Management →** your Apple ID **→ Trust** |
| The app won't open and Developer Mode is off | **Settings → Privacy & Security → Developer Mode → On** |
| The OpenFlow keyboard isn't listed | Close Settings completely and open it again. With Option A, check **Remove app extensions** was off. Otherwise use Option B |
| The keyboard says "Turn on Allow Full Access" | **Settings → General → Keyboard → Keyboards → OpenFlow → Allow Full Access** |
| The app stops opening after a week | Free Apple ID limit. Install it again the same way |

Problems while using the app are covered in the [user guide](GUIDE-IPHONE.md#when-something-goes-wrong).

## Uninstall

Delete the OpenFlow app from the Home Screen. If the keyboard is still listed, remove it under **Settings → General → Keyboard → Keyboards**.
