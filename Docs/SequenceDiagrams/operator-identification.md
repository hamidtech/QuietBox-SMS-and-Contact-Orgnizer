# Iranian operator allocation and sender type

[User story](../UserStories/operator-identification.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant SMS as DeviceSms
    participant Registry as Operator prefix registry
    participant Settings as Chat display setting
    User->>UI: Open thread or address details
    UI->>SMS: Normalize actual endpoint
    UI->>Settings: Read Message metadata preference
    alt Show operator name
        SMS->>Registry: Resolve the remote number allocation
        Registry-->>UI: Show known allocation or raw number
    else Show phone number
        SMS-->>UI: Show raw number
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
