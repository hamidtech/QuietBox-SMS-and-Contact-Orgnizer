# Grouped conversation notifications

[User story](../UserStories/notifications.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant Receiver as SmsIncomingReceiver
    participant Repo as QuietBoxRepository
    participant Alerts as LocalNotificationHelper
    participant OS as NotificationManager
    Receiver->>Repo: Evaluate incoming message
    Repo->>Repo: Resolve per-field alert policy
    Repo->>Alerts: Request eligible conversation alert
    Alerts->>Alerts: Crop contact photo to a circle or use round app icon
    Alerts->>Alerts: Apply preview, lock-screen and app-lock settings
    alt Native conversation shortcut available
        Alerts->>OS: Post conversation style and optional eligible bubble
    else Shortcut unavailable
        Alerts->>OS: Post grouped text notification
    end
```

Android controls how the system header appears. The private conversation notification carries the sender's identity for the expanded view, and the public lock-screen version continues to respect privacy settings. After **App lock** is enabled, QuietBox rebuilds active incoming SMS alerts silently using their original channel and generic content. When an existing SMS channel lacks the importance or vibration setting for an alert, the user can review it from Inbox or Notifications settings.

```mermaid
sequenceDiagram
    actor User
    participant UI as QuietBox notification controls
    participant OS as Android notification settings
    UI->>OS: Read existing SMS channel configuration
    UI-->>User: Show a channel settings action
    User->>UI: Open Android settings
    UI->>OS: Open the existing SMS channel
    User->>OS: Choose banner and vibration preferences
```

See the [user story](../UserStories/notifications.md) for the conditions that affect alert delivery.

---

<sub>Made with ❤️ Hamid</sub>
