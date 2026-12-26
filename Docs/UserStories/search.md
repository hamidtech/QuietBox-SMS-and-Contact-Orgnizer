# Inbox and chat search

**Feature ID** `search` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/search.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Find messages without cluttering my inbox. |
| Preconditions | The relevant message or list screen is open. |
| Trigger | Open search and choose a matching mode. |

## Main flow

1. Enter query.
2. Evaluate Contains, Exact, All words or Regex.
3. Filter results within the active scope. In Cleanup, the field reads the current input directly and the worker filters results separately.

## Alternative flows

Close search; change match mode; clear query.

## Failure scenarios

Invalid expressions show an error. In Cleanup, a filtering indicator appears while results catch up to the current query. Older matches are withheld so a batch action cannot accidentally select them.

## Acceptance criteria

1. Multiple match modes work.
2. User can close search and restore normal Inbox.
3. Keyboard and accessibility focus follow controls.

## Related components and tests

- **Components** ConversationsScreen, SmsComposer, MessageSearch, ConversationIndex.
- **Tests and scenarios** Unit matcher and runtime invalid-regex checks; emulator category/search navigation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Inbox and conversation search support a shared query field and scoped results. Cleanup uses Contains against the selected sender and message text scope. Plain-text matching normalizes Persian and Arabic spelling variants and decimal digits. Regular expressions use the original message text. Settings search results open the relevant section. See the [shared-control guide](../UX/Shared-Controls-and-Conversation-Actions.md) for search placement and the available actions.

## 3.2 acceptance (B02 / #110)

With a nonblank Inbox search, exact normalized contact identity comes first, then partial identity matches, and then matching message text. Ties use newest SMS and stable identity. Pins and the ordinary Inbox sort do not override search relevance. Clearing the query restores the ordinary sort and pin behavior. Test exact name and number, a pinned unrelated message match, partial contact name, Persian digits and spelling, and the selected match mode. Device acceptance is pending.

---

<sub>Made with ❤️ Hamid</sub>
