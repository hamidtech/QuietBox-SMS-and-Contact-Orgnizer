# Spam detection and alert suppression

[User story](../UserStories/spam-detection.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant Receiver as SmsIncomingReceiver
    participant Repo as QuietBoxRepository
    participant Engine as FilterEngine and PersianSpamModel
    participant Provider as SMS Provider
    Receiver->>Repo: Classify message by saved ID
    Repo->>Engine: Evaluate explicit rules and advisory score
    Engine->>Repo: Return disposition and separate alert priority
    alt Explicit Block or Spam wins
        Repo->>Provider: Retain the SMS and apply confirmed read policy
    else Eligible normal message
        Repo->>Receiver: Notify according to alert policy
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
