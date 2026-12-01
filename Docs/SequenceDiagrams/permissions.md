# Permission management

[User story](../UserStories/permissions.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Access guide
    participant OS as Android settings
    participant VM as QuietBoxViewModel
    User->>UI: Choose grant
    UI->>OS: Request role or permission
    User->>OS: Approve or deny
    OS->>UI: Resume activity
    UI->>VM: Refresh permission state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
