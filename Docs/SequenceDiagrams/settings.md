# Settings and privacy

[User story](../UserStories/settings.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Settings
    participant VM as QuietBoxViewModel
    participant Store as UserPreferencesRepository
    User->>UI: Change preference
    UI->>VM: Submit scoped value
    VM->>Store: Persist setting
    Store->>UI: Publish updated state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
