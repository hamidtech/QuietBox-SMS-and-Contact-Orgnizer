# Executive summary | خلاصه مدیریتی

**Baseline:** 30 December 2026 (Asia/Tehran), [Android main at bd3454e21c7d1c71d795a55668548cf9fddf5db8](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/bd3454e21c7d1c71d795a55668548cf9fddf5db8) and [Design Lab at 41d8cce02f5d9ff267834a5d120902cc56692400](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/41d8cce02f5d9ff267834a5d120902cc56692400).

## Decision in brief | تصمیم اصلی

QuietBox should remain a local-first Android carrier SMS and contact organizer. Internationalization is a product foundation rather than a consequence of entering more markets. Avoid replacing the architecture simply because some newer messaging designs are attractive. The next work should be evidence-driven: stabilize release verification and data handling, selectively refine interactions, then prototype an opt-in financial ledger on top of source-linked SMS with review and reconciliation.

QuietBox باید سازمان‌دهنده محلیِ پیامک اپراتوری و مخاطبان اندروید باقی بماند. بین‌المللی بودن از ابتدا بخشی از بنیان محصول است، نه مرحله‌ای بعد از رشد. جذابیت رابط‌های جدید دلیل کافی برای بازنویسی معماری نیست. ترتیب پیشنهادی: تثبیت شواهد تحویل و رفتار داده، اصلاح تعاملی هدفمند و سپس نمونه اولیه دفتر مالی اختیاری و قابل ارجاع به پیامک با بازبینی و تطبیق.

## What the audit actually establishes | شواهد واقعی

| Area / حوزه | Observed / مشاهده شده | Not established / تأیید نشده |
|---|---|---|
| Android / اندروید | Kotlin, Compose, Room v5, DataStore, Android provider integration; version 3.2.0 (33) on pinned main. | New binary or new device validation in this documentation-only engagement. |
| Recent acceptance / تست قبلی | Owner reported sub-second Inbox, accepted OTP, search/pin and reply; later clarified regression/menu behavior was acceptable, future styling possible. | Independent stopwatch, p95, multi-device benchmark or automated proof of every feature. |
| Delivery / تحویل | Earlier candidate CI and permanent signing run have distinct evidence; latest documentation-only CI skipped Android steps. | A new release, a new signature check of an APK file, or authorization to publish an APK. |
| Design Lab / آزمایشگاه | 15 messaging and 5 finance reference studies, synthetic shared inputs and linked ledger. | Production behavior of third-party applications, independent finance extraction precision, or pixel-accurate proprietary replicas. |
| Financial management / مدیریت مالی | Feature request tracked in issue [#116](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/116); contracts and prototype evidence. | Android implementation, actual bank/account data, proven parser accuracy, account reconciliation. |
| Security / امنیت | Static review of permissions, data flows and cryptographic mechanisms. | Penetration test, complete threat remediation, Play approval, legal certification. |

## Top recommendations | پیشنهادهای کلیدی

1. Preserve source-of-truth separation: Android SMS provider, QuietBox local metadata, and future derived ledger are different trust boundaries. / تفکیک پیامک اصلی سیستم، فراداده و دفتر مالی مشتق‌شده.
2. Reconcile documentation drift (Room schema and backup contents). Audit plaintext export, lock-screen OTP and privacy gates before widening scope. / رفع اختلاف مستندات نسخه پایگاه و محتویات بکاپ، بازبینی خروجی بدون رمز و نمایش OTP روی صفحه قفل.
3. Maintain the existing Compose design system; use Lab studies as patterns, not copies. Validate no layout expansion for the contact quick menu and a coherent rounded phone chooser. / حفظ زبان طراحی موجود و منوی افقی بدون تغییر ارتفاع چت.
4. Use international normalization (locale, amount, currency, timezone, sender type, non-digit IDs) with explicit Persian/Jalali support. Do not aggregate currencies without conversion policy. / نرمال‌سازی چندزبانه و چندارزی؛ عدم جمع ارزهای متفاوت بدون سیاست تبدیل.
5. Gate changes with named reproducible tests and explicit owner acceptance. Unknown does not mean failed; passing docs CI does not certify Android. / گیت‌گذاری با سناریوهای قابل بازتولید و تأیید صریح.

## Publication scope | محدوده انتشار

This is decision support, not a product implementation. No changes to main, existing issues, PRs, signing workflow, APK or existing Design Lab are authorized by this documentation engagement. The repository branch is a documentation-only archival tree; do not merge it into main. Public content is based on documented project facts, approved scope and official references; private SMS/contacts/financial records/signing secrets are excluded. Historical issue and PR titles are public repository metadata.

این مستند یک خروجی تحقیق و تصمیم‌سازی است نه پیاده‌سازی اپ. هیچ تغییر محصول، issue، PR، امضا یا ریلیز انجام نمی‌شود. برنچ مستقل یک درخت صرفاً مستنداتی است و نباید در main ادغام شود. داده واقعی پیام، مخاطب و تراکنش یا اسرار امضا منتشر نمی‌شود.
