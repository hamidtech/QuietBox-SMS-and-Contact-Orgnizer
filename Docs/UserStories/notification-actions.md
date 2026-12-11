# Notification reply, delete, mark as read and spam review

**Feature ID** `notification-actions` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/notification-actions.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Act on the intended message directly from the shade. |
| Preconditions | An eligible notification has an identifiable target and role granted. |
| Trigger | Tap Reply, Delete, Read or Spam when available. |

## Main flow

1. Resolve latest provided message and timestamp.
2. Send RemoteInput to exact address or stage Delete.
3. Read marks unread messages for the verified contact across its numbers, or the exact sender when no unambiguous contact can be resolved; Spam opens review of the targeted SMS.
4. Update notification or report result.

## Alternative flows

Undo staged action; cancel review and keep original; launch the correct conversation.

## Failure scenarios

Dismiss stale actions when target no longer exists; guard repeated intents; preserve a newer arriving message.

## Acceptance criteria

1. Exact action target used. Read alone uses approved D18 contact scope; no unrelated contact or newer post-action SMS is marked read.
2. Quick reply respects SIM and capability.
3. Delete/spam actions do not silently widen scope.

## Related components and tests

- **Components** SmsNotificationActionReceiver, LocalNotificationHelper, DeviceSms, PendingSmsDeletes.
- **Tests and scenarios** Notification target/duplicate tests; device shade and RemoteInput scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

The shade requests one **Read** action, including grouped notifications. It snapshots unread provider messages dated no later than the action start, resolves number membership by normalized phone and Android contact ID (never display name), updates verified provider rows and reconciles their local read state and alert entries. If contact membership is unavailable or ambiguous, the action is scoped to the triggering number. Shared secondary numbers are excluded when they also belong to another contact. Messages received after the snapshot remain unread. Android may show only three actions. QuietBox requests Copy code or Reply first, then Read, then Spam when eligible, then Delete. The device can change presentation or omit an action. Inbox provides in-app Delete and Spam candidate. A shade deletion updates the affected alert and leaves the staged message in Settings → Trash for recovery.

---

<sub>Made with ❤️ Hamid</sub>
