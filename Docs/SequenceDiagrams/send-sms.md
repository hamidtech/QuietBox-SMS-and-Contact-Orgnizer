# Send and retry SMS

[User story](../UserStories/send-sms.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant VM as QuietBoxViewModel
    participant Send as DeviceSms and SmsManager
    participant Provider as SMS Provider
    User->>UI: Pick a phone number or enter it directly
    User->>UI: Compose a draft
    UI-->>User: Align wrapped text to the reading edge
    User->>UI: Send to current destination
    opt Send delay enabled
        UI-->>User: Show countdown and Cancel
    end
    UI->>VM: Validate exact destination and selected line
    VM->>Send: Submit the confirmed message
    Send->>Provider: Insert Outbox row and capture its identity
    Send->>Send: Record per-part callbacks for the attempt
    alt All successful send callbacks
        Send->>Provider: Persist Sent
    else Send reports a failure
        Send->>Provider: Persist Failed
    else No terminal result by threshold
        UI-->>User: Show Unknown and offer confirmed retry
    end
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.


## Open the Quick Message widget

```mermaid
sequenceDiagram
    actor User
    participant Launcher as Android launcher
    participant Widget as Quick Message widget
    participant Chat as QuietBox composer
    User->>Launcher: Tap configured widget
    Launcher->>Widget: Open its saved recipient
    Widget->>Widget: Verify the exact number and any favorite membership
    alt Recipient is valid
        Widget->>Chat: Open exact conversation with existing draft
    else Recipient needs review
        Widget-->>User: Open recipient setup
    end
```

---

<sub>Made with ❤️ Hamid</sub>
