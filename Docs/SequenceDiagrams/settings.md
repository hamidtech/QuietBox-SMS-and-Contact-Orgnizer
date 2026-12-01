# Settings and privacy

[User story](../UserStories/settings.md) · **Lifecycle** Updated in 2.7.0 preview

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

## Approved Settings discovery
```mermaid
sequenceDiagram
    actor Owner
    participant Settings as QuietBox Settings
    participant Destination as Matching destination
    Owner->>Settings: Search for a feature or swipe action
    Settings-->>Owner: Offer matching sections with scope
    Owner->>Settings: Open a result
    Settings->>Destination: Open the selected section
```

---

<sub>Made with ❤️ Hamid</sub>
