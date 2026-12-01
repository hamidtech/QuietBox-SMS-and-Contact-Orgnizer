# Grouped conversation notifications

[User story](../UserStories/notifications.md) · **Lifecycle** Follow-up preview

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

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
