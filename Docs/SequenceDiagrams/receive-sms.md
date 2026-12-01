# Receive SMS

[User story](../UserStories/receive-sms.md) · **Lifecycle** Baseline plus follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant OS as Android telephony
    participant Receiver as SmsIncomingReceiver
    participant Provider as SMS Provider
    participant Repo as QuietBoxRepository
    OS->>Receiver: Deliver SMS parts
    Receiver->>Provider: Insert incoming message
    Receiver->>Repo: Classify saved SMS
    Repo->>Provider: Reconcile read state where required
    Repo->>OS: Dispatch eligible notification
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
