# Spam detection and alert suppression

[User story](../UserStories/spam-detection.md) · **Lifecycle** Follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant Receiver as SmsIncomingReceiver
    participant Repo as QuietBoxRepository
    participant Engine as FilterEngine and PersianSpamModel
    participant Provider as SMS Provider
    Receiver->>Repo: Classify message by saved ID
    Repo->>Engine: Evaluate explicit rules and advisory score
    Engine->>Repo: Return confirmed or candidate result
    Repo->>Provider: Apply confirmed read policy
    Repo->>Receiver: Notify only if eligible
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
