# Verification codes and copy

[User story](../UserStories/otp.md) · **Lifecycle** Follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant Repo as QuietBoxRepository
    participant Alerts as LocalNotificationHelper
    participant OS as Android notification and clipboard
    Repo->>Alerts: Pass eligible SMS and verification context
    Alerts->>OS: Post code action with privacy
    User->>OS: Tap Copy code
    OS->>OS: Copy detected code
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
