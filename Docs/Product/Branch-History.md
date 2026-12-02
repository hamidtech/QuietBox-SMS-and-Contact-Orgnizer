# Branch history and preservation

The 2.8.1 audit compared live GitHub branch, tag and pull-request head references with the v2.8.0 merge commit `ec29911` on December 1, 2026. All listed tips were ancestors of that commit. The public pull-request list recorded PRs #1–#5 as merged and closed.

| Historical branch | Audited tip | Work preserved in main |
| --- | --- | --- |
| `sms-only-inbox` | `2541b6b` | Device SMS-only input and keyword bulk actions. [PR #1](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/1) |
| `default-sms-app` | `e7ac1d7` | Android SMS role, protected provider operations and outgoing-status verification. [PR #2](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/2) |
| `quietbox-persian-sms-manager` | `0f2f3c2` | Persian classifier, sender directory, history migration and reversible cleanup. [PR #3](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/3) |
| `quietbox-conversations-settings` | `44f5165` | Conversation-first Inbox, structured Settings, in-app update checks and emulator navigation. [PR #4](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/4) |
| `preview/chat-composer` | `e65f860` | From 2.3 chat work through the 2.8.0 candidate, now reachable through the merge. The catalog code uses this ref as a compatibility fallback, so retain it while that dependency exists. [PR #5](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/5) · [Catalog GET requests](../Architecture/Internet-Access.md) |
| `release-target/v2.3.1` through `release-target/v2.6.1` | See milestone log below | Release preparation and test checkpoints, all reachable from the v2.8.0 merge. |

| Milestone ref | Audited tip | Milestone |
| --- | --- | --- |
| `release-target/v2.3.1` | `beb60a9` | Chat IME and double-tap verification. |
| `release-target/v2.3.2` | `c433abb` | Scheduling across clock changes, reactions and theme. |
| `release-target/v2.3.3` | `618f8c5` | Sender-prefix classification and off-main-thread category indexing. |
| `release-target/v2.3.4` | `f742028` | Incoming notification actions independent of Focus alerts. |
| `release-target/v2.4.0` | `bcb7bc6` | Delivery reports, SIM selection, chat search, filter preview and Settings smoke. |
| `release-target/v2.5.0` | `e922b2f` | Persistent drafts, native contact editing and backup round-trip checks. |
| `release-target/v2.5.1` | `dd6c74a` | Inbox scopes, editable categories and one-time category moves. |
| `release-target/v2.5.2` | `1437ea9` | Data safety, RTL resources, wider QA and schema export. |
| `release-target/v2.6.0` | `d9e9da1` | Welcome, sender details, grouped notifications and outgoing status checks. |
| `release-target/v2.6.1` | `d65d2a4` | Vibration defaults and guidance for existing channels. |

The historical branch names add no unique commits beyond the audited merge. Release tags and public PRs preserve their pointers and discussion. A Git tag records a source checkpoint, while the live [GitHub Releases list](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases) identifies which checkpoints also have public artifacts. Recheck remote tips and active PR or runtime references before removing a branch. Keep the active 2.8.1 line available for review.

## Audit commands

```sh
git ls-remote origin 'refs/heads/*' 'refs/pull/*/head' 'refs/tags/*'
git merge-base --is-ancestor <tip> ec29911
git log --all --graph --oneline --decorate
git show <tip>:README.md
```

[Product timeline](Product-Evolution.md) · [Architecture decisions](../Architecture/ADRs/README.md) · [Changelog](../../CHANGELOG.md)

---

<sub>Made with ❤️ Hamid</sub>
