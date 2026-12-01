# Iranian operator allocation and sender type

[User story](../UserStories/operator-identification.md) · **Lifecycle** Follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant SMS as DeviceSms
    participant Registry as Operator prefix registry
    User->>UI: Open thread or address details
    UI->>SMS: Normalize actual endpoint
    SMS->>Registry: Resolve a known allocation
    Registry->>UI: Display label and exact address
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
