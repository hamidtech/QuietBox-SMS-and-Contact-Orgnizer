# QuietBox 3.2 — owner feedback and acceptance addendum

Date: 2026-12-26. Development cycle. Base source: [fc0fef3](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/fc0fef3d49cd44d488d238b1e21eac9832b69b6b), 3.1.0 (32). The development checkpoint uses versionName 3.2.0 and versionCode 33 for the existing signing workflow; this is a private acceptance APK, not a public release.

- The owner reports having performed the previously requested device tests, and confirms that opening Inbox is still slow. This is owner-reported testing, not a scenario-by-scenario pass record; exact build, device and new timing were not supplied. The historical 3.0.0 observation was 3–7 seconds. [#95 follow-up](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/95#issuecomment-8088586121) remains top performance priority. Apply the measurement protocol in [Android agent skills](../Development/Android-Agent-Skills.md#inbox-performance-protocol-95).
- [#86 / B03 owner clarification](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/86#issuecomment-8088586542): header tap must show an anchored floating horizontal Copy / Category / Spam overlay, never expand the header or shift the message list. The separate long-press multiple-number chooser is useful and must remain; restyle with rounded shapes and QuietBox tonal colors, exact-number actions unchanged. Test both gestures, appearance, dismissal, RTL, large text and focus. Use AET read-only.
- The prior consolidated backlog remains the scope for the next authorized implementation cycle. Neither this clarification nor the skills PR proves a runtime fix or authorizes closing an issue. Reconcile source and historical evidence before work, track every new actionable item, preserve previous decisions and require owner acceptance for closure. Do not auto-publish or merge.

Skills installation: [#107](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/107) and [project skill guide](../Development/Android-Agent-Skills.md).

## First integrated checkpoint

- [Draft PR #108](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/108): B01 #111, B02 #110, B03 #86, B04 #109, performance #95, Moved privacy follow-up and skills #107. Other open packages retain the baseline implementation and acceptance requirements; see [Handoff](../Development/Handoff.md). No issues closed.
- CI [run 224](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/51922646708) compiled Android code and ran 105 unit tests; two failed on pre-change expectations for pinned search ordering and OTP default. Updated the existing assertions to the authorized contract, retaining explicit private OTP, lockscreen redaction and pin-state coverage. Re-run required; no emulator or signed build success claimed on run 224.
- Outside archive branches, retained main and development/quietbox-3.2.0; removed three fully merged refs (delivery/quietbox-3.1.0, development/quietbox-privacy, development/quietbox-3.0-ci), verified zero unmerged commits and remote deletion. Historical archives and upgrade fixtures preserved.

## Second integrated performance checkpoint

The development diff adds a read-only Room sender projection and a latest-outgoing provider path, merges equivalent normalized addresses off the main dispatcher, prioritizes display of the ordinary Inbox while the complete classification index loads, and restricts history-dependent actions until the full index is ready. Local classification reuse is guarded by the configuration and entry inputs. First-row and authoritative-index readiness are separate trace targets. The conversation list initially exposes 50 rows and expands during scrolling.

Acceptance for #95 requires the full regression and runtime build checks on this new diff, and same-device before/after cold and warm timing including median and p95, first meaningful rows, responsive interaction and complete index readiness. Check empty and large history, normalized numbers, incoming/outgoing parity, category assignments, moved contacts, pending deletes, permissions, pagination and bulk action scope. Earlier test outcomes do not verify this additional implementation. No new CI or device pass is claimed yet.

---

<sub>Made with ❤️ Hamid</sub>
