# Scheduled SMS

[User story](../UserStories/scheduled-sms.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Schedule dialog
    participant VM as QuietBoxViewModel
    participant Schedule as ScheduledSms worker
    participant Send as DeviceSms
    User->>UI: Set date and time
    UI->>VM: Confirm recipient, body and SIM
    VM->>Schedule: Persist and enqueue work
    Schedule->>Send: Submit at eligible time
    Send->>UI: Refresh message state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
