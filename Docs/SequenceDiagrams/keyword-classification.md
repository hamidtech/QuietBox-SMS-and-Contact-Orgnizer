# Keyword-based classification

[User story](../UserStories/keyword-classification.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Rule or candidate editor
    participant Engine as FilterEngine
    participant Repo as QuietBoxRepository
    participant DB as Room
    User->>UI: Choose terms and action
    UI->>Engine: Validate terms
    UI->>Repo: Save deliberate rule
    Repo->>DB: Save parameters and record tracked rule changes
    Repo->>Engine: Evaluate later SMS with rule precedence
    opt Sender Allow conflicts with Block or Spam
        UI-->>User: Show the conflicting sender restriction
    end
    opt Owner requests rollback in Advanced
        User->>UI: Confirm rollback for the latest compatible change
        UI->>DB: Verify current rule and restore its previous state
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
