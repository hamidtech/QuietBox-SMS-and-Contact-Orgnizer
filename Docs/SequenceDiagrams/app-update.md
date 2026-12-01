# Application update

[User story](../UserStories/app-update.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as About QuietBox
    participant Updater as QuietBoxUpdates
    participant Release as GitHub Releases
    participant OS as Android installer
    User->>UI: Check for updates
    UI->>Updater: Fetch metadata
    Updater->>Release: Read release and APK
    Updater->>Updater: Verify checksum, package, version and signer
    Updater->>OS: Open user-controlled installer
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
