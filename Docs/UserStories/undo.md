# Undo and recovery

**Feature ID** `undo` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/undo.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Undo a destructive or classification action for the correct scope. |
| Preconditions | A recent reversible operation exists. |
| Trigger | Tap Undo within the relevant window. |

## Main flow

1. Resolve operation record and exact SMS.
2. Reverse its staged deletion or classification and its own rule.
3. Refresh Android message and notification state.

## Alternative flows

Recover SMS deleted from the app or shade in Settings → Trash, or let work commit after the deadline.

## Failure scenarios

Expired or duplicated Undo must preserve unrelated messages. Permanent deletion verifies the original provider row identity. If the process stops after a provider deletion, recovery can finish that row’s index reconciliation. If deletion is interrupted, a notice directs the user to check remaining messages.

## Acceptance criteria

1. App and shade deletion use the five-minute Trash window. Deleting from the shade refreshes only the affected conversation alert.
2. Spam Undo from a notification uses five seconds.
3. New messages and independent rules are untouched.

## Related components and tests

- **Components** PendingSmsDeletes, QuietBoxDao, QuietBoxViewModel, SmsNotificationActionReceiver.
- **Tests and scenarios** Host staged deletion and time boundary tests; device interruptions and later-arriving SMS. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
