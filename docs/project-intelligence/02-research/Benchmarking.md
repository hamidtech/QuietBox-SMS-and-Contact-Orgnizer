# Comparative benchmark | مقایسه مرجع‌ها

## Measurement boundary | مرز اندازه‌گیری
This is a documented **capability/evidence map**, not a comparative performance or quality score. The original products were not installed or exercised in this session. All source citations are mapped to [Reference registry](Reference-Registry.md). Source cutoff 2026-12-30. D = official project/help; L = prior Design Lab; O = prior owner acceptance; P = proposed QuietBox acceptance.

این امتیازها نقشه شواهد امکانات هستند، نه رتبه کیفیت یا سرعت واقعی. هیچ APK رقیب نصب یا اجرا نشد. شواهد پروژه‌ها در رجیستری منبع دارند و از مدل آزمایشگاه جدا هستند.

### Scoring method | روش امتیازدهی
- 2 = official source documents multiple related capabilities or a meaningful multi-part workflow in this dimension.
- 1 = at least one explicit relevant capability or documented basic workflow.
- 0 = explicit disconfirmation (not inferred absence); here MMEX store listing says SMS automation was removed; this is limited to the automation feature, not all SMS access.
- U = Unknown from reviewed evidence; must not convert to zero.
- NA = not applicable to the comparison dimension (e.g. carrier SMS or verification code recognition in adjacent internet-only products). No score penalty.
- Coverage = numeric known ÷ applicable dimensions, excluding NA. Observed intensity = sum(numeric) ÷ (2 × known) only if meaningful for the same segment. We intentionally omit overall intensity and ranking because missing evidence, heterogeneous features and different product purposes would mislead.
- Each dimension has equal weight for coverage, **no overall winner**. Proposed QuietBox decisions use direct relevance, risk, testability and user benefit rather than this sum.
- Accessibility/RTL requires a real screen-reader/locale/large-text scenario, not a list of languages, so all product scores remain U until tested.

- ۲: چند قابلیت مرتبط یا گردش کار مشخص در مستند رسمی؛ ۱: یک قابلیت مرتبط؛ ۰: نبود/حذف صریح؛ U: نامعلوم؛ NA: بی‌ربط. نسبت پوشش = تعداد معیارهای عددی بر معیارهای قابل‌اعمال؛ NA حذف می‌شود. از مجموع برای رتبه‌بندی استفاده نمی‌کنیم. تطابق RTL و دسترس‌پذیری باید روی دستگاه سنجیده شود، نه بر اساس وعده ترجمه.

### Messaging criteria
- SMS: carrier role/default SMS and send/read workflow; internet chats are NA.
- Retrieve: search/filter or navigation to specific messages using pins/stars/topic history.
- Triage: archive/pin/star/label/block/groups/categories or similar organized views; relevance versus actual QuietBox remains separate.
- Privacy/scope: explicit documented identity/permission/data handling or block/report/private room boundary; not encryption score.
- OTP: code recognized/copied within SMS; no synthetic Lab score used.
- Continuity: documented message backup/scheduling/queue/offline resilience; these are different techniques, not reliability metrics.
- A11y/RTL: verified using acceptance protocol; U here.

| Reference | SMS | Retrieve | Triage | Privacy | OTP | Continuity | A11y/RTL | Evidence coverage |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Fossify Messages (UX-R01) | 2 | 1 | 2 | 2 | U | 2 | U | 5/7 (71%) |
| QUIK (UX-R02) | 2 | U | 1 | U | U | 2 | U | 3/7 (43%) |
| Signal (UX-R03) | NA | 2 | 2 | U | NA | U | U | 2/5 (40%) |
| Element X (UX-R04) | NA | 1 | 2 | 2 | NA | U | U | 3/5 (60%) |
| Delta Chat (UX-R05) | NA | U | U | 2 | NA | U | U | 1/5 (20%) |
| Telegram X (UX-R06) | NA | U | U | U | NA | U | U | 0/5 (0%) |
| SimpleX Chat (UX-R07) | NA | U | U | 2 | NA | U | U | 1/5 (20%) |
| Session (UX-R08) | NA | U | U | 1 | NA | U | U | 1/5 (20%) |
| FluffyChat (UX-R09) | NA | U | 1 | U | NA | U | U | 1/5 (20%) |
| Mattermost (UX-R10) | NA | 2 | 2 | U | NA | U | U | 2/5 (40%) |
| Google Messages (UX-R11) | 2 | 2 | 2 | 2 | U | U | U | 4/7 (57%) |
| Beeper (UX-R12) | NA | 1 | 2 | 1 | NA | U | U | 3/5 (60%) |
| Discord (UX-R13) | NA | 1 | 2 | 1 | NA | U | U | 3/5 (60%) |
| Briar (UX-R14) | NA | U | 1 | 2 | NA | 2 | U | 3/5 (60%) |
| Zulip (UX-R15) | NA | 2 | 2 | U | NA | U | U | 2/5 (40%) |

### Finance criteria
- Ingest: bank SMS parsing/automation (not generic CSV import).
- Reports: cashflow, expenditure, categories, analytics or period-level views.
- Evidence: source SMS ID/back-link and uncertainty review; correction alone does not prove stable source provenance.
- Budget: allocation/limits/goals.
- Accounts: independent accounts, transfer treatment or account reconciliation.
- Rules: automatic categorization, explicit import rules or reconcile workflow.
- A11y/RTL: real use and locale verification; U here.

| Reference | Ingest | Reports | Evidence | Budget | Accounts | Rules | A11y/RTL | Evidence coverage |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| FinArt (UX-R16) | 2 | 2 | U | 1 | 1 | 1 | U | 5/7 (71%) |
| Cashew (UX-R17) | U | 2 | U | 2 | 1 | U | U | 3/7 (43%) |
| Actual Budget (UX-R18) | U | 2 | U | 2 | 2 | 2 | U | 4/7 (57%) |
| Money Manager Ex (UX-R19) | 0 | 2 | U | 1 | 2 | U | U | 4/7 (57%) |
| Money Manager (Realbyte) (UX-R20) | U | 2 | U | 1 | 1 | U | U | 3/7 (43%) |

**Implications:** The evidence review gap does not prove competitors lack source linkage; it indicates the reviewed public docs did not establish QuietBox's exact requirement. Therefore preserve bidirectional evidence as an original proposal and verify it independently. Finance cannot be fairly ranked against messaging; intake accuracy and usability are unmeasured. / نبود شواهد پیوند دوطرفه، نبود قابلیت در رقیب را ثابت نمی‌کند؛ آن را الزام مستقل محصول تعریف و آزمون می‌کنیم.

## Design Lab evidence benchmark | سنجه آزمایشگاه

The 20 studies implement distinct interpretations, not independent production backends. Archive [AUDIT](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/AUDIT.md) reports 1,800 generated private conversations and 26,118 generated messages; canonical bank SMS = 697 = 665 registered + 14 review + 7 duplicates + 11 ignored. This is fixture arithmetic, not production precision or coverage. A single common ledger underlies all five finance views.

The manifest contains 279 messaging + 56 finance destination rows (335 total), and the prior audit separately includes five finance filter views (340 render checks); destinations can repeat across studies. Primary views in prior browser session: 15/15 and 5/5. Model verified exact ID round-trip, and browser verified one synthetic source (sms-00697). Route/context test evidence is historical and not re-executed in this research. Contract grouped checkboxes still unchecked; do not turn a render PASS into blanket behavior PASS.

آزمایشگاه ۱۵ مدل پیام‌رسان و ۵ مدل مالی رابط مستقل، با موتور مالی واحد و داده ساختگی دارد. ۶۹۷ پیامک بانکی شامل ۶۶۵ ثبت، ۱۴ بازبینی، ۷ تکراری، ۱۱ نادیده گرفته‌شده است؛ نه دقت مدل واقعی. ۳۳۵ مقصد قراردادی و پنج نمای فیلتر به معنی ۳۴۰ رندر هستند؛ رندر با تست همه عملیات تفاوت دارد. یک پیوند دقیق در مرورگر تاریخی تأیید شده، نه تست فعلی Android.

## Same-device acceptance benchmark proposal | پروتکل آزمون هم‌سنخ آینده
**No performance claim is made until recorded below.** Owner reported sub-second Inbox for QuietBox 3.2.0; keep that as owner evidence, not lab-measured p95. Current source design baseline [3.2 acceptance](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/QuietBox-3.2-Acceptance.md).

| Scenario | Measurement | Proposed QuietBox acceptance | فارسی |
|---|---|---|---|
| Cold/warm inbox | first meaningful rows (not splash/spinner); separate full index; at least 20 runs per condition, median/p95 | owner observation <1s is historical; proposed same-device warm p95 <1s and cold p95 <2s, calibrate against baseline; no regression against previous signed build | زمان ردیف واقعی، آمادگی نمایه کامل جداگانه؛ حداقل ۲۰ اجرا |
| Open chat + back | time from tap to visible interactive bubbles, preserved scroll | no blank flash; no lost selection/scroll; measured p95 no regression | بدون پرش یا گم‌شدن اسکرول |
| Search known contact | exact normalized number/name then body match; verify pinned state | exact contact at top while query active; pins return to original state after clear | مخاطب دقیق اول، پین دست‌نخورده |
| OTP | valid Persian/Latin 4–8 digit fixture (parser policy), numbers in ordinary SMS, amount & last-four account | copy exact recognized value only; unrecognized remains text; no false action; obey category/private/lock-screen scope | کپی فقط کد شناسایی‌شده |
| Header/menu | measure header/list bounds before/after, dismiss, translated labels | no list reflow, 3 horizontal actions, 48dp hit targets; one tap dismiss | منوی شناور سه‌تایی بدون تغییر ارتفاع |
| Long press multiple numbers | choose one of 2+ endpoint numbers, same name collisions | exact endpoint copy/chat/category/spam remains; style tokens, readable masked display if privacy requires | انتخاب دقیق شماره با ظاهر هماهنگ |
| Accessibility | TalkBack + switch/keyboard, 200% font and Arabic/Persian RTL | focus return, semantic role/state, clipping none; no hardcoded direction, sufficient contrast | بازگشت تمرکز، نقش مناسب، بدون برش |
| Finance round-trip (future) | transaction detail → exact SMS → same filtered transaction, missing source | stable source identity; missing/ambiguous path never guessed, report includes only confirmed ledger records | هویت ثابت منبع و بازگشت امن |
| Offline/role loss | airplane mode, role revoked, process killed mid-action | cached content annotated, permission recovery, no illegal SMS read/write; no false success | بازیابی مجوز و پیام وضعیت صحیح |

Record model/OEM, Android level, app version/commit/signature provenance, synthetic thread count, locale, screen width/font scale, cold/warm state, battery/thermal conditions, timings/raw values and failures. Test on minimum supported API plus recent Android and actual popular OEM; emulator assertions are not physical-device performance. Preserve test evidence before closing issues. No actual app execution is in scope for this documentation activity.
