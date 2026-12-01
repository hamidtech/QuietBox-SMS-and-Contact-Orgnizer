# Notification reply, delete and spam review

**Feature ID** `notification-actions` · **Lifecycle** Follow-up preview · [Sequence diagram](../SequenceDiagrams/notification-actions.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Act on the intended message directly from the shade. |
| Preconditions | An eligible notification has an identifiable target and role granted. |
| Trigger | Tap Reply, Delete or Spam Candidate. |

## Main flow

1. Resolve latest provided message and timestamp.
2. Send RemoteInput to exact address or stage Delete.
3. Open review for Spam Candidate.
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

## Approved follow-up

The approved Mark as read action targets the displayed message precisely and updates read state for the corresponding conversation views.

---

<sub>Made with ❤️ Hamid</sub>
