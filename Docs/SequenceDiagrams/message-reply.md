# Reply to one message

[User story](../UserStories/message-reply.md) · **Lifecycle** Approved follow-up; verification pending

```mermaid
sequenceDiagram
    actor Owner
    participant Chat as QuietBox conversation
    participant SMS as Android SMS
    participant Receiver as Receiving SMS app
    Owner->>Chat: Reply to this message
    Chat->>Owner: Show short quote in composer
    Owner->>Chat: Send reply
    Chat->>SMS: Submit one SMS with quote
    SMS->>Receiver: Deliver text and quote
    alt QuietBox finds one unambiguous original
        Receiver->>Receiver: Enable opening the original
    else No unique match or another SMS app
        Receiver->>Receiver: Keep the readable quote
    end
```

This diagram describes the approved interaction and interoperability requirement.

---

<sub>Made with ❤️ Hamid</sub>
