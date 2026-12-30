# Engineering architecture | معماری فنی

**Snapshot / مبنا:** 30 December 2026 • [main bd3454e](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/bd3454e21c7d1c71d795a55668548cf9fddf5db8) • Android 3.2.0 (33). Evidence: static source verified against remote compare, not a newly built binary.

## Current system (as-is) | وضعیت فعلی

QuietBox is a native, single-module Android app; the source declares Kotlin 2.4.21, Compose BOM 2026.11.01, Material 3, Room 2.8.5, DataStore 1.3.0, WorkManager 2.12.0, coroutines 1.11.0, Java 11 language target, min API 24 and target API 36. These are the **declared** versions in the pinned source, not a recommendation to upgrade. No developer-operated messaging backend, cloud identity, OAuth, database server, financial API, or runtime AI service is evidenced. The Design Lab is a separate prototyping surface; production Android does not embed it.

کوایت‌باکس یک اپ بومی اندروید تک‌ماژوله است. داده‌های اصلی از Provider سیستم می‌آیند؛ Room نمایه و داده‌های تکمیلی و DataStore ترجیحات را نگه می‌دارند. پردازش پیامک و تشخیص اسپم محلی است. برای محصول فعلی شاهدی بر سرور اختصاصی پیام‌رسان، حساب ابری، API بانکی یا سرویس هوش مصنوعی آنلاین وجود ندارد. Design Lab نمونه‌سازی مستقل است، نه قابلیت منتشرشده در APK.

```mermaid
flowchart TB
  User[User / Android UI] --> Activity[MainActivity + Compose navigation]
  Activity --> VM[QuietBoxViewModel / StateFlow]
  VM --> Domain[Rules, category, search, contact models]
  VM --> Local[Room index + DataStore preferences]
  VM --> Providers[SMS & Contacts providers]
  Inbound[Android SMS broadcast] --> InReceiver[Receiver]
  InReceiver --> Repo[QuietBoxRepository / SmsSyncRepository]
  Repo --> Providers
  Repo --> Local
  Repo --> Notify[Android notifications]
  Worker[WorkManager / OS callbacks] --> Repo
  VM --> Explicit[User-triggered update, catalog, map, export]
  Explicit --> Network[GitHub / OSM / selected destination]
  Providers --> Carrier[SMS telecom via SmsManager]
```

| Boundary / مرز | Source evidence / شاهد | Contract / تعهد |
|---|---|---|
| Activity & route / رابط | `MainActivity.kt`, `ui/navigation/QuietBoxDestinations.kt` | Parses platform intents and hosts screens; not storage authority. |
| State / وضعیت | `ui/QuietBoxViewModel.kt` | Coroutines and flows; combines index, contacts, categories, visible state. Do not expose provisional summary as authoritative. |
| Domain / منطق | `domain/FilterEngine.kt`, `SmsReply.kt`, `MessageSearch.kt`, `CategoryTaxonomy.kt` | Classifies, normalizes and ranks without network. |
| Inbound/outbound SMS / پیامک | `data/sms/DeviceSms.kt`, `SmsIncomingReceiver.kt`, `SmsSyncRepository.kt` | OS role + permission, provider identity, send and delivery callbacks. |
| Contacts / مخاطبین | `data/contacts/ContactRepository.kt` | Android address book is authority; multi-number contacts must route exact destination. |
| Persistence / ذخیره | `data/local/QuietBoxDao.kt`, `QuietBoxDatabase.kt`, `UserPreferencesRepository.kt` | Avoid data loss; explicit migration and reconciliation. |
| Notifications & jobs / اعلان | `util/LocalNotificationHelper.kt`, `data/sms/ScheduledSms.kt`, `data/local/FocusCompletionWorker.kt` | Platform channels, permissions, OS scheduling constraints. |
| Explicit external operations / ارتباط | `data/updates/FilterCatalog.kt`, `QuietBoxUpdates.kt`, `ui/components/ComposerExtras.kt`, `LocalBackup.kt` | Network actions and file export chosen by user. |

## Interfaces & integrations | واسط‌ها و یکپارچه‌سازی

- Android RoleManager/default SMS handler; pre-role-compatible path for older devices. Input intents include sms/smsto/mms/mmsto (MMS receiver compatibility is not proof of full MMS support); `RESPOND_VIA_MESSAGE` is protected by the system permission. Carrier handles SMS number and body.
- Android Contacts Provider, content observers, Android notification manager, pending intents, local storage, Android Keystore, widget, document pickers and chooser.
- GitHub stable release metadata GET, public sender catalog GET, browser handoff for update; no authenticated customer requests. OpenStreetMap tile imagery is requested only via optional map picker. Play distribution switches update route to official store.
- Scheduled send is not a guaranteed exact-time SLA. WorkManager/OS battery behavior and dual-SIM state need recovery semantics.
- ADB/emulator instrumentation and GitHub Actions are development/test interfaces only. No product MCP tool server is evidenced. No REST/OpenAPI specification is necessary for absent product-owned HTTP APIs; public network endpoints must instead have egress contracts and error tests.

**فارسی:** ورودی‌های intent، SMS Provider، Contact Provider و مسیر دسترسی پیش‌فرض سیستم باید جداگانه اعتبارسنجی شوند. مسیرهای GitHub و نقشه فقط قابلیت‌های شبکه‌ای قابل توضیح هستند. برای زمان‌بندی ارسال نباید به کاربر وعده تحویل دقیق ثانیه‌ای داد. MMS/RCS در حد پشتیبانی کامل محصول گزارش نمی‌شوند.

## Future boundaries | معماری پیشنهادی (نه پیاده‌سازی‌شده)

Keep the current provider and SMS behavior intact. A finance ingestion interface should receive a minimally necessary immutable SMS reference, normalize country/locale-specific values, return versioned parser outcomes (parsed, ambiguous, unsupported, duplicate), and persist a derived transaction in a separate local domain only after user opt-in. No raw bank credential or remote transmission; source SMS remains canonical. Use one-way dependencies `sms -> extraction port -> finance data -> finance UI`, no dependency from core sending to Finance. Make deletion, reparse, opt-out, export, backup, and user correction explicit.

دامنه مالی آینده باید مستقل از جریان حیاتی ارسال پیام باشد؛ تراکنش مشتق‌شده را با ارجاع پایدار به SMS ذخیره کند و حالت مبهم/تکراری/نامعتبر را قابل بازبینی کند. طراحی این مرز پیشنهادی است و به معنی آماده بودن سرویس مالی نیست.

## Evidence and references | منابع

- [Build configuration](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/app/build.gradle.kts), [version catalog](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/gradle/libs.versions.toml), [system architecture baseline](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Architecture/System-Architecture.md).
- Android official [default handlers](https://developer.android.com/guide/topics/permissions/default-handlers), [permissions practices](https://developer.android.com/training/permissions/usage-notes) (reviewed for this audit).
