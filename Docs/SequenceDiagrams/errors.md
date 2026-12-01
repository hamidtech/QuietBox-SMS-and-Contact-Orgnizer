# Error handling and recovery

[User story](../UserStories/errors.md) · **Lifecycle** Cross-cutting

```mermaid
sequenceDiagram
    actor User
    participant UI as QuietBox UI
    participant VM as Action handler
    participant Platform as Required Android or network service
    User->>UI: Request action
    UI->>VM: Validate and execute
    VM->>Platform: Call required service
    Platform->>VM: Report failure or unavailable result
    VM->>UI: Show specific recovery path
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
