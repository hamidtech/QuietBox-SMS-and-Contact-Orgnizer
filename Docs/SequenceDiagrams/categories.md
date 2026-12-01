# Category management

[User story](../UserStories/categories.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Category UI
    participant VM as QuietBoxViewModel
    participant Store as UserPreferencesRepository
    participant Index as ConversationIndex
    User->>UI: Edit category or move existing messages
    UI->>VM: Submit selected scope
    VM->>Store: Persist category and optional sender rule
    Store->>Index: Rebuild category projection
    Index->>UI: Refresh chips and counts
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
