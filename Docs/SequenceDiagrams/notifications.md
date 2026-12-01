# Grouped conversation notifications

[User story](../UserStories/notifications.md) · **Lifecycle** Updated in 2.7.0 preview

```mermaid
sequenceDiagram
    actor User
    participant Receiver as SmsIncomingReceiver
    participant Repo as QuietBoxRepository
    participant Alerts as LocalNotificationHelper
    participant OS as NotificationManager
    Receiver->>Repo: Evaluate incoming message
    Repo->>Alerts: Request eligible conversation alert
    Alerts->>Alerts: Build chronological MessagingStyle
    Alerts->>OS: Post stable endpoint notification
```

When an existing SMS channel lacks the importance or vibration setting for an alert, the user can review it from Inbox or Notifications settings.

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
