# Permission management

[User story](../UserStories/permissions.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Access guide
    participant OS as Android settings
    participant VM as QuietBoxViewModel
    User->>UI: Choose SMS setup
    UI-->>User: Explain SMS access and local processing
    alt User chooses Continue
        UI->>OS: Request the SMS role or required permission
        User->>OS: Approve or deny
        OS-->>UI: Resume activity
        UI->>VM: Refresh permission state
    else User cancels or dismisses
        UI-->>User: Return to the access guide
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
