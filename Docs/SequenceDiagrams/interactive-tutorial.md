# Interactive Tutorial

[User story](../UserStories/interactive-tutorial.md) · **Lifecycle** Sandbox implemented; [full scenario and device acceptance pending](../Product/QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p)

```mermaid
sequenceDiagram
    actor User
    participant Host as QuietBox UI
    participant Tour as Synthetic practice
    User->>Host: Accept invitation or replay
    Host->>Tour: Load bundled demonstration state
    Tour-->>User: Present practice Inbox, Contacts and lessons
    User->>Tour: Explore a sample or choose a lesson
    Tour-->>User: Show the simulated result
    User->>Tour: Reset examples or exit
    Tour-->>Host: Return on exit
```

The diagram follows the sandbox path. Practice actions are kept in local session state. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
