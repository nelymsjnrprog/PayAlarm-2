# PayAlarm

Offline-first Android worker payment reminder and alarm application built with Kotlin, Jetpack Compose, Room (SQLite), native Android `AlarmManager`, and local notifications.

[![DOWNLOAD PAYALARM FOR ANDROID](https://img.shields.io/badge/DOWNLOAD_PAYALARM_FOR_ANDROID-16A34A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/nelymsjnrprog/PayAlarm-2/releases/latest/download/PayAlarm.apk)

> **Direct Latest APK Link:**
> `https://github.com/nelymsjnrprog/PayAlarm-2/releases/latest/download/PayAlarm.apk`
>
> **All Releases:** [github.com/nelymsjnrprog/PayAlarm-2/releases](https://github.com/nelymsjnrprog/PayAlarm-2/releases)

---

## Privacy & Offline Architecture

- **Device-only storage:** Unlimited workers, payment schedules, and alarm registrations are stored locally in Room SQLite (`payalarm_local.db`), and preferences are stored in local Jetpack DataStore.
- **Native Android alarms:** Uses `AlarmManager` with exact/inexact fallback and `BootCompletedReceiver` to recover active alarms after device restart, app update, or time/timezone changes.

---

## Android Installation Instructions

1. Tap **[DOWNLOAD PAYALARM FOR ANDROID](https://github.com/nelymsjnrprog/PayAlarm-2/releases/latest/download/PayAlarm.apk)** on your Android phone to download `PayAlarm.apk` (or download it from the **[Releases](https://github.com/nelymsjnrprog/PayAlarm-2/releases)** page of this repository).
2. Open the downloaded **`PayAlarm.apk`** file from your browser downloads or **Files** app.
3. If Android asks for permission to install from this source, tap **Settings**, toggle **Allow from this source** ON, and return to the installer.
4. Tap **Install**, then **Open** PayAlarm.
5. When prompted (or from **Alarms** / **Overview** inside the app):
   - Grant **Notification Permission** (Android 13+) so payment due alerts appear.
   - Allow **Exact Alarm Access** (Android 12+) so reminders trigger on the exact minute.

> **Updating to a newer release:** If you configured persistent signing secrets in GitHub (recommended below), installing a newer `PayAlarm.apk` updates the app in-place and preserves all your local workers and payment history.

---

## Automatic GitHub Releases & APK Builds

The ready-to-use GitHub Actions workflow file is stored at `ci/build-release-apk.yml` (kept outside `.github/workflows/` so initial pushes never hit GitHub's `workflows` permission block).


### Publishing a Specific Version (e.g. `v1.0.0`)

```bash
git tag v1.0.0
git push origin v1.0.0
```

Or run **Actions → Build and Release PayAlarm APK → Run workflow** and enter `v1.0.0`.

---

## Local Development Commands

```bash
# Build a debug APK locally
./gradlew :app:assembleDebug

# Run local unit tests
./gradlew :app:testDebugUnitTest

# Build a release APK (with KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD set)
./gradlew :app:assembleRelease
```
