# Verification codes and copy

[User story](../UserStories/otp.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant Repo as QuietBoxRepository
    participant Alerts as LocalNotificationHelper
    participant OS as Android notification and clipboard
    Repo->>Alerts: Pass eligible SMS and verification context
    alt Private preview allowed and hide-code disabled
        Alerts->>OS: Show verification SMS in private notification
    else Preview blocked or hide-code enabled
        Alerts->>OS: Redact the SMS body
    end
    Alerts->>OS: Keep public notification redacted; offer eligible code action
    User->>OS: Tap Copy code
    OS->>OS: Copy detected code with sensitive Clipboard flag
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

## Approved verification message cleanup
```mermaid
sequenceDiagram
    actor Owner
    participant Review as Verification message review
    participant SMS as SMS records
    Owner->>Review: Scan verification messages
    Review->>SMS: Find matching messages
    SMS-->>Review: Return eligible message identities
    Owner->>Review: Group by sender and select targets
    Review-->>Owner: Preview selected verification messages
    Owner->>Review: Confirm cleanup
    Review->>SMS: Stage only selected verification messages
```

---

<sub>Made with ❤️ Hamid</sub>
