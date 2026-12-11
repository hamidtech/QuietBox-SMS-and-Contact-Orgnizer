# Spam Candidate review

[User story](../UserStories/spam-candidate.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Candidate review
    participant VM as QuietBoxViewModel
    participant Repo as QuietBoxRepository
    participant DB as Room and SMS Provider
    User->>UI: Open Spam from the alert or review from the conversation
    UI-->>User: Show full text, sender and rule scope
    User->>UI: Confirm Spam or edit an advanced rule
    UI->>VM: Validate candidate eligibility and rule
    VM->>Repo: Apply approved rule to exact target
    Repo->>DB: Store rule and reconcile read state
    Repo->>UI: Show result and Undo
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
