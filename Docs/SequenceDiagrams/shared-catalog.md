# Shared filter catalog

[User story](../UserStories/shared-catalog.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Filter updates
    participant Catalog as FilterCatalog
    participant Remote as GitHub
    participant Repo as QuietBoxRepository
    User->>UI: Refresh from GitHub
    UI->>Catalog: Download and validate
    Catalog->>Remote: Fetch public JSON
    Catalog-->>UI: Show validated packages
    User->>UI: Choose packages and apply options
    UI->>Repo: Apply chosen updates
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

## Continue a filter update in the background

```mermaid
sequenceDiagram
    actor Owner
    participant UI as Filter updates
    participant Job as WorkManager
    participant Repo as Catalog repository
    participant Room as Message index
    Owner->>UI: Apply the catalog
    UI->>Job: Enqueue selected options
    Owner->>UI: Leave the page
    Job->>Repo: Install rules and settings
    opt Installation succeeds and reclassification is enabled
        Repo->>Repo: Evaluate eligible SMS
        Repo->>Room: Commit matching rows in one transaction
        Room-->>Repo: Return result
    end
    Job-->>UI: Report outcome
```

Room checks the row identity and stored classification before applying each result. It skips removed, trashed and reclassified messages. If the optional transaction fails, its message changes roll back and the installed catalog remains active.

---

<sub>Made with ❤️ Hamid</sub>
