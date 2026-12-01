# Reply to one message

[User story](../UserStories/message-reply.md) · **Lifecycle** New in 2.7.0 preview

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
    alt QuietBox finds a unique matching earlier excerpt
        Receiver->>Receiver: Enable opening the original
    else No unique match or another SMS app
        Receiver->>Receiver: Keep the readable quote
    end
```

QuietBox checks earlier messages for the same endpoint. A quote links to the matching original when it is visible in the current view.

---

<sub>Made with ❤️ Hamid</sub>
