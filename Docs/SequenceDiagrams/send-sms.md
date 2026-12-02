# Send and retry SMS

[User story](../UserStories/send-sms.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant VM as QuietBoxViewModel
    participant Send as DeviceSms and SmsManager
    participant Provider as SMS Provider
    User->>UI: Pick a phone number or enter it directly
    User->>UI: Compose a draft
    UI-->>User: Align wrapped text to the reading edge
    User->>UI: Send to current destination
    UI->>VM: Validate and submit
    VM->>Send: Insert outbox and request send
    Send->>Provider: Persist send or failure result
    Provider->>UI: Refresh thread state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
