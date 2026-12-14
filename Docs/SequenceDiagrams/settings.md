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

## App Lock prototype

```mermaid
sequenceDiagram
    actor Owner
    participant App as QuietBox
    participant Gate as App Lock
    Owner->>App: Set PIN
    App-->>Owner: Show recovery code
    Owner->>App: Enable App Lock
    alt Manual lock
        Owner->>Gate: Lock from top bar
    else Return after background delay
        App->>Gate: Require authentication
    end
    Owner->>Gate: Enter PIN or use configured biometrics
    alt Authentication succeeds
        Gate-->>App: Unlock app UI
    else Failed or canceled
        Gate-->>Owner: Keep UI locked and show recovery entry
    end
```

The diagram describes the approved prototype behavior. See the [Private Inbox sequence](private-inbox.md) for the independent authentication gate.

---

<sub>Made with ❤️ Hamid</sub>
