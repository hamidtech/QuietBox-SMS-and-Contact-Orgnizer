# Scope coverage and validation | پوشش کار و اعتبارسنجی

**Method:** freeze the main and archived Lab commits, separate source observations from historical claims, review official benchmark references, document prioritized decisions, assemble the bilingual artifact, and independently review. This is a documentation snapshot, not an Android release.

**روش:** تثبیت مبنای commit، تفکیک مشاهده از ادعای تاریخی، مرور منابع رسمی، ثبت تصمیمات پیشنهادی، یکپارچه‌سازی مستندات و بازبینی مستقل. هیچ بیلد جدید اندروید به این کار وابسته نیست.

## Coverage matrix | ماتریس پوشش

| Workstream / مسیر | Output / خروجی | Evidence grade / کیفیت | Boundary / مرز |
|---|---|---|---|
| Asset inventory and historical sources / دارایی و تاریخچه | History, branch/issue/PR/feature inventories and historic decisions | Pinned repo / داده منبع | No guarantee every former conversation or removed artifact was recoverable. |
| Product principles and international strategy / بنیان و راهبرد | Foundations, market and business strategy | Owner-approved scope + research / دامنه و تحقیق | Market size, revenue and willingness-to-pay not validated by surveys. |
| Reference market / مراجع | 15 messaging, 5 finance; source registry and benchmark | Official docs + repo metadata | 14 repository last-commit dates verified; six Unknown; installed builds not tested. |
| UX / طراحی و تعامل | UX audit, screen inventory, Lab scope, finance UX and reuse | Historical lab and owner evidence | No new Android screenshots/device tests; third-party UI not cloned. |
| Architecture/data/source / کد و معماری | Architecture, source-code review, data lifecycle, technical inventory | Static source pinned main | No new executable compiled. |
| API, integration, infrastructure / API و زیرساخت | Data boundaries, manifest, operations and delivery | Source/CI metadata | No claim of full production runtime protection. |
| Security, privacy, licensing, cost / امنیت، حریم و مجوز | Threat review, licensing, operating-cost implications and risk register | Source & public official docs | No penetration test, legal audit, full transitive SBOM or paid-market estimate. |
| Performance, quality / کارایی و تست | Historical CI, local script tests, owner observation, test design | Mixed historical + static | Real-device p95, all supported OS/locale tests not run. |
| Requirements, roadmap, decisions / نیازمندی و مسیر | PRD, traceability, new finance scope, decision proposals and roadmap | Proposed, linked to evidence | Not authorization to edit product issues or code. |
| Knowledge website / سایت دانش | Bilingual static documents, full source and data registers | Local build and publication checks | Interface state is stored locally; machine registers not independently translated. |
| Independent review / بازبینی | Cross-stream consistency and publication checks | Reviewer findings | Review is not certification. |

## Evidence status vocabulary | واژگان وضعیت شواهد

- **Observed:** current pinned source or actual tool output. / مشاهده مستقیم.
- **Historical:** earlier CI run, Lab audit or owner's device report; date/context retained. / شواهد تاریخی با محدوده.
- **Proposed:** recommendation or acceptance gate awaiting implementation and approval. / پیشنهادی.
- **Unknown:** not confirmed by reviewed sources; not scored as absent. / نامعلوم.
- **Not run / blocked:** test has not been executed or environment cannot provide it. / اجرا نشده یا مانع محیطی.
- **Not applicable:** dimension does not apply to the compared product. / نامرتبط.

## Required next validation | اعتبارسنجی در مرحله پیاده‌سازی آینده

| Evidence gap / شکاف | Minimum next action / قدم بعدی | Entry criteria |
|---|---|---|
| Cold/warm inbox performance | Real supported devices; repeated cold/warm starts and full-index timing; record P50/P95, corpus size and OS | Signed candidate with consistent build provenance |
| Privacy and backup | Wrong password, corruption, plaintext warning, screen lock, process death, permission revocation; never use actual personal SMS in public reports | Privacy design decision and test fixtures |
| Internationalization | English, Persian, other RTL, non-ASCII digits, locale/timezone, TalkBack and 200% font | Named devices and fixtures |
| Finance | Ground-truth synthetic/bespoke consented redacted bank formats; precision/recall by bank and event class; duplicate, reversal, transfer, currency and evidence link | Financial module proposal approved; no public raw SMS |
| Contact menu / long press | Horizontal floating menu, no layout resize, rounded chooser, accessible focus/escape/touch; validate both RTL/LTR | Prototype owner approval |
| Documentation/site | Verify generated checksums, navigation, search, keyboard, themes, narrow viewport, public-safety and main/workflow invariants | Static-only artifact; no release or app mutation |

The eventual QA record must report concrete executed tests rather than marking every proposed gate PASS. / فقط آزمون‌های واقعاً اجرا‌شده می‌توانند PASS باشند.

## Priority reconciliation | تطبیق اولویت‌ها

The consolidated roadmap is the proposed release-triage view. Engineering gap severity and UX reuse/research priority are different axes, not competing issue priorities; P0 in UX research denotes protecting a baseline before design exploration, not a newly confirmed release-stopping bug. Preserve issue #95 as proposed P1 backlog measurement, ENG-03 as P2 engineering optimization unless a measured regression changes severity; #86 and ENG-10 as P2 release-triage styling, earlier UX priority as a design study order. No new P0 issue has been created or confirmed. / اولویت‌های مهندسی، پژوهش UX و تریاژ انتشار یکسان نیستند. P0 پژوهش UX به معنی حفاظت از رفتار موجود است نه باگ توقف انتشار. معیار تصمیم انتشار نقشه راه است؛ مورد ۹۵ برای سنجش P1 و اصلاح ظاهری ۸۶ P2 است.

## Executed documentation QA | آزمون انجام‌شده مستندات

**2026-12-30, separate reviewer:** verified static source/catalog/search integrity, generated manifest hashes, JSON/CSV counts, JS syntax, safe handling of malicious Markdown links and raw executable HTML examples, and publication-tree exclusion of app sources/workflows/keys/APKs. No suspicious private-key/token or Iranian mobile-number patterns found in the public document sample; not exhaustive disclosure certification. Corrected interpretation of owner acceptance, benchmark protocol, relative links, malformed hash route, skip link and Persian-digit normalization before publication.

**Live public Chrome check:** opened the dedicated HTTPS domain; verified 37 documents and 10 chapters, true inventory counts, local Vazirmatn, 1363×936 viewport without page-level horizontal overflow, Persian search (17 results for پیامک), an English finance document, FA/EN RTL/LTR change, dark and paper themes, font adjustment, bookmark and mark-as-read, resume last document, heading deep link (target top 90px, progress 99%), table sort (ascending), chapter filter, title sort and pagination. Restored test bookmark/read flags and reader settings. Two visual refinements followed: hide the mobile menu button on desktop and remove duplicate document title; tighten narrow toolbar and initial chapter disclosure.

**مرور زنده و ممیزی مستقل:** دامنه HTTPS، ۳۷ پرونده در ۱۰ فصل، جست‌وجوی فارسی، ناوبری دوزبانه، جدول و فیلتر، تم روشن/تیره/کاغذی، نشانک، علامت خوانده‌شدن، ادامه مطالعه، تغییر فونت و پرش به سرفصل بررسی شده‌اند. عرض دسکتاپ ۱۳۶۳ پیکسل بدون سرریز افقی کل صفحه بود. دو اصلاح نهایی ظاهری انجام شد.

**Not run / اجرا نشده:** local Chromium binary unavailable; browser extension unavailable, cloud browser fixed desktop viewport. Independent mobile-width visual checks (including 320/360/768), screen-reader walkthrough, cross-browser checks and WCAG certification are not claimed. CSS includes breakpoints and focus/reduced-motion support; actual mobile-device validation remains necessary. No new Android build, device test or competitor native test was performed. / آزمون مستقل بصری موبایل و چندمرورگری، TalkBack و گواهی دسترس‌پذیری اجرا نشده‌اند.
