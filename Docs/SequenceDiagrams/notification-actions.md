# Notification reply, delete, mark as read and spam review

[User story](../UserStories/notification-actions.md) · **Lifecycle** Updated in 2.7.0 preview

```mermaid
sequenceDiagram
    actor User
    participant OS as Android notification shade
    participant Receiver as SmsNotificationActionReceiver
    participant Provider as SMS Provider
    participant App as QuietBox action UI
    User->>OS: Tap message action
    OS->>Receiver: Deliver action with target ID
    Receiver->>Provider: Read and validate target
    Receiver->>App: Send, stage deletion or open review
    App->>OS: Update action result
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

## Mark the latest message as read

```mermaid
sequenceDiagram
    actor Owner
    participant Shade as Notification shade
    participant App as QuietBox
    participant SMS as SMS Provider
    Owner->>Shade: Mark as read or Read latest
    Shade->>App: Send action with message identity
    App->>SMS: Validate and mark the latest targeted SMS
    SMS-->>App: Updated read state
    App-->>Shade: Refresh or dismiss the affected alert
```

---

<sub>Made with ❤️ Hamid</sub>
