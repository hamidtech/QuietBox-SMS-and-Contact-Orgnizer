# Application update

[User story](../UserStories/app-update.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as About
    participant Repo as GitHub Releases
    participant OS as Android
    User->>UI: Choose the update action
    alt GitHub build
        UI->>Repo: Read latest release metadata
        Repo-->>UI: Release data or error
        alt Newer stable release
            UI->>OS: Open its official release page
        else No newer stable release
            UI-->>User: Show update status
        else Request or metadata failure
            UI-->>User: Show a retryable error
        end
    else Play-configured build
        UI->>OS: Open the Play listing
    end
```

Any download and installation occurs after the handoff through the user’s chosen browser and Android.

---

<sub>Made with ❤️ Hamid</sub>
