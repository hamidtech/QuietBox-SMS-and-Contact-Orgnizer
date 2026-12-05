# QuietBox release and backlog handoff

## 2.9 integration checkpoint

- [PR #9](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/9) merged into the 2.9 preview as `1109172`. [PR #7](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/7) targets main and remains draft at this checkpoint.
- Android CI and documentation CI completed successfully for the PR #7 preview head. The rc.6 preview build also passed its Android CI. These executions establish the checked behavior of their respective commits. They do not cover the next preview branch. [Integration Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47518692110) · [Integration docs CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47518692128) · [rc.6 Android CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47515914338)
- Signed candidate identity and real-device in-place upgrade have separate evidence requirements. Use the existing permanent signing key through GitHub Actions. Record the verified APK application ID, version, certificate fingerprint and SHA-256 against the exact candidate before sharing it. Follow the [release checklist](../QA/Release-Checklist.md).
- Research export must remain absent from source, built APK and app routes. [PR #8](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/8) stays outside the release path.
- The Rule Intelligence research baseline is sufficient for a limited rollout. [Catalog v3](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/11) was merged to main as `4dd3d97`. It carries vetted exact sender classifications and uses the installed app’s update flow. Verify an existing installation receives the rules and can classify newly received SMS and, where requested, existing SMS.

## Approved work for the next preview

Each entry is an acceptance target. Record the implementation commit and relevant verification here as the work lands.

| ID | Change | Acceptance target |
| --- | --- | --- |
| 1 | Standalone Smart Views | The fixed sparkle button opens a dedicated page with view cards, current counts and a path to create or edit a reusable view. |
| 2 | Inbox scope order | Show All, Unread and Category in that order. Keep the shortcuts legible in a compact RTL or LTR layout. |
| 3 | Pin a conversation | Once pinning takes effect, bring that conversation into view within the active Inbox scope. |
| 4 | Keyboard after send | Sending from a focused composer keeps it focused and the keyboard available for the next message. |
| 5 | Addresses in chat | Support actionable web, phone, email and maps text, with readable fallback when Android cannot handle the destination. |
| 6 | Settings audit | Exercise every top-level destination by browse and search, across appearance, RTL, large text and permission states. |
| 7 | Repository housekeeping | Review unclear files first. Remove only items whose redundant or temporary status is established. |
| 8 | Sender catalog | Publish vetted sender rules through a separate catalog PR. Verify update on an existing APK through the supported in-app route. |
| 9 | Scheduled SMS | Persist with WorkManager, omit the exact-alarm permission and related prompt, and allow for Android background scheduling delays. Verify existing queue upgrade, send and cancel. |
| 10 | Handoff continuity | Update this document with implementation status, exact test evidence, open limitations and distributions. |
| 11 | Categories and Filters | Share the category and filter logic across entry points and Settings. Verify consistent sources, previews and application behavior. |
| 12 | Duplicate contacts | Open a dedicated review page, see match reason and accounts, link individual or non-overlapping bulk pairs, and reverse a recent action within five seconds. |
| 13 | Exclusive quick scopes | Choose one quick browsing scope at a time. Exercise category, Contacts, Non-Contacts, Spam and Archived, and separately verify supported combinations in advanced filters and saved views. |
| 14 | Heart doodles | Apply the approved heart artwork and check legibility in light and dark themes. |
| 15 | Chat action placement | Place Search and Starred on the right, and keep the operator control in its current position. |
| 16 | New messages while scrolled | Show the incoming count beside the jump-to-latest action. Reconcile read state and the count after the incoming messages are viewed. |

## Verification to record

Use **Settings → QA checklist** with synthetic conversations and contacts. Record individual results and blockers for each fixture and profile. Link the CI run for the current candidate separately from physical device checks.

| Environment | Coverage | Candidate evidence |
| --- | --- | --- |
| Host tests, release build and Lint | Classifier and projections, data migration, Android packaging, and Research Export inspection | Pending for the next preview. |
| Android API 24 and API 36 emulator | Compose interaction and compact, large, landscape and tablet layouts. On the supported API, test default SMS role and synthetic receive, send, notification, archive and delete flows. | Pending for the next preview. |
| Physical Android devices | Signed upgrade, real contact-account linking, carrier and dual SIM, keyboard and TalkBack, Samsung alert delivery and lock-screen visibility | Pending until recorded by device, OS, locale and settings. |
| Catalog update in an existing installation | Validation, staged rollout, optional reclassification and retained local rules | Published as catalog v3. Existing-device Refresh, Apply and reclassification are pending verification. |

---

<sub>Made with ❤️ Hamid</sub>
