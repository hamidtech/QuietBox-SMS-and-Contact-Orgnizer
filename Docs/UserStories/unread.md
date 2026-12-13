# Unread management

**Feature ID** `unread` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/unread.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | See an accurate count of unread legitimate messages. |
| Preconditions | SMS provider and local index can be observed. |
| Trigger | Open the Unread Inbox scope or mark a thread read. |

## Main flow

1. Read current provider flags.
2. Update scoped message read or unread status.
3. Reconcile counts and preview appearance.

## Alternative flows

In selection mode, **Read selected**, **Read this view** and **Read entire Inbox** request different scopes. The confirmation shows the unread-message count. The entire-Inbox option excludes archived conversations. Mark unread from long press or use notification Read with its separately approved D18 contact scope. The contextual Inbox swipe is described in the [shared-controls guide](../UX/Shared-Controls-and-Conversation-Actions.md#inbox-swipe).

## Failure scenarios

An unavailable provider or worker delay must not fabricate a read state.

## Acceptance criteria

1. Spam does not contribute to ordinary Unread.
2. Provider changes reconcile.
3. Badge, weight or count communicates unread beyond color.
4. Selecting Unread opens the scope. Selecting it again retains Unread and returns to the first conversation.
5. Bulk read updates the exact confirmed provider rows, adjusts only affected notifications and reports a partial provider result.

## Related components and tests

- **Components** SmsSyncRepository, QuietBoxRepository, ConversationIndex, QuietBoxViewModel.
- **Tests and scenarios** Robolectric external change reconciliation and unread counts; Inbox smoke. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
