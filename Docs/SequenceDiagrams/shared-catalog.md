# Shared filter catalog

[User story](../UserStories/shared-catalog.md) · **Lifecycle** Implemented in baseline

```mermaid
sequenceDiagram
    actor User
    participant UI as Filter updates
    participant Catalog as FilterCatalog
    participant Remote as GitHub
    participant Repo as QuietBoxRepository
    User->>UI: Check catalog
    UI->>Catalog: Request metadata
    Catalog->>Remote: Fetch public JSON
    Catalog->>UI: Show verified changes
    UI->>Repo: Apply chosen updates
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
