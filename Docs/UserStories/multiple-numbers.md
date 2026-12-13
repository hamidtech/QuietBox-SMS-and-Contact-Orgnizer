# Multiple contact numbers

**Feature ID** `multiple-numbers` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/multiple-numbers.md)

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

Reveal duplicate carrier labels with their underlying number. Dial or compose from the contact screen. New message can also launch Android’s phone-number picker and add the returned number to the explicit recipient selection.

## Failure scenarios

A short code or sender ID may not accept replies. Switching numbers preserves separate draft and send state. If Android cannot open the phone-number picker or does not return a usable number, enter the destination manually. Cancelling the system picker leaves the existing selection intact.

## Acceptance criteria

1. Valid normalized mobile and landline endpoints can be selected as appropriate.
2. Send never targets prior selection.

## Related components and tests

- **Components** SmsComposer, QuietBoxViewModel, DeviceSms, ContactRepository.
- **Tests and scenarios** Recipient regression and two-number draft tests; physical delivery pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

The header pairs the avatar with the saved name, followed by the original operator when it is known. Unsaved numbers remain number-only titles. The picker can show an operator-only label when it identifies exactly one endpoint for that contact. Repeated and unknown operators need the underlying phone number.


## Chat header

Tap the chat title for Copy, Category and eligible Spam review. Long-press copies a verified single number. A contact with more than one number opens a floating chooser anchored to the header. Tap a number to copy it. Use Call to open the dialer, SMS to open the exact thread, or Contacts to view the linked device contact. Unavailable actions are disabled. The More sheet lists exact numbers, opens Android Contacts for edits and places conversation and sender alert settings behind separate actions. Category changes apply to the displayed sender and the chosen existing or future scope. Spam opens review for the latest incoming SMS from that exact sender.

[Recipient row selection and exact endpoints](../UX/QuietBox-UI-Audit-Follow-up.md#android-and-sms-benchmark-follow-up).

---

<sub>Made with ❤️ Hamid</sub>
