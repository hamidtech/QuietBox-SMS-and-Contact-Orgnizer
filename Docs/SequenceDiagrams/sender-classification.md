# Sender-based classification

[User story](../UserStories/sender-classification.md) · **Lifecycle** Implemented plus candidate review changes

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

---

<sub>Made with ❤️ Hamid</sub>
