# Maildrop

**Privacy-first Android app for instant disposable temporary emails, smart Gmail `+tag` & dot aliases, automatic OTP extraction, and HTML tracker blocking — built with Kotlin, Jetpack Compose, and Material 3.**

---

## Screenshots

<p align="center">
  <img src="https://raw.githubusercontent.com/Yogeshkh-debug/Maildrop/main/store-assets/orion_mockup_inbox.jpg" width="22%" alt="Instant Temp Mail Inbox" />
  <img src="https://raw.githubusercontent.com/Yogeshkh-debug/Maildrop/main/store-assets/orion_mockup_shield.jpg" width="22%" alt="Built-in Tracker Shield" />
  <img src="https://raw.githubusercontent.com/Yogeshkh-debug/Maildrop/main/store-assets/orion_mockup_aliases.jpg" width="22%" alt="Unlimited Gmail Aliases" />
  <img src="https://raw.githubusercontent.com/Yogeshkh-debug/Maildrop/main/store-assets/orion_mockup_vault.jpg" width="22%" alt="Save Every Drop" />
</p>

---

## Features

- **5 Free Keyless Disposable Email Backends**
  - Connects automatically to **Mail.tm**, **Mail.gw**, **Temp-Mail.io**, **MeowMail**, and **Guerrilla Mail** with **zero API keys required**.
  - Supports multiple domain endings (`.com`, `.la`, `.site`, `.space`, `.website`, and more).
  - Generate an instant **Random Temp Mail** in one tap, or step through a **Custom Username** wizard (choose username & domain → retention timer → website purpose → slide to create).
- **Gmail Aliases Generator (`+Tag` & `Dot` Variants)**
  - Two-step workflow (**Enter Gmail → Continue → Choose `+Tag` or `Dot` → Slide to add**) for creating trackable, site-specific Gmail aliases entirely on-device.
  - Built-in saved alias manager with search, favorites, notes, and QR sharing.
- **Automatic OTP Detection & Notifications**
  - Automatically detects one-time verification codes from incoming messages with one-tap copy directly in the inbox or from background notifications.
- **Tracker Shield**
  - Strips spy pixels, remote tracking images, and scripts when viewing HTML emails.
- **Local-First Privacy**
  - Saved addresses, cached emails, and Gmail aliases stay privately on your device using Room & DataStore.
- **Cupertino Light / OLED Dark Design**
  - Adaptive layouts across phones, foldables, and tablets with monochrome splash launch, skeleton loading states, floating pill navigation, and slide-to-confirm interactions.

---

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose, Material 3, Navigation Compose
- **Networking:** Retrofit, OkHttp, Moshi
- **Local Storage:** Room Database, Jetpack DataStore
- **Background Sync:** WorkManager
- **QR & Images:** ZXing Core, Coil

---

## Getting the APK

### Option 1: GitHub Releases / Actions (Automatic)
Pushing to `main` (or triggering **Build Maildrop APK** under the **Actions** tab) automatically builds the APK and:
1. Attaches `Maildrop-v1.0.apk` to the **Releases** page (ready to install or link with **Orion Store**).
2. Uploads the build under **Actions → Artifacts → `Maildrop-debug-apk`**.

### Option 2: Build Locally
```bash
git clone <your-repo-url>
cd maildrop-android
./gradlew assembleDebug
```
The compiled APK will be generated at:
`app/build/outputs/apk/debug/app-debug.apk`

---

## License

Open-source Android privacy utility. Built with free public disposable mail APIs.
