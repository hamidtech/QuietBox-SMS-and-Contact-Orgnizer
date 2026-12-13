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
2. Use RemoteInput for the exact address or choose the Delete scope for the represented alert.
3. Read marks unread messages for the verified contact across its numbers, or the exact sender when no unambiguous contact can be resolved; Spam opens review of the targeted SMS.
4. Update notification or report result.

## Alternative flows

Undo a staged action, cancel review and keep the original message, or launch the exact conversation. When quick reply requires a SIM choice, QuietBox keeps the reply as a draft and directs the user to the conversation.

## Failure scenarios

Stale or changed targets may no longer be actionable. Safeguards against repeated intents and a concurrent arrival must preserve messages outside the verified action scope.

## Acceptance criteria

1. Exact action target used. Read alone uses approved D18 contact scope; no unrelated contact or newer post-action SMS is marked read.
2. Quick reply respects SIM and capability.
3. Delete and Spam preserve their respective target scopes.
4. Read and Delete occupy the first two logical action positions across eligible notification types. Check that the contextual action and Spam still appear where Android allows them.

## Related components and tests

- **Components** SmsNotificationActionReceiver, LocalNotificationHelper, DeviceSms, PendingSmsDeletes.
- **Tests and scenarios** Notification target/duplicate tests; device shade and RemoteInput scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

The shade requests one **Read** action, including grouped notifications. It snapshots unread provider messages dated no later than the action start, resolves number membership by normalized phone and Android contact ID (never display name), updates verified provider rows and reconciles their local read state and alert entries. If contact membership is unavailable or ambiguous, the action is scoped to the triggering number. Shared secondary numbers are excluded when they also belong to another contact. Messages received after the snapshot remain unread. QuietBox supplies actions in the same logical order in single and grouped alerts: **Read** and **Delete** first, then a contextual action. **Copy code** takes the third position when eligible. Otherwise, an eligible Spam candidate gets **Spam** and a regular sender gets **Reply** when supported. Other eligible actions follow. System UI controls how many actions appear, as well as visual position and mirroring for the device language. When posted while the device is unlocked, eligible Read, Copy code and single-message Delete do not request an extra authentication prompt. QuietBox checks the current lock state at action time. Verify on physical devices that acting on one alert leaves the shade open for a second alert. Inbox retains in-app Delete and Spam review. A grouped shade deletion offers Delete latest, Delete all for the represented notification messages, and Cancel. Staged messages can be recovered in Settings → Trash. The five-minute recovery window and behavior of stale snapshots still require integrated verification.

---

<sub>Made with ❤️ Hamid</sub>
