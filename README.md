<div align="center">

<img src="docs/icon.svg" width="112" height="112" alt="Contacts icon">

# Contacts for Android

**Contacts. Now on Android.**<br>
Everyone you know in the calm, familiar layout of the iPhone Contacts app: My Card at the top, an A–Z index you can slide along, and big round cards with Call, Message and Mail. Calls go straight to your Phone app and texts to Messages.

[![Latest release](https://img.shields.io/github/v/release/shatheitguy/contacts-android?style=for-the-badge&label=Download&color=0a84ff)](https://github.com/shatheitguy/contacts-android/releases/latest)
[![Website](https://img.shields.io/badge/Website-visit-5e5ce6?style=for-the-badge)](https://shatheitguy.github.io/contacts-android/)
[![Android 10+](https://img.shields.io/badge/Android-10%2B-34A853?style=for-the-badge&logo=android&logoColor=white)](#-install)

![Kotlin](https://img.shields.io/badge/Kotlin-2.0-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?logo=jetpackcompose&logoColor=white)
![No ads](https://img.shields.io/badge/ads-none-lightgrey)

[Features](#-features) · [Install](#-install) · [Build](#%EF%B8%8F-build-from-source) · [Author](#-author)

</div>

---

## ✨ Features

### 👥 Your contacts
- One list, A–Z, with **My Card** at the top
- The whole alphabet down the side: touch or slide along it to jump, with a big letter beside your finger
- Search by name or number
- Show all contacts, or just one account (Google, the phone, a Nextcloud address book)
- Select several to share them as one file or delete them together

### 🪪 Contact cards
- Big photo or initials, with **call**, **message** and **mail** buttons
- Every number, email, address and birthday; tap to use, long-press to copy
- Add to Favorites (they show in Phone), Share Contact, Block this Caller, Delete Contact

### ✏️ Editing
- Name, company, numbers, emails, addresses and birthday, each with its label (mobile, home, work…)
- Choose which account a new contact is saved to
- Other apps' "Add to contacts" and "View contact" open here

### 🤝 Works with Phone and Messages
- **Call** goes to your default phone app ([Phone](https://github.com/shatheitguy/phone-android) or any other), which handles the call
- **Message** opens the conversation in [Messages](https://github.com/shatheitguy/messages-android) (or your texting app)
- It's all the phone's own contacts, so a change here shows in Phone, Messages and every other app at once

### 🔒 And the rest
- App Lock with your fingerprint, face or PIN
- Nextcloud contacts through DAVx5
- Light and dark, in your phone's accent colour
- Updates built in

## 🔒 Privacy

No accounts, no ads, no analytics. Your contacts stay in your phone's own address book. Contacts only uses the internet to check GitHub for new versions.

## 📥 Install

1. **Download**: Get `Contacts.apk` from the [latest release](https://github.com/shatheitguy/contacts-android/releases/latest).
2. **Install**: Open the file on your phone. If Android asks, allow installing from this source.
3. **Open Contacts** and allow access to your contacts.

> Requires **Android 10 or newer**.

## 🛠️ Build from source

```powershell
git clone https://github.com/shatheitguy/contacts-android.git
cd contacts-android
./gradlew assembleRelease
```

The APK is in `app/build/outputs/apk/release/`.

## 👤 Author

Made by **Sharqan Ahamed** ([@shatheitguy](https://github.com/shatheitguy)), the designer and developer of Contacts, Phone, Messages, Files, Photos and Dot Land.

Independent project, not affiliated with Apple or Google.
