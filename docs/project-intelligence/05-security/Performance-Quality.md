# Performance and quality audit | کارایی و تضمین کیفیت

## Inbox 3.2.0 findings | کارایی Inbox

**Evidence from owner:** Inbox opens in under one second; OTP, search/pin and reply approved. Floating menu and long press were initially marked as improvements, later clarified as acceptable for 3.2.0 with future design changes. Regression initially unclear, then owner stated the items were good; formal reproducible full regression evidence should remain distinct from owner approval. This is a user report, not a measured p95 device benchmark.

مالک زمان باز شدن Inbox را زیر یک ثانیه تأیید کرده است؛ همچنین OTP، جست‌وجو/Pin و Reply تأیید شده‌اند. منوی شناور و Long Press در توضیح بعدی قابل قبول ولی مستعد بازطراحی نسخه آینده معرفی شدند. این داده، آزمون تجربه کاربر است و جای بنچمارک عددی کنترل‌شده را نمی‌گیرد.

### Implementation now / سازوکار کنونی

- `QuietBoxDao.observeInboxSenderSummaries` selects a latest eligible row per raw sender and unread counts, excluding staged deletes and confirmed spam. It uses SQL CTE/group/join rather than emitting all body rows to calculate initial previews.
- `InboxSummary.build` normalizes equivalent numbers, merges latest outgoing, applies hidden and pending identities, then sorts. DataStore removes archived rows. ViewModel computes flows on Default; the summary is provisional.
- `ConversationIndex` remains authoritative for categories, history, search ranking; `mapLatest`, `distinctUntilChanged`, coroutine cancellation, prior completed index reuse and async traces protect responsiveness. UI limits early fallback to unfiltered default Inbox and must avoid showing stale pin/search state or authorizing unsafe bulk changes until authoritative state.
- `SmsSyncRepository` handles precise provider events and chunked new IDs; mutex controls reconciliation.
- Current Room exported v5 schema has no explicit secondary indexes on inbox sender/time/externalSmsId. This suggests a candidate query-plan improvement under load, not a proven bottleneck. Do not blindly add indexes: measure `EXPLAIN QUERY PLAN` for real query shape on synthetic data, compare write/storage cost and migration correctness.
- Existing `InboxScaleTest` builds index and search for 25,000 SMS / 2,000 contacts, seven host samples plus correctness assertions. It prints timing without threshold; last sample proxy for p95 is not a robust physical-device distribution. `InboxSummaryRoomTest` tests summary row/unread eligibility. These tests are not a profile of frame paint, device provider or real startup.

**فارسی:** صفحه اولیه با خلاصه SQL سریع می‌شود و Index کامل بعداً آماده می‌شود. این خلاصه جایگزین نتیجه قطعی جست‌وجو یا دسته‌بندی نیست. نبود Index ثانویه در جدول پیام فقط فرضیه بهینه‌سازی است و باید با نقشه اجرای SQL، اندازه داده و هزینه نوشتن مقایسه شود.

## Acceptance plan | معیار پیشنهادی پذیرش

These are proposed targets for the next release engineering review, not existing measured SLA. Use deterministic **synthetic** datasets, API 24 (minimum), API 36 (current target) and one mid-range physical device; capture OS, memory, thermal state, build SHA, and sample count. Use at least 20 balanced cold/warm runs per key case.

| Scenario / سناریو | Proposed metric / معیار | Safety/correctness |
|---|---|---|
| Warm default Inbox | median visible correct row <0.5s; p95 <1s | Stable ordering; no duplicate rows |
| Cold launch to real Inbox row | p95 <2s on declared mid-tier device; separately report startup & first data | No false empty or stale sensitive preview |
| Authoritative index ready | baseline against 25k/2k and 100k/5k; define p95 threshold after baseline | No category/pin/search state jump; cancel outdated computation |
| Search input to exact top result | p95 <300ms after debounce on 25k dataset (target) | Exact phone/name first, pin doesn't override relevance; RTL matching |
| Long-list swipe/scroll | frames over 16.67ms at 60Hz recorded; compare to baseline on same device | No input-blocking animation, reduced motion supported |
| Cold SMS receiver/role loss | no duplicate send/incorrect destructive action; precise recovery | Test denied/revoked permission, failure states, dual SIM |
| Backup and migration | 0 data loss/duplication in synthetic fixture | Encrypted corruption/wrong password fail cleanly; restore interruption test |

Avoid arbitrary absolute goals before device baseline where no historical measurement exists; compare same hardware/build variants, distinguish emulator correctness from device timings. Use Macrobenchmark separate module in future and profile traces, then selectively improve hot code. No new benchmark code was authorized or added in this audit.

## Test inventory and evidence | وضعیت تست

| Class of verification | Evidence | State |
|---|---|---|
| Static Kotlin inventory | 25 host files, 107 textual @Test; 9 instrumentation files, 16 textual @Test | Source verified; not coverage/executed count |
| Docs validation | `.github/scripts/validate-docs.py` | PASS locally on reconstructed source |
| Visual asset validation | `.github/scripts/validate-visual-assets.py` | PASS locally |
| Research export marker scan | `.github/scripts/check-research-export.py` | PASS locally; marker check only |
| Android build, lint, host test, role/send/delete/compose checks | [CI 51944117144](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51944117144), candidate `e6f2e2eba054be11250ad90d76f49072a9fc9e4b` per reviewed delivery config | Workflow jobs successful; actual build/test steps successful; PR-only Android36 provider/schedule step skipped; other Android36 full-suite checks succeeded |
| API 24 identity/adaptive UI | same run, separate job | Success |
| Exact latest main Android build | [CI 51947675631](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51947675631) | Job status success, Android build/emulator steps SKIPPED (docs/config-only change) |
| User acceptance | Owner conversation | Under 1s Inbox plus feature acceptance; later design iteration |
| Physical startup distribution, accessibility automated score, full route regression, compiled transitive SBOM | No freshly verified measurement/report | Unknown / not established |

No repeat Android build, lint or emulator execution in this audit; workspace has Java but no usable SDK/Gradle/adb command environment. CI status and artifact metadata retrieved read-only; XML report internals not independently downloaded/parsed. A green workflow can contain skipped steps, as the latest main run demonstrates. Do not report test counts from annotations as test results, and do not equate test suite success with universal device coverage.

**فارسی:** تست‌های محلی این ممیزی محدود به اسکریپت مستندات، دارایی بصری و بررسی نشانگر خروجی تحقیق بود. CI نسخه نامزد واقعاً Build و Test را اجرا کرده و موفق بوده است؛ CI آخر main بخش‌های اندروید را Skip کرده است. هیچ اجرای جدید امولاتور یا APK در این مرحله انجام نشده و تعداد تست‌ها از متن سورس شمارش شده‌اند، نه خروجی اجرای تست.

References: [Android Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview), [QA source documentation](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/QA), [CI workflow](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/.github/workflows/android-ci.yml).
