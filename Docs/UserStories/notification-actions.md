# Notification reply, delete, mark as read and spam review

**Feature ID** `notification-actions` · **Lifecycle** Updated in 2.7.0 preview · [Sequence diagram](../SequenceDiagrams/notification-actions.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Act on the intended message directly from the shade. |
| Preconditions | An eligible notification has an identifiable target and role granted. |
| Trigger | Tap Reply, Delete, Mark as read or Spam candidate when available. |

## Main flow

1. Resolve latest provided message and timestamp.
2. Send RemoteInput to exact address or stage Delete.
3. Mark just the targeted SMS as read or open review for Spam candidate.
4. Update notification or report result.

## Alternative flows

Undo staged action; cancel review and keep original; launch the correct conversation.

## Failure scenarios

Dismiss stale actions when target no longer exists; guard repeated intents; preserve a newer arriving message.

## Acceptance criteria

1. Exact target used.
2. Quick reply respects SIM and capability.
3. Delete/spam actions do not silently widen scope.

## Related components and tests

- **Components** SmsNotificationActionReceiver, LocalNotificationHelper, DeviceSms, PendingSmsDeletes.
- **Tests and scenarios** Notification target/duplicate tests; device shade and RemoteInput scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## 2.7.0 preview

The shade labels the read action **Read latest** when it contains multiple messages. The action affects only that latest SMS and refreshes the remaining alert entries. Android may show only three actions. When Reply or Copy code, Delete and Mark as read occupy those slots, use **Spam candidate** from the Inbox conversation’s long-press menu for an eligible sender.

---

<sub>Made with ❤️ Hamid</sub>
