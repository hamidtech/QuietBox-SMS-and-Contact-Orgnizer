# Inbox and conversation management

[User story](../UserStories/inbox.md) · **Lifecycle** Implemented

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

During chat, the **Go to latest message** action is placed above the composer when the newest SMS is out of view. A new arrival while reading older SMS leaves the reader in place. The user story records alternative flows, platform constraints and failure behavior.

Day dividers use the displayed messages' local dates. The reversed chat list places each divider visually above the first message of that date.

## Category research export in the preview build

```mermaid
sequenceDiagram
    actor User
    participant UI as Inbox
    participant SMS as Android SMS store
    participant Picker as Android document picker
    User->>UI: Select conversations and tap Export selected chats
    UI-->>User: Explain the data included in the file
    User->>UI: Choose Save JSON
    UI->>Picker: Ask for a JSON destination
    User->>Picker: Choose where to save
    UI->>SMS: Read history for selected conversations
    UI->>Picker: Write JSON to the chosen destination
```

---

<sub>Made with ❤️ Hamid</sub>
