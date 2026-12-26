# Private Inbox

[User story](../UserStories/private-inbox.md) · **Lifecycle** Approved prototype, verification pending

```mermaid
sequenceDiagram
    actor Owner
    participant Entry as Inbox header or Settings
    participant Gate as Private Inbox authentication
    participant Private as Private Inbox
    Owner->>Entry: Request access
    Entry->>Gate: Start fresh authentication
    alt Authentication succeeds
        Gate->>Private: Open private view or management
        opt Restore selected contact in management
            Owner->>Private: Restore entire contact
            Private-->>Owner: Show restored contact in ordinary Inbox
        end
    else Failed or canceled
        Gate-->>Owner: Keep private details hidden
    end
```

Moving a contact from the long-press menu associates its numbers with Private Inbox. The ordinary widget favorite picker and the visible pending-deletion lists also filter those identities; the internal pending queue is not modified by the display filter. Subsequent incoming SMS are stored in the Android SMS Provider as usual and follow the Private Inbox visibility and alert policy in QuietBox.

---

<sub>Made with ❤️ Hamid</sub>
