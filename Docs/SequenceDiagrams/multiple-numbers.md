# Multiple contact numbers

[User story](../UserStories/multiple-numbers.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant VM as QuietBoxViewModel
    participant Validate as DeviceSms
    participant Store as UserPreferencesRepository
    alt Tap chat title
        User->>UI: Open horizontal floating quick actions
        UI-->>User: Show eligible actions without layout reflow
    else Hold chat title
        User->>UI: Copy single number or open floating chooser
    end
    User->>UI: Select exact contact number
    UI->>VM: Switch endpoint
    VM->>Validate: Normalize and check selected address
    VM->>Store: Load destination draft
    VM->>UI: Present reply state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.


From a chat, Copy resolves a single verified number or opens the floating chooser. Each listed number supports Copy, Call, SMS and Android Contacts when applicable. Category targets only the current sender and waits for a scope. Spam opens review for the exact latest incoming row. More presents phone and alert actions. Copy uses the private clipboard path.

---

<sub>Made with ❤️ Hamid</sub>
