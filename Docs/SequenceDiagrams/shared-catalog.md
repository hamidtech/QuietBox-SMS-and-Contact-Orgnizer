# Shared filter catalog

[User story](../UserStories/shared-catalog.md) · **Lifecycle** Updated in 2.7.0 preview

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

## Continue a filter update in the background

```mermaid
sequenceDiagram
    actor Owner
    participant UI as Filter updates
    participant Job as WorkManager
    participant Data as Catalog data
    Owner->>UI: Accept the update
    UI->>Job: Persist and enqueue accepted work
    Owner->>UI: Leave the page
    Job->>Data: Continue the accepted update
    alt Work succeeds
        Job-->>Owner: Report completed refresh or apply
    else Work fails
        Job-->>Owner: Show failure reason
    end
    Job-->>UI: Store outcome for the result dialog
    Owner->>UI: Acknowledge with OK
```

---

<sub>Made with ❤️ Hamid</sub>
