# Source-code audit | ممیزی کد

## Evidence scope | دامنه شواهد

Pinned main `bd3454e21c7d1c71d795a55668548cf9fddf5db8`. Local workspace had unrelated dirty changes and stale remote-tracking main. A read-only baseline archive at committed `adff4df51c6e22436968318452c9ed74bb7d4130` was overlaid with the 22 changed files returned by GitHub compare (10 commits ahead, none behind); each changed file's Git blob hash matched GitHub. No uncommitted content, credentials, logs, or private message fixtures were audited or redistributed. This is a source reconstruction, not a verification of the entire Git tree hash or compiled APK.

مبنای ممیزی نسخه ثبت‌شده است، نه تغییرات محلی ذخیره‌نشده. هش تک‌تک ۲۲ فایل تغییرکرده با مخزن مطابقت داشت. این روش بررسی استاتیک است و جای بیلد مستقل یا آزمون امنیتی دینامیک را نمی‌گیرد.

| Static measure / سنجه استاتیک | Value / مقدار |
|---|---:|
| Files in reconstructed tree | 524 |
| Kotlin production | 107 files; 25,330 physical lines |
| Host/Robolectric test Kotlin | 25 files; 2,463 lines; 107 textual @Test annotations |
| Instrumentation test Kotlin | 9 files; 603 lines; 16 textual @Test annotations |
| Production packages | UI 53, data 28, domain 18, util 4, root 2, widget 2 |
| Declared manifest permissions | 15 |
| App-declared manifest components | 13 |
| Room v5 tables | 7 |
| Workflow files | 4 |

Counts include comments/blank lines, exclude generated compiled classes, and do not measure code coverage. The attached `Technical-Inventory.json` provides exact file paths and package/line counts, test annotations, manifest declarations, table columns and selected asset inventory. The manifest inventory is source-only, not a merged-APK permission list.

## Structural hotspots | نقاط تمرکز مهندسی

| File | Physical lines | Observation / پیشنهاد |
|---|---:|---|
| `ui/QuietBoxViewModel.kt` | 2,055 | Large orchestration surface: separate state producers and command/use-case seams by Inbox, contacts, send, and maintenance when future changes touch them. |
| `ui/components/SmsComposer.kt` | 1,589 | Preserve input direction, recipient exactness, SIM routing and draft semantics; extract isolated composables with tests before large UI redesign. |
| `ui/screens/ContactsScreen.kt` | 1,144 | Contact operations delete or mutate device-level data; keep selection confirmation, provider identity and export independent of layout changes. |
| `ui/screens/ConversationsScreen.kt` | 1,095 | Search/pin/sort/fast-summary interactions; isolate ranking state from UI and measure stability, especially after filter edits. |
| `MainActivity.kt` | 1,009 | Central intents/permissions/navigation: tests for role loss, process restore, deep-link/wrong input, locale and multiwindow. |
| `util/LocalNotificationHelper.kt` | 689 | Notification privacy and action behavior depend on platform; add API/lock-screen coverage. |
| `data/local/UserPreferencesRepository.kt` | 665 | Preference compatibility, exact destination drafts, category schema versioning; split only with migration evidence. |

File length is a change-risk signal, not a defect. The current monolith is not grounds for a rewrite. Existing pure logic, repository boundaries, flows, local models and tests are reusable, and the architecture is proportionate to the core single-device app. Defer modularization until Finance has a stable interface; extract small and testable components under existing module boundaries first.

تعداد خطوط دلیل بر خرابی نیست؛ کلاس‌های حجیم فقط نشانه هزینه بالقوه تغییرند. بازنویسی کلی پیشنهاد نمی‌شود. تست‌های فعلی و مرزهای Domain و Repository به‌ویژه برای حفظ رفتار نسخه ۳.۲ قابل استفاده‌اند. تغییر مسیرهای حساس ارسال و حذف باید همراه آزمون معطوف به همان رفتار باشد.

## Engineering practices | استانداردها

- Preserve structured coroutines, cancellation, immutable state and stable row identity; do not launch one coroutine per message. 
- Keep input validation and provider mutation separate from Compose effects. Prefer pure parser/ranking/render state functions with local synthetic tests.
- Require migration data preservation, location/network disclosure, RTL/LTR direction and accessible labels for changed routes.
- Dependency declarations are versioned; mutable action tags and absent resolved-dependency inventory are supply-chain gaps, not proof of compromised packages.
- No line-coverage report, executed mutation test, full static lint report, vulnerability scan, dynamic exploit test, or call-graph/dead-code proof was retrieved in this audit. Do not label unreferenced code dead based on text search; Android manifests/reflection and Compose previews can create non-obvious references.

## Agent skill use | مهارت‌های توسعه

Repository [Android Agent Skills](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Development/Android-Agent-Skills.md) records pinned upstream skills and local policy. Use them for Android architecture, Compose, responsiveness, state/permissions, testing and performance tasks; the app also documents a separate Play compliance skill provenance. During this audit the skills' recommendations informed boundary/quality criteria; no Android code was modified and their impact on implementation time or defect rate cannot be quantified. Skill provenance, applicability and final test evidence must be logged for future changes; do not present use as automatic compliance.

**فارسی:** در ممیزی معیارهای مهارت‌های اندرویدی با ساختار پروژه تطبیق داده شدند اما هیچ بهینه‌سازی کد جدیدی صورت نگرفت. نتیجه کمیِ بهره‌وری یا کاهش باگ برای این مرحله قابل ادعا نیست.
