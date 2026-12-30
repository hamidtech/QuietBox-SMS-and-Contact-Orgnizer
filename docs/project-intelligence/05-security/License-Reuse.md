# Dependencies, assets and reuse | وابستگی‌ها، دارایی و قابلیت استفاده مجدد

## Baseline / مبنا

The current project has an owner-controlled proprietary license. Public repository visibility is not permission for third parties to redistribute code or assets. Original QuietBox brand assets, procedural wallpaper and synthetic model artifacts are distinct from third-party licenses. Research/design examples must distinguish reference, permitted reuse and independent implementation.

مجوز اصلی پروژه اختصاصی است؛ عمومی بودن GitHub مساوی متن‌باز بودن یا اجازه بازتوزیع نیست. آورده اختصاصی QuietBox باید از اجزای تحت مجوز ثالث و نمونه‌های تحقیق جدا شود؛ بازتولید عینی رابط اختصاصی، لوگو و فایل اختصاصی محصول دیگر مجاز فرض نشود.

| Component | Declared license/provenance in repo | Action / اقدام |
|---|---|---|
| Kotlin, kotlinx + AndroidX Compose, Room, WorkManager, DataStore | Apache 2.0 | Preserve notices; verify resolved transitive licenses on release rather than relying on declared top-level list. |
| RE2/J | BSD 3-Clause | Notice + source link. |
| Lottie Android/Compose | Apache 2.0; checked-in notice | Original welcome compositions local; animation dependency separate from composition ownership. |
| Outfit, Plus Jakarta Sans, JetBrains Mono | SIL OFL 1.1; local license files | Include font notices, check modifications/reserved names; Android Persian glyph fallback existing, not a verified Persian font design choice. |
| OSM tile imagery | Contributor attribution and tile usage policy | Preserve attribution, avoid bulk/offline tile scraping; tile viewing metadata disclosure. |
| Local wallpaper Rings/Grid/Doodles | Original procedural work according to repository | Reuse original generator; do not bundle Telegram or other proprietary wallpaper files. |
| Sender catalogs | Individually credited data references | Verify factual-source license and update provenance; external material not claimed as original. |
| Persian synthetic spam training | Project original synthetic dataset and Naive Bayes model | Maintain no real inbox data and independent evaluation standard. |
| Android Agent Skills | MIT, pinned upstream | Development-only; keep pinned license/revision; not bundled as runtime feature. |
| App Store Compliance Playbook | OpenRoots Agent License 2.3, source notice | Development-only; not compliance approval. |
| Design Lab assets | Separate prototype branch/surface | Verify each font/asset license and synthetic dataset provenance separately before public docs; not represented as part of Android build. |

Machine inventory enumerates 75 selected source assets (app assets/fonts/raw and design-system files, extension-restricted; not total APK asset count). Includes local `fa_sms_model.json`, `iranian_senders.tsv`, `location_picker.html`, font files and associated notice assets, brand SVG/PNG and design previews. Asset selectors exclude untracked data and no binary contents are included in public engineering audit.

## Model provenance and quality / مدل و کیفیت

`training/persian_sms/README.md` describes 223 original synthetic examples, no real customer inbox data; 122 fit, 32 calibration, held-out ads/non-ads and separate development stress suite. Documented standalone model outcomes: held-out 18/18 ads identified and 20/20 non-ads kept; development stress 6/15 ads identified (9 missed), 16/16 non-ads kept. These are project-recorded synthetic results, not field accuracy. Independent consented evaluation corpus is absent (#18); no new raw corpus was collected. Avoid copying complaint reports or research datasets lacking clear licensing. Test false positives separately for bank, OTP, personal, marketing, service and language segments; favor preventing silent loss over maximizing promotional recall.

مدل نایو بیز فعلی با داده مصنوعی ساخته شده، آزمون مستقل واقعی موجود نیست؛ نتیجه آزمون استرس نشان می‌دهد تبلیغات غیرمستقیم زیادی از دست می‌روند. آمار داده مصنوعی نمی‌تواند دقت بازار واقعی یا زبان‌های جدید را برآورد کند. مدل مالی نیز باید داده مصنوعی و ارزیابی مجاز جدا داشته باشد و بدون حدس عدد مبهم، کاربر را مطلع کند.

## Reuse and debt / بازاستفاده و بدهی

Reuse the existing Android provider interfaces, normalized identities, local permission patterns, established app theme/token direction, pure classification/search helpers and regression tests. Use Finance parser interface as independent domain; do not silently reuse spam classification as a financial truth model. Keep Design Lab's synthetic dataset and reference links separate from production SMS. No direct copy of proprietary competitor screens; create distinct designs inspired by interaction primitives and licensed assets only.

No SPDX/CycloneDX resolved SBOM, full compiled APK licenses extraction, trademark clearance or third-party vulnerability scan was performed. Current license mapping is repo-declared provenance plus static source inventory, not legal assurance. Before redistribution, produce actual resolved license list and reconcile notices; document font/locale coverage and Design Lab asset provenance.

Sources: [LICENSE](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/LICENSE), [third-party provenance](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Development/Third-Party.md), [model provenance](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/training/persian_sms/README.md), [Android typography](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/DesignSystem/Typography.md).
