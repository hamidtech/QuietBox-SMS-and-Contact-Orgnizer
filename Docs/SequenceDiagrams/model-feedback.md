# User feedback and learning

[User story](../UserStories/model-feedback.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Cleanup
    participant Repo as QuietBoxRepository
    participant DB as Room
    participant ML as PersianSpamModel
    User->>UI: Apply Spam or Clean label
    UI->>Repo: Store user decision
    Repo->>DB: Write feedback
    Repo->>ML: Include feedback in future scoring
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
