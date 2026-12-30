# Engineering gap register | فهرست شکاف‌های مهندسی

Interpretation: **P1** release/expansion gate or sensitive-data correctness; **P2** important improvement with bounded impact; **P3** documentation/research/maintenance. All entries proposed for owner review; they are **not new GitHub issues**, accepted release blockers, or verified exploits. No product mutations.

معنای اولویت‌ها: P1 دروازه انتشار یا صحت داده حساس، P2 بهبود مهم با دامنه محدود، P3 مستندسازی و نگهداری. این فهرست پیشنهاد ممیزی است، نه تغییر issue و نه اعلام قطعی آسیب‌پذیری.

| ID | Priority | Evidence / gap | Acceptance / معیار |
|---|---|---|---|
| ENG-01 | P1 | Actual `LocalBackup.kt` full export can include SMS/drafts/schedules, optionally plaintext; source architecture docs incorrectly state no raw messages/drafts. / تفاوت پشتیبان عادی و کامل | Correct public disclosure and UI copy; default encryption recommendation reviewed; test plaintext confirmation, wrong password, corruption, export and restore scope; no real samples. |
| ENG-02 | P2 | Room v5 current; Data-Architecture describes v4; only v4/v5 exported schema JSON; historic migration test exists. / نسخه مدل داده قدیمی | Document all 2→3→4→5 paths and schema versions; migration test fixtures prove identity, rules, history, zero destructive migration. |
| ENG-03 | P2 | Owner approved <1s Inbox, host scale test but no verified physical median/p95 benchmark; no explicit inbox secondary indexes. / بنچمارک دستگاه ناقص | Measure targeted first row, full index, search and jank; SQL query plan analysis before index proposal; regressions bounded by same hardware/fixture. |
| ENG-04 | P2 | Large ViewModel/Composer/Conversations surfaces increase change risk. / کلاس‌های حجیم | Split only touched logic into testable functions/state producers without altering role/provider behavior; maintain full route tests, no rewrite. |
| ENG-05 | P1 | Sensitive permission set and exported intent surface; dynamic permissions and deep-link threat tests incomplete. / مجوز و ورودی خارجی | Synthetic API 24/36 role loss, malformed intent, unauthorized write, notification lock-screen/clipboard, contact delete confirmation; verify merged manifest. |
| ENG-06 | P2 | No verified resolved SBOM, transitive license/vulnerability report or immutable action pin review. / زنجیره تأمین | Produce SBOM/notice diff and dated vulnerability assessment for actual candidate; review by owner before dependency change. No secrets touched. |
| ENG-07 | P2 | Model is synthetic and Persian-focused; #18 independent evaluation missing; stress ads recall limited. / شناخت اسپم | Consented deidentified disjoint test set outside repo; per-language and bank/OTP false-positive report; no real SMS in public artifacts. |
| ENG-08 | P1 (Finance gate) | No production Finance data schema, parser contracts or privacy design yet; #116 discovery. / مالی آینده | Define opt-in, provenance, unit/calendar, ambiguity and dedup; parser corpus synthetic, explicit corrections, bidirectional SMS refs, delete/reset/backup policy. Not a 3.2.0 blocker. |
| ENG-09 | P2 | Green latest main CI had Android steps skipped; actual candidate and signing run are different. / تشخیص نتیجه درست CI | Document run type and skipped gates; require exact candidate SHA, verified artifacts, certificate, no Release absent approved flag. |
| ENG-10 | P2 | UI review approved current release but owner expects refinement of horizontal menu and rounded long-press picker. / اصلاحات طراحی آینده | Prototype distinct QuietBox tokens, touch targets, keyboard/RTL navigation, animation/reduced-motion, TalkBack and no expansion; test all routes/viewport before code change. |
| ENG-11 | P1 (international launch gate) | Default role, SMS permission policy and data-use declaration require distribution-specific verification; source Play mode not evidence of approval. / انتشار جهانی | Verify official requirements, merged APK manifest and truthful Data Safety for exact Play build; review policy and jurisdictions; no assertion of certification. |
| ENG-12 | P2 | Map JS/WebView and catalog external payloads are distinct trust boundaries; source validation observed but no dynamic network adversarial test. / ورودی شبکه | Synthetic packet capture/egress register, malformed JSON/oversized response, redirect/navigation allowlist, failure UX; confirm no SMS/contact egress; no private data/logs. |

### Prioritized sequencing / ترتیب پیشنهادی

1. Documentation-only correction now: clear distinctions among source, prototype and future, backup and Room version, CI candidate vs docs-only. 
2. Next approved Android release: protect existing owner-confirmed Inbox performance, improve menu and long press; run scope-relevant tests plus full release gates; verify backup and permission behavior. 
3. Finance discovery first; after acceptance of data/privacy contract, implement local parsing narrowly; internationalization, locale and accessibility test matrix expand with measured evidence. 
4. Record approved, deferred or rejected decisions and explicit acceptance. No issue closure inferred from this audit.

ترتیب پیشنهادی: اول اصلاح سند و حفاظت از داده؛ سپس بازطراحی کوچک دکمه‌های تعاملی همراه تست؛ سپس فقط در صورت تأیید مدل مالی و سیاست داده، توسعه محدود و قابل آزمون. هیچ issue از روی حدس بسته نشده است.
