# Inbox and conversation management

[User story](../UserStories/inbox.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as ConversationsScreen
    participant VM as QuietBoxViewModel
    participant Index as ConversationIndex
    User->>UI: Open Inbox or choose filter
    UI->>VM: Request Inbox previews
    opt Ordinary unfiltered Inbox and provisional rows available
        VM->>VM: Combine local sender summaries, latest sent SMS and contacts
        VM->>VM: Exclude Moved and pending deletions
        VM-->>UI: Show provisional previews; defer history-dependent actions
    end
    VM->>VM: Filter private identities off main dispatcher
    VM->>Index: Project eligible conversations on changed inputs
    Index->>UI: Return authoritative previews and main Inbox badge counts
    opt Explorer or category move picker opens
        UI->>Index: Request detailed category counts
    end
    User->>UI: Open selected thread
```

During chat, the **Go to latest message** action is placed above the composer when the newest SMS is out of view. A new arrival while reading older SMS leaves the reader in place. The user story records alternative flows, platform constraints and failure behavior.

Opening a normal chat loads a recent page and includes the first unread or saved reading anchor when needed. Loading older history uses the oldest displayed date and ID. Thread-wide search can load full history. Day dividers use the displayed messages' local dates. The reversed chat list places each divider visually above the first message of that date.

---

<sub>Made with ❤️ Hamid</sub>
