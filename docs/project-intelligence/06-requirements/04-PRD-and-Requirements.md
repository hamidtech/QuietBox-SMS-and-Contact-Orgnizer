# Product requirements and traceability | نیازمندی‌های محصول و ردیابی

**Document purpose:** reconcile the existing Android product, near-term design improvements and finance discovery. This is a versioned documentation specification draft; not permission to implement unapproved product features. For the original detailed 59 requirements and 31 decisions, see [master backlog](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/QuietBox-3.0-Master-Backlog.md); structured crosswalk in [historical requirements](../09-registers/historical-requirements.json). Reference IDs below are new documentation IDs, not newly created GitHub issues.

**هدف:** تطبیق محصول فعلی اندروید، بازنگری طراحی نزدیک و کشف مالی. این سند مشخصات پیشنهادی است نه مجوز پیاده‌سازی. شناسه‌های جدید فقط برای ردیابی در مستندات هستند و تیکت جدیدی در گیت‌هاب ثبت نشده است.

## Requirement status legend | راهنمای وضعیت

- **SRC:** Documented source behavior; runtime not automatically proven. / رفتار مستند در منبع، نه اثبات روی دستگاه.
- **OWNER:** Sampled owner acceptance, distinct from ticket closure. / تأیید نمونه‌ای مالک مستقل از وضعیت تیکت.
- **REV:** Explicit owner request for refinement/design revision. / درخواست صریح بازنگری.
- **DISC:** Discovery only, acceptance targets proposed. / مرحله کشف و معیار پیشنهادی.
- **GATE:** Release or safety requirement; proof required at the relevant layer. / شرط ایمنی/انتشار که باید در لایه مناسب اثبات شود.

## Android core / هسته اندروید

| ID / State / trace | Requirement / نیازمندی | Acceptance — measurable or observable |
|---|---|---|
| QB-R01 SRC/GATE · R01 #75 | Persist eligible incoming SMS independent of optional classification; preserve privacy and explicit silence. / ثبت پیام قبل از طبقه‌بندی؛ رعایت حریم خصوصی و سکوت صریح. | Fault-injected timeout, exception, restart and concurrent arrival yield durable receipt and at-most-one eligible alert; no silent loss. Explicit block still silent; protected content stays redacted. |
| QB-R02 SRC/GATE · R02–R03 #79 | State is truthful: Sending/Sent/Delivered/Failed/Unknown; never infer read; safe explicit retry. / وضعیت واقعی و تلاش مجدد صریح. | Late/missing/duplicate callbacks and multipart failure preserve exact original attempt; ambiguous state requires user confirmation; carrier result verified separately. |
| QB-R03 SRC/GATE · R04/R07 #80 | Provider authority; reconcile read/delete/trash/undo with identity and exact scope. / مالکیت Provider و هماهنگی دامنه خواندن/حذف/بازگردانی. | Simulated provider error, role loss, process death, concurrent arrival, stale ID and undo do not modify unrelated rows. |
| QB-R04 SRC/GATE · R05 #81 | Exact endpoint and active SIM; fixed/last-used/ask preferences; no fallback. / شماره دقیق و خط فعال؛ عدم جایگزینی پنهان. | A removed line, eSIM change or unavailable permission blocks/requires choice; verify group, retry and scheduled path. |
| QB-R05 SRC/GATE · R06 #82 | Scheduled send, cancel/edit/send now, overdue user recovery. / زمان‌بندی، ویرایش و لغو، ارسال فوری و بازیابی دیرکرد. | Simultaneous edits/reboot/restore don't duplicate sends. Preserve owner-approved two-minute dispatch tolerance; do not silently send missed items outside policy. |
| QB-R06 SRC/GATE · N01–N09 | Read exact verified contact scope and distinguish latest/all deletion; configure privacy and notifications. / دامنه دقیق خوانده‌شدن، حذف اخیر/همه و حریم اعلان. | Multi-number verified contact mark-read excludes unrelated/post-cutoff arrivals; grouped delete confirms scope/undo. Test lockscreen, notification policy and physical OEM behavior. |
| QB-R07 SRC · N10–N11 #85 | Optional bubbles/widget, user picks exact contact; no automatic send. / حباب و ویجت اختیاری، انتخاب گیرنده دقیق. | Off by default where approved; saved endpoint validated at launch; authentication and name-hiding work; OEM support shown honestly. |
| QB-R08 SRC · I01–I09 #89 #90 #17 | Inbox density/sort/filter/categories; explicit bulk scope, identity vs intent, safe catalog change. / تراکم، فیلتر و دسته‌بندی؛ دامنه اقدام صریح و تغییر کاتالوگ امن. | Stable selection scope, clear empty/loading states; user selects future/existing/all category impact; rollback stale/incomplete catalog changes; no silent broad deletion. |
| QB-R09 SRC · C02–C08 #87 #88 | Unread-first and saved-position navigation, contextual multi-select, exact text actions, search/metadata/segment/delay. / ناوبری اول خوانده‌نشده، انتخاب زمینه‌ای و امکانات متن. | Verify unread anchor then resume; copy/share/reply/search exact text and endpoint, correct direction; canceled delayed send remains draft, no duplicate. |
| QB-R10 SRC/GATE · S01–S09 #91 #94 #18 | Advisory local classifier, independent reviews and understandable Basic/Advanced rules. / تشخیص مشورتی، صفحه مرور مستقل و قواعد قابل توضیح. | Explicit block/spam supersedes simultaneous allow (conflict shown); allow prevents automatic spam; urgent alters alert only. Confirm/undo scoped; independent corpus evidence required for generalization. |
| QB-R11 SRC/GATE · P01–P06 #97 #98 #99 | Local backup restore, optional encryption and strong Auth/Private Inbox, role lifecycle. / پشتیبان محلی اختیاری رمزنگاری‌شده و قفل/صندوق خصوصی. | Interrupted restore, wrong password, incompatible archive, permission loss and signed upgrade leave safe recoverable states; no unintended send. Private records excluded from ordinary widgets, index, previews, clipboard leak paths. |
| QB-R12 SRC · P07 #21 | Optional Welcome and replayable isolated practice; clear role/MMS limitations. / خوشامد و تمرین اختیاری و مستقل؛ توضیح محدودیت نقش و MMS. | Every declared lesson has either actual safe practice or explicit preview; synthetic exercise never touches provider/live contacts or sends. |
| QB-R13 SRC/GATE · P08 #100 #117 | Compatible APK update, signed provenance, private vs public delivery. / به‌روزرسانی سازگار و امضای قابل ردیابی؛ تفکیک خصوصی و عمومی. | Verify exact candidate/version, established certificate continuity, physical upgrade, and explicit publication authorization. No replacement signing secrets. |

## QuietBox 3.2 acceptance and next design | پذیرش ۳.۲ و طراحی بعد

| ID / status / issue | Requirement | Acceptance and later work |
|---|---|---|
| QB-R14 OWNER · B01 [#111](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/111) | Allowed OTP preview shows useful message/code rather than only “verification code”; explicit hidden-code preference and public lockscreen/auth redact. / نمایش متن و کد در پیش‌نمایش مجاز بدون حذف تنظیم حریم خصوصی. | Owner approved sampled test. Verify previously saved preferences, private lock and auth, clipboard. Keep issue closure separate. |
| QB-R15 OWNER · B02 [#110](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/110) | All-message search prioritizes exact then partial contact relevance before message hits; pins don't hijack ranked search, ordinary pin state preserved. / تقدم مخاطب دقیق در جست‌وجو؛ حفظ سنجاق در صندوق عادی. | Owner approved. Test ambiguous aliases, non-contact text, clear query and restore ordinary pinned identity. |
| QB-R16 REV · B03 [#86](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/86), D01 | Header tap opens horizontal floating anchored Copy/Category/Spam; no layout expansion or shifting thread. Long press keeps useful exact-number chooser with rounded tonal styling. / منوی سه‌عملی افقی شناور بدون بازشدن هدر؛ نگه‌داشتن طولانی با انتخاب شماره گرد و همرنگ. | Functional invariants still mandatory. Owner clarified the current behavior was acceptable; future visual refinement remains desirable. Explore new original visual alternatives using brand, minimal motion/reduced motion, RTL, large fonts, edge repositioning, focus and dismiss. Explicit visual acceptance needed. |
| QB-R17 OWNER · B04 [#109](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/109) | Attractive branded reply indicator and readable preview without raw greater-than prefix; transport quote remains interoperable. / نشانه زیبا برای پاسخ، نه علامت خام؛ حفظ متن پیامک سازگار. | Owner approved preview. Check original body, quote matching, fallback for unsupported message and screen-reader label. |
| QB-R18 OWNER + GATE · T01–T04 [#95](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/95) | First meaningful Inbox quickly available; no stale leaks or history-action hazards while full index builds. / اولین ردیف واقعی سریع با عدم نشت و جلوگیری از اقدام روی شاخص ناقص. | Owner reported under one second. Need cold/warm reference hardware, data counts, p50/p95 and full index readiness; interactions remain responsive and no category/pending-delete/moved inconsistency. |
| QB-R19 SRC/GATE · Q01–Q03 | Comprehensive regression evidence across changed and protected behavior. / پوشش پسرفت برای رفتار تغییر کرده و محافظت‌شده. | Owner later corrected initial “needs improvement” to good. This does not replace CI, test matrix, device evidence or future design review; trace tests to exact commit. |

The owner approved the B03 interaction model but not current aesthetics; do not reopen OTP or search simply because the next design evolves. Conversely no acceptance claim is made about every unresolved older issue.

تأیید مدل تعامل B03 به معنی تأیید ظاهر فعلی نیست؛ OTP یا جست‌وجو صرفاً به‌دلیل بازطراحی ظاهر نباید دوباره به کارکرد ناقص برگردند. پذیرش تمام مسائل قدیمی نیز از این چند تست نتیجه نمی‌شود.

## Future finance (issue #116): discovery PRD | مشخصات کشف مالی آینده

Goal: read already received supported financial SMS locally, build interpretable records and establish causal source links. No bank connection. Core message experience remains fast and correct even if finance parsing is unavailable or disabled.

هدف: استخراج محلی داده از پیامک‌های بانکی پشتیبانی‌شده، رکورد شفاف و اتصال به پیام اصلی. بدون اتصال بانکی و بدون اثر منفی بر صندوق پیام.

### User journey | سفر کاربر

1. Optional finance onboarding explains coverage, sensitive derived data, same-device storage, uncertainty and controls. User opts in and chooses scope. / فعال‌سازی اختیاری و توضیح حریم خصوصی، پوشش و عدم قطعیت.
2. Incremental scan/backfill shows progress and supported banks/templates; unsupported entries don't silently become transactions. / اسکن مرحله‌ای با نمایش پیشرفت و قالب‌های پشتیبانی‌شده.
3. Dashboard displays incoming, outgoing, net movement and counts in selected currency/date/account/bank views; show review/excluded count. / مرور ورودی، خروجی، خالص و تعداد؛ تفکیک موارد نیازمند بررسی.
4. Transaction detail shows original SMS reference, parsed fields, confidence/ambiguity, duplicate/reversal status, user correction, excluded state. / جزئیات قابل اصلاح با مرجع و ابهام.
5. “View source SMS” opens exact message in context, highlighted; message shows “view registered transaction” only if valid authorized association. / اتصال دوطرفه دقیق، با رعایت احراز هویت.
6. Deletion, restore, disable finance, and private conversation handling follow an explicitly approved lifecycle; totals reconcile. / حذف، بازیابی، غیرفعال‌سازی و انتقال خصوصی طبق سیاست تصویب‌شده.

### Proposed requirements (DISC only; no implementation approval)

| ID | Requirement / نیازمندی | Proposed acceptance |
|---|---|---|
| FIN-01 | Scope and explicit opt-in / رضایت آگاهانه و دامنه | User can disable finance, review supported banks and parser version, and continue SMS normally. No network, no upload, no extra unrelated access. |
| FIN-02 | Preserve exact SMS evidence / حفظ شناسه مرجع | Each record has stable reference and identity validation; exact source-message route and reverse association; deleted/ambiguous source shows unavailable rather than linking a wrong SMS. |
| FIN-03 | Typed result / نوع رکورد | Recognize incoming card-to-card transfer, other deposit/credit, withdrawal/debit, fee, refund/reversal, internal transfer, balance-only, failed, unknown. Distinguish payment direction from type; uncertainty goes to review. |
| FIN-04 | Money and currency / مبلغ و واحد | Exact integer minor/base units or fixed decimal; keep parsed source unit, normalized currency and explicit conversion rules. No binary floating-point totals. Never mix currencies or assume rial vs toman. |
| FIN-05 | Duplicate and reversal / تکرار و برگشت | Duplicate SMS not double-counted; same amount/date alone insufficient. Own-account transfer not income/expense when verified; ambiguous transfer stays review. Link refunds/reversals without counting twice. |
| FIN-06 | Breakdown and filters / گروه‌بندی و فیلتر | Per bank/account/card/person where reliable, unknown separate; incoming/outgoing/net reconcile with transaction list under identical bank/account/date filters. Person grouping requires evidence, not same-name guessing. |
| FIN-07 | Calendar/timezone / تقویم و منطقه زمانی | Store stable timestamp and source evidence; user-selectable Jalali and Gregorian display, correct end/start boundaries and leap/date validation, timezone behavior documented. |
| FIN-08 | Overview and charts / نمودارهای مرور | Overview shows exact totals, time trend, category/bank/account filters and drill-down; accessible text/table equivalent; clear no-data/loading/error, currency partitions and exclusion explanations. |
| FIN-09 | Review and corrections / بازبینی و اصلاح | Show parsed evidence and missing fields; classify/confirm/exclude/edit explicitly; reversible local corrections separate from immutable parser provenance; rules preview impact prior to applying. |
| FIN-10 | Privacy and lifecycle / حریم خصوصی و چرخه عمر | Treat finance as sensitive; non-private views must not leak hidden account/transaction/message data; no full card/account in display by default, no analytics content, opt-in export/backup with explicit scope; deletion/restore policy owner-approved. |
| FIN-11 | Performance / کارایی | Background incremental updates with bounded resource budgets; Inbox receipt and first content not blocked; handle large history, cold start, role loss and reparse version changes. Define measured threshold before launch. |
| FIN-12 | Accuracy and generalizability / دقت و تعمیم‌پذیری | Test synthetic/no-real-data corpus first; then lawful consented/anonymized template fixtures, malformed texts, Persian/Latin digits, currency/unit mismatch, duplicate and reversal, incomplete fields, timezone. Report precision/recall by supported template, no production coverage claim until independently validated. |

### Sketch of data contract / طرح اولیه قرارداد داده

| Object | Key fields (proposed) | Rule |
|---|---|---|
| SMS evidence reference | provider row identity, immutable local correlation ID, address/date identity fingerprint; preserve existing provider authority | Do not duplicate raw SMS payload where a reference suffices; no bank credential or OTP in ledger. |
| Parse candidate | parser/template version, type/direction, money normalization, masked account suffix, identity confidence, source-time indicator, flags | Missing field remains unknown; avoid fabricating identity. |
| Reviewed ledger record | canonical local ID, evidence IDs, parse version, reviewed overrides, state, correction history | Original source immutable; edits auditably override; avoid duplicate entries. |
| Aggregate | explicit filter state, currency, counted rows, reviewed/excluded categories | Deterministic sum over eligible rows; reconcile list and chart. |

### Decision gates / تصمیم‌های لازم پیش از توسعه

- Initial bank/template list and corpus acquisition/consent, money-unit model, reversal and own-account transfer rules.
- Raw SMS lifecycle and deletion semantics, privacy policy for Private/Moved conversation source links, backup/export behavior, security threat model.
- Finance UX and dashboard/channel: where entry lives, which default period/currency, how ambiguous entries and sources appear.
- Technical architecture for parser storage, incremental job, versioning and migration, physical-device performance budget.
- Acceptance accuracy thresholds and regression evidence; no quote of synthetic Lab figures as real-world parser performance.

قالب بانک‌های اول، روش کسب نمونه رضایتمندانه، واحد پول، برخورد با انتقال داخلی/برگشت، حریم داده خصوصی، طراحی صفحه و بودجه کارایی و معیار دقت همگی پیش از پیاده‌سازی نیاز به تصمیم دارند.

## Design Lab traceability | ردیابی آزمایشگاه طراحی

[Archived README](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/archive/design-lab-v4.2/README.md) and [audit](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/archive/design-lab-v4.2/docs/AUDIT.md) describe separate 15+5 original studies, shared synthetic SMS ledger and route/state tests, with local font v4.2. The lab may inform originals such as source-link interactions, ledger correction, date filters, floating menus, tonal shapes and progressive disclosure. It cannot substantiate production bank coverage, app permission, SMS transport, device install, encryption or network services.

آزمایشگاه به‌عنوان منبع الگو برای ارتباط دوطرفه، اصلاح رکورد، فیلتر تاریخ، منوی شناور و طراحی مرحله‌ای قابل استفاده است؛ هیچ ادعای پوشش بانک، دریافت واقعی پیام، مجوز، رمزنگاری، نصب دستگاه یا شبکه از آن نتیجه نمی‌شود.

## Non-functional gates | الزامات غیرعملکردی

Security: local privacy by design; no secret, real SMS or finance fixture in public docs. Reliability: role loss and process death, provider authority, no unsafe send/delete. Accessibility: RTL/LTR, large text, screen readers, minimum touch target, non-color indicator, reduced motion. Performance: first usable vs full readiness, cold/warm and percentile evidence. Maintainability: stable IDs, tests tied to requirements, documented decision, incremental change. Release: exact source/artifact/owner authorization, signed upgrade, no uncontrolled Release.

امنیت و حریم خصوصی، تحمل از دست‌رفتن نقش و پردازش، جلوگیری از ارسال/حذف نادرست، دسترس‌پذیری، معیارهای واقعی سرعت، ردیابی تصمیم، توسعه افزایشی و کنترل انتشار غیرقابل حذف‌اند.

