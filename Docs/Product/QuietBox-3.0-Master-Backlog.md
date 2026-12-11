# QuietBox 3.0 — Master Development Backlog & Product Decisions

**Owner:** Hamid Jamali  
**Decision date:** 2026-12-07  
**Target:** QuietBox 3.0 — a reliable, privacy-first, intelligent Android SMS client  
**Status:** Approved scope with partial implementation; current execution/CI ledger in section 0 (2026-12-11). Not a feature-complete release.  
**Baseline:** Stable 2.8.1; audited preview `preview/quietbox-2.9.0-rc.8` at `64f4468aa83949ee94686814164cb2486ffed979`; main audit snapshot `4dd3d970a1028693f6208ec8b56b39f8e3e28a38`.

## 0. CURRENT EXECUTION HANDOFF — READ FIRST (2026-12-11)

The owner is transferring implementation from ChatGPT's GitHub connector to Codex. The owner's latest instruction is to **complete all previously approved remaining work, then run integrated verification**, not to stop at another partial implementation checkpoint. This section supersedes older progress statements and execution-baseline references, but does not reduce or supersede the requirements and acceptance criteria in sections 1–13. The existing 59 backlog items and 31 product decisions remain authoritative.

### 0.0 Development evidence after transfer

The checkout continued at `b887e2d`. Run [160](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48750484104) passed documentation, visual resource and source exclusion checks. The workflow classified it as documentation-only and skipped the Android build and emulator tests. The [current handoff and per-ID matrix](../Development/Handoff.md) track source changes, test results and outstanding acceptance after that transfer. Sections 0.1–0.3 below retain the original transfer snapshot and every acceptance requirement in sections 1–13 remains active.

### 0.1 Repository and starting point

- Repository: https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer
- Continue on `development/quietbox-3.0`, not main, the old RC.8 branch, or `docs/quietbox-3.0-master-backlog`. Fetch latest remote head first. Last code checkpoint: `471361457c0d8c5f6e4093cc5bf1756c1aef84be`. This handoff is a documentation-only update after that checkpoint.
- [Draft PR #78](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/78) remains open, targeting `preview/quietbox-2.9.0-rc.8`. Preserve its review/merge gate. Main remains `4dd3d970a1028693f6208ec8b56b39f8e3e28a38`, RC.8 remains `64f4468aa83949ee94686814164cb2486ffed979`.
- Development baseline already incorporates main's Catalog v3 and permanent signing workflow at `a98a79d`; don't repeat the merge or discard the development work. Check branch divergence and pending PRs #7/#12/#13/#74 before any integration decision.
- Development build is `3.0.0-alpha.1`, versionCode 28, application ID `com.aistudio.quietbox.mvtqrw`. Preserve permanent signing identity, existing installed data and upgrade compatibility; never generate a replacement signing key. No 3.0 signed candidate or approved stable release is established by this handoff.
- Read [Development Handoff](../Development/Handoff.md), [Decision Review](../UX/QuietBox-3.0-Decision-Review.md), [D01 concepts](../UX/QuietBox-3.0-Contact-Concepts.svg), root AGENTS.md, development workflow, design/QA docs, changelog, and existing issues. Older checkpoint notes are historical, not current pending lists.

### 0.2 Verified CI state and first actions

| Run | Code checkpoint | Actual outcome | Required next action |
| --- | --- | --- | --- |
| [#156](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48734011658) | 7dba3fe | Passed per prior recorded CI verification | Historical baseline only. |
| [#157](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48738262896) | ce47d6f | Failed Kotlin compilation: nullable primitive LongArray.orEmpty() in NotificationDeleteActivity | Corrected in a2fe0ec; later build passed this stage. |
| [#158](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48740896164) | 30c67a3 | Unit tests, lint and APK build passed; API 36 SMS smoke failed. Expected Delete visible in selected Inbox toolbar; actual labels included 1 selected, Select all, Actions, Done. API 24 adaptive test and subsequent artifact/signing checks were skipped. | Inspect .github/scripts/sms-role-smoke.py and actual UI. Adjust test navigation to Actions > Delete (and Move wherever applicable) only if it matches intended behavior; verify actual deletion, undo and scope. Do not remove assertions to obtain a green run. |
| [#159](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48742359012) | 4713614 | Failed before compilation/test completion: Maven Central HTTP 429 retrieving kotlinx-coroutines-test:1.9.0 POM, disabled repository resolution also affected error_prone_annotations:2.30.0; Gradle reported configuration-cache serialization error as a consequence. No emulator verification. | Retry using existing dependency cache and supported Gradle configuration; bounded retry/backoff for transient HTTP failure. Don't change dependency versions or disable tests just to bypass rate limiting. The latest widget/SIM/search code is not yet proven to compile. |

Both #158 and #159 were re-read through completed job logs on 2026-12-11. Treat #159 as an infrastructure failure, not evidence that the final code compiles. Reproduce locally in Codex where possible, resolve genuine compile/lint/functional errors, and continue the approved backlog. Preserve logs and use exact commit SHAs in evidence. The owner requested one consolidated final test checkpoint after implementing the approved scope; targeted development checks remain permitted for correctness.

### 0.3 Implementation ledger: all 59 items, mapped to existing issues

Status codes: **PARTIAL** = code increment exists, remaining implementation and/or acceptance required; **VERIFY** = major code path exists, no full acceptance established; **OPEN** = substantive work remains; **GATED** = only the specific undecided behavior must await owner. No row implies a closed issue, full feature completion or device QA. Verify actual source before editing; don't duplicate existing implementations. All issue references are open as of the handoff (PR #78 and prior preview PRs also open).

| IDs | Issue(s) | Current state and what Codex must finish |
| --- | --- | --- |
| R01 | #75 | PARTIAL: provider receipt before classification, bounded fallback/rules-only path and private generic notice. Verify contact lookup/save failure, explicit mute/block during failure, alert duplication, role loss, cold start, process death and later index reconciliation. |
| R02/R03 | #79 | PARTIAL: Unknown after 120 s, manual retry confirmation, original retained. Finish durable per-send/multipart journal, late callbacks, timeout/recovery, safe partial retry and status/error evidence; never auto-resend an uncertain SMS. |
| R04/R07 | #80 | OPEN/PARTIAL: provider/Room read and removal safeguards, existing staged Trash/Undo. Finish consistency/recovery journal, partial operations, data integrity, role/storage failures and concurrency tests. |
| R05 | #81 | PARTIAL: fixed/last-used/ask/default SIM preferences, verified contact numbers, active-line validation, draft for ASK quick reply, restore fixed preference as Ask. Validate identity, SIM swap, permission denial, group/retry/reply/scheduled paths; prevent silent fallback. |
| R06 | #82 | PARTIAL: Edit/Cancel/Send Now/Overdue/Delete; boot missed state, explicit notification actions. Finish stale action/edit races, cancellation and send uncertainty. Two-minute dispatch tolerance is provisional; owner approved no silent missed send, not a particular grace duration. No exact alarm permission. |
| N01 | #76 | VERIFY/PARTIAL: D18 one Read covers all verified numbers of same contact; exact provider rows, cutoff, counters/notification cleanup. Validate full provider/UI path, ambiguous contacts, permission fallback, > notification cap and concurrent arrivals. |
| N02/N03 | #77 | VERIFY: compact Spam label and known sender exclusion/revalidation. Verify explicit manual spam remains available and stale category/contact changes cannot trigger an unintended review. |
| N04–N08/N12 | #83 | PARTIAL: avatar/fallback, saved policy on notification rebuild, timed mute, existing contextual actions/privacy. Finish native MessagingStyle/Person/shortcut, policy re-resolution, configurable lock-screen/OTP privacy, correct mute/urgent/focus behavior and OEM/AOD/heads-up/route tests. |
| N09 | #84 | VERIFY/PARTIAL: exact grouped notification snapshot Delete latest/all selection and staged delete. Test grouped scope, no unintended historical delete, confirmation, Undo, stale snapshots and privacy. |
| N10/N11 | #85 | PARTIAL: one-recipient Quick Message widget with manual/favorite picker and composer focus; no auto-send. Finish launcher/resize/RTL/privacy/changed-contact verification, optional photo/name treatment as approved, native bubbles off by default and compatible fallback. |
| C01 | #86 | GATED: five concept wireframes A–E and decision brief exist. Await owner's selection; prepare any requested refinements and validate selected design only after approval. |
| C02/C03/C06/C07/C08 | #87 | PARTIAL: first unread/read position, multi-select toolbar, search navigation/highlights, date/jump/link/phone/OTP filters, substring selection. Verify saved anchors, reaction bubbles, date/IME/RTL, exact selection/forward/share/delete, sensitive substring clipboard and existing chat features. |
| C04/C05 | #88 | VERIFY/PARTIAL: segment threshold display, off/3/5/10 s cancellable send delay. Finish selected-SIM encoding parity, lifecycle/race/cancel/draft and group behavior verification. |
| I01–I05 | #89 | PARTIAL: density, sort/pins, bulk Actions. Fix smoke navigation regression; finish scope-aware read/selection, draft/failed/scheduled preview priority, empty states, badges, swipe preview/undo and accessibility. |
| I06/I07/I09 | #90 | PARTIAL: existing/future/all sender assignment with dated future history. Finish single-message assignment, exact identity-vs-intent Category Detail and filtering, existing/future isolation including repeated changes and migration, Category Explorer/Smart Views device regression. |
| I08 | #17 | PARTIAL: download/apply/reclassify progress, Catalog v3 integrated. Verify existing installation refresh/apply, accurate progress, corrupt/offline/interrupted recovery, atomicity/rollback and local overrides. No APK reinstall for catalog data. |
| S01/S09 | #91 | PARTIAL: independent full-text Spam Review page, bidi, quick action, optional advanced rule and effect preview. Run SP-01–SP-20 and prove cancel/confirm/undo, low-click flow, eligible sender and exact rule scope. |
| S02 | #92 | GATED: D20 rule precedence brief prepared. Analyze conflicts and test existing behavior, but no final precedence change without owner approval. |
| S03 | #93 | GATED: D23 local weekly review proposal prepared. Candidate infrastructure and evaluation may proceed; no final weekly workflow/cadence/autonomous Spam move until approved. |
| S04–S07 | #94 | PARTIAL: shared Basic/Advanced screens, read-only simulator/overlap evidence (latest 10k). Finish full impact/why/provenance, safe history and rollback, recoverable Spam vs Block, allow/temporary exceptions, catalog health/changelog. Only precedence-dependent behavior is gated by D20. |
| S08 | #18 | OPEN: independent Persian/mixed labeled model validation. Synthetic metrics are not independent evidence. Build consent/privacy-safe corpus and evaluate; if independent data unavailable, document blocker and required data; no fabricated evidence or autonomous move. |
| T01–T04 | #95 | PARTIAL: metadata-only provider snapshot, body loading for new IDs in batches, pre-snapshot removal candidates. Finish genuinely incremental sync, provider race safety, real history paging, selective index invalidation, performance/memory/battery benchmarks and regression budgets. |
| T05/T06 | #96 | OPEN/PARTIAL: incremental decomposition, shared use cases/UI tokens, all-screen localization, adaptive RTL/LTR, accessibility, motion, touch targets and characterization tests. No big-bang rewrite. |
| P01/P02 | #97 | PARTIAL: config/SMS archive, optional AES-GCM/PBKDF2 encryption, dedupe with multiplicity, safe historical restore, notification policy backup. Finish app draft/schedule/metadata completeness, staged/journaled recovery, migration, authentication/size/device compatibility. Current 32 MB/100k row limits and incremental non-atomic restore are implementation limitations, not owner-approved scope reductions. Outbox/queued rows remain archive-only; restoring must never send. Restore schedules as non-armed reviewable entries, never silently dispatch old messages. |
| P03/P04 | #98 | VERIFY/PARTIAL: device authentication lock and FLAG_SECURE; API30+ biometric/device credential, older OS credential. Verify lifecycle/recovery, notification deep-links/actions, redaction and background receiving. |
| P05/P06 | #99 | PARTIAL: sensitive full-text/OTP clipboard helper and some role checks. Finish substring copying privacy, all permission/role lifecycle and recovery. |
| P07 | #21 | OPEN: D30 onboarding approved in principle, optional/skip/replay. Existing #21 tutorial design review remains; prepare interactive safe synthetic tutorial and request approval only for unresolved UX, not the approved feature itself. |
| P08 | #100 | OPEN: integrated release QA, exact signed identity, upgrade and release evidence. No Google Play distribution initiative; no main merge/stable publication without owner approval. |
| Cross-cutting | #14, #73, #74, #100 | QA navigation removed in code; verify production UI/source and update smoke checks. Issue-first mandatory, document all work. Execute Q01–Q03 against final exact head. |

### 0.4 Completion order and non-negotiable gates

1. Inspect latest head and repo instructions, fix the CI blockers above. Use Codex's checkout/local build and tests rather than making uncompiled connector-only edits. Keep the existing branch and PR.
2. Finish all approved reliability and data safety acceptance first (R, N01–N03/N06/N09, P05/P06). Test negative paths, avoid wrong-number/SIM sends, data loss, hidden notifications or duplicate retries.
3. Complete remaining approved features: native notifications and bubbles, widget polish, complete category scope/identity, conversation/inbox UX, rule history/rollback/explanations, backups/restore, performance/paging/refactoring, accessibility and onboarding preparation. Continue work in dependency order; do not stop just because one issue is gated.
4. Reconcile every backlog ID to code, test evidence and issue. Use #75–#77, #79–#100 and existing #14/#17/#18/#21; don't duplicate issues or close them without acceptance. Preserve existing behavior and the already implemented increments. Update Handoff, Changelog, QA, user stories and architecture as needed.
5. After implementing all feasible approved work, execute one integrated verification cycle on the exact final commit: unit/instrumented tests, lint, APK build, SMS smoke, API24 and API36 adaptive/functional tests, upgrade/migration, permission and exclusion checks, Q01–Q03; fix failures and rerun. Record physical-device/carrier checks separately; if unavailable, mark Blocked, not Passed. Prepare a signed development candidate using the existing release key only if the existing workflow and authorization allow it; do not publish stable or merge to main.
6. Final deliverable: code on the existing development branch, updated draft PR #78, per-ID completion/remaining/blocker matrix, final exact commit/CI evidence, APK identity if generated, and only the genuinely unresolved product decisions. No generic progress report in place of implementation, no silently postponing accepted work, no unverified completion claims.

Product decisions requiring discussion: D01 (select a header design), D20 (precedence), D23 (weekly review details). D10's grace duration remains provisional; D30 is approved in principle with tutorial UX review per #21. **D18 is approved and must not be reopened.** D16 bubbles, D17 widget, D21/22 categories, D24/25 rules and D26–30 privacy/onboarding are approved scope, not optional deferrals. D31 Google Play distribution was rejected. Existing exclusions stand.

Engineering assumptions to verify rather than blindly preserve: two-minute overdue tolerance, 120-second Unknown threshold, backup size/row caps and recovery semantics, Android/OEM support boundaries, and approximate WorkManager execution. Record changes and owner approvals where required.

---

## 1. Instructions to the implementation agent

This is the authoritative consolidated backlog from the owner's Dots conversation, the RC.8 repository/product audit, and the owner's subsequent numbered decisions D01–D31. Preserve the existing features and product decisions; do not rebuild already implemented functionality. Verify the current repository state before acting: this is a dated snapshot, not proof that every finding still reproduces.

- Read AGENTS.md, Docs/Development/Development-Workflow.md, Docs/Development/Handoff.md (on the current development branch), feature inventory, architecture, design system, QA, and applicable user stories. Inspect open AND closed issues and PRs, especially #7, #12, #13, #14, #17, #18, #21, #73 and #74. Check latest branch/CI/release evidence.
- Issue-first is mandatory: for each actionable item, find/reuse/reopen the appropriate issue or create one before implementation; record backlog ID, scope, priority, dependencies, acceptance criteria, decision status, PR/commit links and verification evidence. Do not duplicate completed work; create a follow-up for a new regression. Keep management decisions in decision records. Do not bulk-close without evidence. Track physical-device verification separately.
- Respect the 2.9 integration gate: reconcile approved RC.8 changes, latest preview and main (including Catalog v3) without losing any work. Do not merge a preview to main or publish a stable release without owner approval. The active implementation baseline is already established on development/quietbox-3.0. Do not start over from the historical docs-only or RC.8 branch.
- Implement approved work continuously in dependency order, in reviewable increments. Open decision gates do not block unrelated tasks; present design alternatives and continue other approved work. Do not silently settle gates.
- Use existing Android Compose conventions, QuietBox brand/logo/theme and repository UI/UX skills (UI Skills, Better Accessibility, adaptive layout, interaction design). Prefer shared controls and consistent actions, not isolated patches. Preserve application ID, permanent signing identity, upgrade compatibility and existing user data.
- Report code evidence, tests run, failures, blockers, exact commit/APK identity and outstanding owner decisions. Update handoff, changelog, user stories, architecture/ADRs, QA docs and issue records as applicable. Do not add an in-app QA checklist back into Settings (#14).
- All accepted items belong to the 3.0 roadmap; no silent omissions. If technical feasibility, dependency or risk prevents delivery, document and ask for an explicit scope decision. P0/P1/P2/P3 below are proposed engineering priority tiers, not authorization to drop items. No automatic irreversible deletion, unsolicited message transmission, raw SMS telemetry or cloud AI.

## 2. Decision register (owner's numbered replies)

| ID | Decision | Status / implementation direction |
|---|---|---|
| D01 | Conversation header | DESIGN GATE: prepare several bespoke hybrid visual alternatives; no final gesture/layout chosen. See C01. |
| D02 | Inbox density | Approved: Compact, Default, Comfortable in Settings. |
| D03 | Chat entry | Approved: first unread takes precedence; otherwise restore last reading position. |
| D04 | Multi-select | Approved: Copy, Forward, Delete, Star, Share via standard contextual toolbar. |
| D05 | Spam Review | Approved: independent screen, separate sections, full message, rule choice and impact preview; simple spam action must remain fast, low-click and repeatable. |
| D06 | SMS segments | Approved: show near segment limit or when multipart; accurate SMS encoding calculation. |
| D07 | Send delay | Approved: optional, off by default, 3/5/10 seconds. |
| D08 | Per-contact SIM | Approved: fixed SIM, last-used SIM, or ask on send. |
| D09 | Scheduled SMS controls | Approved: Edit, Cancel, Send Now. |
| D10 | Missed scheduled SMS | Approved: visible Overdue state and notification with Send Now / Delete; do not silently send a missed message. Define normal OS scheduling tolerance transparently; exact grace interval not yet agreed. |
| D11 | Unknown send / retry | Approved: manual confirmation; no automatic resend of uncertain SMS. |
| D12 | Delivery states | Approved: Sending, Sent, Delivered, Failed, Unknown; no fabricated read receipts. |
| D13 | Mute | Approved: 1h, 8h, 24h, Always. |
| D14 | Notification actions | Approved: prioritize by message type (e.g. Copy OTP). |
| D15 | Lock-screen privacy | Approved: configurable sensitive-content visibility, subject to Android restrictions. |
| D16 | Chat Bubbles | Approved: optional, off by default; feasibility/OEM coverage required. |
| D17 | Quick Message widget | Approved, refined: user chooses recipient or favorites from device contacts, name/photo; opens exact conversation ready to type, no automatic sending. |
| D18 | Read for multi-number contacts | Approved (2026-12-07): Read marks all unread SMS across all numbers belonging to the same contact, not only the number that triggered the notification. |
| D19 | Delete on grouped notification | Approved: support explicit latest vs all choices, safely and clearly. Exact presentation/default not decided; no silent bulk deletion. |
| D20 | Rule precedence | OPEN: deeper owner discussion required; no final precedence change. |
| D21 | Sender identity vs message intent | Approved: keep separate and integrate with previously discussed Category Detail experience. |
| D22 | Category scope | Approved: explicit selectable scope. |
| D23 | Weekly spam review | OPEN DESIGN: owner proposes weekly local scan, Inbox-top notice and dedicated decision screen; discuss before finalizing cadence/scope and behavior. No autonomous ML spam move/deletion approved. |
| D24 | Rules Basic & Advanced | Approved: two interoperable levels sharing the same underlying rules. |
| D25 | Spam vs Block | Approved: both recoverable; distinct filter, notification and access semantics; never auto-delete irreversibly. |
| D26 | Backup | Approved: distinct configuration backup and full SMS backup. |
| D27 | Backup encryption | Approved: optional password-protected backup. |
| D28 | App Lock | Approved: optional biometric lock with safe fallback. |
| D29 | Recent Apps privacy | Approved: optional hide/redact sensitive content. |
| D30 | Interactive onboarding | Approved in principle: optional, skip/replay, permissions and device coverage; coordinate #21 and document UX before implementation. |
| D31 | Google Play distribution | Rejected: no Google Play publishing initiative in 3.0; retain existing GitHub delivery and compatibility checks. |

The owner also approved ALL technical backlog items that did not require a product decision and the full prior audit recommendations, subject to the gates above and existing exclusions.

## 3. P0/P1 — SMS reliability, recovery and data integrity (R)

- **R01 [P0] Incoming SMS fail-safe.** In SmsIncomingReceiver.kt classification has a 2-second timeout; null classification returns after saving to SMS Provider, before alerting. Separate durable receipt, indexing and notification; default to safe normal handling if classification fails, while respecting explicit trusted mute/block/privacy settings where available. Reconcile later without duplicate alerts, messages or auto-destructive behavior. Test timeout, exception, cold start, process death, full storage, role/permission loss, concurrent arrivals and retry. Never silently lose a legitimate message or conceal a save failure.
- **R02 [P1] Send state machine / callbacks (D11/D12).** DeviceSms.kt SendProgress recovery currently handles terminal states; verify missing callback leaves pending state. Persist per-send and multipart state; use bounded timeout and Unknown/Not confirmed rather than claiming failure or delivery without evidence. Distinguish carrier submission, sent callback and delivery report; don't present SMS as read. Explain failure and offer appropriate next step; handle late/out-of-order/duplicate callbacks, restart, role change and no delivery report. Never automatically retry an ambiguous send.
- **R03 [P1] Multipart retry.** Reproduce partial segment success/failure; full-body retry may duplicate delivered fragments. Warn and require explicit confirmation where previous result is uncertain; retain message history, exact recipient and SIM; avoid double send. Test physical carrier and emulator. Do not claim exactly-once SMS delivery.
- **R04 [P1] Provider consistency.** Keep Android SMS Provider authoritative for actual messages, read/seen and transport data, Room index and DataStore metadata consistent. Durable reconciliation of receive/send/delete/undo/read/notification actions, including role revocation, permission revocation, storage failure, provider errors and process death. Avoid stale IDs; validate message identity before destructive action. Use idempotency and a privacy-safe operation journal; recover partial operations with explicit status.
- **R05 [P1] SIM resilience (D08).** Per-contact preference: fixed line, last-used line, ask every time. Exact recipient identity, multi-number behavior and selected SIM visible; don't silently choose another SIM when saved line disappears, eSIM changes, permission denied or SIM is unavailable. Test reply, scheduled, retry and group sends.
- **R06 [P1] Scheduled reliability (D09/D10).** Retain schedule across restart/upgrade; Edit, Cancel and Send Now. When an intended send is missed, keep message and show Overdue inside its conversation and a notification with Send Now / Delete, exact recipient, planned time and chosen SIM. Never silently submit an overdue SMS. WorkManager is inexact; document normal dispatch vs missed deadline, configurable policy only after owner agreement, not an exact-time promise. Reconcile pending/submitting/unknown/failed states against actual send results; avoid duplicate dispatch on race, reboot or cancellation. Notification action must target the exact schedule and require safe confirmation as appropriate.
- **R07 [P1] Regression-safe cleanup.** Preserve existing deletion preview, Undo, pending-delete and cleanup workflows (including OTP sender grouping and latest/all/cancel choices). Verify multi-select, concurrent incoming SMS, expired undo, failed delete, process death, backup/restore and no unintended other-conversation changes.

## 4. Notification 2.0 (N)

- **N01 [P1, owner backlog 1, D18] Read.** Replace Read Latest/Mark as read with one label Read. Mark all unread messages in the intended notification conversation (not merely the last ID or the limited visible notification entries), update Provider READ/SEEN, Room, badges and notification consistently. For a known multi-number contact, Read covers all unread SMS across all numbers belonging to that same contact, as approved in D18. For an unsaved sender, limit scope to its own normalized address. Reconcile all affected notifications and unread counters; never mark unrelated contacts or newer messages unintentionally. Define concurrent-arrival boundary and test > notification history cap, dismissed notification, multiple senders and normalized number variants.
- **N02 [P1, owner backlog 2] Known sender Spam eligibility.** A non-contact sender recognized by a verified catalog/category, trusted sender mapping or explicit user sender rule must not receive a Spam suggestion simply for being absent from Contacts. Distinguish trusted identity vs text-only guess; respect manual rules, confirmed spam and permissions. Revalidate eligibility at action/review time and after changing categories. Don't prevent intentional manual Spam from chat when appropriate. Current isEligible checks Contacts but not known category identity; notifyIncomingSms computes categories without passing that into eligibility.
- **N03 [P2, owner backlog 3] Compact Spam label.** Replace Spam Candidate and Spam candidate (latest) in notification action with Spam. Action opens review, never silently spams. No repeated suggestion for already confirmed spam; clarify that the selected latest message is the review target when grouped.
- **N04 [P2, owner backlog 5] Contact avatar.** Display actual device contact photo if available; otherwise QuietBox app branding as large/avatar fallback. Preserve monochrome small status-bar icon. Review collapsed/expanded, heads-up, AOD, lock-screen redaction, missing Contacts permission, invalid photo and cached avatar changes.
- **N05 [P1] Native conversation notifications.** Evaluate migration from BigTextStyle to MessagingStyle + Person, stable conversation shortcuts and appropriate priority conversation integration. Maintain sender identity exactly once in collapsed/expanded Samsung One UI; preserve existing action behavior and category channels. Implement compatible fallbacks where OS/OEM doesn't support native behavior. Don't regress previous #10.
- **N06 [P1] Notification policy integrity.** Preserve resolved category/sender/conversation policy when rebuilding grouped notifications (cancelIncomingSms currently rebuilds without passing original policy); re-resolve when policy changes. Test category reassignment, multiple notifications, vibration/sound, preview, mute, importance, focus, urgent, channel settings, heads-up, DND and AOD. Respect system/user channel choices.
- **N07 [P2, D13] Timed mute/snooze.** Mute individual conversation/sender for 1h, 8h, 24h or always; temporary snooze and clear unmute state; preserve messages and expiry across restart. Show current state.
- **N08 [P1, D14/D15] Contextual actions and privacy.** Prioritize Reply / Read / Spam / Delete and Copy OTP according to message type and Android action limits. Expose sensible lock-screen content and OTP privacy controls. No secret content in public notification; verify authentication requirements and OS behavior. Keep action ordering usable and concise.
- **N09 [P1, D19] Delete grouped notifications.** Explicitly distinguish Delete latest vs Delete all messages represented by the notification; show scope/count, do not delete full historical thread by implication. Use existing safe confirmation/undo mechanism; validate message IDs and dates, prevent races/accidental bulk delete. Decide exact UI/default with design review if needed.
- **N10 [P2/P3, D16] Bubbles.** Optional, off by default; feasibility with Android conversation APIs and OEM compatibility. Open correct chat and respect privacy, settings, navigation and multi-window. If unavailable, show honest fallback.
- **N11 [P2/P3, D17] Quick Message home-screen widget.** Configure a specific contact/number or contact favorites; show name or photo, fallback initials/brand, handle multiple numbers explicitly. Tap launches exact chat with composer ready and draft preserved; never auto-send. Support resize, theme, RTL and privacy, missing permission/contact, removed favorite and number changes. Android widget/shortcut design research before selecting implementation.
- **N12 [P1] Physical notification QA.** Samsung and at least one other OEM if available; collapsed/expanded, lockscreen/AOD, simultaneous messages, quick reply, Read, Delete, OTP, notification channels, mute, vibration, Focus and DND. Assess silent/vibrate with wired/USB/Bluetooth audio and route changes; respect OS behavior, do not implement private audio bypass without separate approval.

### D18 — approved contact-level Read semantics
Example: one contact named Ali has number A with 3 unread messages and number B with 2 unread messages. Tapping Read on the notification for A marks all 5 messages read, updates both numbers' notification state and the aggregate Inbox badge. Apply the same behavior when tapping Read on B. Resolve contact membership using existing verified contact/linked-contact identity and normalized numbers, not matching names or weak guesses. If membership cannot be established, use only the known sender address and never touch an unrelated contact. Define and test the concurrent-arrival boundary. This decision applies to Read only; Reply, Call, Send and Delete retain their separately specified target/scope.

## 5. Conversation UX 2.0 (C)

- **C01 [P2, D01, owner backlog 4] DESIGN GATE — bespoke contact header.** Produce visual mockups using existing QuietBox design tokens, not generic screenshots: at least (A) anchored horizontal quick actions with Copy, Category, Spam, More; (B) compact bottom sheet with expandable detail; (C) context menu near header; (D) hybrid quick toolbar + detail sheet; (E) alternative tap/long-press split. Compare Tap vs Long Press, discoverability, speed, one-hand use, touch targets, accessibility, accidental action, compactness and consistency. Show single-number saved, multi-number saved, unknown/unsaved, categorized, spam, Persian/English/RTL/LTR, light/dark, small/large layouts. Present designs for owner selection; no final gesture or layout until approved.
  - Quick action must enable copying exact single number and category Chips with select/save, plus Spam; More opens compact contact detail. For multiple numbers, make the action target explicit; long-press individual number copies it. Show current category and scope selection (D22). Explicit user spam action is available independently of notification suggestion.
  - Details: name, avatar, actual number(s), original operator allocation (not a claim about current network after portability); reduce repetitive explanatory text without losing accuracy. List each number with copy on hold, call and message icons adjacent; Add/Edit Contact opens Android Contacts; tap routes to exact number. Conversation Alert and Sender Alert live one level deeper behind a compact alert-settings entry. Keep accessibility labels and keyboard navigation.
- **C02 [P2, D03] Chat navigation.** Open at first unread with Unread divider; if none, restore last reading position with stable message identity. Preserve per-thread scroll/search/category across return, rotation and process recreation where practical. Existing jump-to-latest + new-arrival count must continue working; do not mark unseen messages read merely from opening thread. Test deleted anchor and incoming messages during scroll.
- **C03 [P2, D04] Multi-select messages.** Contextual toolbar for Copy, Forward, Delete, Star/unstar and Share. Explicit selection count, select/deselect, exit/back, safe delete preview/undo, ordering, correct sender/text attribution and Android Share Sheet; no MMS conversion. Preserve search and scrolling. Verify selection spanning date separators, incoming and outgoing messages, long-press and TalkBack.
- **C04 [P2, D06] SMS segment counter.** Accurate encoding-aware count using Android SMS APIs for selected SIM where feasible; show near limit/multipart, including GSM-7 extended chars, Persian, Unicode, Emoji, reply quotes and line breaks. Clearly indicate segments, not estimated carrier cost unless known.
- **C05 [P2, D07] Send delay.** Optional 3/5/10-second delay, off by default; visible countdown and Cancel, restore draft if canceled. Don't conflate with scheduled SMS. Handle rotation, background, role loss, process death and explicit user action safely.
- **C06 [P2] Advanced in-chat search.** Result count, next/previous navigation, highlight matching text, date range and jump to date; retain existing global search, Persian normalization and performance. Search result opens exact message.
- **C07 [P2] Rich text actions.** Select/copy substring, forward and share via Android Share Sheet; filters for links, phone numbers and OTP within chat. Preserve safe handling of actionable web/email/maps/telephone links, RTL/LTR and sensitive clipboard. Don't add attachments or server chat.
- **C08 [P1/P2] Message metadata.** Preserve Reply, Reactions/Tapbacks, starred messages, details, day dividers, retry/dual-SIM, group SMS batch semantics, keyboard stays open after send, incoming count and latest jump. Standardize icon/label and state presentation; verify message timestamps, send/delivery status and operator preferences. Distinguish local reaction/quote encoding from native RCS.

## 6. Inbox & Category experience (I)

- **I01 [P2, D02] Density.** Settings: Compact, Default (current baseline), Comfortable; maintain accessible hit targets, readable previews, badges, date/time, font scaling, avatar and RTL across all scopes. Preview settings and persist preference.
- **I02 [P2] Sort/filter.** Latest activity, name and unread count, stable ordering, pin precedence and appropriate per-scope behavior. Preserve All, Unread, Contacts/Non-Contacts, Spam, Archived, category navigation, Smart Views and current scope on back. Avoid mixing incompatible filters.
- **I03 [P1/P2] Bulk conversation actions.** Consistent multi-select across categories, explicit Mark All Read for current scope or all Inbox, bulk categorization, archive, deletion and Undo. Show operation count, intended scope and confirmation where destructive; no cross-scope mutation. Swipe configuration preview and accidental-action protection.
- **I04 [P2] Conversation previews.** Define precedence for Draft/Failed/Scheduled/last actual message; last eligible message, independent unread count, timestamp, contact/operator metadata. Preserve existing latest-message corrections; avoid category-dependent wrong preview.
- **I05 [P2] Empty states and badges.** Distinct Spam, Archive, Search, Category, Unread and empty Inbox states with useful next action; separate unread vs total counts; consistent design assets, active chips and accessibility.
- **I06 [P1, D21] Identity vs intent.** Keep organization/sender identity separate from message-level intent (bank transaction, OTP, service, promotion etc.), with Category Detail showing both dimensions and appropriate filtering. Reuse existing RC.8 CategoryTaxonomy/Hierarchy, Detail/Explorer and notification policies. Validate multi-category, mixed-purpose shortcode and catalog provenance; don't infer known identity solely from weak keyword classification.
- **I07 [P1, D22] Category scope.** Offer selected message, existing messages of that sender, future messages, or both existing and future, where meaningful. Clearly distinguish message assignment from sender rule, show impact and explicit Save; avoid retroactive mutation when only future selected. Preserve local overrides and undo where feasible.
- **I08 [P1] Catalog delivery.** Existing issue #17: verify existing installation refresh from v2 to v3, download/apply separately, reclassification optional, local overrides retained, failure rollback. Provide notification progress bar during download AND apply (real measurable stages; indeterminate if total unknown), outcome and actionable error. Verify offline/corrupt/interrupted/update repeat; no APK reinstall for catalog data. Preserve separate catalog distribution and no Research Export in release.
- **I09 [P1] Existing category integration.** Verify latest approved Category Explorer, category-specific Inbox, Back/All, Smart Views and sender/manual category behavior on device. Reconcile current #7/#12/#13 state and existing closed issues with actual code and owner feedback; do not merge prematurely.

## 7. Spam, Rule Intelligence & review (S)

- **S01 [P2, D05, owner backlog 6] Independent Spam Review page.** Separate sender identity/type, full message body, quick choice, rule scope and preview/confirmation. Independent text direction for each section, including Persian, English, mixed numbers/URLs/OTP; no arbitrary five-line truncation without full expansion. Make common action fast: recommended one clear primary Spam action with a compact summary of effect and optional expandable advanced controls, not multiple mandatory screens; cancel no change, confirm reversible action, show useful Undo. More complex rules can use dedicated advanced interaction. Measure taps and latency for repeated reviews, preserve user context on back; do not add friction just to showcase intelligence.
- **S02 [P1, D20] Rule precedence decision GATE.** Current FilterEngine evaluates Urgent before Block/Spam; test conflicts but do not change production precedence until owner agrees. Discussion proposal only: explicit block/spam, explicit allow, user rules, verified catalog, keyword classification, ML; decouple identity, message intent and notification policy (Urgent/Focus). Must define conflicting explicit allow/block, specificity, ties, chronology, sender vs message, notification policy inheritance and user overrides. Document deterministic semantics and fixtures; do not treat proposal as approved.
- **S03 [P1, D23] Weekly spam decision workflow DESIGN GATE.** Owner proposal: on-device weekly scan, a notice/banner at top of Inbox when candidates exist, dedicated review/decision page. Recommend batching newly detected/unreviewed candidates, grouped by sender, reason/confidence and message examples, with approve spam, keep/not spam, categorize, skip and bulk actions with preview/undo. Suppress dismissed/previously reviewed items until relevant new evidence; no weekly notice if empty; no raw uploads or autonomous destructive action. Discuss first: cadence/time, initial history vs incremental scan, candidate thresholds, repeated candidates, bulk decision scope, background WorkManager delay and notification settings. Existing immediate manual review remains available. Until approval, implement independent validation and safe candidate infrastructure, not final workflow or auto-classification policy.
- **S04 [P1/P2, D24] Basic + Advanced rule management.** Shared data model, evaluation engine and provenance. Basic exposes sender/category and simple keyword actions; Advanced includes Rule Simulator (dry-run against history), impact preview, conflict detector, priority management (after D20), history, rollback, confidence-aware review, and clear rule lifecycle. Both views show the same rule state; no duplicate engines or hidden precedence. Test large datasets, conflicting rules and idempotent apply.
- **S05 [P1, D25] Spam vs Block.** Both remain recoverable. Distinct filters, notification behavior and access/restore semantics; no automatic irreversible deletion. Define explicit semantics in product docs, retain original content, support unspam/unblock, explain scope and future rule effects. Validate manual vs automatic suggestion, current vs future messages and old rules.
- **S06 [P1] Classification explanation.** Show why a message is categorized (verified exact sender, user rule, keyword, model confidence), source/version and override; keep reason distinct from category, intent and notification policy. Explain mixed/ambiguous sender and maintain privacy.
- **S07 [P1/P2] Rule exceptions and catalog health.** Always Allow Sender and temporary exceptions; actual precedence gated by D20. Catalog changelog, reviewed/unreviewed provenance, unknown/ambiguous sender view, classification health and local feedback. Never publish speculative sender mappings as confirmed. Preserve v3 exact mappings and quarantined/disabled suggestions.
- **S08 [P1, #18] Independent model evaluation.** Handoff reports synthetic holdout recall 18/18 (100%), stress recall 6/15 (40%), zero observed false positives on those synthetic sets; not real-world performance evidence. Build independent labeled Persian/mixed-language corpus with consent/privacy, leakage-free split and sender-disjoint testing where appropriate. Measure precision, recall, false positives, false negatives, confusion, calibration/coverage and segments (banks/OTP/personal/marketing/shared shortcode). Review ambiguous cases; document threshold tradeoffs and uncertainty. No automatic ML spam moves until separately approved.
- **S09 [P1, owner backlog 7] Multi-scenario Spam regression.** See dedicated QA matrix below; add repeatable unit/instrumented tests and physical tests where required. Verify sender eligibility, correct action scope, cancel/confirm/undo, already-spam behavior, model suggestions, known categories, text direction and conflicts.

## 8. Performance and architecture (T)

- **T01 [P1] Incremental SMS synchronization.** Current syncInboxSms scans whole Inbox. Design robust incremental updates + bounded periodic reconciliation for external edits/deletes/read state, missing IDs, restored database and role changes; measure actual gains. No missed messages.
- **T02 [P1] Paginate conversation history.** loadConversation reads full history; use bounded loading/Paging or equivalent, stable IDs, search/jump/reply target retrieval, correct date dividers and scroll anchors. Avoid marking unloaded messages read. Test large threads and rapid navigation.
- **T03 [P1] Index invalidation and responsiveness.** Reduce unnecessary full index rebuilds, debounce/coalesce observer changes safely, isolate expensive operations off main, retain consistent snapshot and responsive category switching. Consider FTS/full-text index and caching avatars (P2) only if measured benefit; respect privacy and storage.
- **T04 [P1] Benchmark.** Existing InboxScaleTest 25k SMS / 2k contacts measures host indexing/search and logs times; not UI performance acceptance. Add repeatable Macrobenchmark for cold/warm startup, opening long threads, search, category switching, scroll/jank and memory, low-end device profiles and realistic large datasets. Establish baseline and agreed thresholds, enforce regression budgets; no invented performance claim. Baseline Profile (P2), leak and battery/background wakeup profiling (P1).
- **T05 [P1/P2] Incremental refactor.** QuietBoxViewModel ~1673 lines, SmsComposer ~1015 at audit snapshot; split responsibilities into feature state holders (Inbox, Chat, Settings etc.), shared composables and use cases for send/read/classify/rules/cleanup/schedule. Isolate SMS gateway, repository, rule engine and notification orchestration. Avoid big-bang rewrite or forced multi-module migration; retain API behavior and write characterization tests first.
- **T06 [P1] Cross-cutting UI consistency.** Design System tokens, typography, spacing, iconography, 48dp targets, TalkBack semantics, focus restoration, reduced motion, keyboard/IME/insets, dark/light, responsive layouts, RTL/LTR and per-field bidi. Review all screens not just new ones. Keep existing logo/assets and user's approved operator display. No hard-coded strings where localization required.

## 9. Privacy, backup and onboarding (P)

- **P01 [P1/P2, D26/D27] Local backup/restore.** Separate configuration backup from explicitly opted-in full SMS backup; optional password encryption with authenticated encryption, safe key derivation/versioning, no password logging, clear recovery limitations. Use Android document picker; schema/version/checksum, preview counts/scope, validation, dedupe, restore policy and progress. Do not resurrect Research Export. Preserve user data and avoid duplicate texts or accidentally sending restored messages.
- **P02 [P1] Backup completeness/atomicity.** Inventory rules, categories, Smart Views, starred/pinned/archive, notification policies, settings, drafts, scheduled messages, local metadata and relevant state; document intentionally excluded data. Audit current JSON LocalBackup and Room/DataStore split; implement staged/journaled restore, rollback/recovery, malformed/oversized/wrong password/low storage tests. Explicit confirmation for replacing data, no silent overwrite. Full SMS backups contain sensitive data; secure temporary file lifecycle and never upload.
- **P03 [P2, D28] App Lock.** Optional BiometricPrompt/device credential fallback, safe timeout/relock and recovery. Protect sensitive screens and notification deep-links without blocking core background SMS receive; avoid confusing lock-screen security with app lock.
- **P04 [P2, D29] Recent Apps privacy.** Optional redaction/hide previews, verify Android/OEM limits and screenshot implications. Consistent with lock-screen notification settings and user choice.
- **P05 [P1] Clipboard privacy.** Unify all OTP/sensitive copy paths using sensitive clipboard flags where supported; existing notification path uses IS_SENSITIVE, Composer path uses AnnotatedString without observed equivalent protection. Verify Copy, multi-copy and Share do not expose secrets unintentionally; do not claim full clipboard secrecy.
- **P06 [P1] Permissions and role lifecycle.** Handle revoked default SMS role, READ/WRITE_CONTACTS, phone state, notification permission, notification channel overrides, storage and SIM changes; surface recovery steps without crash or data loss. Keep contacts access contextual.
- **P07 [P2, D30, #21] Interactive onboarding.** Implement optional, skip/replay tutorial after defining design and fixtures; explain SMS role, intelligent categories, review, notification access, local privacy and MMS limitation. No actual sends/deletes or permission coercion in tutorial; use synthetic examples. Preserve Welcome replay and Settings search.
- **P08 [P1] Distribution/privacy.** GitHub stable releases and permanent signing, verify APK identity/hash, in-place upgrade, migration and rollback guidance. No Google Play publishing (D31). Keep relevant Android compliance and permissions tests, avoid cloud telemetry and Research Export.

## 10. QA — acceptance matrix and definition of done (Q)

Every implementation issue must identify its automated tests and device-only tests, expected behavior, environment, actual result and evidence. Existing CI passed on signed RC.8 source commit 5d96a8821c43c24eea2209199dc01f8786463dee; not evidence for future commits or all OEMs. Audit head differs from that signed source commit. Use API 24 and API 36 minimum existing matrix; add supported intermediate API coverage where justified, physical Samsung and another OEM when possible, real carrier/dual SIM, accessibility and upgrade. Mark unavailable checks Blocked, never Pass by assumption.

### Q01 — Spam/Read/notification scenarios (owner's consolidated checklist)
| Test | Expected |
|---|---|
| SP-01 | Saved contact with photo: no unsolicited Spam suggestion, contact avatar. |
| SP-02 | Saved contact without photo: no unsolicited Spam suggestion, brand fallback. |
| SP-03 | Non-contact with known sender Category: no Spam suggestion. |
| SP-04 | Trusted sender Rule/catalog mapping: no Spam suggestion. |
| SP-05 | Eligible unknown sender: compact Spam action shown. |
| SP-06 | Tap Spam: open exact message review, no immediate mutation. |
| SP-07 | Cancel: state unchanged. |
| SP-08 | Confirm: apply intended scope, recoverable result. |
| SP-09 | Already confirmed Spam: no duplicate suggestion. |
| SP-10 | Multiple same-sender messages: one Read action. |
| SP-11 | Read: all intended unread messages, even beyond notification cap. |
| SP-12 | All numbers of the same contact marked read (e.g. 3 + 2 unread become 0 + 0); unrelated contacts unchanged; all affected notifications and badges reconciled. |
| SP-13 | Persian message: per-section RTL. |
| SP-14 | English message: per-section LTR. |
| SP-15 | Mixed Persian/English/number/link/OTP: readable bidi. |
| SP-16 | Reclassify unknown as known: eligibility refresh. |
| SP-17 | Unspam: correct recoverable evaluation and no stale rule. |
| SP-18 | Simultaneous senders: isolated notifications/action targets. |
| SP-19 | Conflicting Category/Spam/Urgent rules: record current behavior; final expected policy after D20. |
| SP-20 | Action with app closed: durable state and notification reconciliation. |

### Q02 — Cross-functional audit scenarios (32 minimum; expand as needed)
- SMS Reliability: receipt with app closed; failed classification; multipart partial failure; network loss; default role change during send; reboot during send; SIM change after scheduling; invalid/shortcode destination.
- Notification: same sender burst; concurrent different senders; expanded Read; lock-screen Reply; avatar/name; category change with active notification; Silent/Vibrate/DND; wired/USB/Bluetooth headset.
- UI/UX: Persian/English/mixed; system font 150% and 200%; TalkBack; rotation/landscape; split-screen/tablet; keyboard transitions; background/resume; preserve scroll/search/category.
- Intelligence & Data: Spam vs Urgent conflict; bank sender with promotional message; incorrect OTP candidate; contact rename/number change; rule rollback; backup/restore failure; interrupted catalog update; signed APK upgrade preserving data.

### Q03 — Additional 3.0 acceptance
- D01 design review artifacts and explicit selected design; D18 approved behavior verification and D20/D23 resolution records; no hidden decision substitutions.
- Multi-select and bulk scope boundaries; Send Delay cancellation; SMS segment count parity; overdue notification Send Now/Delete and no double-send; native notification fallback; widgets/bubbles off/default/privacy behavior.
- Rule Basic/Advanced roundtrip; sender identity vs intent; scope selection; weekly review only after approved design; privacy controls, encrypted backup/restore, role recovery.
- Performance budgets and before/after evidence; memory/battery tests; no misleading status. Confirm full release APK lacks Research Export and exact-alarm permission unless owner explicitly changes policy.
- Real-device signed in-place upgrade from stable/preview; preserve application ID, versioning, data and permanent certificate. Verify CI, Lint, host/instrumentation, smoke and APK inspection on exact release commit. Record device OS/OEM/carrier/locale and actual outcome. Do not embed QA checklist in production settings.

## 11. Execution order / release gates

| Phase | Work | Gate |
|---|---|---|
| 0 | Reconcile current branches, existing issues, RC.8 integration, Catalog v3 and issue-first docs; establish baseline | Owner approval for merging previews; no regression |
| 1 | R01–R07, N01–N03, N06/N08/N09, P05/P06, essential Q | P0/P1 reliability, no lost data/notification or unsafe retry; D18 contact-level Read is approved; verify identity and isolation |
| 2 | Notifications 2.0, C02–C08, I01–I09, S01 | Preserve core behavior and UI consistency; present D01 designs and implement only approved variant |
| 3 | T01–T06 (start early where dependencies require), I08 performance/progress, S08 | Measured improvement with safety checks |
| 4 | S02–S09, D20/D23 design decisions, advanced rule system | Owner signoff on precedence and weekly workflow; independent model evidence |
| 5 | P01–P08, widgets/bubbles, final QA and regression | Signed candidate, device evidence, decision review, no unapproved publication |
| Release | 3.0 changelog, docs, issue evidence and APK | Owner approves stable release; do not silently defer accepted items |

All phases are planning groupings; prioritize dependency safety over rigid sequencing. Produce reviewable previews and continue approved work while waiting for gated decisions. No promise of real-time carrier delivery or exact WorkManager scheduling.

## 12. Explicit exclusions and preserved decisions

SMS-only application; MMS (including picture/group MMS), RCS, standardized read receipts, cloud SMS/contact sync, cloud AI that reads SMS, call logs, voice/video calls, Stories/Status and actual carrier group chat are excluded. Local group SMS remains individual sends with local grouping. Android default SMS role may receive MMS WAP Push that QuietBox cannot process; retain honest onboarding disclosure. Do not claim current carrier from number prefix. No Google Play publication. No Research Export in production. Full user-requested local SMS backup is a separate privacy-controlled feature.

## 13. Audit references

Pinned source links:
- [RC.8 PR #13](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/13), [Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47623393308), [Signing run](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47625182211).
- [Handoff](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/64f4468aa83949ee94686814164cb2486ffed979/Docs/Development/Handoff.md), [Device matrix](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/64f4468aa83949ee94686814164cb2486ffed979/Docs/QA/Device-Compatibility-Matrix.md).
- Source paths relative to app/src/main/java/com/example: data/sms/SmsIncomingReceiver.kt; data/sms/SmsNotificationActionReceiver.kt; data/sms/SpamCandidateWorkflow.kt; data/sms/DeviceSms.kt; data/sms/ScheduledSms.kt; data/sms/SmsSyncRepository.kt; data/local/QuietBoxRepository.kt; data/local/LocalBackup.kt; domain/FilterEngine.kt; util/LocalNotificationHelper.kt; ui/components/SmsComposer.kt; ui/components/SpamCandidateActivity.kt; ui/QuietBoxViewModel.kt. Host benchmark: app/src/test/java/com/example/InboxScaleTest.kt.
- Audit method: full repository tree and branch/issue/PR inventory, selected source and docs static review. Not every Kotlin file line-by-line; no physical APK execution in that audit. Treat candidate failure modes as hypotheses until reproduced; confirmed code paths are not proof of universal device behavior.

---

<sub>Made with ❤️ Hamid</sub>
