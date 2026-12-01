# Local backup and restore

[User story](../UserStories/backup-restore.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as BackupSettings
    participant Service as LocalBackup
    participant File as Android Files
    participant DB as Room and DataStore
    User->>UI: Export or restore backup
    UI->>Service: Pass requested action and URI
    Service->>File: Read or write validated JSON
    Service->>DB: Read or restore user configuration
    Service->>UI: Show outcome
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
