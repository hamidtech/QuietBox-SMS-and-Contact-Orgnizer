# Interactive Tutorial

[User story](../UserStories/interactive-tutorial.md) · **Lifecycle** Pilot implemented; [sandbox expansion pending](../Product/QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p)

```mermaid
sequenceDiagram
    actor User
    participant Host as QuietBox UI
    participant Tour as Synthetic practice
    participant Store as Persistence
    User->>Host: Accept invitation or replay
    Host->>Tour: Load bundled demonstration state
    Tour-->>Host: Show the next step or accessible description
    User->>Tour: Practice a task with synthetic data
    User->>Host: Skip or finish
    Host->>Store: Record tour choice
```

The diagram follows the three-step pilot's main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
