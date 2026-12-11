# Unread management

[User story](../UserStories/unread.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Inbox or conversation
    participant VM as QuietBoxViewModel
    participant Provider as SMS Provider
    participant Index as ConversationIndex
    User->>UI: Choose scoped Read from Inbox selection
    UI-->>User: Show scope and unread count
    User->>UI: Confirm the read action
    UI->>VM: Apply Read to the confirmed provider row identities
    VM->>Provider: Update authorized read flags
    Provider->>Index: Reconcile provider changes
    Index->>UI: Publish new unread count
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
