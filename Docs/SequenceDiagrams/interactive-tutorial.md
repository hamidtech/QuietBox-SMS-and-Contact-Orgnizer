# Interactive Tutorial

[User story](../UserStories/interactive-tutorial.md) · **Lifecycle** Approved, implementation pending

```mermaid
sequenceDiagram
    actor User
    participant Host as QuietBox UI, planned
    participant Tour as Synthetic practice, planned
    participant Store as Persistence, planned
    User->>Host: Accept invitation or replay
    Host->>Tour: Load bundled demonstration state
    Tour-->>Host: Show the next step or accessible description
    User->>Tour: Practice a task with synthetic data
    User->>Host: Skip or finish
    Host->>Store: Record tour choice
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
