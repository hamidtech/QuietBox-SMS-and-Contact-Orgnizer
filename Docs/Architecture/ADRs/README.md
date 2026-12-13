# Architecture decision records

| Decision | Status | Consequences |
| --- | --- | --- |
| Android SMS Provider is the system authority | Accepted and implemented | System role setup and provider reconciliation are necessary. Room is an app index, not a replacement for Android's inbox. Shared imported posts were dropped as Inbox input. |
| Compose and coroutine-backed UI | Implemented | Use lifecycle-aware state, immutable snapshots and targeted host tests. Large SMS indexing, reaction parsing and contact exports must stay off the UI thread. |
| Room migrations over destructive fallback | Implemented | Treat user state as persistent across updates. Export schema history and test a seeded v2 migration. An unsupported migration fails explicitly instead of deleting data. |
| Category and conversation identity by normalized endpoint | Implemented | Directory aliases may improve presentation but must not silently redirect replies or drafts. A sender classification is not an authentication assertion. |
| Local, advisory Persian classification | Implemented | The model ships without a network dependency. Synthetic validation protects privacy and constrains what accuracy can be claimed. Explicit sender and keyword matching have their own rule lifecycle. |
| Durable, scoped SMS recovery | Implemented and evolving | In-app and shade deletion stage the exact IDs in Trash before final deletion. Spam Undo from an alert uses a five-second window. Destructive operations must not pick up messages arriving later. |
| Welcome separate from Interactive Tutorial | Accepted | The introductory carousel and permission flow can ship independently. Tutorial research can add a claim to the roadmap only after approval. |

| Bound category shortcuts | Accepted for Category Experience | A horizontal row becomes harder to scan as categories grow. The selected scope has a dedicated control, while a searchable picker and Explorer reach the full hierarchy. |
| Separate classification from display hierarchy | Accepted for Category Experience | Stable IDs preserve assignments when names and display depth change. Users can collapse or hide branches independently of the classification outcome. |
| Store Smart Views as filter definitions | Accepted for Category Experience | Counts follow the current index and one SMS can appear in several views. Views need stable IDs and can be edited without moving or duplicating messages. |
| Resolve one inherited alert policy | Accepted for Category Experience | Resolve app policy fields once per message, then preserve Android's authority over existing channels, permissions and sound. A saved view does not create a channel. |
| Integrate a versioned taxonomy snapshot | Accepted for Category Experience | Validate provider data at the adapter boundary and preserve local categories if external data is unavailable. Research on actual senders, organizations and intents can proceed independently. |

A new record should name the decision owner or evidence, status, constraints, rejected options and verification. Link follow-up work to the [feature inventory](../../Product/Feature-Inventory.md).

---

<sub>Made with ❤️ Hamid</sub>
