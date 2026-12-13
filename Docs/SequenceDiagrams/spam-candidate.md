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

The diagram follows the immediate review path. The user story records alternative flows, platform constraints and failure behavior.

## Weekly review

```mermaid
sequenceDiagram
    actor User
    participant Worker as Weekly scan
    participant Store as Local SMS index and review state
    participant UI as Inbox and weekly review
    Worker->>Store: Scan the initial or incremental review window
    Worker->>Store: Store candidate references only
    Store-->>UI: Update the Inbox toolbar badge
    User->>UI: Open the review screen and select messages
    UI-->>User: Show full text and keep selection actions above the list
    User->>UI: Confirm Keep, Spam, Category or For later
    UI->>Store: Validate and apply to the selected messages
```

---

<sub>Made with ❤️ Hamid</sub>
