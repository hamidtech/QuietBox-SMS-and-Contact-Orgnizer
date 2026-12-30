# Decision, risk and research register | ثبت تصمیم‌ها، ریسک‌ها و خلأهای پژوهشی

The historic [31 owner decisions](../09-registers/owner-decisions.json) preserve the wording in the exact current-source historical master backlog. The following current-level register resolves precedence and marks proposals clearly without changing the tracker.

۳۱ تصمیم تاریخی مالک در ثبت ساختاریافته حفظ شده‌اند؛ در جدول زیر تصمیم فعلی از پیشنهاد جدید و موارد نیازمند تصمیم تفکیک شده‌اند.

## Decision register | ثبت تصمیم

| ID | State / وضعیت | Decision / تصمیم | Constraint and provenance |
|---|---|---|---|
| PD-01 | Approved historical / تأیید تاریخی | SMS-only, Android default role, local-first; no MMS/RCS/cloud sync. / تنها پیامک متنی، نقش پیش‌فرض و محلی‌محور. | [Vision](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/Product-Vision.md), [exclusions](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/Rejected-Features.md), master D31 |
| PD-02 | Approved historical | Conversation-first, durable drafts by exact number, scope-limited actions, Undo. / گفتگو اول، پیش‌نویس شماره دقیق، اقدام محدود و قابل بازگشت. | [Feature decisions](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/Feature-Decisions.md) |
| PD-03 | Approved historical | Advisory spam; D20 explicit Block/Spam beats simultaneous Allow and exposes conflict; urgent only alerts. / تقدم صریح مسدود/هرزنامه، نمایش تعارض؛ فوری فقط اعلان. | [D20](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/QuietBox-3.0-Master-Backlog.md#2-decision-register-owners-numbered-replies) |
| PD-04 | Approved historical | Exact SIM, manual uncertain retry, no fabricated read receipt or auto-overdue send; two-minute tolerance for schedule. / سیم دقیق، تلاش مجدد دستی، بدون رسید خواندن ساختگی و ارسال دیرکرد پنهان. | D08–D12 |
| PD-05 | Approved historical | Optional encrypted backup, authentication/Private Inbox, optional recent-app redaction. / پشتیبان رمزنگاری اختیاری و قفل، صندوق خصوصی، محافظ نمایش اخیر. | D26–D29, [#98](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/98) |
| PD-06 | Approved current functionality, visual revision | Header tap floating horizontal Copy / Category / Spam, no expanded layout; long press keeps number actions, rounded tonal styling. / مدل تعامل تأیید، ظاهر باز است. | [#86](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/86), [3.2 acceptance](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/QuietBox-3.2-Acceptance.md), later owner feedback |
| PD-07 | Owner sampled acceptance | 3.2 OTP, search/pin, reply, Inbox under 1s. Regression feedback corrected from needs improvement to good. / تأیید نمونه‌ای؛ تست دقیق باقی. | Project conversation, not ticket closure or independent performance measurement. |
| PD-08 | Approved current | Design Lab archive individual studies; shared fictional ledger and evidence bidirectionality; Vazirmatn/IRANYekan preference implemented in archive as Vazirmatn. / آزمایشگاه مستقل و داده مصنوعی، وزیرمتن برای فارسی. | [Lab README](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/archive/design-lab-v4.2/README.md), [audit](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/archive/design-lab-v4.2/docs/AUDIT.md) |
| PD-09 | Approved discovery only | Finance request: card-to-card received, deposits/withdrawals, bank/person/account breakdown, Jalali filtering, charts, source links explored in Lab. / ثبت ایده مالی و کشف. | [#116](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/116), project conversation. No production implementation approval. |
| PD-10 | Approved current | International market from inception; documentation FA+EN, Android + Lab + future finance. / بازار جهانی از ابتدا، مستندات فارسی/انگلیسی، محدوده سه‌بخشی. | Owner's master-prompt approval. |
| PD-11 | Approved documentation only | Public non-sensitive documentation; independent branch without Actions or merge. / مستندات عمومی غیرحساس، شاخه مستقل بدون اکشن و ادغام. | Owner's master-prompt approval. Not general authority for product release. |
| PD-12 | Rejected / historical scope | Play publication 3.0; no current reversal. / پروژه انتشار Play رد شده و تصمیم معکوس نداریم. | D31; international target alone does not supersede. |
| PD-13 | Explicit release prohibition for prior candidate | Merge and permanent sign 3.2 private only; do not publish Release. / ادغام و امضای خصوصی مجاز، انتشار ممنوع. | Earlier owner's authorization; not assumed for any new runtime build. |
| PD-14 | Proposed / needs owner | Select an original visual direction for menu design and broader consistency. / زبان طراحی جدید و منوی شناور نیازمند انتخاب. | Compare lab inspiration, current brand and accessibility; preserve behavior. |
| PD-15 | Proposed / needs owner | Choose supported finance banks/locales, type/currency semantics, storage/deletion/backup, consent and accuracy thresholds. / انتخاب بانک، نوع و واحد، حریم خصوصی و معیار صحت. | FIN-01–12 discovery. |
| PD-16 | Proposed / needs owner | Distribution channels, pricing, support model, market segmentation and any telemetry. / توزیع، قیمت، پشتیبانی، سگمنت و دورسنجی. | No market metrics or consent-backed analytics established. |

Decision precedence: newer owner choices supersede historical conflicting instructions at the same scope; no broad inference beyond the explicit scope. Architecture constraints and safety gates remain in force unless a documented, compatible replacement is approved.

تقدم تصمیم: انتخاب جدید مالک در همان دامنه مقدم است؛ تعمیم مجوز به حوزه‌ای دیگر ممنوع. حدود معماری/ایمنی تا تصویب جایگزین سازگار برقرار هستند.

## Risks | ریسک‌ها

Likelihood here is qualitative hypothesis, not measured frequency. “High impact” means credible product harm or release blocker, not observed current failure.

| ID | Risk / ریسک | Impact | Mitigation / کنترل | Evidence required |
|---|---|---|---|---|
| RK-01 | Classifier or provider fault conceals legitimate SMS / پیام مهم پنهان شود | High/P0 | Separate receipt/notification/classifier, trusted explicit suppression, durable reconciliation. | #75 fault/lifecycle test matrix + device check |
| RK-02 | Wrong recipient/SIM, duplicate or uncertain send / گیرنده/خط اشتباه یا ارسال تکراری | High | Exact endpoint; no silent line fallback; manual retry; callback/journal. | #81/#82, real carrier cases |
| RK-03 | Wrong deletion or restore operation / حذف یا بازیابی اشتباه | High | Scoped preview, identity validation, staged Undo, restore progress and no auto-send. | Provider fault/concurrency + upgrade tests |
| RK-04 | Private information leaks through ordinary surfaces / نشت حریم خصوصی | High | Redact/private authentication, filter widgets/logs/search/finance, audit links and backup. | Threat model and #98 cross-surface checks |
| RK-05 | Attractive design regresses performance or accessibility / ظاهر جدید باعث افت سرعت یا دسترس‌پذیری شود | Medium/high | Preserve menu bounds/gestures, tonal contrast, TalkBack, RTL, large text, reduced motion. | #86 design approval and test evidence |
| RK-06 | Owner success sample mistaken for full release / تست نمونه‌ای با انتشار اشتباه گرفته شود | High | Explicit source/test/owner/release checklists and protected issue tracker. | Exact evidence per gate |
| RK-07 | Large Inbox data delays or yields stale provisional results / کندی یا داده موقت ناسازگار | High | Index off main, bounded pagination, separate first-content/full-ready, restrict history actions until authoritative. | #95 cold/warm p50/p95, scale/role tests |
| RK-08 | Finance SMS misparse, duplicate or incorrect unit/currency / مبلغ/واحد غلط یا تکراری | High | Typed parsers, provenance, review confidence, exact money type, currency partition, tests. | Independent supported-template precision/recall, exact totals |
| RK-09 | Wrong inferred counterparty/account / نسبت‌دادن غلط شخص یا حساب | High | No name-only joins; unknown/masked fields; explicit corrections and evidence. | Identity ambiguity and duplicate cases |
| RK-10 | Finance feature causes excessive permission or collection / دسترسی یا جمع‌آوری بیش از نیاز | High | Local-only opt-in, minimization, no bank credential, no new analytics, privacy review. | Data flow, lifecycle and public docs privacy audit |
| RK-11 | Distribution policy/compatibility undermines target market / مانع توزیع بازار جهانی | Medium/high | Keep current signed channel, investigate restrictions separately, explain scope, no implied Play approval. | Platform documentation and owner distribution decision |
| RK-12 | Lab imitation or simulations mistaken for production / شباهت یا شبیه‌سازی با تولید اشتباه شود | Medium/high | Independent visuals, attribution/licensing, label synthetic signals and route/test limits. | Reuse review, audit and physical device tests for production |
| RK-13 | Archive branch or fixture lost / حذف تاریخچه یا فیکسچر | Medium/high | Verify ancestry, tag, PR and runtime references before deletion; preserve dedicated design/fixture branches. | Fresh branch topology + consumers |
| RK-14 | Documentation exposes sensitive/private material / نشت در مستندات عمومی | High | Publish allowlisted text/synthetic data only; do not include keys, credentials, raw device messages, contact/account data or private artifacts. | Public branch/site contents and secret/privacy scans |
| RK-15 | CI stalls or uses wrong artifact / گیر CI یا امضای کاندید اشتباه | High | Bounded jobs, diagnostics, no silent skip, exact candidate verified; restricted doc-only exception for private signing. | [#114](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/114), [#117](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/117); CI/metadata gates |

## Known unknowns and research proposals | پرسش‌های باز

| Gap / خلأ | Evidence presently missing | Resolution / اقدام |
|---|---|---|
| Current public stable version and availability | Public release endpoint not independently rechecked within this section; changelog alone insufficient. | Verify live releases before release-facing statement. |
| Inbox performance characterization | Owner report <1 s but device, history size, warm/cold, p95 and index readiness not recorded. | Repeat with named reference profiles; user-visible and full-index timings. |
| Independent classifier performance | Persian/mixed external representative corpus unverified by this product work; synthetic model evidence not generalization. | Define consent/anonymization process, independent labeled set, false-positive harm measure. |
| App Lock completeness | Historical docs call prototype while newer changelog shows features; not an independent privacy audit. | Code and runtime audit across all entry points, notification/backup/lifecycle. |
| Full regression case results | Owner corrected qualitative feedback; no enumerated detailed case report. | Trace impacted requirements, CI and physical cases, record pass/fail/not-run. |
| Native adoption/market | No verified installations/active users, pricing, retention, TAM or demand estimates. | Consent-based interview and evidence-first market research; avoid publishing numbers. |
| Finance template coverage | Design Lab contains only fictional records; source-linked UX tested, not real parser accuracy. | Pilot template taxonomy, approved fixture plan, independent validation, explicit currency and date rules. |
| Brand updates | Owner dislikes current floating and long-press visuals; specific replacement design not chosen. | Compare 2–3 original alternatives using neutral task criteria and existing brand tokens. |
| Archive ref ancestry | Branch names returned but not complete current commit DAG and consumer evidence. | Fresh compare and references before any cleanup. No deletion in this task. |
| Documentation source prompt and recurrent maintenance | Preserve versioned master documentation, link evidence and re-run audit after material behavioral changes. | Periodic manual review may be proposed; no schedule or action automation under current approval. |

## Reuse strategy / راهبرد استفاده مجدد

**Reuse now:** existing canonical feature IDs, user stories, design tokens/icons, Android provider contracts, Room/DataStore boundary, existing test harnesses, documented skills, local classifier/rule concepts, exact source traceability, verified archive fixtures.

**Explore only:** Lab interaction principles, shared synthetic ledger model, source link, filters/overview and correction flow. Native integration requires data/permission and performance design; cannot translate prototype JavaScript into production architecture indiscriminately.

**Do not copy:** proprietary application screens/assets or branding, raw financial/SMS datasets, credentials, private APK/signing material. Upstream open resources must retain licenses. Do not promote historical branch instructions to current execution requirements without review.

**استفاده فعلی:** شناسه‌ها، داستان‌ها، توکن طراحی، قرارداد اندروید، ابزار تست، مهارت‌ها، مفاهیم قواعد و فیکسچرهای موجود. **فقط کشف:** الگوهای تعامل آزمایشگاه و مدل مصنوعی مالی. **عدم کپی:** ظاهر/دارایی اختصاصی، داده خصوصی، اطلاعات بانکی و امضا؛ رعایت مجوز منابع آزاد.

