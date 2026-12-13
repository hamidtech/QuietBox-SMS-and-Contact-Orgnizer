# First launch and Welcome

[User story](../UserStories/first-launch.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Welcome carousel
    participant Store as Onboarding state
    participant App as MainActivity
    User->>App: Launch
    App->>Store: Read saved or upgrade state
    App->>UI: Show Welcome if first launch
    UI-->>User: Introduce sender categories and Spam candidate review
    UI-->>User: Preview category shortcuts and Smart Views
    UI-->>User: Explain local handling, SMS access and practice
    opt Try practice
        User->>UI: Open and exit the offline sandbox
    end
    User->>UI: Skip or get started
    UI->>Store: Record completion
    UI->>App: Continue to SMS access
```

The diagram follows the main path. Welcome shows bundled imagery or category chips, depending on the page. Bundled motion illustrations have matching static fallbacks. The user story records alternative flows and access recovery.

---

<sub>Made with ❤️ Hamid</sub>
