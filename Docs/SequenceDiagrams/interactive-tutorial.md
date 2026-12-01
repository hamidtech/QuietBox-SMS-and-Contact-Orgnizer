# Interactive Tutorial

[User story](../UserStories/interactive-tutorial.md) · **Lifecycle** Research only

```mermaid
sequenceDiagram
    actor User
    participant Host as QuietBox UI, planned
    participant Tour as Tour state, planned
    participant Store as Persistence, planned
    User->>Host: Accept invitation or replay
    Host->>Tour: Resolve visible stable anchor
    Tour->>Host: Show contextual step
    User->>Host: Skip or finish
    Host->>Store: Record tour choice
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
