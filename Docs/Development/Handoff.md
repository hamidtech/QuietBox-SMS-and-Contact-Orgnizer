# QuietBox release and backlog handoff

## CURRENT — Codex transfer, 2026-12-11

Read [Master Backlog section 0](../Product/QuietBox-3.0-Master-Backlog.md#0-current-execution-handoff--read-first-2026-12-11) first. It contains the complete 59-ID implementation ledger, verified current CI outcomes, outstanding work and the owner-approved execution/release gates. This replaces older "next work" status statements below, which remain historical.

Latest code checkpoint: `471361457c0d8c5f6e4093cc5bf1756c1aef84be` on `development/quietbox-3.0`, draft PR #78. CI #158 ultimately failed in API36 Smoke Test because the old test expected Delete directly on the selected Inbox toolbar, whereas the new toolbar has Actions. CI #159 failed dependency resolution (Maven Central HTTP 429 for kotlinx-coroutines-test:1.9.0); latest code compilation and device tests are not established. Continue all approved work in Codex, fix real failures, and run final integrated QA. No 3.0 feature-complete or signed release is claimed.

## 3.0 second follow-up batch — 2026-12-11

- 737d0c4: Quick Message widget with manual recipient / favorite contact picker, exact-number deep link and composer focus. One recipient per widget; name displayed, no automatic sending; launcher/device evidence pending.
- 2b4c6ea: persistent contact SIM policy (system default/fixed/last-used/ask); verified number membership, explicit selected-line validation, draft preservation for quick notification replies that require SIM choice.
- 2abc180: date range, jump-to-date and links/phone/OTP filters; restore fixed SIM as Ask to avoid reusing device-local subscription IDs; restrict sync deletion to pre-snapshot IDs.
- [D01/D20/D23 review concepts](../UX/QuietBox-3.0-Decision-Review.md) are ready for owner discussion, not approved code changes.

CI #158 passed unit tests, lint and APK build at 30c67a3; emulator result was still running when this batch was prepared. Test the final exact head; do not infer acceptance from the earlier build. Remaining incomplete: native conversation notification/shortcut and bubbles, true paging and measured benchmarks, full rule history/rollback, selected-message category assignment, independent labeled spam validation, full configuration backup completeness and restore recovery, accessibility/onboarding and real-device QA. Keep tracking issues open. No merge or signed stable release.

## 3.0 follow-up implementation — 2026-12-11

CI #157 (ce47d6f) failed Kotlin compilation: nullable LongArray.orEmpty() in NotificationDeleteActivity was invalid; emulator tests did not run. The follow-up fixes those compile errors and includes further increments:

- a2fe0ec: nullable primitive arrays corrected; timed mute (1h/8h/24h/always), explicit existing/future/all conversation category scope.
- 1ca89d2: optional encrypted backup, versioned AES-GCM/PBKDF2 format, separate opt-in SMS history, exact-content multiplicity-aware restore. Inbox/sent/failed rows can be restored; queued/outbox/provider drafts remain archive-only. No transmission on restore. Notification policies included; app drafts, schedules, contacts and full transactional config rollback remain open. 32 MB/100k row limits. API 24 encryption portability requires testing. Interrupted restore is incremental rather than atomic.
- bc43613: app lock using system biometric/device credential authentication on API 30+, device credential on older Android, with protected main/spam/delete activities and FLAG_SECURE. Real device authentication, permission removal/recovery and notification actions remain to verify.
- b63f282: Basic/Advanced rule impact preview, different-action overlap evidence on up to 10,000 indexed messages; no precedence change. Preserve prior future-only assignments as a dated timeline. No complete history/rollback yet.
- Follow-up sync: metadata-only full reconciliation and batched body loading for new SMS; avoid treating failed cursors as empty inboxes and retain concurrent index insertions where observed. Full pagination, incremental observer path, benchmarks and proof of race safety are still pending.

All changes are provisional until CI and acceptance tests. The D01/D20/D23 gates remain open. No signed release or merge. Other outstanding work includes per-contact SIM, native conversation notifications/bubbles, widget, message-level category assignment, advanced rule history/rollback, remaining search/date/OTP filters, independent model validation, full backup metadata, accessibility/physical device/upgrade verification.

## 3.0 integrated development batch — 2026-12-11

The owner requested implementation before one consolidated test checkpoint. Work packages #79–#100 were registered before coding; existing #14, #17, #18, #21, #75–#77 are reused. The following entries are **implemented increments, not accepted or complete work packages**. No issue is closed without acceptance evidence.

| Commit | Scope |
| --- | --- |
| 463df3d | #79 send uncertainty and manual retry, #81 explicit SIM validation, #83 policy retention, #88 segment counter, #99 clipboard, #14 remove QA from production Settings |
| 0e838db | #82 scheduled Edit/Send Now/Overdue/Delete; provisional two-minute tolerance, overdue at boot |
| c8844af | #87 first unread and reading position; #88 optional cancellable delay; #89 Inbox density and sorting |
| 84b735d | #83 notification avatar; #17 catalog download/apply progress; #91 independent spam review page |
| 313031c | #75 explicit-rule fallback; #84 grouped notification deletion with bounded snapshot and confirmation |
| 1cc6d54 | #87 contextual message selection, search highlighting/navigation, text selection; #89 bulk Inbox actions |
| Integration | Save incoming provider row before optional classification; retain failed original when retrying; development-only 3.0.0-alpha.1 (28), without changing package ID or signing configuration |

Five new targeted host test cases supplement the 12 from the initial checkpoint. The final branch push triggers Android CI, including unit tests, lint, APK build, API 36 instrumentation and SMS smoke, API 24 adaptive checks and documentation validation. Check the exact final commit and actual logs; no success or signed APK is asserted here. No stable release or merge to main.

Still open: complete send journal/partial retry and provider reconciliation; per-contact SIM policies; scheduled stale edit/action races and agreed grace period; native conversation notification and mute/lockscreen/OEM behavior; widget and bubbles; complete category scopes and identity/intent; advanced Rule Intelligence and independent model evaluation; dates/link/OTP search and remaining UX acceptance; performance/paging/refactoring; full encrypted SMS/config backup and restore, app lock, permissions lifecycle, approved onboarding; physical device and signed upgrade verification. D01, D20, D23 and tutorial approval remain gates. See the [master backlog](../Product/QuietBox-3.0-Master-Backlog.md) and open issues. This alpha is not the final 3.0 feature-complete build.

## 3.0 initial development checkpoint — 2026-12-11

The owner authorized development against the [3.0 master backlog](../Product/QuietBox-3.0-Master-Backlog.md), including approved D18. The branch `development/quietbox-3.0` is based on rc.8 and integrates main's Catalog v3 and permanent signing workflow at `a98a79d`. Neither the 2.9 preview nor 3.0 has been merged to main. [Draft PR #78](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/78) targets rc.8 for incremental review; retain the owner approval gate.

| Work item | Tracking | Implementation / remaining verification |
| --- | --- | --- |
| R01 | [#75](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/75) | Initial fallback in `1e21def`: classify with bounded timeout, save provider SMS, attempt policy-resolved notification even if classification unavailable, avoid synthetic classification in index, suppress speculative spam suggestion. Index/reaction steps bounded. Explicit rule enforcement when classification itself fails, process death, policy failure, duplicate-notice prevention and complete provider reconciliation remain open. |
| N01 / D18 | [#76](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/76) | `448d099`: Read across verified contact IDs/numbers with snapshot cutoff, exact ID/address/date validation, bounded batch updates and notification cleanup. Ambiguous/shared secondary numbers excluded; no Contacts permission falls back to sender only. Unit tests cover membership; provider race, high-volume and physical-device tests pending. |
| N02 / N03 | [#77](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/77) | `1e21def` shortens label; `6b57af2` uses known exact identity, trusted sender assignments and allowlist/rules; revalidates stale notification review entry and apply. Keyword/prefix-only evidence is not identity. Unit fixtures added; actual notification and manual chat regression pending. |

CI: [run 153](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48732717274) passed documentation, visual/export checks and compilation, but host suite reported 72/73 passed. The one failed test compared CancellationException object identity; coroutine stack-trace recovery can copy it. This checkpoint corrects the test to assert the propagated cancellation message, not identity. [Run 154](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48733447811) and [run 155](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48733785908) are intermediate runs before the test correction. Verify the latest exact commit's Android CI, lint and emulator results before claiming success. No physical tests, signed APK or stable publication yet.

Next work: verify latest CI and address failures; finish R01 acceptance and N01/N02/N03 integration tests; continue approved R02/R03 send state/partial retry, R04 provider consistency, R05 SIM and R06 scheduled reliability. Reuse #17/#18/#21 and #14, register other actionable backlog items as issues before implementing. D01, D20 and D23 remain design gates. No exact alarm permission, Research Export, Google Play publication, or unapproved stable release.


## 2.9 integration checkpoint

- [PR #9](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/9) merged into the 2.9 preview as `1109172`. [PR #7](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/7) targets main and remains draft at this checkpoint.
- Android CI and documentation CI completed successfully for the PR #7 preview head. The rc.6 preview build also passed its Android CI. These executions establish the checked behavior of their respective commits. They do not cover the next preview branch. [Integration Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47518692110) · [Integration docs CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47518692128) · [rc.6 Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47515914338)
- Signed candidate identity and real-device in-place upgrade have separate evidence requirements. Use the existing permanent signing key through GitHub Actions. Record the verified APK application ID, version, certificate fingerprint and SHA-256 against the exact candidate before sharing it. Follow the [release checklist](../QA/Release-Checklist.md).
- [PR #8](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/8) was closed without merging. Its export work remains on its original branch. The source and APK checks on the release path verify the absence of Research Export.
- The Rule Intelligence research baseline is sufficient for a limited rollout. [Catalog v3](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/11) was merged to main as `4dd3d97`. It carries vetted exact sender classifications and uses the installed app’s update flow. Verify an existing installation receives the rules and can classify newly received SMS and, where requested, existing SMS.

## Approved work for the next preview

Each entry is an acceptance target. Record the implementation commit and relevant verification here as the work lands.

| ID | Change | Acceptance target |
| --- | --- | --- |
| 1 | Standalone Smart Views | The fixed sparkle button opens a dedicated page with view cards, current counts and a path to create or edit a reusable view. · [#29](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/29) |
| 2 | Inbox scope order | Show All, Unread and Category in that order. Keep the shortcuts legible in a compact RTL or LTR layout. · [#28](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/28) |
| 3 | Pin a conversation | Once pinning takes effect, bring that conversation into view within the active Inbox scope. · [#31](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/31) |
| 4 | Keyboard after send | Sending from a focused composer keeps it focused and the keyboard available for the next message. · [#32](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/32) |
| 5 | Addresses in chat | Support actionable web, phone, email and maps text, with readable fallback when Android cannot handle the destination. · [#33](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/33) |
| 6 | Settings audit | Exercise every top-level destination by browse and search, across appearance, RTL, large text and permission states. · [#19](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/19) |
| 7 | Repository housekeeping | Review unclear files first. Remove only items whose redundant or temporary status is established. · [#72](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/72) |
| 8 | Sender catalog | Publish vetted sender rules through a separate catalog PR. Verify update on an existing APK through the supported in-app route. · [#17](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/17) |
| 9 | Scheduled SMS | Persist with WorkManager, omit the exact-alarm permission and related prompt, and allow for Android background scheduling delays. Verify existing queue upgrade, send and cancel. · [#38](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/38) |
| 10 | Handoff continuity | Update this document with implementation status, exact test evidence, open limitations and distributions. · [#26](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/26) |
| 11 | Categories and Filters | Share the category and filter logic across entry points and Settings. Verify consistent sources, previews and application behavior. · [#39](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/39) |
| 12 | Duplicate contacts | Open a dedicated review page, see match reason and accounts, link individual or non-overlapping bulk pairs, and reverse a recent action within five seconds. · [#34](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/34) |
| 13 | Exclusive quick scopes | Choose one quick browsing scope at a time. Exercise category, Contacts, Non-Contacts, Spam and Archived, and separately verify supported combinations in advanced filters and saved views. · [#28](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/28) |
| 14 | Heart doodles | Apply the approved heart artwork and check legibility in light and dark themes. · [#35](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/35) |
| 15 | Chat action placement | Place Search and Starred on the right, and keep the operator control in its current position. · [#36](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/36) |
| 16 | New messages while scrolled | Show the incoming count beside the jump-to-latest action. Reconcile read state and the count after the incoming messages are viewed. · [#37](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/37) |

## Category navigation review

The [approved category Inbox decision](../UX/Category-Inbox-Decision.md) supersedes the previous direct sparkle shortcut to Smart Views. On the category review branch, retest sparkle → Explorer → category Inbox, Back restoring the same Explorer parent, All messages returning to All, and independent All, Unread and Spam access. Retest Smart Views through its Explorer utility and verify that opening a category does not apply a rule. Runtime evidence belongs with the exact candidate and remains pending until a run is recorded.

The `preview/quietbox-2.9.0-rc.8` candidate starts from rc.7. It adds the separate category Inbox, shared Persian and English entry alignment, and a local Spam learning view. Owner review of category navigation gates integration into main. The signing workflow remains on main and uses the existing release key.

The signed rc.8 APK was built from `5d96a8821c43c24eea2209199dc01f8786463dee`. Its application ID is `com.aistudio.quietbox.mvtqrw` and its version code is `27`. The CI run passed host tests, Lint, the APK permission and Research Export checks, API 36 instrumentation and app smoke, and API 24 instrumentation. The trusted signing run verified the permanent certificate. The downloaded APK matched the generated SHA-256 `052183200b8e7b7ae7d6ef648e6fdaf7e0a53d83804294ee8718a601f7fdb8e8`. Physical-device in-place upgrade, carrier behavior and owner feedback on Categories are pending. [Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47623393308) · [Signing run](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47625182211)

## Research evidence

The independent Rule Intelligence v0.4 package passed checksum verification for 22 files and all 14 reference matcher tests. Catalog v3 contains the 29 reviewed exact mappings, including 22 additions. One legacy sender remains ambiguous across Bank and Promotions. Keep quarantined senders and disabled suggestions out of automatic rollout until they have independent labels.

The bundled Persian classifier reproduced with `python3 training/persian_sms/train.py --check`. It detected all 18 spam examples in the held-out synthetic set and 6 of 15 in the development stress set. Both splits had zero false positives. These are synthetic fixtures. An independent labeled corpus and the existing-installation Refresh and Apply flow are still needed to measure broader performance.

## Open product backlog

GitHub Issues tracks actionable backlog items. Before adding one, check open and closed issues for duplicates. Link the issue to its implementation PR and verification evidence. Close completed work with its release or preview scope, and track any outstanding device verification or owner approval separately.

- [#14](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/14) Remove the in-app QA checklist from Settings.
- [#15](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/15) Approve the new Category Explorer and category inbox on device.
- [#16](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/16) Validate the signed 2.9 upgrade and device-only regressions.
- [#17](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/17) Verify Catalog v3 Refresh and Apply on an existing QuietBox installation.
- [#18](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/18) Evaluate Rule Intelligence and the Persian spam model on independent labeled data.
- [#19](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/19) Finish the Settings UX audit across all destinations.
- [#20](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/20) Integrate the approved QuietBox 2.9 preview.
- [#21](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/21) Review and approve the interactive onboarding tutorial.
- [#72](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/72) Audit remaining repository and preview artifacts for redundancy.
- [#10](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/10) Verify collapsed and expanded sender previews on Samsung One UI.

[Closed implementation history](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues?q=is%3Aissue+is%3Aclosed) links completed work to its PR, release notes or test evidence.

## Verification to record

Use **Settings → QA checklist** with synthetic conversations and contacts. Record individual results and blockers for each fixture and profile. Link the CI run for the current candidate separately from physical device checks.

| Environment | Coverage | Candidate evidence |
| --- | --- | --- |
| Host tests, release build and Lint | Classifier and projections, data migration, Android packaging, and Research Export inspection | Passed on the signed rc.8 source commit. |
| Android API 24 and API 36 emulator | Compose interaction and compact, large, landscape and tablet layouts. On the supported API, test default SMS role and synthetic receive, send, notification, archive and delete flows. | Passed on the signed rc.8 source commit. |
| Physical Android devices | Signed upgrade, real contact-account linking, carrier and dual SIM, keyboard and TalkBack, Samsung alert delivery and lock-screen visibility | Pending until recorded by device, OS, locale and settings. |
| Catalog update in an existing installation | Validation, staged rollout, optional reclassification and retained local rules | Published as catalog v3. Existing-device Refresh, Apply and reclassification are pending verification. |

---

<sub>Made with ❤️ Hamid</sub>
