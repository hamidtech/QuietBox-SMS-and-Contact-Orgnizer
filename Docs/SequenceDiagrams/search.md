# Inbox and chat search

[User story](../UserStories/search.md) · **Lifecycle** Baseline plus follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant UI as Search surface
    participant Index as ConversationIndex
    participant Matcher as MessageSearch
    User->>UI: Open search and enter query
    UI->>Matcher: Validate selected query mode
    Matcher->>Index: Apply valid match to scoped data
    Index->>UI: Return matching conversations
    User->>UI: Dismiss search
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
