# Default SMS app setup

[User story](../UserStories/default-sms.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsAccessGuide
    participant OS as Role chooser
    participant Provider as SMS Provider
    User->>UI: Request default SMS role
    UI->>OS: Launch system role chooser
    User->>OS: Select QuietBox
    OS->>UI: Return role result
    UI->>Provider: Read inbox if permitted
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
