# Iranian operator allocation and sender type

**Feature ID** `operator-identification` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/operator-identification.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Recognize a number's original allocation while seeing its exact identity. |
| Preconditions | Conversation includes an Iranian address or sender label. |
| Trigger | Open a conversation or Message Details. |

## Main flow

1. Normalize local, +98 or 0098 form.
2. Determine sender type and allocated prefix if listed.
3. Read **Message metadata** from chat settings. For a message with an SMS endpoint, use **Operator name** by default or the selected **Phone number**.

## Alternative flows

Unknown or unsupported allocations display the original number. Sender details and number choices still show the exact address when needed.

## Failure scenarios

Ported numbers may have a different current carrier; non-mobile type alone does not signify fraud.

## Acceptance criteria

1. Persian and Arabic digits normalize.
2. Unknown types remain honest.
3. Multi-number contacts retain precise selectable endpoints. The metadata is based on the SMS address. For an incoming SMS this is the sender, and for an outgoing SMS this is the recipient. The device’s sending SIM is independent.
4. Changing the display setting keeps the actual stored number, message time and delivery status intact.

## Related components and tests

- **Components** DeviceSms, Iranian operator prefix registry, SmsComposer.
- **Tests and scenarios** Registry unit tests for digits and prefixes; physical display and number portability samples. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
