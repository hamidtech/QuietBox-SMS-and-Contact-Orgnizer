# Scheduled SMS

[User story](../UserStories/scheduled-sms.md) · **Lifecycle** Updated in 2.7.0 preview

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

## Approved queue view
```mermaid
sequenceDiagram
    actor Owner
    participant Settings as Scheduled SMS in Settings
    participant Queue as Scheduled SMS entries
    participant Contacts as Permitted contacts
    Owner->>Settings: Open the global queue
    Settings->>Queue: Observe scheduled entries
    Settings->>Contacts: Resolve each exact endpoint
    alt Known destination
        Settings-->>Owner: Show name and smaller phone number
    else Unknown destination
        Settings-->>Owner: Show phone number
    end
```

---

<sub>Made with ❤️ Hamid</sub>
