# Unread management

[User story](../UserStories/unread.md) · **Lifecycle** Implemented plus Inbox spam changes

```mermaid
sequenceDiagram
    actor User
    participant UI as Inbox or conversation
    participant VM as QuietBoxViewModel
    participant Provider as SMS Provider
    participant Index as ConversationIndex
    User->>UI: Open thread or swipe to change read state
    UI->>VM: Apply read or unread to scoped incoming SMS
    VM->>Provider: Update authorized read flags
    Provider->>Index: Reconcile provider changes
    Index->>UI: Publish new unread count
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
