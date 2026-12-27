<div align="center">

<img src="app/src/main/res/drawable-nodpi/holerord_logo.png" width="72" height="72" alt="HoleRord Logo" />

# HoleRord

**A focused, WebView-free mailbox for round & square Android smartwatches**

面向通用 Android 智能手表的纯粹邮箱客户端（基于 Wear Compose Material 3 Expressive，不限 Wear OS）

[![Latest Release](https://img.shields.io/github/v/release/xiaoxlh/HoleRord?style=flat-square&color=FF5757)](https://github.com/xiaoxlh/HoleRord/releases/latest)
[![CI](https://img.shields.io/github/actions/workflow/status/xiaoxlh/HoleRord/android.yml?branch=main&style=flat-square&label=CI)](https://github.com/xiaoxlh/HoleRord/actions)
![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B%20(API%2026)-3DDC84?style=flat-square&logo=android&logoColor=white)
![APK Size](https://img.shields.io/badge/APK-~2.1%20MB-1E1E22?style=flat-square)
![No WebView](https://img.shields.io/badge/No%20WebView-No%20GMS-66D19E?style=flat-square)
[![License](https://img.shields.io/github/license/xiaoxlh/HoleRord?style=flat-square&color=66D19E)](LICENSE)

[**Download Latest APK**](https://github.com/xiaoxlh/HoleRord/releases/latest) &nbsp;|&nbsp; [Privacy](PRIVACY.md) &nbsp;|&nbsp; [Build](#build--本地构建)

</div>

## Screenshots / 界面预览

![Round Watch Golden Showcase](docs/goldens/golden_showcase_round.png)

![Square Watch Golden Showcase](docs/goldens/golden_showcase_square.png)

## Highlights / 核心特性

| Area | Details |
|---|---|
| **Round & Square Adaptive UI** | Pure OLED `#000000` canvas built on Wear Compose Material 3 Expressive (`1.7.2`). Round watches get curved `TimeText`, `ScrollIndicator`, edge card scaling (`SurfaceTransformation`), and `EdgeButton`. Square watches switch automatically to flat cards and a slim straight scrollbar |
| **No Wear OS / GMS / WebView** | Runs on Android 8.0+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`), including non-Wear OS Chinese smartwatches via [`cnwearoverlay`](https://github.com/Star-ZER0/cnwearoverlay). Includes a pure-Compose HTML email renderer with zero `WebView` dependency |
| **Mail Providers & Auth** | Built-in presets for **QQ, 163, 126, Gmail, Outlook / Hotmail, iCloud, Yahoo, Fastmail**, plus custom IMAP/SMTP. Supports **NetEase 163/126 RFC 2971 `IMAP ID`** handshake and **Outlook / Microsoft 365 OAuth 2.0** via Device Code flow with a local **QR code** (ZXing Core) |
| **Full Mailbox Experience** | Multi-account, anchored folder dropdown, pagination, local & server search, drafts, background sync (`JobScheduler`), dynamic-accent notifications, offline SQLite cache, image attachment zoom preview, and save to `Downloads/HoleRord/` |
| **Compose & Attachments** | Watch-friendly `Plain \| Rich` composer with live preview; attach files up to 25 MB via System or built-in Media & File pickers |
| **Security & Customization** | Credentials encrypted with Android Keystore (`AES/GCM/NoPadding` 256-bit). Customizable accent color (default `#FF5757`, 6 presets, custom HEX, Android 12+ Material You), instant **English / 简体中文** switching, and built-in Demo Inbox |

## More Details / 更多细节

- **4-Step Starter Onboarding**: Bilingual brand splash, Quick Guide (with language toggle), User Agreement & Privacy Policy, and Ready screen (auto-removes demo mailbox when your first real account is added)
- **Single-Handshake Sync**: Reads `BODY` + `\Seen` in one IMAP session, prefetches unread snippets via `BODY.PEEK`, supports **Load Older Mail**, **Mark All Read**, and **Back to Top**
- **Storage Manager & Safer Links**: Local cache usage & cleanup under `Settings -> Storage`, balanced Spam notes, and external link domain confirmation
- **Lightweight Release**: R8 minification and resource shrinking produce a **~2.1 MB** APK

## Build / 本地构建

1. Install **JDK 17** and Android SDK (**Platform 37**, Build-Tools `37.0.0`)
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir` (optionally set `OUTLOOK_OAUTH_CLIENT_ID` and release keystore properties)
3. Build and run unit tests:

```powershell
# Windows PowerShell (set JAVA_HOME to your JDK 17 directory if not set globally)
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease

# Verify or update Roborazzi golden screenshots (21 round + 21 square screens)
.\gradlew.bat :app:verifyRoborazziDebug
.\gradlew.bat :app:recordRoborazziDebug
```

## Privacy / 隐私声明

See [PRIVACY.md](PRIVACY.md).

## License / 开源协议

Licensed under the [Apache License 2.0](LICENSE).
