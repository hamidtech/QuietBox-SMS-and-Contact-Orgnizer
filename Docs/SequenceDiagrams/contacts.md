# Contact management

[User story](../UserStories/contacts.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Contact Cleaner
    participant VM as QuietBoxViewModel
    participant Repo as ContactRepository
    participant OS as Contacts Provider
    User->>UI: Find or select contacts
    UI->>VM: Submit confirmed scope
    VM->>Repo: Read, export or apply edit
    Repo->>OS: Perform authorized contact operation
    Repo->>UI: Return result and refresh
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
