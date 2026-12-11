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
    Service->>Data: Checkpoint and apply SMS, preferences and rules
    Service->>Data: Merge drafts and restore schedules for review
    Service-->>UI: Show counts or recovery message
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
