# Undo and recovery

[User story](../UserStories/undo.md) · **Lifecycle** Implemented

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

## Commit expired deletions

```mermaid
sequenceDiagram
    participant Worker as Trash worker
    participant Provider as SMS Provider
    participant Index as Room index and action record
    Worker->>Index: Load staged rows past the deadline
    Worker->>Provider: Delete a row matching its verified identity
    alt Deleted or original row is already absent
        Worker->>Index: Reconcile the exact index row and its action record
    else Provider operation interrupted
        Worker->>Index: Release unfinished staged rows
    end
```

---

<sub>Made with ❤️ Hamid</sub>
