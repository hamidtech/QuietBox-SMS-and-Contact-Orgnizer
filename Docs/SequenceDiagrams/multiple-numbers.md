# Multiple contact numbers

[User story](../UserStories/multiple-numbers.md) · **Lifecycle** Baseline plus follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant VM as QuietBoxViewModel
    participant Validate as DeviceSms
    participant Store as UserPreferencesRepository
    User->>UI: Select exact contact number
    UI->>VM: Switch endpoint
    VM->>Validate: Normalize and check selected address
    VM->>Store: Load destination draft
    VM->>UI: Present reply state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
