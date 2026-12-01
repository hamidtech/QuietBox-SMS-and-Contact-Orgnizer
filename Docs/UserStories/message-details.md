# Message details and delivery information

**Feature ID** `message-details` · **Lifecycle** Follow-up preview · [Sequence diagram](../SequenceDiagrams/message-details.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Inspect exact sender or recipient, time, SIM and verified send or delivery result. |
| Preconditions | An incoming or outgoing SMS is selected. |
| Trigger | Long-press and open Message Details. |

## Main flow

1. Show direction, exact address and available timestamps.
2. Display sender type for incoming.
3. Display subscription and verified status for outgoing.

## Alternative flows

Use conversation context when contact details are absent; close the sheet and continue chat.

## Failure scenarios

Unavailable fields have no invented value; no standard SMS read receipt is implied.

## Acceptance criteria

1. Sent and Delivered are distinct.
2. Only available timestamps are displayed.
3. Receipt and SIM information degrade safely.

## Related components and tests

- **Components** SmsComposer, DeviceSmsMessage, DeviceSms, SmsDeliveryReceiver.
- **Tests and scenarios** Status parser and details presentation tests; real carrier delivery validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved wording should mark sender type as estimated. It describes the format or known classification of the endpoint and does not establish sender identity, trustworthiness or spam status.

---

<sub>Made with ❤️ Hamid</sub>
