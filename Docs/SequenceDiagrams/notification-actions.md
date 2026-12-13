# Notification reply, delete, mark as read and spam review

[User story](../UserStories/notification-actions.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant OS as Android notification shade
    participant Receiver as SmsNotificationActionReceiver
    participant Provider as SMS Provider
    participant App as QuietBox action UI
    Note over OS,App: QuietBox supplies Read and Delete first, then Copy code, eligible Spam or Reply
    Note over OS: Android controls visual order and shade behavior
    User->>OS: Tap message action
    alt Quick reply permitted
        OS->>Receiver: Deliver reply and target ID
        Receiver->>Provider: Read and validate target
        Receiver->>App: Submit reply or save draft for SIM selection
    else Copy code permitted
        OS->>Receiver: Deliver Copy code with target identity
        Receiver->>Provider: Verify the target SMS
    else Single-message Delete allowed inline
        OS->>Receiver: Deliver exact message identity
        Receiver->>Provider: Validate the message before staging
    else Grouped Delete
        OS->>App: Open exact notification snapshot for scope selection
        App-->>User: Choose latest, all displayed messages or Cancel
        App->>Provider: Validate the chosen messages before staging
    else Spam review
        OS->>App: Open review with the target identity
        App->>Provider: Verify the exact SMS and current eligibility
    end
    App->>OS: Reconcile affected notification entries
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
    Shade->>App: Deliver inline Read with exact message identity
    App->>SMS: Validate target and snapshot unread contact-number rows
    App->>SMS: Mark only verified rows read and seen
    SMS-->>App: Confirm updated read state
    App-->>Shade: Reconcile all affected alert entries
```

---

<sub>Made with ❤️ Hamid</sub>
