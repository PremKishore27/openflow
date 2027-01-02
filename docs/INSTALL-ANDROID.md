# Install OpenFlow on Android

Step by step, from download to your first dictation. About 5 minutes, plus the optional model download.

After installing, read the **[Android user guide](GUIDE-ANDROID.md)**. Using an iPhone or iPad? Go to [Install on iPhone](INSTALL-IPHONE.md).

## Before you start

- An Android phone or tablet with **Android 8.0 or newer**.
- Internet for the download. **Wi-Fi** if you also download a speech model (160 to 661 MB).
- These pages describe **OpenFlow 0.16 or newer**. You can check your version under **Settings → About** in the app.

Menu names differ a little between phone makers (Samsung, Pixel, Xiaomi and others).

---

## Step 1: Download the app

1. On your phone, open this link in **Chrome**:
   **https://github.com/PremKishore27/openflow/releases/latest/download/OpenFlow-Android.apk**
2. If Chrome warns about the file, tap **Download anyway**.
3. When the download finishes, tap **Open**. You can also find `OpenFlow-Android.apk` in your **Downloads** folder.

## Step 2: Allow installing from Chrome (one time only)

Android asks for this before it installs any app from outside the Play Store.

1. On the prompt, tap **Settings**. (Or go to **Settings → Apps → Special app access → Install unknown apps**.)
2. Choose **Chrome**, or **Files** if you opened the download there.
3. Switch on **Allow from this source**.
4. Go back and open the downloaded file again.

## Step 3: Install

1. Tap **Install**.
2. If **Play Protect** says the app is unrecognised or unsafe, tap **More details**, then **Install anyway**. It does this for apps that don't come from the Play Store.
3. Tap **Open**.

**You should see:** a screen called **Set up OpenFlow** with four steps and a fifth, the speech model.

## Step 4: Set up OpenFlow (four steps in this order, then the model)

Each step opens the right Android screen. Come back to OpenFlow after each one. The next step to do is yellow, and finished steps show a green check.

### 4.1 Allow the microphone
1. Tap **Allow the microphone**.
2. Choose **While using the app** (or **Allow**).

### 4.2 Open Accessibility
1. Tap **Open Accessibility**.
2. Under **Installed apps** (or **Downloaded apps**), tap **OpenFlow**.
3. Android says it is a **restricted setting**, or the switch is greyed out. **This is expected.** Go back to OpenFlow.

If Android lets you switch it on straight away, do that and skip 4.3.

### 4.3 Allow restricted settings
1. Tap **Allow restricted settings**. This opens **App info** for OpenFlow.
2. Tap **⋮** (three dots) in the top corner.
3. Tap **Allow restricted settings** and confirm with your PIN, pattern or fingerprint.

No such entry in the **⋮** menu? Go back to 4.2 and tap **OpenFlow** once more. Android shows the entry only after it has blocked the switch once. If you still can't find it, search your phone's Settings for **restricted**.

### 4.4 Turn on OpenFlow
1. Tap **Turn on OpenFlow**, then tap **OpenFlow** under **Installed apps**.
2. Switch on **Use OpenFlow** and tap **Allow**.
3. Press back until you are in OpenFlow again.

**You should see:** green checks on steps 1 to 4, and a **Download the speech model** button at the bottom.

OpenFlow uses accessibility only to show its bubble and to type your words into the box you are in. It skips password boxes.

## Step 5: Download the speech model

1. Connect to **Wi-Fi**.
2. Tap **Download the speech model (375 MB)** at the bottom of the setup screen.
3. Tap **Carry on while it downloads**, or wait until the button says **Done: start using OpenFlow**.

**You should see:** the Home tab saying **Ready**, and **Speech: Whisper Small, on this phone** once the download ends.

If the download stops, open OpenFlow again: setup offers to carry on with it.

You can also tap **Skip: use the phone's recognizer**. Without a model, OpenFlow uses your phone's built-in speech recognizer. That is less accurate, and it **usually sends your voice to Google**. A model is free, works offline and keeps your voice on the phone.

### Choose another model (optional)

1. In OpenFlow, open the **Settings** tab. The first card is **Speech**.
2. Choose one model:

   | Model | Size | Choose it if |
   |---|---|---|
   | **Whisper Small** | 375 MB | You want good accuracy on most phones. Start here. |
   | **Whisper Base** | 160 MB | Your phone is older or dictation feels slow. |
   | **Parakeet TDT 0.6B** | 661 MB | Your phone has about 6 GB of memory or more. Fast and very accurate. |

   All three understand **English only**.
3. Connect to **Wi-Fi**, then tap **Download …**. You can leave the screen while it downloads.
4. Wait for **Downloaded**.

**You should see:** Home naming your model under **Speech**.

If you want your voice never to go to Google, you can also switch off **Allow Google's online recognizer** on the same card.

## Step 6: Check that it works

1. On the Home tab, tap the **Try it here** box. (Or open any notes app and tap into a note.)
2. The keyboard opens, and the round **OpenFlow bubble** appears just above it.
3. Tap the bubble, say "hello comma this is my first test full stop", then tap the yellow **done** button.

**You should see:** "Hello, this is my first test." typed in the box. The speech model can mishear a word; that is normal.

Next: **[Android user guide](GUIDE-ANDROID.md)**.

---

## Updating OpenFlow

1. In OpenFlow, open **Settings** and scroll to **About**.
2. Tap **Check for updates**. OpenFlow asks GitHub whether a newer release exists.
3. If there is one, tap **Download**, open the downloaded file and tap **Install**.

It installs over the old version and keeps your settings and speech model.

**One exception:** versions older than 0.11 were signed with a temporary key. Uninstall them first, then install the new one. Your settings and model are removed, so download the model again.

## Check your download (optional)

Releases are signed with one permanent key. Run this on a computer with the Android build tools:

```bash
apksigner verify --print-certs OpenFlow-Android.apk
```

The certificate SHA-256 should be `12:FC:F9:4B:20:B8:A9:13:83:98:B1:66:B3:7B:71:BD:D8:D2:49:7D:5E:A4:45:CC:84:2E:8E:F9:B2:37:A7:26`.

## Installation problems

| What you see | What to do |
|---|---|
| "App not installed" | If your old version is older than 0.11, uninstall it first. Otherwise check you have free storage and download the file again. |
| OpenFlow is greyed out or says **Restricted setting** | Do step 4.3, then 4.4. |
| No **Allow restricted settings** in the ⋮ menu | Try 4.2 once more, go back, then open the ⋮ menu again. |
| The model download fails | Stay on Wi-Fi, free some storage, and tap **Download** again. |
| The bubble never appears | Home should say **Ready**. If it offers **Finish setup** or **Show it again**, tap it. |

Problems while using the app are covered in the [user guide](GUIDE-ANDROID.md#when-something-goes-wrong).

## Uninstall

Open your phone's **Settings → Apps → OpenFlow → Uninstall**. This removes the app, its settings, history and speech models.
