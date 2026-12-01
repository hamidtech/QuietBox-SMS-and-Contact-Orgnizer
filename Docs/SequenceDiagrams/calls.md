# Calls and dialer handoff

[User story](../UserStories/calls.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as QuietBox contact UI
    participant Intent as Android dial intent
    participant OS as Android dialer
    User->>UI: Choose call action
    UI->>Intent: Pass exact known number
    Intent->>OS: Open dialer with number
    User->>OS: Confirm or cancel call
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
