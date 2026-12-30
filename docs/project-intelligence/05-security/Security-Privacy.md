# Security and privacy assessment | امنیت و حریم خصوصی

**Assessment type:** source-based threat review of pinned Android main; not penetration test, certification, legal opinion, or Play approval. No keys, actual SMS, financial records, signing material, personal contacts, or private logs were processed.

**نوع گزارش:** بررسی تهدید مبتنی بر کد؛ نه تست نفوذ یا تأیید حقوقی و نه گواهی پذیرش Play. هیچ محتوای واقعی پیام، کلید، اطلاعات تماس یا مالی استفاده نشده است.

## Assets, trust boundaries, controls | دارایی‌ها و مرز اعتماد

| Data / داده | Primary exposure | Observed control | Residual risk / ریسک باقی |
|---|---|---|---|
| SMS and OTP / پیام و رمز | Carrier, provider, private index, notification, clipboard | Default handler + permissions; app-private storage; sensitive clipboard flag; notification redaction/lock settings | Lock-screen preview, recents, rooted/compromised device, explicit copy. OTP display inside app is not permission to leak to lock screen. |
| Contacts & location / مخاطب و مکان | OS providers, chooser, map tile remote metadata | Contextual contact/location access; map disclosure; explicit recipient/share | Accidental bulk mutation or export; tile requests reveal viewed region. |
| Backup / پشتیبان | Private temp file, user-selected document provider | Cloud/device-transfer excludes app files; optional AES-GCM encrypted export; bounded input, journal, checksum | Explicit full plaintext export possible; checksum is not cryptographic authentication; copies outside app control. |
| App lock / قفل اپ | Local preferences and process state | PIN/recovery verification with device Keystore HMAC pepper; PBKDF2; throttling; biometric auth-gated key; FLAG_SECURE when lock/screen redaction active | UI access gate, not encrypted SMS database; external provider copies exist; clock/process and biometric change paths need dynamic testing. |
| SMS actions / عملیات | Exported Android entry points and private pending intents | Protected receiver permissions for SMS/WAP and direct response; other internal notification/delete activities non-exported | Intent/schema validation, replay and confused-deputy checks, permission loss and provider failure. |
| Catalog/update / کاتالوگ و آپدیت | Public GitHub data, device/network metadata | HTTPS, finite request timeouts, local validation, Android signer check on install | Compromised upstream or malformed catalog; no independent trust attestation/scan established by this audit. |

Observed cryptography is source implementation, not audited cryptographic assurance. `BackupCipher.kt` uses versioned AES-GCM with fresh salt/nonce, PBKDF2-HMAC-SHA1 for API 24 compatibility and authenticated header; `AppLock.kt` uses Keystore. Verify password rotation, wrong password, corruption, large file, key invalidation and timeout recovery on actual supported devices. Backup encryption optional for full export is a product/privacy choice requiring explicit review; recommend safe encrypted default, with explicit confirmation before plaintext export.

رمزگذاری پشتیبان با احراز اصالت ciphertext انجام می‌شود اما قفل UI به معنی رمزگذاری همه فایل‌ها نیست. گزینه رمزگذاری نسخه کامل به‌صورت پیش‌فرض پیشنهاد می‌شود؛ خروجی بدون رمز فقط با تصمیم روشن کاربر. OTP در Inbox باید دقیق و قابل کپی باشد ولی اعلان قفل‌شده و حافظه اشتراکی باید سیاست جدا داشته باشند.

## Manifest inventory and permissions | مجوزها

15 declared permissions: READ_SMS, RECEIVE_SMS, SEND_SMS, READ_PHONE_STATE, ACCESS_COARSE_LOCATION, ACCESS_FINE_LOCATION, RECEIVE_MMS, RECEIVE_WAP_PUSH, POST_NOTIFICATIONS, VIBRATE, USE_BIOMETRIC, READ_CONTACTS, WRITE_CONTACTS, INTERNET, RECEIVE_BOOT_COMPLETED. Their presence is not proof of successful runtime grants or merged APK list.

Exported source components: MainActivity, QuickMessageWidgetSetup, SmsIncomingReceiver (BROADCAST_SMS), UnsupportedMmsReceiver (BROADCAST_WAP_PUSH), QuickReplyService (SEND_RESPOND_VIA_MESSAGE). FileProvider, notification actions, internal activities/widget receiver and scheduling callbacks are non-exported. Audit exported Activity input before any write. Test SMS role loss, revoked contact/location access, denied notifications, API 24 and API 36; fail closed for protected writes. MMS role-compatible declarations must not be represented as fully supported content features.

۱۵ مجوز در Manifest ثبت شده است. سه مؤلفه SMS/WAP/QuickReply با مجوز سیستمی محافظت شده‌اند؛ Activityهای عمومی نیازمند بررسی اعتبار ورودی و دسترسی هستند. مجوزهای MMS به معنی پشتیبانی کامل MMS نیست. درخواست مجوز پیامک باید به جریان انتخاب اپ پیش‌فرض وابسته باشد.

## Egress register | مسیرهای خروج داده

| Path | Payload / مقصد | Guardrail |
|---|---|---|
| SMS send | Recipient+body to Android/carrier; optional user-inserted location/contact link | Visible recipient/SIM; no silent finance action |
| GitHub version/catalog | Public repository path, connection metadata | User-triggered, no SMS/contact content; validate hostile inputs and timeouts |
| OSM map | Tile coordinates + connection metadata | Explain viewed region disclosure; avoid transmitting SMS/identifier; local WebView JS with file access disabled, verify navigation restrictions |
| External share/backup export | User-selected file and destination | Show categories of exported data, encrypted by choice, no sharing without gesture |
| Android Contacts/account sync and document provider | OS-managed behavior | Distinguish third-party provider policy; no claim that app can delete external copies |

No analytics/advertising/crash reporter, account system or backend in declared source/config and existing privacy disclosure; this is not an exhaustive compiled dependency or dynamic packet-capture verdict. Verify merged manifest, resolved SBOM and egress using synthetic records; never send real messages into telemetry.

## Privacy and policy readiness | آمادگی حریم خصوصی

- Correct current docs: optional full SMS/draft/schedule backup, optionally encrypted. Public privacy disclosure should identify these sensitive categories and user-controlled destinations. Preserve explicit automatic backup exclusions.
- Before international distribution, verify current official default-handler SMS/Call Log restrictions and Play Data Safety declarations for exact distribution build. A Play-configured flavor does not establish approved listing, compliance exception, or signature compatibility. Privacy and jurisdictional retention/rights analysis remains for qualified review.
- Define a public disclosure register containing only known, non-sensitive system behavior; threat reproduction details, real records, signing credentials, local key locations, support PII and operational secrets excluded.
- Finance privacy-by-design: opt-in per feature, derived ledger local, source SMS linkage masked by default, edit/delete/export/reset discoverable; no bank login, OTP export, payment initiation, raw SMS upload, inferred creditworthiness or recommendations. Include data purpose and retention consistency review before implementation.
- For charts and summaries, distinguish explicit parsed transactions from inference and unparsed messages; rendering a bank summary is not evidence of user balance or their bank's records.

**فارسی:** برای انتشار جهانی، مقررات فروشگاه و افشای داده باید متناسب با نسخه‌ای که واقعاً منتشر می‌شود بررسی شود. افزودن مالی، دامنه پردازش حساس را افزایش می‌دهد؛ رضایت، حذف، عدم ارسال خام پیامک، UI ماسک‌شده و سیاست خروجی باید پیش از توسعه تعیین شوند. هیچ اطلاعات حیاتی نباید در سایت عمومی مستندات، issue، گزارش CI یا داده آزمایشی باشد.

Official references, reviewed 2026-12-30: [Android security checklist](https://developer.android.com/privacy-and-security/security-tips), [backup risks](https://developer.android.com/privacy-and-security/risks/backup-best-practices), [Android Keystore](https://developer.android.com/privacy-and-security/keystore), [default handlers](https://developer.android.com/guide/topics/permissions/default-handlers), [Play data usage guide](https://developer.android.com/privacy-and-security/declare-data-use), [OWASP MASVS](https://mas.owasp.org/MASVS/) (testing framework reference, no compliance claim). Project evidence: [manifest](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/app/src/main/AndroidManifest.xml), [privacy policy](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/privacy-policy.md), `LocalBackup.kt`, `BackupCipher.kt`, `AppLock.kt`, `AppLockGate.kt`, `SensitiveClipboard.kt`, `ComposerExtras.kt`.
