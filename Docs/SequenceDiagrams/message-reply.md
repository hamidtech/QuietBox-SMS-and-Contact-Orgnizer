# Reply to one message

[User story](../UserStories/message-reply.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor Owner
    participant Chat as QuietBox conversation
    participant SMS as Android SMS
    participant Receiver as Receiving SMS app
    Owner->>Chat: Swipe a message or choose Reply on long press
    opt Horizontal swipe
        Chat-->>Owner: Move the message row and return it to rest
    end
    Chat->>Owner: Show short quote in composer
    Owner->>Chat: Send reply
    Chat->>SMS: Submit one SMS with first-line quote
    SMS->>Receiver: Deliver text and quote
    opt QuietBox Inbox displays valid reply
        Receiver->>Receiver: Show reply arrow and actual answer in preview
    end
    alt QuietBox finds a unique matching earlier excerpt
        Receiver->>Receiver: Open and highlight the original on tap
    else No unique match or another SMS app
        Receiver->>Receiver: Keep the readable quote
    end
```

QuietBox checks earlier messages for the same endpoint. Tapping a linked card can clear current chat filters to reach the original.

---

<sub>Made with ❤️ Hamid</sub>
