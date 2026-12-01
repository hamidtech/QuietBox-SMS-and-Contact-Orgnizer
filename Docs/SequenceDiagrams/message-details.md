# Message details and delivery information

[User story](../UserStories/message-details.md) · **Lifecycle** Updated in 2.7.0 preview

```mermaid
sequenceDiagram
    actor User
    participant UI as Message Details
    participant VM as QuietBoxViewModel
    participant Provider as SMS Provider
    participant Receipt as SmsDeliveryReceiver
    User->>UI: Open selected SMS details
    UI->>VM: Read exact message data
    VM->>Provider: Read address, times and SUBSCRIPTION_ID
    Receipt->>Provider: Record verified delivery if available
    VM->>UI: Display available details
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
