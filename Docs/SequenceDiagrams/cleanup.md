# Message Cleanup

[User story](../UserStories/cleanup.md) · **Lifecycle** Updated in 2.7.0 preview

```mermaid
sequenceDiagram
    actor User
    participant UI as Cleanup
    participant VM as QuietBoxViewModel
    participant DB as Room
    participant Worker as Delete worker
    User->>UI: Filter and select targets
    UI->>VM: Confirm requested operation
    VM->>DB: Record exact staged targets
    VM->>Worker: Schedule final provider deletion
    DB->>UI: Show pending state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
