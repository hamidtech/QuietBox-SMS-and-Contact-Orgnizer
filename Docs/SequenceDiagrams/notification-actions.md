# Notification reply, delete, mark as read and spam review

[User story](../UserStories/notification-actions.md) · **Lifecycle** Implemented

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

## Mark a contact's unread messages as read

```mermaid
sequenceDiagram
    actor Owner
    participant Shade as Notification shade
    participant App as QuietBox
    participant SMS as SMS Provider
    Owner->>Shade: Read
    Shade->>App: Send action with triggering message identity
    App->>SMS: Validate target and snapshot unread contact-number rows
    App->>SMS: Mark only verified rows read and seen
    SMS-->>App: Confirm updated read state
    App-->>Shade: Reconcile all affected alert entries
```

---

<sub>Made with ❤️ Hamid</sub>
