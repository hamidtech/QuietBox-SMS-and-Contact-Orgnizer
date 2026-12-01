# Iranian operator allocation and sender type

**Feature ID** `operator-identification` · **Lifecycle** Follow-up preview · [Sequence diagram](../SequenceDiagrams/operator-identification.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Recognize a number's original allocation while seeing its exact identity. |
| Preconditions | Conversation includes an Iranian address or sender label. |
| Trigger | Open a conversation or Message Details. |

## Main flow

1. Normalize local, +98 or 0098 form.
2. Determine sender type and allocated prefix if listed.
3. Show accessible exact number and operator label.

## Alternative flows

Unknown or unsupported prefix displays appropriate type or raw number; separate duplicate operator labels by address.

## Failure scenarios

Ported numbers may have a different current carrier; non-mobile type alone does not signify fraud.

## Acceptance criteria

1. Persian and Arabic digits normalize.
2. Unknown types remain honest.
3. Multi-number contacts retain precise selectable endpoints.

## Related components and tests

- **Components** DeviceSms, Iranian operator prefix registry, SmsComposer.
- **Tests and scenarios** Registry unit tests for digits and prefixes; physical display and number portability samples. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
