# Send and retry SMS

**Feature ID** `send-sms` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/send-sms.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Send my message to the selected destination and know what happened. |
| Preconditions | Default role and SMS permission; valid selected endpoint; usable SIM. |
| Trigger | Tap send or retry. |

## Main flow

1. Compose a draft. The text field keeps the reading edge of wrapped Persian or English content in either interface direction.
2. Validate the actual destination.
3. Write outbox state and submit via SmsManager.
4. Apply per-part results to the message.

## Alternative flows

Schedule for later, select an available SIM, or retry a failed send. Share contacts or location links through the [composer attachment panel](../UX/Shared-Controls-and-Conversation-Actions.md#composer-attachments).

## Failure scenarios

Unsupported endpoint disables reply; a failed part can never become a successful multipart submission; delivery may remain unavailable.

## Acceptance criteria

1. Send uses the exact current address.
2. Only all successful parts permit Sent.
3. A delivery report is separate from Sent.
4. Long Persian lines wrap from the right edge. Reopening the thread restores the draft, and caret navigation can return to its beginning.

## Related components and tests

- **Components** SmsComposer, QuietBoxViewModel, DeviceSms, SmsSendResultReceiver, SmsDeliveryReceiver.
- **Tests and scenarios** Robolectric multipart result; emulator compose; physical carrier and dual-SIM validation pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Open New message from the Inbox plus button. Add a destination with the Android phone-number picker, permitted contacts, a recent SMS suggestion or direct entry. Users may select one endpoint, send separate copies into individual conversations, or view the individual sends together in a local group. See the [local SMS group story](local-sms-groups.md).

In composer attachments, **Choose on map** explains that the viewed area is requested from OpenStreetMap before opening the online map. Continue opens the picker and the chosen coordinates can be inserted as an SMS link. Cancel keeps the draft intact. **Current location** uses the Android location flow separately. [Network behavior](../Architecture/Internet-Access.md)

---

<sub>Made with ❤️ Hamid</sub>
