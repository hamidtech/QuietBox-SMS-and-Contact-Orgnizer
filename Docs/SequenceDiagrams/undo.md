# Undo and recovery

[User story](../UserStories/undo.md) · **Lifecycle** Baseline plus five-second notification preview

```mermaid
sequenceDiagram
    actor User
    participant UI as Trash or notification
    participant Handler as QuietBox action handler
    participant DB as Room operation state
    participant Provider as SMS Provider
    User->>UI: Tap Undo
    UI->>Handler: Pass operation identity
    Handler->>DB: Check deadline and restore exact record
    Handler->>Provider: Reconcile affected message if needed
    Handler->>UI: Refresh result
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
