# Local backup and restore

[User story](../UserStories/backup-restore.md) · **Lifecycle** Implemented, recovery incomplete

```mermaid
sequenceDiagram
    actor User
    participant UI as BackupSettings
    participant Service as LocalBackup
    participant File as Android Files
    participant Data as Local settings, rules and SMS Provider
    User->>UI: Choose backup scope and optional password
    UI->>Service: Create selected backup
    Service->>Data: Read configuration and opted-in history
    UI->>File: Save backup at user-selected location
    User->>UI: Choose a file to restore
    UI->>Service: Validate and decrypt if needed
    Service-->>UI: Return restore preview
    User->>UI: Confirm restore
    UI->>Service: Apply reviewed backup
    Service->>Data: Checkpoint and count exact archive matches
    Service->>Data: Insert only missing eligible SMS rows
    Service->>Data: Merge rules and try to save preferences and drafts
    alt Preferences saved
        Service->>Data: Restore schedules for review
        Service-->>UI: Show restore counts
    else Preference write fails
        Service->>Data: Reverse imported rule changes
        Service-->>UI: Show recovery message
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
