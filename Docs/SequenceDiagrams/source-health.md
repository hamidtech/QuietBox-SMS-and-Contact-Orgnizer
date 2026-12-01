# Source Health Dashboard

[User story](../UserStories/source-health.md) · **Lifecycle** Baseline plus follow-up preview

```mermaid
sequenceDiagram
    actor User
    participant UI as Contact Cleaner
    participant VM as QuietBoxViewModel
    participant Repo as ContactRepository
    participant OS as Contacts Provider
    User->>UI: Open, expand or filter source health
    UI->>VM: Read summary state
    VM->>Repo: Compose contact sources and issues
    Repo->>OS: Read available accounts
    VM->>UI: Render compact or expanded state
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
