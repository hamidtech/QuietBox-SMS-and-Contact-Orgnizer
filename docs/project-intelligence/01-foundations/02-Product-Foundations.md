# Product foundations | مبانی محصول

**Status:** Updated product interpretation, not a new implementation approval. Source: [vision](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/Product-Vision.md), [principles](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/Product-Principles.md), [owner decisions](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Product/Feature-Decisions.md) and the current conversation.

## Mission / مأموریت

Make everyday SMS manageable and trustworthy without moving a person's inbox to a cloud service. Preserve messaging as the primary task; give the user clear control over organization, identity, private data, and recovery. Future financial intelligence may derive transparent, correctable local records from existing messages, not become a banking service.

پیامک‌های روزمره را بدون انتقال صندوق پیام به سرویس ابری، قابل مدیریت و قابل اعتماد کنیم. پیام‌رسانی وظیفه اصلی بماند؛ کاربر بر دسته‌بندی، هویت مخاطب، داده خصوصی و بازگردانی کنترل دقیق داشته باشد. هوش مالی آینده در صورت تصویب، از پیام‌های موجود رکوردهای قابل تصحیح و شفاف می‌سازد، نه خدمات بانکی.

## Product vision / چشم‌انداز

A calm, fast Android-first workspace for SMS and contacts, with a consistent internationally usable interface and selected locale-specific intelligence. QuietBox should not try to compete with every internet messenger on network features. The internationally portable core is reliable conversation access, local search, message organization and safe contact management; Persian support is a strong test of localization, not the maximum market boundary.

فضایی آرام، سریع و اندرویدمحور برای پیامک و مخاطبان، با تجربه منسجم بین‌المللی و قابلیت‌های هوشمند متناسب با زبان و کشور. نباید با افزودن شتاب‌زده قابلیت‌های شبکه‌ای همه پیام‌رسان‌های اینترنتی رقابت کنیم. هسته قابل انتقال به بازار جهانی: دسترسی مطمئن به گفتگو، جست‌وجوی محلی، سازمان‌دهی پیام‌ها و مدیریت امن مخاطبان؛ فارسی یک معیار جدی کیفیت بومی‌سازی است، نه حد نهایی بازار.

## Outcome hierarchy / سلسله‌مراتب اهداف

| Outcome | English interpretation | فارسی |
|---|---|---|
| Trust | Receipt, role/permission changes, exact-recipient actions and recoverable destruction are correct. Never trade these for cosmetics. | دریافت پیام، تغییر نقش/مجوز، اقدام برای گیرنده دقیق و حذف قابل بازیابی درست باشد؛ زیبایی جای این اهداف را نمی‌گیرد. |
| Daily usefulness | Find and act on a thread quickly; OTP and replies stay understandable; no unexplained waiting. | گفتگو و کد تأیید سریع پیدا شود؛ پیش‌نمایش پاسخ خوانا باشد؛ انتظار مبهم نباشد. |
| Calm organization | Review candidate spam, distinguish intent from sender identity, control rules and notification outcomes. | بررسی هرزنامه احتمالی، تفکیک نیت از هویت فرستنده و کنترل قواعد و اعلان‌ها. |
| Coherent experience | QuietBox's own design system governs menus, spacing, typography, motion and accessible interactions. | طراحی منو، فاصله، تایپوگرافی، انیمیشن و دسترس‌پذیری هماهنگ با زبان اختصاصی اپ باشد. |
| Insight | Optional finance overview and evidence links may yield useful understanding of money flow from supported SMS, with uncertainty visible. | مرور مالی اختیاری از پیامک‌های پشتیبانی‌شده همراه با شواهد و نمایش عدم قطعیت. |

## Product pillars / ستون‌های محصول

1. **Inbox-first / صندوق در اولویت:** Contacts, Cleanup, Settings and finance are purposeful destinations, not competing with reading and replying.
2. **Local-first / محلی‌محور:** Original SMS remains in Android Provider. Derived indices and rules stay local; optional documented update/catalog/map and explicit export paths are exceptions, not blanket “zero network” claims.
3. **Safe-by-default / پیش‌فرض ایمن:** No inferred read receipts; no automatic retry when previous result is uncertain; no irreversible automatic spam deletion; scoped Undo.
4. **Identity-aware / هویت دقیق:** A contact may have several exact endpoints, with independently retained drafts, SIM selection and sender-specific behavior. Shared name alone is not proof of identity.
5. **Human-visible uncertainty / عدم قطعیت قابل مشاهده:** Classifier signals require review, bank parsing confidence must be separate from transaction certainty, unknown counterparty stays unknown.
6. **Inclusive and international / فراگیر و بین‌المللی:** Locale, mixed direction, digits, pluralization, date and time formatting, scalable type, accessibility, dark mode and reduced motion are foundational constraints.
7. **Evidence before closure / شواهد پیش از بستن:** Code, host test, emulator, physical device, carrier, visual review, signing and public publication represent different gates.

## Personas and jobs to be done / پرسونـا و کار مورد انتظار

These are design hypotheses, not identified customers or research participants. Validate using consented interviews and anonymous task outcomes.

این‌ها فرضیه‌های طراحی‌اند نه افراد واقعی یا داده پژوهش. اعتبارسنجی از طریق مصاحبه رضایتمندانه و نتیجه وظایف بدون داده خصوصی انجام شود.

| Persona (hypothesis) | Job to be done | Tension / risk | Qualitative success |
|---|---|---|---|
| Everyday communicator / پیامک‌خوان روزمره | When a new SMS arrives, find the sender, understand preview, and respond with confidence. / پیام و فرستنده را سریع پیدا کند و پاسخ دهد. | OTP sensitivity, misleading delivery, search vs pins. / حساسیت کد و وضعیت تحویل | One uninterrupted search-to-reply flow, no incorrect thread. / مسیر کوتاه و درست |
| High-volume organizer / صندوق پرحجم | Separate service, personal and promotional SMS, correct classifications without losing history. / تفکیک پیام و اصلاح دسته بدون از دست‌رفتن تاریخچه. | False positive silently hides critical message. / مثبت کاذب پیام مهم | Recoverable scoped action, intelligible rule explanation. |
| Privacy-conscious owner / کاربر حساس به حریم خصوصی | Keep private conversations out of ordinary surfaces and choose exactly what can be backed up. / گفتگوهای خصوصی و پشتیبان کنترل‌شده. | Leaks through notification preview, widgets, recent apps or links. | Authentication enforced and no sensitive content outside private routes. |
| Multi-number / dual SIM user / کاربر چند شماره | Choose precise destination and line, retain the right draft, understand failure without duplicate sending. / انتخاب شماره و سیم‌کارت دقیق. | Silent line fallback or wrong recipient. | Exact endpoint and SIM shown; explicit failed/unknown status. |
| International/Persian bilingual user / کاربر دو‌زبانه | Read and compose mixed scripts and dates naturally, navigate in either direction. / متن دوزبانه و تاریخ بومی خوانا. | Bidi errors, digit parsing, wrong order, clipped text. | Correct reading order and actions in RTL/LTR and scaled fonts. |
| SMS-derived finance tracker (future) / پیگیر مالی مبتنی بر پیامک | Understand incoming and outgoing money by account/bank/person, open original SMS, correct a questionable row. / مشاهده مبلغ و منبع و اصلاح اطلاعات. | Duplicate or balance-only messages inflate totals; unsupported templates. | Correct stated scope, visible source/evidence, reviewed categories. |
| Design reviewer / بازبین طراحی | Compare alternatives with identical fictional task evidence before authorizing native implementation. / مقایسه طراحی‌ها با وظایف و داده یکسان. | A convincing prototype mistaken for live Android functionality. | Explicit prototype labels and traceable design decisions. |

## Product boundaries / حدود

**Current scope:** Android text SMS, contacts, local organizing, recovery, settings, offline classifier, category and notification tooling. A local multi-recipient group UI sends separate SMS. Carrier delivery is not read evidence.  
**دامنه فعلی:** پیامک متنی، مخاطبان، مدیریت محلی، بازیابی، تنظیمات، طبقه‌بندی و اعلان. گروه محلی یعنی ارسال جداگانه؛ تحویل به شبکه رسید خواندن نیست.

**Explicit historical exclusions:** MMS (including picture/group MMS), RCS, cloud sync of SMS/contacts, AI upload of SMS, actual carrier group chat, call logs, voice/video calls, Stories/Status, a production research export, and automatic inference of current operator from numeric prefix. A separate product decision is required to change any of these.  
**خارج از دامنه:** MMS، RCS، همگام‌سازی ابری پیام یا مخاطب، ارسال SMS به مدل ابری، گروه واقعی شبکه، تاریخچه تماس، تماس صوتی/تصویری، استوری و استنباط قطعی اپراتور از پیش‌شماره.

**Finance discovery:** No bank APIs, credential collection, payments or transfers, credit advice or financial recommendation, bank scraping, bank account balances inferred as truth from incomplete SMS.  
**مالی:** حساب بانکی متصل، دریافت رمز، پرداخت/انتقال، توصیه مالی، استخراج از سرویس بانکی و ادعای مانده قطعی خارج از دامنه است.

**Design Lab:** Independent research artifacts, original visual interpretations, synthetic data, simulated capabilities; no native integration or feature parity claim.  
**آزمایشگاه:** نمونه مستقل برای پژوهش، داده مصنوعی و عملکرد شبیه‌سازی‌شده؛ معادل اپ تولید نیست.

## Product operating model / شیوه اداره محصول

- One canonical issue per change, requirements with stable ID, design/architecture decisions tracked separately; approved docs can explain, not override owner gates.
- Each feature should advance from problem → exploration → decision → specification → implementation → evidence → owner acceptance → optional release; not all gates need the same work, but none may be silently conflated.
- The international target and bilingual public docs are approved for this documentation initiative. Business model, target rollout countries, Play publishing, telemetry and expansion into live banking remain undecided.

برای هر تغییر، یک تیکت مرجع با شناسه نیازمندی، تصمیم طراحی جدا، و شواهد متناسب لازم است. هدف بازار جهانی و مستندات دوزبانه تصویب شده؛ کشور شروع، مدل درآمد، انتشار Play، دورسنجی و اتصال بانکی هنوز تصمیم جدید می‌خواهند.

