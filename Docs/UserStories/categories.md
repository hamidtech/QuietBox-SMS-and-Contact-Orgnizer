# Category management

**Feature ID** `categories` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/categories.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Group related messages and decide whether movement applies to future SMS. |
| Preconditions | Category settings or an eligible thread selection is available. |
| Trigger | Create/edit category or move selection. |

## Automatic grouping

After Android grants SMS access, Inbox uses the bundled directory to group supported bank, operator, store, service and other known senders. The default category matching uses sender identifiers and prefixes. The categories page in Welcome previews examples. [Welcome and onboarding](../UX/Onboarding.md)

## Main flow

1. Choose category name, color and rules.
2. To categorize an individual SMS, open **Message category** from the message menu and choose a category for that message.
3. To categorize a sender, choose existing messages, future messages or both. Persist the future rule only after an explicit selection.

## Alternative flows

Restore default categories; preview catalog updates; remove local category.

## Failure scenarios

Invalid or missing category cannot break All; cleanup and protected spam remain individually reachable.

## Acceptance criteria

1. One-time movement leaves future classification unchanged.
2. Sender rule applies to later items.
3. Existing personal edits survive preserve mode.
4. The advanced intent filter narrows results by message purpose, independently of sender identity and category membership. Verify that a single-message assignment leaves sibling messages and the future sender rule unchanged.

## Sender identity and message intent

Sender identity comes from sender or organization evidence. Message intent can come from the external taxonomy or from local signals for verification, transactions, promotions and services. A category assignment and an inferred intent are separate values. Verify that mixed-purpose messages from one sender keep distinct intents, and that text-derived intent does not establish a trusted sender.

## Category Experience acceptance

| Phase | User story | Acceptance criteria |
| --- | --- | --- |
| Inbox navigation | Find the current category and still see my conversations. | Keep a visible current category, a bounded set of shortcuts and direct access to Spam and Archived. Retapping the active category goes to the newest conversations. |
| Picker and Explorer | Find a nested category without opening every ancestor. | Search across all levels, browse a five-level fixture and keep navigation when returning. Use the shared picker to move a conversation. |
| Hierarchy | Keep messages and rules connected when labels or nesting change. | Preserve IDs and old assignments, count unique matches at every depth and fall back safely if the external snapshot is invalid. |
| Personalization | Show only the detail I need in everyday use. | Persist Compact, Balanced and Detailed presets and independent branch choices. Hide, pin and reorder categories without affecting messages or alerts. |
| Filters | Narrow a category to unread conversations from unknown contacts. | Independent criteria compose, clear individually and retain state on return from chat. Results and counts agree with the active search scope. |
| Smart Views | Reopen a useful combination of filters at any time. | Save, preview, edit, duplicate, pin, reorder and delete its definition. Keep SMS and rules when the definition is removed. |
| Notifications | Set an alert policy once and override the branches that need it. | Resolve per-field inheritance, preserve Android controls and deliver at most one logical SMS alert. |

Review the [navigation and interaction guide](../UX/Category-Experience.md) and [acceptance matrix](../QA/Category-Experience.md) for test scope. Welcome continues to show automatic grouping examples. The picker and Explorer belong to Inbox after access setup. Choosing a category from Explorer opens a fresh category Inbox with read and unread eligible conversations. Back resumes the same Explorer branch. All messages returns to the main Inbox. See the [category Inbox decision](../UX/Category-Inbox-Decision.md) for the relationship to Smart Views and Spam.

## Related components and tests

- **Components** CategorySettings, UserPreferencesRepository, ConversationIndex, FilterCatalog.
- **Tests and scenarios** Robolectric one-time and future category regression; emulator bank category. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
