<h1 align="center"><img src=".github/assets/header.svg" width="100%" alt="DebtNote: Money lent and borrowed, kept private" /></h1>

**A calm, offline-first, encrypted personal ledger for money you've borrowed and money you've lent.**

[![Android CI](https://github.com/rahilanw4r/debtnote/actions/workflows/android.yml/badge.svg)](https://github.com/rahilanw4r/debtnote/actions/workflows/android.yml)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![Offline Only](https://img.shields.io/badge/Network-Zero%20Permissions-blue.svg)
![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-lightgrey.svg)

No accounts. No cloud sync. No analytics. No internet permission. Everything stays encrypted on your phone.

---

## Start here

**Use it**

1. Download the APK from the [latest release](https://github.com/rahilanw4r/debtnote/releases/latest).
2. Open it and allow installs from your browser if Android asks.
3. Add a person and record what was lent or borrowed.

**Get the code**

```bash
git clone https://github.com/rahilanw4r/debtnote.git
cd debtnote
./gradlew assembleDebug   # on Windows: gradlew.bat assembleDebug
```

## Download

Get the latest signed APK from [**GitHub Releases**](https://github.com/rahilanw4r/debtnote/releases/latest).

---

## Features

- **Two Clear Ledgers**
  - **Money Borrowed**: Track loans from apps, banks, friends, or family with principal, total due, charges, due dates, and notes.
  - **Money Lent**: Keep track of money others owe you, partial repayments, and expected return dates.
- **At-a-Glance Dashboard**
  - Instant summary of **You owe**, **You're owed**, **Net position**, overdue count, and upcoming repayments (7 or 30 days).
  - One-tap privacy toggle to mask dashboard amounts.
- **Payments & Receipt Screenshots**
  - Record partial or full payments, edit/delete entries, and view complete payment history.
  - Attach payment proof screenshots/photos, or **generate, save, and share** crisp PNG payment receipts directly from any payment.
- **Calendar & Local Reminders**
  - **Month** grid, grouped **Timeline** (*Overdue · Today · This week · Later*), and customizable **Schedule** tab.
  - Local `AlarmManager` notifications (with reboot/time-change rescheduling, overdue nudges, and lock-screen privacy).
- **Privacy & Security First**
  - **Zero network permissions** (`INTERNET` and `ACCESS_NETWORK_STATE` are explicitly stripped and verified in CI).
  - **SQLCipher** encrypted database with keys wrapped in **Android Keystore**.
  - Optional **Biometric / Device Credential App Lock** and `FLAG_SECURE` screenshot/recents protection.
  - One-tap **encrypted local backup & restore** (`.debtnote` AES-256-GCM file).
- **AMOLED Dark Mode**
  - Instant switching between **System default**, **Light** (warm paper), and **Dark** (true `#000000` AMOLED black).

---

## Build from Source

**Requirements:** JDK 17+, Android SDK (API 36), Gradle 8.13+

```bash
git clone https://github.com/rahilanw4r/debtnote.git
cd debtnote
gradle assembleDebug            # Build debug APK
gradle test                     # Run unit tests
gradle verifyNoNetworkPermissions
```

---

## Privacy

DebtNote collects **no** personal data, telemetry, or crash reports and never connects to the internet. See [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for the full plain-language privacy policy.

---

## Community & Support

- **Announcements & Changelogs:** [t.me/BootScreenLabs](https://t.me/BootScreenLabs)
- **Community & Feedback:** [t.me/BootScreenLabsChat](https://t.me/BootScreenLabsChat)
- **Contact Developer:** [t.me/RahilAnw4r](https://t.me/RahilAnw4r)
- **Support Development:** [buymeacoffee.com/rahilanwar](https://buymeacoffee.com/rahilanwar)

---

## License

MIT License — see [LICENSE](LICENSE).  
Made with care by **Rahil Anwar · BootScreen Labs**.

<p align="center"><img src=".github/assets/footer.svg" width="100%" alt="Made by Rahil Anwar" /></p>
