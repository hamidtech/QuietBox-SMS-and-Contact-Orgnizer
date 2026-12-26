# Inbox and chat search

[User story](../UserStories/search.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Search surface
    participant Index as Current screen scope
    participant Matcher as MessageSearch
    User->>UI: Open search and enter query
    UI->>UI: Keep current input while data is being filtered
    UI->>Matcher: Validate selected query mode
    Matcher->>Index: Apply valid match to scoped data
    opt Nonblank Inbox query
        Index->>Index: Rank exact identity, partial identity, then message matches
    end
    Index->>UI: Return results for that query
    UI->>UI: Present matches for current input only
    User->>UI: Dismiss search
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
