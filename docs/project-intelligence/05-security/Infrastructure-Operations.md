# Infrastructure, CI and delivery | زیرساخت، CI و تحویل

## Android delivery as implemented / فرایند فعلی

Repository has four workflows at pinned main: `android-ci.yml`, `docs.yml`, `manual-apk-signing.yml`, `persian-sms-model.yml`. Android/docs are main push/PR scoped plus manual dispatch. Model pipeline is main + path scoped; signing is main-only, with reviewed test-delivery config push or explicit dispatch. Android CI uses change classification to skip unnecessary Android work. Jobs cover minimum API 24 adaptive UI and full Android 36 validation with selected PR/full-suite gates, timeout, concurrency, artifact retention and validation scripts. CI runner executes a pinned Gradle version, JDK and Android toolchain; source declares no always-on application server.

چهار Workflow موجود است. عملیات Android و مستندات به main و PR آن محدود است؛ مدل با تغییر مسیر مرتبط اجرا می‌شود و امضا فقط از main و درخواست مجاز. تغییر مستندات در آخرین اجرای CI باعث Skip بیلد اندروید شد؛ این رفتار صحیح با هدف جلوگیری از ساخت بی‌دلیل است. هیچ سرور دائمی برای عملکرد اصلی محصول مشاهده نشد.

| Run | Verified historical result | Significance |
|---|---|---|
| [51944117144](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51944117144) | Candidate CI success, actual Android build, lint, tests and emulator gate success; release candidate artifact available at read time | Reviewed source `e6f2e2eba054be11250ad90d76f49072a9fc9e4b` per delivery config |
| [51947675631](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51947675631) | Main CI success, Android run steps skipped; visual/resource and research-export checks passed | Documentation/delivery config alone does not establish fresh APK build |
| [51947675553](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51947675553) | Documentation validation step success | Existing source docs structure gate passed |
| [51947675608](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51947675608) | Signing and permanent certificate verification steps success; signed artifact upload success; **publish release skipped** | Historical authorized test delivery, not a GitHub Release |

Run evidence is retrieved job metadata, not a re-execution or APK certificate remeasurement. Artifact ZIP digest does not establish inner APK SHA-256. The permanent signing process checks public identity and certificate and uses existing protected credentials; never open, change or redistribute signing secrets. Test 3.2.0 upgrade over a real prior installed version only when owner authorizes; compare package/version/certificate and existing data. Version 3.2.0 (33) is code declaration, not publication claim.

## Current constraints / محدودیت عملیاتی

This project intelligence documentation task is separate from Android delivery. No product app build, workflow dispatch, secret/key modification, Release, tag, merge or issue change is authorized. Docs branch must remain independent and not trigger workflows; static site deployment concerns only explicitly selected public non-sensitive docs and no source artifact, APK or secret. Current workflow trigger inspection establishes a branch other than main is outside stated push scopes, but PR/merge/dispatch must not be performed. Repository branch settings, token scopes, secret rotation, branch protection, Actions retention policy and runtime costs were not independently verified.

نسخه مستندات مستقل از تحویل اندروید است؛ اجازه اجرای Action، تغییر کد، تغییر کلید، انتشار Release یا Merge وجود ندارد. انتخاب زیرساخت سایت مستندات باید عمومی بودن محتوا و عدم دسترسی به اسرار را حفظ کند. درباره تنظیمات محافظت GitHub یا هزینه واقعی بدون شاهد ادعایی نداریم.

## Reliability & operational backlog / قابلیت اعتماد

1. Keep fast source-level checks on every permitted code change, then targeted tests, full main release-candidate suite and explicit signed test delivery. Record exact SHA, trigger, skipped steps and artifact identity; never use latest green run alone for signing.
2. Pin CI third-party action revisions by commit SHA and document expected updater process when next approved; tags are declared in current source. Maintain dependency verification and resolved SBOM for actual release; do not claim supply-chain audit passed.
3. Sign only verified candidate matching approved distribution, package, version, identity and permanent certificate; require explicit publication flag and owner decision separate from test signing.
4. For public documentation site, use static non-sensitive files, no user auth/database/analytics unless explicitly approved; content check and route validation should be local. Recovery: preserve previous static deployment and independent branch commit. Public doc source should not expose private dataset, delivery operational secrets or app assets without license clearance.
5. No production service SLO or cloud spending measurement is applicable to the native SMS data flow. Future Finance remains on-device by design; establish resource budget and device benchmarks rather than inventing monthly backend bill.

Source: [workflow directory](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/bd3454e21c7d1c71d795a55668548cf9fddf5db8/.github/workflows), [development workflow](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/bd3454e21c7d1c71d795a55668548cf9fddf5db8/Docs/Development/Development-Workflow.md).
