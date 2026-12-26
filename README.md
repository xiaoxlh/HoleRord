# HoleRord

面向通用 Android 智能手表的纯粹邮箱客户端（基于 **Wear Compose Material 3 Expressive 1.7.2**，**不限 Wear OS**）。

A focused, zero-bloat mailbox client for general Android smartwatches — built with **Wear Compose Material 3 Expressive (1.7.2)** and designed to run **beyond Wear OS**.

## Features / 功能特性

- **Round & Square Adaptive UI / 圆屏与方屏自适应**：
  - Round screens use WearM3 Expressive `TimeText`, curved `ScrollIndicator`, edge card scaling (`SurfaceTransformation`), and `EdgeButton`.
  - Square/rectangular screens automatically switch to flat cards (no circular edge shrinking), a slim straight vertical scrollbar, hidden duplicate `TimeText`, and compact margins.
- **No Wear OS / No GMS / No WebView Required / 无需 Wear OS、GMS 与 WebView**：
  - Compatible with Android 8.0+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`), including non-Wear OS Chinese smartwatches via [`cnwearoverlay`](https://github.com/Star-ZER0/cnwearoverlay).
  - Pure-Compose HTML email renderer with zero dependency on `android.webkit.WebView`.
- **Full Mailbox Core / 完整邮箱体验**：
  - Built-in presets (QQ, 163, 126, Gmail, Outlook / Hotmail, iCloud, Yahoo, Fastmail) + personal custom IMAP/SMTP.
  - **Outlook / Microsoft 365 OAuth 2.0 (`XOAUTH2`)** via RFC 8628 Device Code flow (no watch browser needed).
  - **Gmail** uses App Passwords by default in release builds.
  - Multi-account, folders, drafts, search (local & server), background sync (`JobScheduler`), notifications, and offline SQLite cache.
- **Security & Customization / 安全与个性化**：
  - Credentials encrypted with Android Keystore (`AES/GCM/NoPadding` 256-bit).
  - Pure OLED dark mode (`#000000`) with customizable accent colors (default `#FF5757`, 6 presets, custom `#RRGGBB`, and **Material You** wallpaper dynamic color on Android 12+).
  - Instant bilingual UI (**English / 简体中文**), plus a built-in Demo Inbox.
  - Dedicated About & Open Source Notices screens.

## Build / 本地构建

1. Install **JDK 17** and Android SDK (**Platform 37**, Build-Tools 37.0.0).
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir` (optionally set `OUTLOOK_OAUTH_CLIENT_ID`).
3. Build and run unit tests:

```powershell
# Windows PowerShell (set JAVA_HOME to your JDK 17 directory if not set globally)
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

Release builds enable R8 minification and resource shrinking (`~1.7 MB` unsigned APK).

## Privacy / 隐私声明

See [PRIVACY.md](PRIVACY.md).

## License / 开源协议

Licensed under the [Apache License 2.0](LICENSE).
