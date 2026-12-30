# Backlog and roadmap | بکلاگ و نقشه راه

**Reconciliation snapshot:** 2026-12-30, remote main bd3454e21c7d1c71d795a55668548cf9fddf5db8.  
**اصل:** وضعیت فنی، پذیرش مالک و وضعیت تیکت مستقل‌اند. این سند پیشنهاد تعیین تکلیف است و تغییر عملی در issue، PR، برنچ یا انتشار انجام نمی‌دهد.

## 3.2 owner test reconciliation | تطبیق تست مالک

| User feedback / بازخورد | Live issue | Disposition / تعیین تکلیف پیشنهادی |
|---|---|---|
| Inbox under 1 second — accepted / زیر یک ثانیه تأیید | [#95](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/95) OPEN | Partial owner acceptance. Keep full benchmark outstanding: cold/warm timings, p50/p95, dataset, full index and jank/battery. Do not conflate first row with complete readiness. |
| OTP — accepted / کد تأیید تأیید | [#111](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/111) OPEN | Functional acceptance candidate. Verify privacy/explicit hide, then propose closure separately with owner-confirmed scope. |
| Search and pin — accepted / جست‌وجو و سنجاق تأیید | [#110](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/110) OPEN | Functional acceptance candidate. Preserve ranking and pin behavior in regression. |
| Floating menu — visual needs improvement / نیاز به بهبود بصری | [#86](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/86) OPEN | Keep open; design discovery with stable floating interaction; no header expansion. |
| Long press — visual needs improvement / نیاز به بهبود بصری | [#86](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/86) OPEN | Same issue; exact number chooser remains valuable and must be restyled consistently. |
| Reply preview — accepted / پیش‌نمایش پاسخ تأیید | [#109](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/109) OPEN | Functional acceptance candidate; preserve transmitted SMS quote and original link behavior. |
| Regression — later clarified good / توضیح اصلاح‌شده: خوب | Q01–Q03 cross-cutting | No generic “regression failed” issue based on corrected owner text; retain full automated and device regression obligations. |

Aesthetic change is not a permission to change behavior, nor does the successful sampled 3.2 test imply the whole 3.0 program is accepted. 

تغییر ظاهری مجوز تغییر رفتار نیست. تأیید چند سناریوی ۳.۲ به معنی پذیرش همه برنامه ۳.۰ نیست.

## Complete live open-issue list | فهرست کامل ۱۷ تیکت باز

Priorities below are proposed program triage, not mutations of GitHub labels. P0 safety precedes visual or new feature work.

| Issue | Theme / موضوع | Proposed priority | State and closure condition / وضعیت و شرط پایان |
|---|---|---|---|
| [#75](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/75) | Incoming notification loss / از دست‌رفتن اعلان | P0 | Prove fail-safe receipt/notification even when classification fails; explicit silence, private fallback, dedupe and failure recovery. |
| [#95](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/95) | Inbox latency / کندی صندوق | P1 | Owner sampled <1s; measured baseline, large history, warm/cold p95 and complete index readiness pending. |
| [#98](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/98) | App Lock and Private Inbox / قفل و صندوق خصوصی | P1 | Source changed; authentication, leak surface, role/deep-link, backup, widget and upgrade tests still needed. |
| [#81](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/81) | Per-contact SIM / سیم‌کارت مخاطب | P1 | Exact endpoint, unavailable SIM and all send paths; no silent fallback. |
| [#82](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/82) | Scheduled SMS recovery / بازیابی زمان‌بندی | P1 | Edit, Send Now, late dispatch, reboot/restore/cancel; no uncertain automatic send. |
| [#111](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/111) | OTP preview / کد تأیید | P1 verification | Owner accepted; prove privacy guard and record correct issue-level acceptance. |
| [#110](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/110) | Search / pin identity / جست‌وجو و پین | P1 verification | Owner accepted; regression tests and separately authorized closure. |
| [#94](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/94) | Rule Intelligence / قواعد هوشمند | P1/P2 | Explain impact, provenance, basic/advanced parity, exceptions/catalog health, undo and integrated reviews. |
| [#91](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/91) | Spam Review / مرور هرزنامه | P1/P2 | Preserve low-click workflow, safe scope, scenario regressions and undo. |
| [#96](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/96) | UI consistency / معماری و انسجام رابط | P1/P2 | Incremental refactor, icon audit, localized text, accessibility; shared design dependency. |
| [#86](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/86) | Contact menu and long press / منوی مخاطب | P2 visual | Owner accepted the current behavior after clarification; future appearance refinement remains proposed; choose new original brand-consistent concept, then verify layout/accessibility/RTL. |
| [#87](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/87) | Conversation interactions / گفتگو | P2 | Verify read-position, contextual multi-select, search, selection and metadata. |
| [#89](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/89) | Inbox density/sort/bulk / تراکم و کنش جمعی | P2 | Verify visible selection, action scope, empty states, sort and badges. |
| [#109](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/109) | Reply preview / پاسخ در پیش‌نمایش | P2 verification | Owner accepted; transport/UI regression and separately authorized closure. |
| [#85](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/85) | Widget and bubbles / حباب و ویجت | P2 | Device/OEM opt-in compatibility, exact recipient and privacy. |
| [#21](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/21) | Welcome/tutorial / آموزش تعاملی | P2 | Sandbox exists; full curriculum, device acceptance, optional replay and synthetic isolation. |
| [#116](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/116) | SMS finance / مدیریت مالی پیامکی | Discovery | Keep open; no production implementation or closure. Need template/data/privacy/UX scope and owner decisions. |

Source: GitHub open issue search, as-of audit date. Complete 96 records in [issue-inventory.json](../09-registers/issue-inventory.json). 79 closed issues are historical tracker records, not universal runtime passes. All 59 historical requirements map to current issue numbers via [historical-requirements.json](../09-registers/historical-requirements.json). Closure status from GitHub takes precedence over old handoff statements, but scope and runtime evidence can still be incomplete.

## Roadmap by gates, not calendar guesses | نقشه راه مرحله‌ای بدون تاریخ‌سازی

| Horizon / مرحله | Prerequisite | Deliverable / خروجی | Exit criteria / معیار عبور |
|---|---|---|---|
| H0 · Evidence & safety baseline / مبنای شواهد و ایمنی | Exact audited commit, owner-private report and live tracker | Traceability, tests for #75/#81/#82/#98 and known protected flows; measurement for #95 | P0 safety proven; source/test/device distinctions, no hidden release blocker. No newly approved release. |
| H1 · Design direction / مسیر طراحی | Lab reference research and stable QuietBox brand identity | Original options for #86, including tonal floating menu and number chooser; coherent contact/chat actions; #96 audit | Owner selects design; accessibility/RTL/motion and unchanged actions documented. |
| H2 · Incremental Android improvement / بهبود افزایشی | H0/selected H1 design, issue-first work authorization | Scoped fixes and integration of menu/chooser, #96 consistency, remaining interaction and rules packages; no unnecessary rewrite | Tests prove no speed, OTP, pin, reply, private-data or send/delete regression; exact signed acceptance build only after owner authorization. |
| H3 · Finance discovery / کشف مالی | Stable SMS data boundary, consent-aware discovery | Supported template proposal, data contract, privacy, UX, acceptance targets, fixture acquisition plan; prototype refined in Lab only | Explicit owner scope decision; no live production parsing claims. |
| H4 · Optional finance MVP / محصول مالی اختیاری | Approved H3 privacy, template and product decisions; architecture/performance gate | Opt-in local extraction, review queue, filtered totals, source-route roundtrip; supported limited locales/templates | Template accuracy evidence and deterministic totals; no impact on safety/privacy/Inbox performance; independent user acceptance. |
| H5 · International growth / رشد بین‌المللی | Core stable, validated language/country adapter strategy, distribution decision | Additional locales and supported finance/parser adapters, support docs and accessibility testing | Locale-specific QA and distribution/security/legal review; explicit release approval. |

H1 design discovery and H3 conceptual finance research may run in parallel because they do not touch Android runtime. Do not parallelize competing implementation edits without explicit integration baseline and dependency review. Sequence implementation so safety, provider authority and privacy constrain designs from the start. UI polish must not block urgent safety work; finance parser must not run on Inbox critical path.

پژوهش طراحی و کشف مفهومی مالی می‌توانند هم‌زمان باشند چون کد تولید را تغییر نمی‌دهند. اجرای واقعی باید با مبنای یکپارچه و وابستگی مشخص انجام شود. ایمنی، Provider و حریم خصوصی قبل از طراحی لحاظ شوند و پردازش مالی مسیر بحرانی Inbox را مسدود نکند.

## Release criteria | معیارهای انتشار

1. Source SHA identified, required changes mapped to existing issue and tests; no unrelated changes or secrets.
2. CI reports exact jobs, failures/skips/timeouts and artifact availability; bounded diagnostic strategy rather than deleting tests or blind retry.
3. Device acceptance of impacted user flows, private surfaces, physical carrier checks where relevant and signed in-place upgrade on a safe device; test fixture and measurements documented.
4. Exact package, version/code and permanent signing identity verified without changing keys. Private acceptance and public publication separate. Release remains explicit opt-in.
5. Owner confirms residual defects, any accepted limitation and issue/PR disposition. No auto-closing merely because PR merged.
6. Documentation-only changes do not rebuild Android unless relevant build inputs change; [#117](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/117) documents private artifact provenance exception after restricted metadata diff. Do not infer a general signing bypass.

مبنای دقیق، CI بدون حذف تست، آزمایش دستگاه/اپراتور، امضای ثابت و به‌روزرسانی سازگار، پذیرش مالک و مجوز جداگانه انتشار شرط هستند. مقررات محدود مستنداتِ #117 را نباید راه دورزدن کنترل انتشار تلقی کرد.

## Proposed Kanban mapping | مدل ساده مدیریت بکلاگ

- **Discovery:** problem evidence and constraints; no implementation.
- **Ready for specification:** owner decision and expected behavior known; acceptance planned.
- **Implementation authorized:** scoped issue plus branch and decision, no scope creep.
- **Needs verification:** code merged or available; relevant evidence still absent.
- **Owner accepted, pending disposition:** owner sampled/approved behavior; closure/release authorization separate.
- **Closed / Released:** explicit tracker state / actual public artifact independently verified.

در نتیجه، چهار مورد 3.2 که توسط مالک تأیید شده‌اند به‌جز عملکرد سرعت کلی دارای «نامزد پذیرش» هستند؛ #95 پذیرش سرعت نمونه‌ای و برنامه اندازه‌گیری باقی دارد. #86 در بازنگری طراحی است. #116 کشف است.

