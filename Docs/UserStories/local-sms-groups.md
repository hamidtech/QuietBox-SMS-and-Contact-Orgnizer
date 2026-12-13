# Local SMS groups

**Feature ID** `local-sms-groups` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/local-sms-groups.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Select several recipients and review their sends together. |
| Preconditions | SMS sending is available; at least two exact endpoints are selected for a group. |
| Trigger | Select recipients in New message and choose a group view for the batch. |

## Main flow

1. Find recipients through the Android phone-number picker, permitted contacts, recent SMS endpoints or entered numbers.
2. Select the exact destination for each recipient and review the distinct endpoints.
3. Submit the message as individual SMS operations.
4. If local history is selected, show the batch with a provider-backed status for each endpoint: Queued, Sent, Delivered, Not sent or Unavailable.

## Alternative flows

Send a single SMS, or choose separate conversations instead of viewing the batch in a local group. Replies continue in each sender’s individual conversation. Open existing groups from **Settings → Conversations → Local SMS groups** when SMS access is active.

## Failure scenarios

A send to one endpoint may fail independently of others. Preserve successful SMS records. The composer keeps known failures to queue in the draft with the original text and removes submitted endpoints. Review the recipient’s own conversation whenever Android has a send record.

## Acceptance criteria

1. Each selected endpoint receives an independent SMS.
2. A partially failed batch leaves clear recipient-level status.
3. The local group keeps separate Android SMS records on this device. A recipient sees an individual SMS and replies privately. The batch history can open an individual SMS thread, where the go-to-newest action and chat metadata are available.

## Related components and tests

- **Components** New message recipient selection, local batch view, DeviceSms and Android SMS Provider.
- **Test targets** Two numbers on one contact, recent suggestions, permission denial, and one failed recipient with another successful recipient. See [acceptance scenarios](../QA/Preview-Acceptance.md).

[Per-recipient send outcomes and retry scope](../UX/QuietBox-UI-Audit-Follow-up.md#android-and-sms-benchmark-follow-up).

---

<sub>Made with ❤️ Hamid</sub>
