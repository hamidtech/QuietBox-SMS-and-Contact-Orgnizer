# Category management

[User story](../UserStories/categories.md) · **Lifecycle** Implemented

```mermaid
sequenceDiagram
    actor User
    participant UI as Category UI
    participant VM as QuietBoxViewModel
    participant Store as UserPreferencesRepository
    participant Index as ConversationIndex
    User->>UI: Edit category or move existing messages
    UI->>VM: Submit selected scope
    alt One message selected in chat
        VM->>Store: Persist an override for the selected SMS
    else Sender scope selected
        VM->>Store: Persist selected existing or future assignments
    end
    Store->>Index: Update category projection and retain separate intent
    Index->>UI: Refresh chips and counts
```

## Select and apply a category

```mermaid
sequenceDiagram
    actor User
    participant Picker as Category picker
    participant Inbox as Conversation screen
    participant Index as Conversation index
    User->>Picker: Search or open a branch
    Picker-->>User: Show category paths and counts
    User->>Picker: Select All, Unread or a category
    Picker->>Inbox: Choose scope
    alt Same scope
        Inbox->>Inbox: Scroll to first conversation
    else New scope
        Inbox->>Index: Apply compiled criteria
        Index-->>Inbox: Return matches with latest eligible previews
    end
```

## Browse through Category Explorer

```mermaid
sequenceDiagram
    actor User
    participant Explorer as Category Explorer
    participant Inbox as Category Inbox
    User->>Explorer: Open sparkle, browse to category
    Explorer->>Inbox: Open fresh read and unread scope
    alt Back
        User->>Inbox: Use toolbar or Android Back
        Inbox->>Explorer: Restore previous parent
    else All messages
        User->>Inbox: Select All messages
        Inbox-->>User: Show main Inbox with All selected
    end
```

## Save and reopen a Smart View

```mermaid
sequenceDiagram
    actor User
    participant Inbox as Inbox filters
    participant Store as User preferences
    participant Index as Conversation index
    User->>Inbox: Preview composed filter
    Inbox->>Index: Evaluate matching conversations
    User->>Inbox: Save as Smart View
    Inbox->>Store: Persist definition with stable ID
    User->>Inbox: Open saved view
    Inbox->>Store: Read the filter definition
    Inbox->>Index: Evaluate with current conversations
```

The diagram follows the main path. The user story records alternative flows, platform constraints and failure behavior.

---

<sub>Made with ❤️ Hamid</sub>
