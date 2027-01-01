<div align="center">

<img src="docs/banner.png" alt="Daybook banner" width="100%"/>

<br>

<img src="docs/icon.svg" width="110" alt="Daybook icon"/>


# 📓 Daybook

**A private, offline diary for Android — crafted with care, kept strictly yours.**

[![Build APK](https://github.com/Rahul-Dahale/Daybook/actions/workflows/build.yml/badge.svg)](https://github.com/Rahul-Dahale/Daybook/actions/workflows/build.yml)
[![Platform](https://img.shields.io/badge/platform-Android%208.0%2B-3DDC84?logo=android&logoColor=white)](#)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?logo=kotlin&logoColor=white)](#)
[![Offline](https://img.shields.io/badge/works-offline-0d9488)](#)
[![License](https://img.shields.io/badge/license-MIT-orange)](LICENSE)

<br/>

[![Download APK](https://img.shields.io/badge/⬇️%20Download%20App-Latest%20Release-0d9488?style=for-the-badge)](https://github.com/Rahul-Dahale/Daybook/releases/latest/download/Daybook.apk)

</div>

---

## ✨ About

**Daybook** is a private, offline diary for Android. Write daily pages with photos, rate your day, keep a to-do list, plan events, and lock everything behind a PIN — **nothing ever leaves your phone**.

Built with **Kotlin** and **Jetpack Compose**, featuring a glass-style interface, 8 theme colors, and seamless light and dark modes.

## 🌟 Features

- **📖 Diary:** A calendar home, paper-style pages with ruled lines, a headline, handwriting text, and up to **4 polaroid-style photos**.
- **⭐ Day Rating:** Rate each day from **1 to 5 stars**, each paired with a thoughtful message.
- **✅ To-do List:** Add tasks with optional reminder times to stay on top of your day.
- **📅 Events:** Track title, date, time, and notes across upcoming and past event lists.
- **🎉 Important Days:** Calendar markers, wish cards and an upcoming list. Moving festivals are listed for 2027.
- **🔔 Notifications:** Reminders post straight to the notification shade with customizable tones for events and tasks.
- **🔐 Privacy & Lock:** Separate accounts, mobile and password login, a **4 to 6 digit PIN lock**, and optional fingerprint unlock.
- **🎨 Appearance:** **8 color themes** that update the whole app, the in-app logo, and the launcher icon — plus light, dark, or system mode, liquid-glass-style surfaces, and smooth animations.
- **🧭 Navigation:** Bottom glass bar, swipe between pages, and a profile hub with **Account**, **Privacy**, **Appearance**, **Notifications**, and **About**.

---

## ⬇️ Download App

Get the latest Android build from the [Releases page](https://github.com/Rahul-Dahale/Daybook/releases/latest) and install the APK on your device (`Android 8.0+`).

---

## 🚀 How to Use

1. **Sign up** with your photo, name, mobile number, date of birth, and password.
2. **Log in** next time with your mobile number and password, then set a quick PIN in *Profile > Privacy*.
3. **Write in your Diary:** Tap a day on the calendar, hit **+**, write your page, and rate the day with stars.
4. **Manage To-dos & Events:** Use the bottom bar or swipe to switch views, and add reminder times for notifications.
5. **Personalize:** Head to *Profile > Appearance* to pick a theme color, light or dark mode, and background.

---

## 🛡️ Privacy

- 🔒 All data stays on your device inside the app's private storage.
- 🚫 No server, no sync, no ads, and no tracking.
- 💾 Uninstalling the app removes local data — remember to keep backups handy.

---

## 🛠️ Tech Stack

- **UI & Language:** Kotlin, Jetpack Compose, Material 3
- **Media & Photos:** Coil for image loading, AndroidX Exif for photo rotation
- **Scheduling:** Android `AlarmManager` for timely reminders
- **Security:** PBKDF2 hashing for passwords and PINs

---

## 🔧 Build with GitHub Actions

Every push to `main` and every pull request builds an APK. Download it from the run's **Artifacts** in the **Actions** tab.

To publish signed releases:

1. Create a key once and keep it safe: `keytool -genkeypair -v -keystore daybook.jks -alias daybook -keyalg RSA -keysize 2048 -validity 10000`
2. In *Settings > Secrets and variables > Actions*, add `KEYSTORE_BASE64` (output of `base64 -w0 daybook.jks`, or `base64 -i daybook.jks` on macOS) and `KEYSTORE_PASSWORD`.
3. Tag and push: `git tag v1.2.0 && git push origin v1.2.0`

---

## 📄 License

Licensed under the [MIT License](LICENSE). The handwriting font *Nothing You Could Do* is used under the SIL Open Font License (see `licenses/`).
