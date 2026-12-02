# Pinning and conversation preferences

[User story](../UserStories/pinning.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Inbox
    participant VM as QuietBoxViewModel
    participant Store as UserPreferencesRepository
    participant Index as ConversationIndex
    User->>UI: Pin or unpin thread
    UI->>VM: Toggle endpoint preference
    VM->>Store: Persist pin by normalized endpoint
    opt Load existing organization
        Store->>Store: Read recognized fields and normalize stored numbers
    end
    Store->>Index: Update sort projection
    Index->>UI: Show ordered conversations
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
