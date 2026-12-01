# Inbox and conversation management

[User story](../UserStories/inbox.md) · **Lifecycle** Baseline plus follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant UI as ConversationsScreen
    participant VM as QuietBoxViewModel
    participant Index as ConversationIndex
    User->>UI: Open Inbox or choose filter
    UI->>VM: Read indexed previews
    VM->>Index: Project eligible conversations
    Index->>UI: Return previews and counts
    User->>UI: Open selected thread
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
