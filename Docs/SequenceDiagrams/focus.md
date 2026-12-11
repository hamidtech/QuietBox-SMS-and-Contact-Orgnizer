# Focus and Insights

[User story](../UserStories/focus.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Focus or Insights
    participant Repo as QuietBoxRepository
    participant Engine as FilterEngine
    participant Worker as FocusCompletionWorker
    User->>UI: Start Focus
    UI->>Repo: Persist session policy
    Repo->>Worker: Schedule completion
    Repo->>Engine: Evaluate disposition and separate urgent alert eligibility
    Worker->>Repo: Record completion
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
