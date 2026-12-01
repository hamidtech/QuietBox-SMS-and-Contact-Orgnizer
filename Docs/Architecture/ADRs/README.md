# Architecture decision records

| Decision | Status | Consequences |
| --- | --- | --- |
| Android SMS Provider is the system authority | Accepted and implemented | System role setup and provider reconciliation are necessary. Room is an app index, not a replacement for Android's inbox. Shared imported posts were dropped as Inbox input. |
| Compose and coroutine-backed UI | Implemented | Use lifecycle-aware state, immutable snapshots and targeted host tests. Large SMS indexing, reaction parsing and contact exports must stay off the UI thread. |
| Room migrations over destructive fallback | Implemented in the audit preview | Treat user state as persistent across updates. Export schema history and test a seeded v2 migration. An unsupported migration fails explicitly instead of deleting data. |
| Category and conversation identity by normalized endpoint | Implemented for the audit preview | Directory aliases may improve presentation but must not silently redirect replies or drafts. A sender classification is not an authentication assertion. |
| Local, advisory Persian classification | Implemented | The model ships without a network dependency. Synthetic validation protects privacy and constrains what accuracy can be claimed. Explicit sender and keyword matching have their own rule lifecycle. |
| Durable, scoped SMS recovery | Implemented and evolving | In-app delete stages the selected IDs before final deletion. Quick notification actions have a separately approved five-second recovery policy. Destructive operations must not pick up messages arriving later. |
| Welcome separate from Interactive Tutorial | Accepted | The introductory carousel and permission flow can ship independently. Tutorial research can add a claim to the roadmap only after approval. |

A new record should name the decision owner or evidence, status, constraints, rejected options and verification. Link follow-up work to the [feature inventory](../../Product/Feature-Inventory.md).

---

<sub>Made with ❤️ Hamid</sub>
