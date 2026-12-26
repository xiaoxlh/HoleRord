# Privacy Policy / 隐私政策

## 中文说明

**HoleRord** 是一款纯粹的本地直连手表邮箱应用，不运营任何后端中转服务器，也不收集或上传任何用户数据。

- **本地存储**：所有邮件、文件夹与草稿仅保存在设备本地 SQLite 数据库中。
- **凭据安全**：邮箱密码、授权码与 OAuth 2.0 令牌均使用 Android Keystore（`AES/GCM/NoPadding` 256 位）加密存储，且禁用系统自动备份（`android:allowBackup="false"`）。
- **网络通信**：应用仅在同步与收发邮件时直接连接您配置的 IMAP / SMTP 服务器或对应的 OAuth 2.0 授权端点（Microsoft Entra）。
- **零追踪**：不包含广告、统计 SDK、崩溃上报服务或 Google Play 服务（GMS）。

## English

**HoleRord** is a local, direct-connection watch mailbox app. It does not operate any relay backend, and does not collect or upload user data.

- **Local Storage**: All emails, folders, and drafts are stored strictly in a local SQLite database on your device.
- **Credential Security**: Passwords, app passwords, and OAuth 2.0 tokens are encrypted using Android Keystore (`AES/GCM/NoPadding` 256-bit), with Android Auto Backup disabled (`android:allowBackup="false"`).
- **Direct Connections**: HoleRord connects directly to your configured IMAP/SMTP servers and OAuth 2.0 endpoints (Microsoft Entra) only when syncing, sending, or signing in.
- **Zero Tracking**: No ads, analytics SDKs, crash telemetry, or Google Play Services (GMS).
