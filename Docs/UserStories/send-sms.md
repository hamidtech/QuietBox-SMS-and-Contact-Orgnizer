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
2. Validate the exact destination and any selected SIM. The optional 3, 5 or 10 second send delay gives the user time to cancel and keep the draft. It defaults to off.
3. Write the outbox row and submit through Android SmsManager.
4. Match per-part send callbacks and delivery evidence to the exact Outbox row and its creation time. Record successful and failed parts separately so a late callback can be associated with the correct attempt. The composer shows Unknown for an Outbox row after the current 120-second threshold without a terminal send result.

## Alternative flows

Schedule for later, select an available SIM, or explicitly confirm a retry of a Failed or Unknown message. The earlier attempt stays in history. A retry sends the full text and may duplicate segments that reached the recipient. Share contacts or location links through the [composer attachment panel](../UX/Shared-Controls-and-Conversation-Actions.md#composer-attachments).

## Failure scenarios

An unsupported endpoint disables reply. When a specified SIM cannot be verified as active, the send stops so the user can choose a line. A failed component prevents an all-parts Sent result. If the platform call may already have handed off the SMS, the attempt waits for evidence rather than immediately being declared Failed. Delivery evidence can remain unavailable. Carrier behavior and process-death recovery require separate verification.

## Acceptance criteria

1. Send uses the exact current address.
2. Only all successful send callbacks permit Sent. Missing evidence leads to Unknown. QuietBox asks before resending.
3. A delivery report is separate from Sent and supplies no evidence that the recipient opened the message.
4. Long Persian lines wrap from the right edge. Reopening the thread restores the draft, and caret navigation can return to its beginning.

## Related components and tests

- **Components** SmsComposer, QuietBoxViewModel, DeviceSms, SmsSendResultReceiver, SmsDeliveryReceiver.
- **Tests and scenarios** Robolectric multipart result; emulator compose; physical carrier and dual-SIM validation pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Open New message from the Inbox plus button. Add a destination with the Android phone-number picker, permitted contacts, a recent SMS suggestion or direct entry. Users may select one endpoint, send separate copies into individual conversations, or view the individual sends together in a local group. See the [local SMS group story](local-sms-groups.md).

The **Quick Message** launcher widget accepts a manual number or an exact number from a device favorite. A private label keeps the destination name off the widget. Opening a favorite-backed widget revalidates the saved number and favorite membership. If contacts access or membership changes, QuietBox opens setup for reselection. A valid widget opens the conversation with the composer focused and preserves its draft. The user must explicitly send. Launcher sizing, RTL, privacy and favorite-change verification remain pending.

In composer attachments, **Choose on map** explains that the viewed area is requested from OpenStreetMap before opening the online map. Continue opens the picker and the chosen coordinates can be inserted as an SMS link. Cancel keeps the draft intact. **Current location** uses the Android location flow separately. [Network behavior](../Architecture/Internet-Access.md)

[Uncertain submission and carrier follow-up](../UX/QuietBox-UI-Audit-Follow-up.md#android-and-sms-benchmark-follow-up).

---

<sub>Made with ❤️ Hamid</sub>
