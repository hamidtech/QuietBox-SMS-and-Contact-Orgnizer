# Settings and privacy

[User story](../UserStories/settings.md) · **Lifecycle** Implemented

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

## Settings discovery

```mermaid
sequenceDiagram
    actor Owner
    participant Settings as QuietBox Settings
    participant Destination as Matching destination
    Owner->>Settings: Browse groups or search for a setting
    Settings-->>Owner: Show labeled destinations with icons
    Owner->>Settings: Choose a destination
    Settings->>Destination: Open the selected section
```

## Record a QA result

```mermaid
sequenceDiagram
    actor Tester
    participant Settings as QuietBox Settings
    participant Checklist as QA checklist
    Tester->>Settings: Open QA checklist
    Settings->>Checklist: Show selectable profiles
    Tester->>Checklist: Select device profile
    Tester->>Checklist: Record an observed outcome
    Checklist-->>Tester: Show result for this profile
```

---

<sub>Made with ❤️ Hamid</sub>
