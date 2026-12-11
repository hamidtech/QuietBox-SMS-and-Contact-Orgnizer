# Sender-based classification

[User story](../UserStories/sender-classification.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Sender rule review
    participant Repo as QuietBoxRepository
    participant DB as Rule store
    participant Engine as FilterEngine
    User->>UI: Confirm exact sender
    UI->>Repo: Create approved rule
    Repo->>DB: Store sender rule
    Repo->>Engine: Evaluate matching messages
    Engine->>UI: Present category result
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

## Block a sender from Cleanup

```mermaid
sequenceDiagram
    actor User
    participant Cleanup as Cleanup
    participant Repo as QuietBoxRepository
    participant DB as Room
    User->>Cleanup: Choose Block sender for one SMS
    Cleanup->>Repo: Apply block to the selected message
    Repo->>Repo: Normalize the exact SMS sender
    Repo->>DB: Verify the selected SMS snapshot
    alt Identical enabled exact block exists
        DB->>DB: Reuse that rule
    else No identical enabled exact block
        DB->>DB: Create and track an exact sender rule
    end
    DB->>DB: Save Blocked status and applied-rule identity
    DB-->>Repo: Return the matched SMS identity
    Repo->>Repo: Clear the alert for the selected SMS
    Repo-->>Cleanup: Return the operation result
```

---

<sub>Made with ❤️ Hamid</sub>
