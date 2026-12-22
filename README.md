# 🌐 Language Selector Neo

**Change the language of individual Android apps without changing your whole system language.**

Language Selector Neo is useful on Android 13+ ROMs that still include Android's per-app language service, but do not provide a complete settings UI for it.

> Forked from [VegaBobo/Language-Selector](https://github.com/VegaBobo/Language-Selector), with a focus on speed, clarity, Traditional Chinese support, and safer automated dependency maintenance.
> 
> All code changes in this fork were vibe-coded with Codex.

<div align="center">
  <img src="src/preview_1.jpg" alt="Language Selector Neo app list" width="220" />
  <img src="src/preview_2.jpg" alt="Language Selector Neo language picker" width="220" />
</div>

## ✨ Highlights

| Area | What Neo improves |
| --- | --- |
| 🚀 Speed | Shows the basic app list first, then scans language status in the background. |
| 🔎 Search | A floating bottom search bar follows the keyboard and filters the app list in place. Enter submits the query instead of adding a new line. |
| 🏷️ App status | Marks apps as `User`, `System`, or `Modified`. |
| 📌 Pinned languages | Long-press favorite languages to keep them at the top and reuse them in the QS tile. |
| 🧩 System apps | Show or hide system apps with a remembered toggle. |
| 🌏 Localization | Adds Traditional Chinese support. |
| 🔐 Maintenance | Uses Dependabot and GitHub Actions to keep dependencies and releases moving. |

## 🧰 What It Does

- Change the language of a specific app without changing the whole system language.
- Reset an app back to the system default language.
- Keep modified apps easy to find.
- Search without covering the app list or switching to a separate full-screen view.
- Use a Quick Settings tile to cycle the current foreground app through pinned languages.

## ✅ Requirements

- Android 13 or newer.
- Shizuku installed, running, and granted to this app.
- Root may also be used on supported devices, but Shizuku is the normal recommended path.

Android 12 and older are not supported because the per-app language APIs this app uses were introduced with Android 13.

## 📦 Download

Get the latest APK from the [GitHub Releases](https://github.com/ezn24/Language-Selector/releases) page.

## 🚦 Quick Start

1. Install and start Shizuku.
2. Install Language Selector Neo.
3. Open the app and grant the Shizuku permission when prompted.
4. Select an app from the list.
5. Choose a language, or select system default to reset it.

> Language Selector Neo does **not** translate apps. It only asks Android to launch the selected app with a chosen locale. If the app does not include that language, it may keep showing its original language.

## Settings and backups

The App tab keeps search and filters with the list. Open Settings to check the language service,
authorize Shizuku, or export per-app language overrides to a JSON document. Restore previews
the number of installed and missing apps before applying anything. Apps omitted from the file
are not reset. Backups contain package names and language tags, not app data.

Enable automatic backup and choose a folder in the Android document picker. Neo creates a new
dated file when opened with a working language service, at most once per 24 hours. It does not
run while the app is closed. An incomplete scan does not replace an earlier backup.

## Building

Install JDK 21 and Android SDK Platform 37. Set `ANDROID_HOME` to the SDK directory (or configure
`sdk.dir` in `local.properties`). On Windows run `.\gradlew.bat assembleDebug`; on Linux/macOS run
`./gradlew assembleDebug`. The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## ⚡ Quick Settings Tile

Pin one or more languages in the language picker, then add the Language Selector Neo tile from Android Quick Settings.

The tile cycles the current foreground app through your pinned languages. It does not change system apps, and it will be unavailable until at least one language is pinned.

## 📄 License

This fork follows the upstream project's license. See [LICENSE](LICENSE).
