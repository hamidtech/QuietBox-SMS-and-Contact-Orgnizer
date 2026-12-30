# Reference registry and market map | فهرست مراجع و نقشه بازار

**As of / تاریخ مرور:** 2026-12-30 (Asia/Tehran). **Scope:** 15 messaging studies + 5 finance studies from archived Design Lab v4.2, not 20 native apps tested. [Archive README](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/README.md) · [Audit](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/AUDIT.md).

**Market framing:** QuietBox is a carrier SMS and contacts organizer, local-first; not a social network, bank or RCS/OTT client. Fossify + QUIK + Google Messages are direct SMS workflow references. Signal, Matrix, community and topic-based clients are adjacent UX references, not transport requirements. FinArt is the closest source-ingestion comparator; Cashew, Actual, MMEX and Realbyte establish alternative management/reading patterns. No market share, adoption ranking or claim of feature parity is made. No fresh competitor APK was installed: official sources support documented behavior only. The original web studies are separate simulations with generated data, not screenshots or replicas of those products.

**مرزبندی بازار:** QuietBox سامان‌دهنده پیامک اپراتوری و مخاطبان با اولویت داده محلی است؛ شبکه اجتماعی، بانک یا پیام‌رسان اینترنتی/RCS نیست. سه محصول SMS مرجع مستقیم‌اند؛ سایر مراجع فقط برای الگوهای طراحی و تعامل‌اند. FinArt مرجع نزدیک ورود اطلاعات مالی از پیامک و چهار اپ دیگر مرجع نمایش، بودجه و تحلیل هستند. هیچ رتبه بازار، سهم نصب، برابری عملکرد یا تست APK رقبا ادعا نشده است. آزمایشگاه شبیه‌سازی مستقل با داده ساختگی است.

## Evidence and licensing | اعتبار و مجوز

- Official product help/repository = evidence of stated behavior, not verification of security, accessibility, accuracy or latency. Repository timestamp means latest returned connector commit, not installed release or support SLA.
- Source license is metadata for the named repository; third-party assets, brand and hosted services can have separate terms. No code, logos, icons, proprietary layouts or screenshots are approved for reuse. Evaluate legal and dependency impact before any future source adoption.
- Unknown version means no release pinned/installed in this exercise. Unknown license means no open-source client license verified, not a conclusion that every component is proprietary.
- Last commit threshold: after 2025-12-30. All 14 listed GitHub repositories with returned dates qualify; six remaining products lack comparable verified client repo dates, and evidence is **Unknown**, rather than stale by inference. Briar explicitly has a maintenance-mode announcement. Google Messages and proprietary markets use official documentation; dates reflect checked sources, not a verified binary date.
- Documentation/source (D): official first-party sources inspected; historical Lab audit (L): historical model/render and limited browser evidence; decision/recommendation (R): future product proposal. Both D/L must stay distinct.

- مستند رسمی به معنی اثبات رفتار اعلام‌شده است، نه اعتبارسنجی مستقل امنیت، سرعت و دسترس‌پذیری. تاریخ کامیت معادل نسخه نصب‌شده یا تضمین پشتیبانی نیست.
- مجوز کد هر مخزن فقط همان مخزن را پوشش می‌دهد؛ دارایی گرافیکی، نشان و خدمت می‌توانند شرایط متفاوتی داشته باشند. فقط الگو و اصل طراحی مستقل استفاده می‌شود.
- Unknown یعنی داده تأییدنشده، نه فقدان ویژگی. نسخه دقیق نصب نشده است.
- ۱۴ مخزن با تاریخ کامیت تأییدشده در بازه کمتر از یک سال و ۶ مرجع با تاریخ نامعلوم هستند؛ Briar دارای اعلامیه نگهداری است.

## Product registry | شناسنامه محصولات

### UX-R01 — Fossify Messages

- Segment / گروه: carrier SMS/MMS
- Official documentation and source license / مستند و مجوز: `GPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-22 · 4748b160](https://github.com/FossifyOrg/Messages/commit/4748b160561f3960b884211854e327eeaf98aac0).
- Confirmed strengths: Search, scheduling, backup, blocking and local/no-Internet permission.
- نقاط قوت مستند: جست‌وجو، زمان‌بندی، پشتیبان‌گیری و مسدودسازی؛ بدون دسترسی اینترنت.
- Relevance/limitation: Very close utility baseline; direct carrier scope. MMS not in QuietBox scope.
- کاربرد و محدودیت: مبنای نزدیک پیامک محلی؛ MMS خارج از محدوده فعلی.
- Design Lab interpretation (L): Fossify Messages, Uncluttered utility / SMS; 13 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/fossify.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 13 specified destinations. SMS fixture OTP preview/copy control, archive and undo state tested; scheduled, preferences and backup routes rendered (delivery/alarm and backup restore not individually exercised).
- Official sources (D): [D1](https://www.fossify.org/apps/messages/) · [D2](https://github.com/FossifyOrg/Messages)

### UX-R02 — QUIK

- Segment / گروه: carrier SMS/MMS
- Official documentation and source license / مستند و مجوز: `GPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-28 · 7e827984](https://github.com/quik-sms/quik/commit/7e8279844e5edd51be4f013afed6bc0d1bc69d84).
- Confirmed strengths: Open-source SMS replacement with backup, customization and scheduling.
- نقاط قوت مستند: جایگزین متن‌باز پیامک با پشتیبان، شخصی‌سازی و ارسال زمان‌بندی‌شده.
- Relevance/limitation: Closest gesture/triage candidate; actual swipe behavior not tested.
- کاربرد و محدودیت: مرجع نزدیک برای تعامل و دسته‌بندی؛ ژست واقعی آزمایش نشده.
- Design Lab interpretation (L): QUIK, Drawer-led tools, multi-select and gesture customization; 14 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/quik.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 14 specified destinations. Batch mute with undo, search and archive tested; gestures and scheduled routes rendered; phone swipe not tested.
- Official sources (D): [D1](https://github.com/quik-sms/quik) · [D2](https://f-droid.org/en/packages/dev.octoshrimpy.quik.fdroid/)

### UX-R03 — Signal

- Segment / گروه: internet private chat
- Official documentation and source license / مستند و مجوز: `AGPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-18 · c05596c6](https://github.com/signalapp/Signal-Android/commit/c05596c69b6af86bd7383ff32c30090f6d80d0d2).
- Confirmed strengths: Chat pinning and message-level pinning are separate; open client source.
- نقاط قوت مستند: تفکیک پین چت از پیام؛ کد کلاینت عمومی.
- Relevance/limitation: Take clear action scopes only; never imply Signal-like E2EE for carrier SMS.
- کاربرد و محدودیت: فقط جداسازی قلمرو عملیات؛ رمزنگاری سرتاسری برای SMS ادعا نشود.
- Design Lab interpretation (L): Signal, Private conversation, clear three-tab navigation; 19 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/signal.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 19 specified destinations. Request acceptance, chat and saved state tested; call/story/device and disappearing routes rendered as simulations.
- Official sources (D): [D1](https://support.signal.org/hc/en-us/articles/360048678832-Pin-or-Unpin-Chats) · [D2](https://support.signal.org/hc/en-us/articles/10270961459226-Signal-Pinned-Messages) · [D3](https://github.com/signalapp/Signal-Android)

### UX-R04 — Element X

- Segment / گروه: Matrix internet chat
- Official documentation and source license / مستند و مجوز: `AGPL-3.0-or-later OR commercial`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-29 · 9641d41b](https://github.com/element-hq/element-x-android/commit/9641d41b357d703b5cc2deb374dbe6ef6a401170).
- Confirmed strengths: Spaces, threads, multiple accounts, translations, E2EE and OIDC.
- نقاط قوت مستند: فضاها، رشته گفتگو، حساب‌های متعدد، ترجمه و ورود OIDC.
- Relevance/limitation: Compose and room hierarchy design references; Matrix sync isn't SMS architecture.
- کاربرد و محدودیت: مرجع Compose و ساختار فضا؛ همگام‌سازی Matrix معماری SMS نیست.
- Design Lab interpretation (L): Element X, Matrix rooms, discovery and conversations; 21 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/element.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 21 specified destinations. Group creation/member state tested; polls and thread routes rendered; actual Matrix networking not attempted.
- Official sources (D): [D1](https://matrix.org/ecosystem/clients/element-x/) · [D2](https://github.com/element-hq/element-x-android)

### UX-R05 — Delta Chat

- Segment / گروه: decentralized internet messages
- Official documentation and source license / مستند و مجوز: `GPL-3.0-or-later`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-28 · 548019c0](https://github.com/deltachat/deltachat-android/commit/548019c035744c7650d42d63586d5d127da6c075).
- Confirmed strengths: Decentralized chat, contact invitation and chat-shared tools.
- نقاط قوت مستند: پیام‌رسان غیرمتمرکز، دعوت مخاطب و ابزارهای اشتراکی.
- Relevance/limitation: Profile/activity separation can inspire private inbox; reject chat transport change.
- کاربرد و محدودیت: تفکیک هویت می‌تواند الهام‌بخش صندوق خصوصی باشد؛ تغییر انتقال پیام رد می‌شود.
- Design Lab interpretation (L): Delta Chat, Profile-first decentralized communication; 19 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/delta.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 19 specified destinations. Profile switch and filter, create group, request acceptance tested; backup and invite are local simulations.
- Official sources (D): [D1](https://delta.chat/help) · [D2](https://github.com/deltachat/deltachat-android)

### UX-R06 — Telegram X

- Segment / گروه: internet messenger
- Official documentation and source license / مستند و مجوز: `GPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-21 · ec7971cf](https://github.com/TGX-Android/Telegram-X/commit/ec7971cf821afc81822eb6e1bfb8d2e668f44e8a).
- Confirmed strengths: Alternative TDLib client with distinct interface and motion focus.
- نقاط قوت مستند: کلاینت جایگزین TDLib با رابط متفاوت.
- Relevance/limitation: Study density and motion in Lab; actual gestures and runtime version not measured.
- کاربرد و محدودیت: تراکم و حرکت در نمونه آزمایشگاه؛ رفتار واقعی ژست اندازه‌گیری نشده.
- Design Lab interpretation (L): Telegram X, Dense, swift drawer / channels and customization; 21 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/telegramx.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 21 specified destinations. Group creation, saved message state, reply and archive tested; poll and gestures routes rendered.
- Official sources (D): [D1](https://telegram.org/apps) · [D2](https://github.com/TGX-Android/Telegram-X/blob/main/README.md) · [D3](https://telegram.org/blog/telegram-x)

### UX-R07 — SimpleX Chat

- Segment / گروه: private internet messenger
- Official documentation and source license / مستند و مجوز: `AGPL-3.0; branding/assets excluded`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-29 · 55fd5cdf](https://github.com/simplex-chat/simplex-chat/commit/55fd5cdf9dd304d248080679865f2ea90007096d).
- Confirmed strengths: No user identifiers; hidden profiles, incognito/passcodes and replies.
- نقاط قوت مستند: بدون شناسه عمومی، پروفایل مخفی، رمز ورود و پاسخ.
- Relevance/limitation: Privacy controls and deliberately scoped identity; incompatible transport and privacy guarantee.
- کاربرد و محدودیت: کنترل‌های خصوصی با قلمرو روشن؛ مدل انتقال و تضمین محرمانگی قابل کپی نیست.
- Design Lab interpretation (L): SimpleX Chat, Identity and connection first; 18 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/simplex.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 18 specified destinations. Profile switch and inbox filtering, requests and group flow tested; real invitation transport not attempted.
- Official sources (D): [D1](https://simplex.chat/docs/guide/readme.html) · [D2](https://github.com/simplex-chat/simplex-chat) · [D3](https://simplex.chat/privacy/) · [D4](https://play.google.com/store/apps/details?id=chat.simplex.app)

### UX-R08 — Session

- Segment / گروه: decentralized internet messenger
- Official documentation and source license / مستند و مجوز: `GPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-18 · ee191ded](https://github.com/session-foundation/session-android/commit/ee191ded962dca67fde47938a60e841bc18f37a6).
- Confirmed strengths: Decentralized private communication and account ID model.
- نقاط قوت مستند: ارتباط خصوصی غیرمتمرکز و حساب مبتنی بر شناسه.
- Relevance/limitation: Consider visually explicit user-controlled requests; no onion routing addition.
- کاربرد و محدودیت: بررسی درخواست‌های تحت کنترل کاربر؛ افزودن مسیریابی ناشناس خارج از محدوده.
- Design Lab interpretation (L): Session, Dark-first, ID and request workflow; 18 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/session.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 18 specified destinations. Dark default and theme change, request acceptance and group flow tested; real session ID/community service not attempted.
- Official sources (D): [D1](https://github.com/session-foundation/session-android/) · [D2](https://github.com/session-foundation/session-docs/blob/main/README.md) · [D3](https://play.google.com/store/apps/details?id=network.loki.messenger)

### UX-R09 — FluffyChat

- Segment / گروه: Matrix internet chat
- Official documentation and source license / مستند و مجوز: `AGPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-29 · 6005abef](https://github.com/krille-chan/fluffychat/commit/6005abef5aac21547a0d6da3194a30b7d16be34a).
- Confirmed strengths: Matrix room messaging with theme settings and dark mode.
- نقاط قوت مستند: اتاق‌های Matrix با تنظیمات تم و حالت تاریک.
- Relevance/limitation: Use rounded tonal hierarchy as an original QuietBox component, not a clone.
- کاربرد و محدودیت: استفاده از سلسله‌مراتب منحنی و هم‌رنگ به شکل مستقل.
- Design Lab interpretation (L): FluffyChat, Rounded Material You spaces and room cards; 23 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/fluffy.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 23 specified destinations. Profile switching, creation, membership and saved message state tested; threads/polls routes rendered.
- Official sources (D): [D1](https://matrix.org/ecosystem/clients/fluffychat/) · [D2](https://github.com/krille-chan/fluffychat) · [D3](https://play.google.com/store/apps/details?id=chat.fluffy.fluffychat)

### UX-R10 — Mattermost

- Segment / گروه: workspace internet chat
- Official documentation and source license / مستند و مجوز: `Apache-2.0 (mobile repo)`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-23 · 0c1c7f31](https://github.com/mattermost/mattermost-mobile/commit/0c1c7f3102c7a8be1d50f1de289d14efb6ae353c).
- Confirmed strengths: Channel sidebar organization, bookmarks and pinning.
- نقاط قوت مستند: سازمان‌دهی کانال، ذخیره و پین پیام.
- Relevance/limitation: Good category/group navigation reference; avoid server/workspace complexity.
- کاربرد و محدودیت: مرجع گروه‌بندی و مسیر دسته‌ها؛ پیچیدگی سرور حذف شود.
- Design Lab interpretation (L): Mattermost, Workspace, channels, mentions, saved and threads; 20 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/mattermost.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 20 specified destinations. Workspace filter, member management, save, and thread route rendered; server transport absent.
- Official sources (D): [D1](https://docs.mattermost.com/end-user-guide/preferences/customize-your-channel-sidebar) · [D2](https://docs.mattermost.com/end-user-guide/collaborate/save-pin-messages) · [D3](https://github.com/mattermost/mattermost-mobile)

### UX-R11 — Google Messages

- Segment / گروه: carrier SMS/MMS & RCS
- Official documentation and source license / مستند و مجوز: `No open-source client license verified`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: Unknown / نامشخص.
- Confirmed strengths: Search filters, pin/star and spam/scam protection; RCS distinct.
- نقاط قوت مستند: فیلتر جست‌وجو، پین و ستاره، محافظت هرزنامه؛ RCS مستقل.
- Relevance/limitation: Direct market baseline for SMS; no claims of identical design or Google service access.
- کاربرد و محدودیت: مبنای محصول بازار؛ نه ادعای رابط یکسان و نه دسترسی سرویس گوگل.
- Design Lab interpretation (L): Expressive SMS · Google Messages, Expressive Material 3, SMS/RCS contrast, prominent rounded navigation; 18 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/googlemsg.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 18 specified destinations. RCS toggle, local poll creation/vote, OTP preview, chat and scheduling routes tested for render/state as applicable; real RCS and device pairing simulated.
- Official sources (D): [D1](https://support.google.com/messages/answer/6089066?hl=en) · [D2](https://support.google.com/messages/answer/10930955) · [D3](https://support.google.com/messages/answer/10456318) · [D4](https://support.google.com/messages/answer/9327903?hl=en) · [D5](https://support.google.com/messages/answer/13508703?hl=en)

### UX-R12 — Beeper

- Segment / گروه: multi-network internet inbox
- Official documentation and source license / مستند و مجوز: `No open-source app license verified`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: Unknown / نامشخص.
- Confirmed strengths: Multiple chat services and labels for triage.
- نقاط قوت مستند: چند شبکه پیام‌رسان و برچسب دسته‌بندی.
- Relevance/limitation: Labels as local category filters; do not bridge other services.
- کاربرد و محدودیت: الگوی برچسب برای فیلتر محلی، بدون اتصال سرویس‌های دیگر.
- Design Lab interpretation (L): Unified Inbox · Beeper, Network-aware unified inbox and deliberate triage; 16 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/beeper.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 16 specified destinations. Network disconnect/reconnect and filter, label creation, reminder creation tested; apply-label and scheduled routes available; no real network federation.
- Official sources (D): [D1](https://www.beeper.com/faq) · [D2](https://help.beeper.com/quick-references/how-to-create-and-manage-labels)

### UX-R13 — Discord

- Segment / گروه: community internet chat
- Official documentation and source license / مستند و مجوز: `No open-source app license verified`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: Unknown / نامشخص.
- Confirmed strengths: Server/channel hierarchy; role and voice management.
- نقاط قوت مستند: ساختار سرور/کانال، نقش‌ها و صدا.
- Relevance/limitation: Useful explicit nested scopes; avoid feature inflation and role management.
- کاربرد و محدودیت: تعیین قلمرو تودرتو؛ بدون انباشت امکانات و نقش سروری.
- Design Lab interpretation (L): Community Hub · Discord, Server rail, channel list, voice lobbies and DMs; 21 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/discord.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 21 specified destinations. Server switch, join/leave voice state, thread route, group/member flow tested. Real audio and transport simulated.
- Official sources (D): [D1](https://support.discord.com/hc/en-us/articles/360045138571-Beginner-s-Guide-to-Discord) · [D2](https://support.discord.com/hc/en-us/articles/33023827550359-Discord-Server-Setup-Guide)

### UX-R14 — Briar

- Segment / گروه: offline-capable peer messenger
- Official documentation and source license / مستند و مجوز: `GPL (official copyright page; exact version not confirmed)`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: Unknown / نامشخص.
- Confirmed strengths: Peer communication via local links or internet; maintenance-mode announcement.
- نقاط قوت مستند: ارتباط همتا از شبکه محلی یا اینترنت؛ اعلام وضعیت نگهداری.
- Relevance/limitation: Useful offline/queued status semantics, not a claim QuietBox supports physical transport.
- کاربرد و محدودیت: الگوی وضعیت آفلاین و صف؛ نه ادعای ارتباط همتای واقعی.
- Design Lab interpretation (L): Offline Circles · Briar, Connection status, offline path and asynchronous forum discussion; 18 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/briar.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 18 specified destinations. All links disabled, outgoing queued, one link enabled and queue synced; forum/blog routes rendered; physical transport simulated.
- Official sources (D): [D1](https://briarproject.org/how-it-works/) · [D2](https://briarproject.org/manual/) · [D3](https://briarproject.org/copyright/) · [D4](https://www.briarproject.org/news/2026-maintenance-mode/)

### UX-R15 — Zulip

- Segment / گروه: topic-first internet chat
- Official documentation and source license / مستند و مجوز: `Apache-2.0 (current Flutter mobile)`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-08 · e822dcfc](https://github.com/zulip/zulip-flutter/commit/e822dcfcf15d6ec4b1cc5aa53a0e42aa439cd31f).
- Confirmed strengths: Channel/topic distinction and reading workflow; legacy app replaced by Flutter.
- نقاط قوت مستند: تفکیک کانال و موضوع و گردش مطالعه؛ کلاینت فعلی Flutter.
- Relevance/limitation: Use local groups and unread markers, not protocols or nesting everywhere.
- کاربرد و محدودیت: استفاده از گروه‌های محلی و وضعیت خوانده‌نشده، نه پروتکل یا ساختار تودرتوی عمومی.
- Design Lab interpretation (L): Topic Flow · Zulip, Channel/topic hierarchy with unread workflows; 20 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/zulip.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 20 specified destinations. Topic follow and mark caught up tested; topic and thread routes rendered; real workspace transport simulated.
- Official sources (D): [D1](https://zulip.com/help/streams-and-topics) · [D2](https://zulip.com/help/reading-conversations) · [D3](https://github.com/zulip/zulip-flutter)

### UX-R16 — FinArt

- Segment / گروه: automatic SMS expense tracking
- Official documentation and source license / مستند و مجوز: `No open-source app license verified`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: Unknown / نامشخص.
- Confirmed strengths: Automated detection from bank SMS/notifications and categorization/reporting.
- نقاط قوت مستند: تشخیص خودکار از پیامک/اعلان بانک، دسته‌بندی و گزارش.
- Relevance/limitation: Closest source-ingestion competitor; description is vendor evidence not measured precision or Iran bank coverage.
- کاربرد و محدودیت: رقیب نزدیک ورود داده؛ ادعاهای سازنده جای اندازه‌گیری دقت یا پوشش بانک‌های ایران نیست.
- Design Lab interpretation (L): SMS Intelligence · FinArt, Automatic SMS review, confidence and actionable categorization; 11 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/finart.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 11 specified destinations plus filters. Raw SMS parser, registered/review/duplicate/ignored state, rules, classification edit, bank/account filters, evidence ID and browser round-trip verified.
- Official sources (D): [D1](https://finart.app/sms-expense-tracker/) · [D2](https://finart.app/faq.html) · [D3](https://finart.app/automatic-expense-tracker/)

### UX-R17 — Cashew

- Segment / گروه: budget/purchase manager
- Official documentation and source license / مستند و مجوز: `GPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-03-09 · 9cfbe50c](https://github.com/jameskokoska/Cashew/commit/9cfbe50c16d95429891d44faf5f2c77a3abdb93b).
- Confirmed strengths: Budget and purchase management, user guides for reports and goals.
- نقاط قوت مستند: مدیریت بودجه و خرید؛ راهنمای گزارش و اهداف.
- Relevance/limitation: Visual goal/category inspiration; Lab shared Persian SMS model is independently built.
- کاربرد و محدودیت: الهام از اهداف و دسته‌ها؛ موتور پیامک فارسی در آزمایشگاه مستقل است.
- Design Lab interpretation (L): Tonal Budget · Cashew, Expressive Material You cards, category analytics, flexible budget goals; 11 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/cashew.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 11 specified destinations plus filters. All dimensions filter; goal creation and contribution, shared correction, overview and budget routes tested; actual budget entry via DOM not independently exercised.
- Official sources (D): [D1](https://github.com/jameskokoska/Cashew) · [D2](https://cashewapp.web.app/faq.html)

### UX-R18 — Actual Budget

- Segment / گروه: local-first envelope budgeting
- Official documentation and source license / مستند و مجوز: `MIT`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-29 · 4a53775f](https://github.com/actualbudget/actual/commit/4a53775f8c89a9fc1e77ea94d1a5467213394d4e).
- Confirmed strengths: Rules apply to import, reports, envelope budgeting and transfer cancellation.
- نقاط قوت مستند: اعمال قواعد روی ورود داده، گزارش، بودجه پاکتی و خنثی‌شدن انتقال.
- Relevance/limitation: Strong reconciliation of semantics; not Android SMS capture evidence.
- کاربرد و محدودیت: مرجع معنی‌شناسی حسابداری؛ شاهد برداشت پیامک Android نیست.
- Design Lab interpretation (L): Envelope Ledger · Actual, Envelope budget first, compact ledger and rules; 11 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/actual.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 11 specified destinations plus filters. Budget allocation model, month view, rules insertion/removal and recalculation, cashflow and recurring route rendered; actual budget input/save not independently exercised.
- Official sources (D): [D1](https://github.com/actualbudget/actual) · [D2](https://actualbudget.org/docs/budgeting/rules/) · [D3](https://actualbudget.org/docs/transactions/transfers/) · [D4](https://actualbudget.org/docs/reports/)

### UX-R19 — Money Manager Ex

- Segment / گروه: account ledger Android
- Official documentation and source license / مستند و مجوز: `GPL-3.0`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: [2026-12-29 · ac797c5e](https://github.com/moneymanagerex/android-money-manager-ex/commit/ac797c5e96a6ebcb50426a050f590efcdcc5cd42).
- Confirmed strengths: Account and budget management, portable database, reports; store states SMS automation removed.
- نقاط قوت مستند: مدیریت حساب و بودجه، پایگاه قابل انتقال، گزارش؛ فروشگاه حذف خودکارسازی SMS را اعلام کرده.
- Relevance/limitation: Account review and reconciliation inspiration; do not claim active SMS automation.
- کاربرد و محدودیت: الهام از مرور و تطبیق حساب؛ خودکارسازی فعال پیامک ادعا نشود.
- Design Lab interpretation (L): Account Ledger · MMEX, Account-first ledger, reconciliation, compact accounting report; 11 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/mmex.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 11 specified destinations plus filters. Account filter, reconcile toggle, shared correction, transfer exclusion and counterparty filter tested; CSV implemented, actual browser download not independently verified.
- Official sources (D): [D1](https://android.moneymanagerex.org/) · [D2](https://github.com/moneymanagerex/android-money-manager-ex) · [D3](https://play.google.com/store/apps/details?id=com.money.manager.ex.android)

### UX-R20 — Money Manager (Realbyte)

- Segment / گروه: calendar personal ledger
- Official documentation and source license / مستند و مجوز: `No open-source app license verified`. Installed version / نسخه نصب‌شده: Unknown.
- Latest observed source commit / آخرین کامیت مشاهده‌شده: Unknown / نامشخص.
- Confirmed strengths: Daily, calendar, weekly, monthly and summary views, statistics.
- نقاط قوت مستند: نمای روزانه، تقویمی، هفتگی، ماهانه، خلاصه و آمار.
- Relevance/limitation: Period navigation and drill-down; Jalali calendar is Lab/QuietBox proposal, not established reference behavior.
- کاربرد و محدودیت: ناوبری دوره و جزئیات؛ تقویم جلالی پیشنهاد مستقل است، نه رفتار تأییدشده مرجع.
- Design Lab interpretation (L): Calendar Ledger · Money Manager, Persian calendar daily/monthly transaction navigation; 12 declared destinations; [contract](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/41d8cce02f5d9ff267834a5d120902cc56692400/docs/apps/realbyte.md).
- Historical model/browser evidence: Browser primary-screen rendering observed. Model route test verified 12 specified destinations plus filters. Month/day change, calendar rendering, filter dimensions and round-trip via live browser tested; no device-specific interaction testing.
- Official sources (D): [D1](https://help.realbyteapps.com/hc/en-us/articles/360046150874-Home-tab) · [D2](https://help.realbyteapps.com/hc/en-us/articles/360045310273-Stats-Tab) · [D3](https://help.realbyteapps.com/hc/en-us/articles/6725959537049-How-to-change-the-start-screen-to-Daily-or-Calendar)

## Additional reference — local SMS segmentation | مرجع تکمیلی دسته‌بندی پیامک

**UX-R21 — Microsoft SMS Organizer**: [official Google Play listing](https://play.google.com/store/apps/details?id=com.microsoft.android.smsorganizer&hl=en). Direct SMS organizer comparator rather than a 21st Lab study. Organizer categories, reminders and spam handling are relevant workflow research, not a guarantee of regional availability or current maintenance. Version/commit/client license: Unknown. Consider opt-in local categories and review correction, not replication or service access.

این نرم‌افزار خارج از ۲۰ مطالعه آزمایشگاه است و صرفاً مرجع دسته‌بندی پیامک، یادآوری و مزاحمت است. نسخه و تاریخ نگهداری و مجوز کد تأیید نشده‌اند.

**Next evidence step:** on physical devices test the three directly comparable SMS apps using the same synthetic contact/SMS dataset and scenario script, with installed versions, OS, locale, median/p95 timing and screenshots of original QuietBox only. Review only original elements in the product, do not reproduce competitor assets. / گام بعد، تست هم‌سنخ اپ‌های مستقیم روی گوشی واقعی با داده ساختگی و ثبت نسخه و زمان‌هاست.

Machine-readable: [reference-registry.json](../09-registers/reference-registry.json) · [benchmark-matrix.csv](../09-registers/benchmark-matrix.csv) · [screen-inventory.csv](../09-registers/screen-inventory.csv).
