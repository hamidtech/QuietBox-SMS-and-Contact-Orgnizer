# Draft management

[User story](../UserStories/drafts.md) · **Lifecycle** Updated in 2.7.0 preview

```mermaid
sequenceDiagram
    actor User
    participant UI as SmsComposer
    participant VM as QuietBoxViewModel
    participant Store as DataStore
    User->>UI: Edit unsent text
    UI->>VM: Pass text and active destination
    VM->>Store: Save exact destination draft
    User->>UI: Reopen conversation
    VM->>Store: Read draft for selected address
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
