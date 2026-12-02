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
    User->>UI: Skip or get started
    UI->>Store: Record completion
    UI->>App: Continue to SMS access
```

The diagram follows the main path. Welcome art is bundled and renders a matching static illustration when the composition is unavailable or animations are disabled. The user story records alternative flows and access recovery.

---

<sub>Made with ❤️ Hamid</sub>
