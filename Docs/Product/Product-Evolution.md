# Product evolution

| Milestone | Product change | Evidence |
| --- | --- | --- |
| Initial application | A shared-text and SMS triage surface, local filters, Focus, contacts and insights. | [Initial product README](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/95dcd89/README.md) |
| v2.0 | Reproducible Android build and signed public APK. | [Release v2.0](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.0) |
| SMS-only and default-handler work | Simplified input to device SMS, then added Android role ownership, real sends and actionable SMS alerts. | [PR #1](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/1) · [PR #2](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/2) |
| Persian SMS work | Added Persian spam classification and a reversible cleanup flow. | [PR #3](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/3) |
| Conversation-first work | Prioritized threads and chat over an older configurable Inbox layout, and added in-app updates. | [PR #4](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/4) |
| 2.5.x previews | Added scheduling, reactions, delivery state, draft persistence, category moves, local backup, RTL and audit hardening. | [PR #5](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/5) · [2.5.2 CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46375441617) |
| 2.6.x | Added Welcome and sender details, improved incoming alerts and exposed Android channel settings. | [Welcome and notification changes](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/bcf0407) · [Vibration defaults](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/d65d2a4) |
| 2.7.x | Introduced reply links, device-local SMS groups, category notification channels and shared message controls. Added Tapback matching and plain SMS fallbacks. | [2.7.0 preview](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.7.0) · [2.7.1 preview](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.7.1) |
| 2.8.0 | Unified search and composer surfaces, reorganized Cleanup into distinct review and rule actions, and optimized the APK. | [Pre-release](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.8.0) · [Build and tests](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46642068260) |
| 2.8.1 | Refines search, input, chat controls and upgrade continuity. Refreshes the visual identity and moves APK downloads to GitHub Releases. | [Changelog](../../CHANGELOG.md) · [Update flow](../UserStories/app-update.md) |

## Architecture changes

| Transition | Decision and resulting boundary | Evidence |
| --- | --- | --- |
| Local copy to provider ownership | The SMS-only import initially hid items in QuietBox while leaving the original SMS in Android. Default SMS ownership moved protected writes to the actual provider. | [SMS-only snapshot](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/2541b6b) · [Default SMS change](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/4a089ea) |
| Filtering to local classification and review | Existing sender and text rules were joined by the bundled Persian model, feedback and staged deletion. These features use QuietBox's local data and preserve an undo path. | [Persian SMS manager](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/e9b6d58) |
| Message list to conversations | Navigation was redesigned around the other endpoint. A normalized number preserves SMS identity when a contact name changes or one person has multiple addresses. | [Conversation-first change](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/68e8845) · [Identity decisions](../Architecture/ADRs/README.md) |
| Immediate operations to durable state | Per-endpoint drafts, Room schema exports and background work protect state across navigation and Android process recreation. | [Drafts and backups](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/9d89572) · [Data safety](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/acb397f) |
| In-app controls to platform handoffs | The update checker opens the official release page. Local file exports, SMS delivery and notification channels hand off to Android or a named external endpoint. | [Internet access](../Architecture/Internet-Access.md) · [System architecture](../Architecture/System-Architecture.md) |

GitHub Releases records stable and preview APKs separately. A tag can also preserve a milestone without a public APK. See the [changelog](../../CHANGELOG.md) and the [branch audit](Branch-History.md) for the development lines and their retained commits.

---

<sub>Made with ❤️ Hamid</sub>
