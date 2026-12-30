# Documentation website and operations | سایت مستندات و عملیات

## Design and deployment decisions | تصمیمات طراحی و استقرار

- A reading-first static site with English/Persian navigation, bilingual document bodies, native browser controls, clear headings, keyboard focus, RTL/LTR layout, local font, mobile chapter drawer, sortable tables, full-text search, bookmarks, reading progress and theme/font controls. No user account, analytics, API or database. Bookmark/reading state stays in localStorage on the reader's device.
- سایت استاتیک و مناسب مطالعه با ناوبری فارسی/انگلیسی، متن دوزبانه، جست‌وجو، فهرست، جدول قابل مرتب‌سازی، نشانک، ادامه مطالعه، اندازه فونت و تم. از حساب کاربری، دیتابیس و آنالیتیکس استفاده نمی‌شود.
- Bilingual here means content includes both languages (not all source titles or raw registers independently translated); switching language changes the interface, not the canonical evidence. / داده خام رجیسترها با زبان منبع نگه داشته می‌شود؛ تغییر زبان پوسته، شواهد اصلی را تغییر نمی‌دهد.
- The website uses QuietBox's [existing color system](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/DesignSystem/Color-System.md) (forest/mint, background and neutral roles) and owner-owned mark. Vazirmatn is self-hosted with [OFL license](https://github.com/rastikerdar/vazirmatn/blob/master/OFL.txt), not dependent on external font delivery. / پالت برند و فونت وزیرمتن محلی.
- Independent static asset Worker, dedicated domain; no custom origin, database, background jobs, telemetry or changes to Design Lab. Cloudflare [Static Assets](https://developers.cloudflare.com/workers/static-assets/), [Custom Domains](https://developers.cloudflare.com/workers/configuration/routing/custom-domains/), [Pricing](https://developers.cloudflare.com/workers/platform/pricing/) reviewed 2026-12-30. Static assets have no application compute path. Existing account fees, if any, are outside the audit; no new paid plan is requested or required for this static design.
- Rebuild deterministically: install Node.js and Marked, run `node tools/build.cjs` from the documentation branch. The versioned Markdown/CSV/JSON under docs/project-intelligence is authoritative, generated site/data is derived. No GitHub Actions or automatic deployment. Verify generated SHA-256 manifest; upload static files; confirm custom domain and HTTPS. Rollback to the previous Cloudflare deployment if a later deployment regresses. / ساخت دستی از فایل‌های منبع و تطبیق هش و استقرار استاتیک، بدون CI.

## Design skill use | کاربرد مهارت‌ها

| Skill / reference | How applied / کاربرد | Limit / محدودیت |
|---|---|---|
| Impeccable (Read/Operate, craft floor) | Existing color identity, restrained navigation, typographic reading measure, consistent controls, accessibility, no decorative metrics. / هویت برند، خوانایی و کنترل‌های استاندارد | Context launcher permission denied; used published guidance and original project design documents manually. / اجرای لانچر تأیید نشد. |
| [ui-skills catalog](https://www.ui-skills.com/skills) | Reviewed accessibility, adaptive layouts, interaction, motion and performance categories; natural native controls, responsive navigation and reduced motion. / بررسی دسته‌های مهارت و پیاده‌سازی اصول مربوط | Catalog review, not execution of every skill. |
| [unslop](https://github.com/heydamir/unslop) | Apply principles of removing filler, arbitrary effects and generic cards; improve spacing, color, typography and state. Credit Damir Sokolovsky. / حذف شلوغی و جلوه‌های بی‌هدف | Guidance reviewed; no claim of a separate unslop CLI run. |
| Mobile native / Emil design engineering | Respect touch targets, clear motion states, user-controlled reading, familiar menus and error states; principles for the future Android refinements. / هدف لمسی و وضعیت قابل فهم | No Android UI implementation changed. |
| [Android AI Agent Skills](https://github.com/vennamprasad/Awesome-Android-AI-Agent-Skills) | Repository-pinned skills are used as source review gates for Compose, testing, privacy, background execution and CI. / قواعد بررسی کد و تست | No new Android build invoked. |

## Public-safety boundary | محدوده اطلاعات عمومی

Do not add SMS corpus records, actual phone numbers, personal contacts, user-level financial events, signing secrets/keys, internal account IDs, private logs, arbitrary local work copies or Android source snapshots to this branch. Public issue/PR and commit links are evidence. Cite official sources where possible. Do not expose operational credentials. User approval of the publication does not imply approval of any roadmap implementation.
