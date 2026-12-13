# QuietBox release and backlog handoff

## Current backlog

The [Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md) is the source for live implementation status, owner device feedback and remaining acceptance.

## Build and implementation evidence — 2026-12-12 snapshot

The December 12 owner decisions and notification action ordering are recorded in the [decision brief](../UX/QuietBox-3.0-Decision-Review.md). Android source `c2e5d425fa84449e4d9d7921708876f38a3485cf` passed 99 local host tests, Lint, release and test APK assembly, and APK identity and Research Export inspection. The unsigned alpha embeds the source SHA and has SHA-256 `28586b5486055717737beced861f96a9715670ce127de98a8087f378aebefb26`. [Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48873613621) passed API 36 instrumentation and end-to-end release smoke, API 24 instrumentation, and APK permission and exclusion checks.

Revision `8f90be0d1eb397c4867a5527e394763225670c0a` passed an API 36 upgrade from published Stable 2.8.1 (19) to 3.0.0-alpha.1 (28). The same ephemeral certificate signed both fixture APKs. Android retained the SMS role, the completed Welcome flow, an existing SMS and an unsent draft when the 3.0 APK replaced the baseline. The unsigned build from the run embeds that revision and has SHA-256 `27609bcf98efb503d185b10eb5772b40c673013cebd42920c9d1a4a05a4e4e12`. [Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48927251663) · [Upgrade screenshot in visual evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48927251663/artifacts/16597293046)

The signed 3.0 alpha uses the exact unsigned APK from successful run 48873613621, built from `c2e5d42`. The app and its build configuration match the development head before signing. [Preview staging](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48931437657) checked the original run and the unsigned APK checksum. The [main-branch signing run](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48931534770) produced an APK with SHA-256 `6e82deb44811d6c7fc1b370e85c838585167ac7fd347c02b0a4eaa6b8f94bfdc`. Independent verification matched the permanent certificate against Stable 2.8.1 and compared all 399 non-signature APK entries with the tested input. The workflow retains its historical output filename. The APK manifest identifies it as `3.0.0-alpha.1` (28). Physical in-place upgrade acceptance remains open.

Continue on `development/quietbox-3.0` under [draft PR #78](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/78), based on `preview/quietbox-2.9.0-rc.8`. Main and the three preview PRs (#7, #12 and #13) are ancestors of the starting development code or administrative review paths. Keep them open for the owner's integration decision. PR #74 carries the independent issue-first documentation branch. The [Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md) remains authoritative for all 59 items and 31 decisions.

Run [158](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48740896164) passed host tests, lint and build, then hit the stale Inbox Delete selector on API 36. Run [159](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48742359012) stopped at Maven Central HTTP 429. Run [160](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48750484104) passed documentation/asset/source checks and skipped Android build and emulator steps. Run [48755634235](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48755634235) ran 92 host tests on `18067da`. Three assertions still expected BigText notification fields or an OTP in the action label. Updated the regressions to verify the native sender and ordered messages, the fallback fields, exact action targets, and a generic OTP action. The new smoke flow uses Actions → Delete and checks Cancel, scope and Undo. The minimum-version test exercises production Settings. The build workflow retries only observed transient Maven HTTP failures, with bounded backoff. Run [48757438180](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48757438180) passed the host tests and stopped on lint. Commit `c0af312` guards bubbles on API 30 and uses configuration-aware message-detail resources.

Run [48804327083](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48804327083) passed host verification and the API 24 test. The API 36 Contacts Provider rejected a fixture insert with null values. Releasing the SMS role inside instrumentation then terminated the test process. The fixture now inserts a local contact with explicit values and the CI shell owns SMS role setup and cleanup. The subsequent successful reruns are recorded below. On `366ae16` local verification passed 94 host tests, release lint and release/instrumentation APK assembly.

Android source commit `bda2d0036d51bff6867cfa22487ed51380b26038` passed 95 local host tests, release lint, APK assembly and documentation, asset and Research Export checks. Its unsigned APK SHA-256 is `72a4364d34a64601c4bec3a4a3411e0a1ea0d4bd03b2d26a2cc63a27e569c68b`. The APK embeds that commit, retains `com.aistudio.quietbox.mvtqrw` and identifies `3.0.0-alpha.1` (28), minimum API 24. It declares `READ_SMS` and omits install-package and exact-alarm permissions. [Hosted Android verification](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48807773410)

Run 48807773410 passed the hosted build, tests and lint. Its API 36 install failed before running tests because Gradle regenerated the debug APK under the emulator environment with a different temporary certificate from the preinstalled APK. Build the debug and test APKs in that same environment before installing the SMS role fixture. Remove the fixture installation before the independent release smoke test.

Run [48809729733](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48809729733) passed the host build, lint, 15 API 36 tests (including D18) and six API 24 tests. The release smoke test reached Inbox Trash and verified that the selected sender’s latest message disappeared while an older message and an unrelated conversation remained. Its Undo tap arrived after the brief notice expired. Commit `d3aaafc` opens the persistent Trash recovery screen, verifies the sender and one pending SMS, taps Restore, and checks that the message returns to the Inbox. [Release smoke rerun](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48823116893)

Run [48824425962](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48824425962) passed host verification and device instrumentation, confirmed Trash restore, and reached configuration backup creation in the release smoke test. Both export actions appeared. The informational success text was below the visible scroll area. The smoke check now verifies the export actions exposed after the file exists.

Android revision `279cf564570cfffa98c495cc00d36fe3f5abac85` passed 98 host tests, Lint, release and instrumentation APK assembly, documentation and visual resource validation, and APK permission and Research Export inspection. GitHub Actions passed 15 API 36 instrumentation tests, the complete release smoke, and six API 24 tests, without skipped instrumentation cases. The smoke covered scoped Trash restore, saved drafts, configuration backup creation, grouped SMS notifications, and Inbox, Explorer and Persian composer layouts across four window sizes. The visual artifacts show the Inbox title ellipsizes at 320 dp. Screen-wide adaptive and accessibility acceptance remains tracked in #96. The local and downloaded CI unsigned APKs match SHA-256 `e29c6977ebea1f35a1b541c33b76fdf626313f01bde258144266a2412620a142` and embed the same Android revision. [Android CI and artifacts](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48865314936)

The published [Stable 2.8.1 APK](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.8.1) matched its published SHA-256 `fb1e91d0d15ec58240474852ffd65751ac1a01cc4c85d6139ec915540f076b45`. `apksigner` verified the certificate SHA-256 `70331d6035bfba58dbb28a284cc7ba723b658682e78f04402e4b5e6818038043`, which matches the pinned certificate in the trusted signing workflow. The baseline uses the same application ID at versionCode 19. Development CI now includes an emulator upgrade fixture using the pinned published 2.8.1 APK and the 3.0 development build with the same temporary test key. The permanent-key 3.0 build and physical upgrade acceptance remain separate.

### Implementation evidence at the December 12 checkpoint

The table records implementation evidence and acceptance gaps as of December 12. See the Master Backlog for current status and feedback.

| IDs | Issues | Branch evidence and remaining acceptance |
| --- | --- | --- |
| R01 | #75 | Provider-backed recovery for unread/unseen receipts. Known Blocked, Digest and confirmed Spam decisions stay quiet if notification setup fails. Crash and storage failure injection, role loss, concurrent arrivals and unavailable policy data still require coverage. |
| R02, R03 | #79 | Date-bound callback journal, individual part outcomes, late results, uncertainty and manual retry. Real carrier partial retry and late delivery are blocked without a representative line. |
| R04, R07 | #80 | Trash journal reconciles each provider identity in a Room transaction and preserves exact staged scope. Full provider failure, cancellation and cross-process concurrency cases remain. |
| R05 | #81 | Explicit SIM choices, prior-attempt SIM retention, recovery when saved line is unavailable. SIM swaps, eSIM, permission loss and group/schedule paths need device evidence. |
| R06 | #82 | Revision guards on edit/cancel/worker/notification actions, exact submission linkage and review-only restores. Confirm WorkManager behavior across reboot and role loss. The approved two-minute tolerance applies to dispatch and boot recovery. |
| N01 | #76 | Existing approved D18 behavior uses provider identities, a time cutoff and contact membership. A provider instrumented fixture covers 30 unread SMS across two numbers, a separate sender and a post-cutoff message. Notification shade and physical device action coverage remain. |
| N02, N03 | #77 | Existing checks recognize trusted exact senders and revalidate on review; Welcome uses the Spam label. Exercise saved, known, unknown and changed identities. |
| N04, N05, N06, N07, N08, N12 | #83 | Read and Delete occupy the first two requested action slots. Native conversation style uses a sender-preserving fallback when a shortcut is unavailable. Active alerts re-resolve after category/policy changes. Timed mute, sender-only public preview and OTP redaction are present. Samsung, a second OEM, lock screen, AOD, audio routes and OS channel inheritance remain to exercise. |
| N09 | #84 | Existing exact grouped snapshot supports latest/all and Trash confirmation. Staleness, count and Undo still need end-to-end notification action evidence. |
| N10, N11 | #85 | Android conversation bubbles opt in. Widget checks the same saved favorite and number at launch and can conceal the name. Launcher resizing, OEM behavior and authenticated routing need evidence. |
| C01 | #86 | Five concepts are ready. D01 Option D adds inline actions, safe single/multiple-number copying and a contact details sheet. Verify sender scope, RTL and assistive interactions on device. |
| C02, C03, C06, C07, C08 | #87 | Open at unread/reading anchor, page earlier messages, load full history on search, protect copied selections. Verify interaction with long threads, reactions, TalkBack and mixed-direction text. |
| C04, C05 | #88 | Existing encoding-aware count and cancellable delay. Selected-SIM parity, background/rotation and group scenarios need verification. |
| I01, I02, I03, I04, I05 | #89 | Inbox adds filtered read targets, an explicit entire-Inbox confirmation, and Draft → Failed → Scheduled → last eligible preview precedence in applicable views. Verify selection, scope boundaries and swipe/empty states on device. |
| I06, I07, I09 | #90 | One-message assignments are independent of sender rules. Intent filters use separate local content evidence. Verify Category Detail across mixed-purpose senders and device navigation. |
| I08 | #17 | Existing catalog progress and v3 integration, with validation of staged content and a downgrade guard. Refresh stages both current and legacy catalogs for explicit Apply. Optional SMS reclassification evaluates before writing, then commits unchanged eligible rows in one Room transaction. Catalog rule mutations roll back if saving settings fails. Installed v2-to-v3 refresh and the process-death window across Room and DataStore still require verification. |
| S01, S09 | #91 | Existing independent Spam Review. SP-01–SP-20 still require integrated scenario evidence. |
| S02 | #92 | D20 applies explicit disposition before urgency, exposes sender Allow conflicts, and keeps model suggestions advisory. Full conflict and device acceptance remain open. |
| S03 | #93 | D23 uses an on-device weekly scan, an Inbox count, and explicitly confirmed selected-message actions. Verify the weekly lifecycle, grouped review, denials, retry and no unintended changes. |
| S04, S05, S06, S07 | #94 | Existing simulator, with a bounded journal and guarded rollback for local rule creation, enable/pause and deletion. Blocking from a message tracks the exact sender rule and retains the SMS in Blocked. Message details show the stored reason and current exact sender categories separately from inferred intent. Full rule provenance, exceptions, catalog history and bulk recovery acceptance remain. |
| S08 | #18 | Added the [local independent evaluator](../../training/persian_sms/README.md#independent-evaluation). A consented Persian/mixed holdout is unavailable. Synthetic results establish harness behavior only. |
| T01, T02, T03, T04 | #95 | Keyset pages and incremental reconciliation for precise provider callbacks, with broad-event reconciliation retained. Measure UI, memory, jank and battery performance on representative hardware. Macrobenchmark and an enforced performance budget remain open. |
| T05, T06 | #96 | Production Settings adaptive coverage and new localized notification/category/widget controls. Screen-wide localization, assistive interaction review and incremental architecture work remain open. |
| P01, P02 | #97 | Version 3 checksummed archive preserves local drafts and reviewable schedules with a staged progress marker. Restore scans large destination histories using bounded exact-match counts, independent of the export cap. Imported rules roll back if saving preferences fails. Provider history restore remains retryable and incremental. Cross-store process death, encrypted portability and interrupted restores still require acceptance. |
| P03, P04 | #98 | Existing authentication protects conversation/review screens and redaction. Quick notification actions respect app lock. Biometric, relock and deep-link device checks remain. |
| P05, P06 | #99 | Native text selection uses the sensitive clipboard path. Permission and role-loss recovery need integrated device tests. |
| P07 | #21 | [Approved synthetic tutorial](../UX/Interactive-Tutorial-Research.md#approved-synthetic-tutorial-for-issue-21) is available from Welcome and Settings. Device acceptance remains open. |
| P08, Q01, Q02, Q03 | #100 | Development retains package `com.aistudio.quietbox.mvtqrw`, version `3.0.0-alpha.1` (28). The API 36 test-key upgrade retained SMS, draft, role and Welcome state. The signed 3.0 alpha matches the permanent certificate and the tested APK payload. Physical upgrade and comprehensive scenario acceptance remain open. |
| Cross-cutting | #14, #73, #74, #100 | QA navigation, implementation and resources are removed from production. QA stays in repository tooling. PR #78 remains draft. |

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

All changes are provisional until CI and acceptance tests. The D01/D20/D23 decisions were open at this checkpoint and have since been approved. No signed release or merge. Other outstanding work includes per-contact SIM, native conversation notifications/bubbles, widget, message-level category assignment, advanced rule history/rollback, remaining search/date/OTP filters, independent model validation, full backup metadata, accessibility/physical device/upgrade verification.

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

Still open: complete send journal/partial retry and provider reconciliation; per-contact SIM policies; scheduled stale edit/action races and agreed grace period; native conversation notification and mute/lockscreen/OEM behavior; widget and bubbles; complete category scopes and identity/intent; advanced Rule Intelligence and independent model evaluation; dates/link/OTP search and remaining UX acceptance; performance/paging/refactoring; full encrypted SMS/config backup and restore, app lock, permissions lifecycle, approved onboarding; physical device and signed upgrade verification. D01, D20, D23 and tutorial approval remain implementation or verification items. See the [master backlog](../Product/QuietBox-3.0-Master-Backlog.md) and open issues. This alpha is not the final 3.0 feature-complete build.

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
