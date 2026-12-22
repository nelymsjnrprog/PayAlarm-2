# PayAlarm

Offline-first Android worker payment reminder and alarm application built with Kotlin, Jetpack Compose, Room (SQLite), native Android `AlarmManager`, and local notifications.

[![DOWNLOAD PAYALARM FOR ANDROID](https://img.shields.io/badge/DOWNLOAD_PAYALARM_FOR_ANDROID-16A34A?style=for-the-badge&logo=android&logoColor=white)](https://github.com/USERNAME/REPOSITORY/releases/latest/download/PayAlarm.apk)

> **Direct Latest APK Link:**
> `https://github.com/USERNAME/REPOSITORY/releases/latest/download/PayAlarm.apk`
>
> **Important:** After pushing this repository to GitHub, replace `USERNAME` and `REPOSITORY` above with your real GitHub username and repository name. The link will point directly to the latest `PayAlarm.apk` published by GitHub Actions.

---

## Privacy & Offline Architecture

- **100% offline:** No Firebase, no Supabase, no backend server, no analytics, and no `INTERNET` permission declared.
- **Device-only storage:** Unlimited workers, payment schedules, and alarm registrations are stored locally in Room SQLite (`payalarm_local.db`), and preferences are stored in local Jetpack DataStore.
- **Native Android alarms:** Uses `AlarmManager` with exact/inexact fallback and `BootCompletedReceiver` to recover active alarms after device restart, app update, or time/timezone changes.

---

## Android Installation Instructions

1. Tap **[DOWNLOAD PAYALARM FOR ANDROID](https://github.com/USERNAME/REPOSITORY/releases/latest/download/PayAlarm.apk)** on your Android phone to download `PayAlarm.apk` (or download it from the **Releases** page of this repository).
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

### One-Time Activation on GitHub

1. After pushing this project to GitHub, open **`ci/build-release-apk.yml`** and copy its contents.
2. In your GitHub repo, click **Add file → Create new file**.
3. Name the new file **`.github/workflows/build-release-apk.yml`**, paste the contents, and click **Commit changes**.

Once committed, GitHub Actions automatically:

1. Runs on every push to `main`, every version tag (`v*`), or manual **workflow_dispatch** trigger.
2. Compiles the real native Android **Release APK** using `./gradlew :app:assembleRelease`.
3. Renames the output to `dist/PayAlarm.apk` so the download filename is always `PayAlarm.apk`.
4. Verifies the file is a non-empty, valid Android APK containing `AndroidManifest.xml`, DEX bytecode, and a valid signature (using `apksigner`).
5. Uploads `PayAlarm.apk` as a workflow artifact and publishes a **GitHub Release** (e.g., `v1.0.0`) marked as **Latest**.

### Recommended: Persistent Release Signing via GitHub Secrets

Never commit `.jks` / `.keystore` files or passwords to this repository. To ensure every GitHub Release is signed with the same key (enabling smooth in-place Android updates):

1. Generate a release keystore locally (alias must be `upload` to match `app/build.gradle.kts`):
   ```bash
   keytool -genkeypair -v \
     -keystore my-upload-key.jks \
     -alias upload \
     -keyalg RSA \
     -keysize 2048 \
     -validity 10000
   ```
2. Base64-encode the keystore:
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
3. In your GitHub repository, open **Settings → Secrets and variables → Actions** and add:
   - `ANDROID_KEYSTORE_BASE64` — the base64 string from step 2
   - `STORE_PASSWORD` — your keystore password
   - `KEY_PASSWORD` — your key password (alias `upload`)
4. Keep a secure offline backup of `my-upload-key.jks` and delete temporary copies from public machines.

If these secrets are not yet configured, the workflow still builds and publishes a valid, signed, installable `PayAlarm.apk` using a temporary CI keystore and prints a warning reminder in the workflow log.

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
