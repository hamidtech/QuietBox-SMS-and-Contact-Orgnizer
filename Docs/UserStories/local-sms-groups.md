# Local SMS groups

**Feature ID** `local-sms-groups` · **Lifecycle** Approved follow-up; verification pending · [Sequence diagram](../SequenceDiagrams/local-sms-groups.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Select several recipients and review their sends together. |
| Preconditions | SMS sending is available; at least two exact endpoints are selected for a group. |
| Trigger | Select recipients in New message and choose a group view for the batch. |

## Main flow

1. Find recipients through permitted contacts, recent SMS endpoints or entered numbers.
2. Select the exact destination for each recipient and review the distinct endpoints.
3. Submit the message as individual SMS operations.
4. Show the batch and per-recipient outcomes in a local group view.

## Alternative flows

Send a single SMS, or choose separate conversations instead of viewing the batch in a local group. Replies continue in each sender’s individual conversation.

## Failure scenarios

A send to one endpoint may fail independently of others. The batch displays individual outcomes and preserves successful SMS records.

## Acceptance criteria

1. Each selected endpoint receives an independent SMS.
2. A partially failed batch leaves clear recipient-level status.
3. The local group does not imply a carrier group or shared participant list.

## Related components and tests

- **Components** New message recipient selection, local batch view, DeviceSms and Android SMS Provider.
- **Test targets** Two numbers on one contact, recent suggestions, permission denial, and one failed recipient with another successful recipient. See [preview acceptance](../QA/Preview-Acceptance.md).

---

<sub>Made with ❤️ Hamid</sub>
