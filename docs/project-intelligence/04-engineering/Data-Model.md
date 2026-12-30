# Data architecture and lifecycle | مدل داده و چرخه عمر

## Current persistence / وضعیت فعلی

Android SMS Provider is authoritative for message body/address/date/read/SIM and operations permitted by the role; Android Contacts Provider is authoritative for device contacts. Room's `inbox_messages` is a private secondary copy/index that includes SMS bodies and app triage data — not merely anonymous metadata. DataStore holds preference and per-destination organization/drafts. Additional private operational state uses files/preferences for moved conversations, lock verifiers, backup restore checkpoints and jobs.

Provider سیستم مرجع پیام‌ها و مخاطبین است. نمایه Room بدنه پیام را نیز نگه می‌دارد، بنابراین باید داده حساس تلقی شود. DataStore ترجیحات، سازماندهی و پیش‌نویس مقصد دقیق را نگه می‌دارد؛ اطلاعات عملیاتی دیگر در فضای خصوصی اپ وجود دارد.

| Room schema v5 table | Fields | PK / index | Purpose / کاربرد |
|---|---:|---|---|
| inbox_messages | 15 | id; no explicit secondary index in exported schema | Sender, body, time, read/archive/priority and external SMS identifier. / نمایه پیام |
| filter_rules | 10 | id | Local rule conditions/actions and hit count. / قوانین |
| filter_rule_changes | 5 | id | Rule history. / تاریخچه تغییر قانون |
| focus_sessions | 8 | id | Focus durations/counts. / جلسات تمرکز |
| dismissed_sms | 1 | externalSmsId | Dismissal reconciliation. / حذف از نمای |
| pending_sms_deletions | 5 | externalSmsId; batchId index | Staged deletion with undo window. / حذف قابل بازگشت |
| spam_feedback | 4 | messageId | Feature vector and user feedback. / بازخورد دسته‌بندی |

No production Finance ledger/account/transaction table is present at this revision; do not imply one exists. `Technical-Inventory.json` exposes the actual schema field names/types; no rows/real data included.

### Migration evidence / مهاجرت

Room database code declares version 5 and explicit 2→3→4→5 migrations; repository exports v4 and v5 schema JSON. `DataSafetyTest.kt` constructs a migrated database using all three migrations. Source docs `Docs/Architecture/Data-Architecture.md` describe version 4 only, now stale. Preserve schema 2/3 fixtures or exact SQL source plus migration assertions for every supported historical upgrade; test v4→5 user rules and history, v2→5 provider IDs/data, no destructive fallback. **No full migration matrix was freshly executed in this audit.**

### Read/write flow / جریان همگام‌سازی

1. Default-role-granted provider read and inbound SMS events enter sync; `SmsSyncRepository` serializes work with mutex and chunks provider query IDs.
2. Reconcile provider read/write status and local IDs; maintain pending deletion journal and check authority before reporting success.
3. Observe Room summary for provisional Inbox; build authoritative domain index with category assignments, normalized contacts, outgoing/SIM and pending deletes.
4. Send via Android telephony, preserve callback and uncertainty state; scheduled job persists intent but must not resend when outcome is ambiguous.
5. Delete by precise provider identifiers and reviewed target scope; reconcile removed IDs with local state; never infer a delete merely from vanished UI.

### Backup disclosure correction / اصلاح مستندات پشتیبان

The pinned `LocalBackup.kt` exports settings/organization/rules by default. Explicit full backup can include SMS bodies, drafts, schedules; selecting moved contacts demands full backup and password encryption. Full export can be unencrypted if selected, with UI warning; encrypted export is available. Import validates versions, checksum, bounded input and dedupe against provider identity. Restore uses a journal. Automatic Android cloud and device-transfer backup are explicitly excluded in manifest/XML. The architecture baseline claiming JSON excludes all SMS bodies and drafts is therefore stale. Policy and UI must clearly distinguish the default subset from optional full export, and plaintext versus encrypted export. Backup file sharing may leave app control.

**فارسی:** پشتیبان عادی الزاماً شامل پیام نیست، اما گزینه انتخابی نسخه کامل می‌تواند پیام، پیش‌نویس و زمان‌بندی را صادر کند؛ اطلاعات Move‌شده فقط با نسخه کامل رمزدار صادر می‌شود. فایل کامل بدون رمز نیز با هشدار UI امکان‌پذیر است. مستندات و سیاست حریم خصوصی باید این تفاوت را صریح توضیح دهند. هیچ مثال واقعی نباید منتشر شود.

### Finance design proposal / مدل پیشنهادی مالی

Suggested *not yet implemented*: source SMS reference with stable origin identifier + normalized content fingerprint; parser result version, bank/country/template, direction, integer amount in canonical minor unit or explicit rial/toman unit, currency ISO code where applicable, account alias (masked), counterparty only if available/consented, timestamp source/quality, confidence state, dedupe key, user override audit. For ambiguous amount/date/identity, display review queue instead of guessing. Distinguish transaction date from SMS receipt date; store canonical instant and original parsed representation, local calendar rendered separately (Jalali, Gregorian). Link both ways between derived transaction and source SMS, invalidate or mark missing after source deletion, and make complete Finance reset possible without deleting core SMS.

پیشنهاد مالی: واحد پول و تاریخ استاندارد در داده ذخیره شود، نمایش شمسی یا میلادی لایه جدا باشد؛ مبالغ مبهم ریال/تومان یا تاریخ و حساب نامشخص به بازبینی منتقل شوند. رقم مانده از جمع واریزها به‌عنوان مانده بانکی واقعی نمایش داده نشود. لینک تراکنش به پیام منبع و بالعکس قابل کنترل باشد و حذف پیام، تغییر Parser و اصلاح کاربر نتیجه قابل پیش‌بینی داشته باشد.

Sources: [data architecture baseline](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Architecture/Data-Architecture.md), [Room schema](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/bd3454e21c7d1c71d795a55668548cf9fddf5db8/app/schemas), [official Room migrations](https://developer.android.com/training/data-storage/room/migrating-db-versions).
