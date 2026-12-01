# Undo and recovery

**Feature ID** `undo` · **Lifecycle** Baseline plus five-second notification preview · [Sequence diagram](../SequenceDiagrams/undo.md)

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

Allow app Trash window to continue independently; let work commit after deadline.

## Failure scenarios

Expired or duplicated Undo cannot affect any other message; process death must not produce premature deletion.

## Acceptance criteria

1. Inside app uses existing five-minute window.
2. quick notification Undo uses five seconds.
3. New messages and independent rules are untouched.

## Related components and tests

- **Components** PendingSmsDeletes, QuietBoxDao, QuietBoxViewModel, SmsNotificationActionReceiver.
- **Tests and scenarios** Host staged deletion and time boundary tests; device interruptions and later-arriving SMS. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
