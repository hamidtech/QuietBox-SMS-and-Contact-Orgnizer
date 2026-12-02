# Message Cleanup

[User story](../UserStories/cleanup.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant Hub as Cleanup
    participant Review as SMS review
    participant App as View model
    participant Worker as Delete worker
    User->>Hub: Choose a Cleanup task
    alt Review messages
        Hub->>Review: Open spam, model matches or all SMS
        User->>Review: Refine query or scope
        Review-->>User: Keep input and show current results
        User->>Review: Select exact messages
        Review->>App: Apply selected priority or stage deletion
        opt Stage deletion
            App->>Worker: Schedule deletion after the undo window
            App-->>Hub: Show pending deletion and Undo
        end
    else Manage future filtering
        User->>Hub: Change rule switch or select rules
        opt Delete selected rules
            Hub-->>User: Ask for confirmation
            User->>Hub: Confirm rule deletion
        end
        Hub->>App: Update only the intended rules
    end
```

Message actions apply to existing SMS. Rule changes affect later classification.

---

<sub>Made with ❤️ Hamid</sub>
