# Verification codes and copy

**Feature ID** `otp` · **Lifecycle** Follow-up preview · [Sequence diagram](../SequenceDiagrams/otp.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Recognize and copy a real verification code quickly. |
| Preconditions | A received SMS carries context consistent with a verification code; alerts are allowed for notification copy. |
| Trigger | Open an eligible notification or code action. |

## Main flow

1. Detect context and normalize supported digits.
2. Show the detected code with the appropriate privacy policy.
3. Copy it via explicit action.

## Alternative flows

Use old-code cleanup from Settings; view the actual message; ignore ambiguous numeric text.

## Failure scenarios

Amounts, account numbers and arbitrary digits must not produce a fake OTP; lock-screen settings can hide content.

## Acceptance criteria

1. Persian, Arabic and Latin digits are supported.
2. Only extracted digits are copied.
3. No accidental sensitive preview on a private lock screen.

## Related components and tests

- **Components** LocalNotificationHelper, SmsNotificationActionReceiver, verification-code detection.
- **Tests and scenarios** OTP extraction and allow/deny examples; physical clipboard and lock-screen checks. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved cleanup flow lists verification messages after scanning and allows selecting individual messages or grouping by sender. Deletion is restricted to the matching verification message records in any selected sender group.

---

<sub>Made with ❤️ Hamid</sub>
