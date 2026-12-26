# HoleRord

**一个「小」邮箱 · A Using-focused Mailbox**

面向通用 Android 智能手表的纯粹邮箱客户端（基于 **Wear Compose Material 3 Expressive 1.7.2**，**不限 Wear OS**）。

A focused, zero-bloat mailbox client for general Android smartwatches — built with **Wear Compose Material 3 Expressive (1.7.2)** and designed to run **beyond Wear OS**.

## Download / 下载安装

Prebuilt signed Release APKs (`~2.1 MB`) are published on [GitHub Releases](https://github.com/xiaoxlh/HoleRord/releases).

## Features / 功能特性

- **Round & Square Adaptive UI / 圆屏与方屏自适应**：
  - Round screens use WearM3 Expressive `TimeText`, curved `ScrollIndicator`, edge card scaling (`SurfaceTransformation`), and `EdgeButton`.
  - Square/rectangular screens automatically switch to flat rounded cards (no circular edge shrinking), a slim straight vertical scrollbar, hidden duplicate `TimeText`, and compact margins.
- **No Wear OS / No GMS / No WebView Required / 无需 Wear OS、GMS 与 WebView**：
  - Compatible with Android 8.0+ (`minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`), including non-Wear OS Chinese smartwatches via [`cnwearoverlay`](https://github.com/Star-ZER0/cnwearoverlay).
  - Pure-Compose HTML email renderer with zero dependency on `android.webkit.WebView`.
- **Full Mailbox Core / 完整邮箱体验**：
  - Built-in presets (QQ, 163, 126, Gmail, Outlook / Hotmail, iCloud, Yahoo, Fastmail) + personal custom IMAP/SMTP.
  - **NetEase 163 / 126 RFC 2971 `IMAP ID`** handshake support (prevents `Unsafe Login` rejection).
  - **Outlook / Microsoft 365 OAuth 2.0 (`XOAUTH2`)** via RFC 8628 Device Code flow with a **local QR code** (powered by ZXing Core — scan directly on your phone).
  - **Gmail** uses App Passwords by default in release builds.
  - Single-handshake read (`BODY` + `\Seen` in one IMAP session), `BODY.PEEK` unread snippet prefetch, pagination (**Load Older Mail**), **Mark All Read**, native image attachment preview (tap to zoom) + saving to `Downloads/HoleRord/`.
  - Multi-account, folders, drafts, search (local & server), background sync (`JobScheduler`), dynamic-accent notifications with warm-start deep links, and offline SQLite cache.
  - **4-Step Starter Onboarding / 四步引导**：Bilingual brand splash, Quick Guide (with language switch), friendly User Agreement & Privacy Policy, and Ready screen (auto-removes demo mailbox once your first real account is added).
  - **Tappable Folder Header & Harmonious Toolbar / 顶栏切文件夹与三键工具栏**：Tap the inbox title to switch folders/accounts; spacious single-row toolbar (`Compose | Search | Refresh`) with soft tonal accent styling.
  - **Rich Text Compose & Attachments / 富文本写信与附件**：Watch-friendly `Plain | Rich` editor with formatting chips & live preview; send attachments up to 25 MB via System or Built-in Media & File Pickers, plus separate PC ADB & On-Device Shell permission cards with selectable text and one-tap Copy.
  - **Storage Manager & Safer Links / 存储管理与链接提示**：Detailed local storage usage & cleanup (`Settings -> Storage`), balanced Spam folder notes (accounting for provider false positives), and external link domain/safety confirmation.
  - **Round-Screen Banner Scaling & Bold Hierarchy / 圆屏缩放与字重层级**：All reminder/status banners scale smoothly via `SurfaceTransformation` on round screens, with clear bold/semibold typography hierarchy.
- **Security & Customization / 安全与个性化**：
  - Credentials encrypted with Android Keystore (`AES/GCM/NoPadding` 256-bit).
  - Pure OLED dark mode (`#000000`) with customizable accent colors (default `#FF5757`, 6 presets, custom `#RRGGBB`, and **Material You** wallpaper dynamic color on Android 12+).
  - Instant bilingual UI (**English / 简体中文**), built-in Demo Inbox, dedicated About & Open Source Notices screens.

## Build / 本地构建

1. Install **JDK 17** and Android SDK (**Platform 37**, Build-Tools 37.0.0).
2. Copy `local.properties.example` to `local.properties` and set `sdk.dir` (optionally set `OUTLOOK_OAUTH_CLIENT_ID` and release keystore properties).
3. Build and run unit tests:

```powershell
# Windows PowerShell (set JAVA_HOME to your JDK 17 directory if not set globally)
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease
```

Release builds enable R8 minification and resource shrinking (`~2.1 MB` APK).

## Privacy / 隐私声明

See [PRIVACY.md](PRIVACY.md).

## License / 开源协议

Licensed under the [Apache License 2.0](LICENSE).
