# Local SMS groups

[User story](../UserStories/local-sms-groups.md) · **Lifecycle** Approved follow-up; verification pending

```mermaid
sequenceDiagram
    actor Owner
    participant Compose as New message
    participant SMS as Android SMS
    participant Group as Local group view
    Owner->>Compose: Confirm selected destinations
    loop Each exact destination
        Compose->>SMS: Submit individual SMS
        SMS-->>Group: Report recipient send outcome
    end
    Group-->>Owner: Show batch and status per recipient
```

Carrier replies are received in individual conversations. The local view records the batch on this device.

---

<sub>Made with ❤️ Hamid</sub>
