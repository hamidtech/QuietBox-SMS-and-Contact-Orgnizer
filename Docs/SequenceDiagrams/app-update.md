# Application update

[User story](../UserStories/app-update.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as About QuietBox
    participant Updater as QuietBoxUpdates
    participant Release as GitHub Releases
    participant OS as Android installer
    User->>UI: Choose the update action
    alt GitHub build
        UI->>Updater: Check release metadata
        Updater->>Release: Read latest release
        User->>UI: Choose download
        UI->>Updater: Download the selected APK
        Updater->>Release: Read APK
        Updater->>Updater: Verify checksum, package, version and signer
        User->>UI: Choose install
        Updater->>OS: Open Android installer
    else Google Play build
        UI->>OS: Open the public Play listing
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
