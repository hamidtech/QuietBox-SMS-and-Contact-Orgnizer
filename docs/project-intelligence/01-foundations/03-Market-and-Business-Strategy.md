# Market & business strategy | راهبرد بازار و کسب‌وکار

**Status:** Recommendations and hypotheses to validate; no pricing, market sizing, distribution expansion or analytics collection approved. International target confirmed by owner. No actual market-share, revenue, customer or conversion metrics available in source evidence.

**وضعیت:** پیشنهاد و فرضیه برای اعتبارسنجی؛ قیمت، اندازه بازار، روش جدید توزیع یا جمع‌آوری داده تصویب نشده است. بازار هدف جهانی است؛ داده درآمد، سهم بازار، مشتری یا تبدیل در منابع موجود اثبات نشده است.

## Positioning | جایگاه

For Android users who need SMS as a practical daily inbox and want local organization, QuietBox combines fast conversations, safe controls, multilingual organization, contacts and optional future explainable financial insight. It differs from network messengers by focusing on the device's SMS rather than recreating online social networks or promising universal encrypted transport.

QuietBox برای کاربر اندرویدی است که پیامک را صندوق روزمره می‌داند و سازمان‌دهی محلی می‌خواهد: گفتگوی سریع، کنترل قابل بازیابی، دسته‌بندی چندزبانه، مخاطبان و در آینده بینش مالی توضیح‌پذیر. برخلاف پیام‌رسان شبکه‌ای، تمرکز روی پیامک دستگاه است؛ نه بازسازی شبکه اجتماعی یا وعده رمزنگاری سراسری انتقال SMS.

| Competitor / alternative class | What user may value | QuietBox response (proposal) | Avoid |
|---|---|---|---|
| OEM / standard SMS clients | Reliable integration, carrier/device behavior, familiar UI | Match critical SMS journey and provide clearer local organization | Claiming system privileges outside Android API or substituting RCS |
| SMS-specific specialist (e.g. Fossify, QUIK studies) | Low complexity, offline control, precise desktop-like actions | Faster scanning, unified contacts and explicit reversible workflow | Directly reproducing proprietary visuals/assets |
| Network messenger (e.g. Signal, Element, Telegram X reference studies) | Chat interaction craft, discoverability, accessibility, polish | Transfer relevant interaction principles, not protocols or network promises | Implying SMS encryption, real online calls/groups, feature parity |
| Finance apps (e.g. FinArt, Cashew, Actual, MMEX, Money Manager studies) | Transaction confidence, evidence, trends, accounts, correction | Distinct native SMS-derived local ledger with bidirectional evidence and explicit limits | Full accounting/banking product, live account or recommendation claims |
| Manual spreadsheet / phone search | User control, flexible evidence, zero new permission | Lower repetitive effort while letting user correct and exclude records | Pretending every bank SMS provides a transaction |

The [Design Lab archive](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/archive/design-lab-v4.2/README.md) documents 15 messaging and 5 finance studies. The audit records synthetic interactions and route checks rather than independent competitor adoption, customer demand or native parity. Use the separate comparative research chapter for source-specific analysis. 

آزمایشگاه ۱۵ طرح پیام‌رسان و ۵ طرح مالی را برای بررسی تعامل ثبت کرده است؛ شواهد پژوهشی با داده مصنوعی‌اند، نه اثبات تعداد مشتری یا تقاضای بازار. الگوهای مفید انتخاب شوند، نه کپی رابط و دارایی اختصاصی.

## International from inception | بین‌المللی از ابتدا

**Recommendation:** International core architecture and bilingual experience from inception; progressively add country and locale adapters for specialized classification, operator allocations, finance templates and calendar defaults. This is more durable than shipping a single country hard-coded throughout core logic or trying to support every bank on day one.

**پیشنهاد:** از آغاز هسته بین‌المللی و تجربه دوزبانه، اما افزودن تدریجی آداپتورهای کشور/زبان برای طبقه‌بندی، اپراتورها، قالب بانک و پیش‌فرض تقویم. نه سخت‌کد کشور واحد، نه وعده پوشش همه بانک‌ها از روز اول.

| Layer | Portable requirements | Locale specialization |
|---|---|---|
| Transport and identity | Android default SMS role, exact endpoint, normalized identifiers with original preserved | Calling-code parsing and national formats; no unsafe global stripping |
| Presentation | Resource keys, locale-aware format, scalable UI, RTL/LTR, mixed text, plurals | Persian font, Jalali display choice, local numeric grouping; keep English and other locales readable |
| Classification | Stable intent/category taxonomy, provenance, local feedback | Locale-specific training/evaluation, sender directory provenance, bank/OTP patterns |
| Finance | ISO currency + signed exact money amounts; original evidence; timestamps; unknown fields | Currency/unit conventions (including rial/toman disambiguation), bank template adapters, calendar, timezone |
| Support/release | Clear privacy statement, upgrade continuity, device coverage, honest feature matrix | Local language onboarding and disclosures; country/device-specific testing |

**No assumed geography:** Do not use the owner's location to infer market. Candidate launch markets must be ranked using user evidence, SMS use cases, language coverage, Android/device compatibility, permission/distribution constraints, and ability to obtain lawful, anonymized testing fixtures. Initial Persian/English usability and a Persian-first finance template pilot are recommendations, not exclusive targeting commitments.

## Distribution and business models | توزیع و مدل کسب‌وکار

The historic D31 decision explicitly rejects Google Play publishing as a 3.0 initiative. Current delivery through signed GitHub APKs and separate owner acceptance is established; international intent does not reopen D31 by implication. If Play is considered later, SMS permissions are sensitive and tied to qualifying core functionality; policy review and a separate owner decision are prerequisites. [Google Play sensitive-permission policy](https://support.google.com/googleplay/android-developer/answer/16909972?hl=en), checked 2026-12-30. No regulatory or platform-compliance certification is asserted.

تصمیم D31 انتشار Play را در برنامه ۳.۰ رد کرده است. توزیع APK امضاشده گیت‌هاب و پذیرش خصوصی برقرار است؛ هدف جهانی خودبه‌خود مجوز Google Play نیست. در بررسی احتمالی آینده، سیاست دسترسی حساس SMS و هدف اصلی اپ باید جداگانه بررسی شود.

| Option (not approved) | Benefit | Cost / risk | Recommendation |
|---|---|---|---|
| Free signed downloads via current channel | Lowest product friction for early adopters; existing key continuity | Reach, updates, trust friction and support variability | Continue only within current authorized distribution process. |
| Paid application / one-time premium local organization | Revenue not requiring data extraction | Payment channel, maintenance, locale pricing and willingness-to-pay unknown | Validate value and distribution separately; no pricing before user research. |
| Optional paid finance module | Clearer bundling around a separate job | Parse trust/regression, fragmented pricing, perceived safety paywall | Discuss after robust discovery, consent flow and local prototype accuracy. |
| Subscription | Ongoing support/update funding | Hard to justify absent ongoing paid services; reliability is expected core value | Lower initial priority; prove recurring customer value first. |
| Advertising or monetizing messages | Revenue may scale with engagement | Incompatible with local-first trust and sensitive SMS data | Reject as proposed strategy; never use private SMS for ads. |
| Enterprise licensing | Potential organizational support | Device administration, compliance, support burden not established | Out of near-term discovery unless evidence supports. |

## Success measurement | سنجش موفقیت

Proposed instrumentation model is user-controlled, local or synthetic-first. No new telemetry, SMS collection or external event stream is authorized. Report aggregate counts and confidence only after explicit consent and privacy design; never record body, OTP, number, transaction amount/identifier, contact or bank account to analytics.

| Metric / سنجه | Operational definition | Evidence or target state |
|---|---|---|
| First meaningful Inbox content | Time from defined process start/warm resume to first usable actual rows; record cold/warm, data size, p50/p95 and full index readiness separately. | Owner observation <1s; repeatable measurements missing. Suggested initial target: p95 under 1s on reference profile only after feasibility; approved threshold pending. |
| Contact search task success | Exact selected contact and endpoint in first correct ranked result; pin unchanged in ordinary Inbox. | Owner sampled acceptance; test nested edge cases. |
| Safe send/recovery | Correct attempt classification and no automatic re-send from unknown state; exact endpoint, SIM and result. | Zero observed wrong destination/unauthorized resend in test matrix; no carrier guarantee. |
| Notification reliability | Eligible unique receipt triggers correct notification or explicit trusted suppression; no duplicate alert on reconciliation. | Any unexplained missing legitimate notification is a P0 blocker. |
| Spam harm | False positives and false negatives using independent consent/anonymization-safe labeled evidence; report class balance/confidence. | Synthetic classifier scores are not external-validation accuracy. |
| Accessibility task completion | Same essential tasks with TalkBack, large fonts, RTL and reduced motion. | Test pass matrix rather than visual impression alone. |
| Finance parsing (future) | Precision/recall by bank/template/type, exact money/unit, duplicate and evidence-link consistency. | Synthetic Lab only; real-world threshold/fixture consent not established. |
| Activation (future research) | Successfully understands scope, grants role voluntarily, reaches useful Inbox without forced optional access. | No data available. Need approved privacy-safe test protocol. |
| Retention, conversion, revenue (future business research) | Explicit cohort and time window, and opt-in measurement only. | Unknown, not forecast. |

## Evidence-gathering program | برنامه کسب شواهد

1. Run structured, opt-in usability interviews with diverse Android versions and inbox sizes; ask users to bring synthetic or safely redacted examples, never raw private inbox dumps. Record task outcome and objection, not personal messages.
2. Compare core tasks across the independent Design Lab studies; use same synthetic scenario and timing. Capture task success, confusion, clicks and preference, distinguishing aesthetic appeal from correctness.
3. Build locale test corpus including Persian/English digits and mixed text, time zone boundaries, permission denial, duplicate identities and invalid bank templates.
4. Market-sizing only after selecting geography and verifiable official Android/device/SMS inputs; estimate reachable role-compatible users → problem frequency → willingness to switch → reachable distribution. Publish ranges plus uncertainties, not fabricated TAM/SAM/SOM.
5. Decide distribution and pricing after owner review of evidence. Validate ongoing support cost, release processes, and legal/platform implications separately.

با مصاحبه رضایتمندانه، سناریوی مصنوعی یکسان، معیار نتیجه وظیفه، نمونه‌های چندزبانه و تحلیل هزینه پشتیبانی پیش برویم. اندازه بازار فقط با مفروضات و منابع معتبر و دامنه عدم قطعیت محاسبه شود؛ عدد فعلاً نامعلوم است.

