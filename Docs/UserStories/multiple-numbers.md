# Multiple contact numbers

**Feature ID** `multiple-numbers` · **Lifecycle** Baseline plus follow-up preview · [Sequence diagram](../SequenceDiagrams/multiple-numbers.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Choose a saved contact's exact endpoint and reply to it. |
| Preconditions | Contact has more than one visible phone number. |
| Trigger | Change selected address in a conversation. |

## Main flow

1. Present each exact endpoint independently.
2. Normalize and evaluate reply eligibility for the selected number.
3. Load only that destination's draft.

## Alternative flows

Reveal duplicate carrier labels with their underlying number; dial or compose from the contact screen.

## Failure scenarios

A short code or sender ID may not accept replies; number switch must not carry draft or pending send state.

## Acceptance criteria

1. Valid normalized mobile and landline endpoints can be selected as appropriate.
2. Send never targets prior selection.

## Related components and tests

- **Components** SmsComposer, QuietBoxViewModel, DeviceSms, ContactRepository.
- **Tests and scenarios** Recipient regression and two-number draft tests; physical delivery pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved header pairs the avatar with the saved name, followed by the original operator when it is known. Unsaved numbers remain number-only titles. The picker can show an operator-only label when it identifies exactly one endpoint for that contact. Repeated and unknown operators need the underlying phone number.

---

<sub>Made with ❤️ Hamid</sub>
