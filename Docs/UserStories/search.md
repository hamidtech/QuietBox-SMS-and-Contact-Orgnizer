# Inbox and chat search

**Feature ID** `search` · **Lifecycle** Baseline plus follow-up preview · [Sequence diagram](../SequenceDiagrams/search.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Find messages without cluttering my inbox. |
| Preconditions | Inbox or conversation has loaded. |
| Trigger | Open search and choose a matching mode. |

## Main flow

1. Enter query.
2. Evaluate Contains, Exact, All words or Regex.
3. Filter results within the active scope.

## Alternative flows

Close search; change match mode; clear query.

## Failure scenarios

Invalid expressions get an error rather than disappearing; no-match differs from initial loading.

## Acceptance criteria

1. Multiple match modes work.
2. User can close search and restore normal Inbox.
3. Keyboard and accessibility focus follow controls.

## Related components and tests

- **Components** ConversationsScreen, SmsComposer, MessageSearch, ConversationIndex.
- **Tests and scenarios** Unit matcher and runtime invalid-regex checks; emulator category/search navigation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved layout aligns the field and action controls in Inbox and conversation search and adds a Settings search entry. Search results in Settings identify and open the relevant section.

---

<sub>Made with ❤️ Hamid</sub>
