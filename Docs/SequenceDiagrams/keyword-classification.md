# Keyword-based classification

[User story](../UserStories/keyword-classification.md) · **Lifecycle** Implemented plus candidate review changes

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
    Repo->>DB: Persist parameters
    Repo->>Engine: Evaluate later SMS
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
