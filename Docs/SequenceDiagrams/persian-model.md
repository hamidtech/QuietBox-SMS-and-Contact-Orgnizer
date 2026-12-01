# Persian promotional SMS model

[User story](../UserStories/persian-model.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant Repo as QuietBoxRepository
    participant ML as PersianSpamModel
    participant DB as Room feedback
    Repo->>ML: Score local normalized SMS
    ML->>DB: Use available learning feedback
    ML->>Repo: Return advisory evidence
    Repo->>Repo: Apply safeguards and explicit rules
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
