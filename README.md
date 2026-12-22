<p align="center">
  <img src="app/src/main/ic_launcher-playstore.png" width="120" alt="Language Selector Neo icon">
</p>

<h1 align="center">Language Selector Neo</h1>

<p align="center">
  Set the language of each app on Android 13+, without changing the system language.
</p>

<p align="center">
  <a href="https://github.com/ezn24/Language-Selector-Neo/releases/latest"><img src="https://img.shields.io/github/v/release/ezn24/Language-Selector-Neo?label=release" alt="Latest release"></a>
  <img src="https://img.shields.io/badge/Android-13%2B-3DDC84?logo=android&logoColor=white" alt="Android 13+">
  <img src="https://img.shields.io/badge/needs-Shizuku%20%2F%20Root-555" alt="Needs Shizuku or root">
</p>

---

Language Selector Neo gives ROMs that ship Android's per-app language service, but no full settings screen for it, a fast and tidy way to pick a language for any installed app. Search the list, pin the languages you use, reset an app to the system default, and back everything up to a JSON file. Needs [Shizuku](https://shizuku.rikka.app/) or root.

It is a fork of [VegaBobo/Language-Selector](https://github.com/VegaBobo/Language-Selector), reworked for speed, a cleaner UI, Traditional Chinese and automated dependency upkeep.

> **Not a translator**: Neo only asks Android to launch an app with the locale you pick. If the app has no translation for it, the app keeps its original language.

## Screenshots

<table align="center">
  <tr>
    <td align="center"><img src="src/screenshot-apps.jpg" width="180" alt="App list"></td>
    <td align="center"><img src="src/screenshot-picker.jpg" width="180" alt="Language picker"></td>
    <td align="center"><img src="src/screenshot-settings.jpg" width="180" alt="Settings"></td>
  </tr>
  <tr>
    <td align="center"><sub>App list: search, status tags, floating glass bar</sub></td>
    <td align="center"><sub>Language picker: current language checked, pinned on top</sub></td>
    <td align="center"><sub>Settings: theme, Shizuku status, backup and restore</sub></td>
  </tr>
</table>

<p align="center"><sub>Light mode shown. The theme follows the system, or can be set to light, dark or pure black, with dynamic colour on Android 12+.</sub></p>

## Features

- **Per-app language**: pick any locale for any installed app, or *System default* to reset it. System apps can be shown or hidden, and the choice is remembered.
- **Fast list**: the app list shows first, language status is scanned in the background. Apps are tagged `System` or `Modified`.
- **Search**: a floating button opens a search bar that follows the keyboard and filters in place; the list is never covered by a separate screen.
- **Pinned languages**: long-press a language to pin it to the top. Pinned languages drive the Quick Settings tile, which cycles the foreground app through them.
- **Backup and restore**: export every app's language to a JSON file. A restore shows how many apps are installed or missing before it applies anything, and apps not in the file are left alone.
- **Automatic backup**: pick a folder and Neo writes a dated file when it is opened with a working language service, at most once per 24 hours. An incomplete scan never replaces an earlier backup.
- **Design**: connected cards, a floating glass navigation bar, shared-axis page transitions, light / dark / pure-black and dynamic colour.
- **Languages**: English, 繁體中文, 简体中文, 日本語 and Português (Brasil).

## Requirements

- An Android 13+ phone. Older versions lack the per-app language APIs.
- [Shizuku](https://shizuku.rikka.app/) installed, running and granted to the app. Root also works on supported devices, but Shizuku is the recommended path.

## How to use

1. Install Neo from the [latest release](https://github.com/ezn24/Language-Selector-Neo/releases/latest).
2. Start Shizuku, open Neo and grant the permission when asked.
3. Tap an app, then choose a language, or *System default* to reset it.
4. Optional: long-press a language to pin it, then add the **Language Selector Neo** tile to Quick Settings. The tile does not touch system apps and stays unavailable until a language is pinned.

## Build

Needs JDK 21 and Android SDK Platform 37, with `ANDROID_HOME` set or `sdk.dir` in `local.properties`.

```powershell
.\gradlew.bat assembleDebug      # Windows
```

```bash
./gradlew assembleDebug          # Linux / macOS
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Pushing to `main` makes GitHub Actions build, sign and publish a release.

## Credits

All code changes in this fork were vibe-coded with Codex and Claude Code. The interface follows [DroidCar](https://github.com/ezn24/DroidCar)'s design, which is itself based on [Morphe Manager](https://github.com/MorpheApp/morphe-manager). Licensed like the upstream project, see [LICENSE](LICENSE).
