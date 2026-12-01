# Local SMS groups

[User story](../UserStories/local-sms-groups.md) · **Lifecycle** New in 2.7.0 preview

```mermaid
sequenceDiagram
    actor Owner
    participant Compose as New message
    participant SMS as Android SMS
    participant Group as Local group view
    Owner->>Compose: Confirm selected destinations
    loop Each exact destination
        Compose->>Compose: Checkpoint draft recipients
        Compose->>SMS: Submit individual SMS
        SMS-->>Compose: Return provider ID or queue failure
    end
    Compose->>Compose: Retain known queue failures in draft
    opt Keep a local group
        Compose->>Group: Save endpoint and SMS record ID
        Group->>SMS: Read status per endpoint
        Group-->>Owner: Show batch and status per recipient
    end
```

Carrier replies are received in individual conversations. The local view records the batch on this device.

---

<sub>Made with ❤️ Hamid</sub>
