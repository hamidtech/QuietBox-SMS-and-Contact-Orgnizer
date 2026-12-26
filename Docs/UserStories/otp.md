# Verification codes and copy

**Feature ID** `otp` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/otp.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Recognize and copy a real verification code quickly. |
| Preconditions | A received SMS carries context consistent with a verification code; alerts are allowed for notification copy. |
| Trigger | Open an eligible notification or code action. |

## Main flow

1. Detect context and normalize supported digits.
2. Apply the notification preview policy. The 3.2 development default allows the actual verification SMS in an otherwise permitted private notification preview. The explicit hide-code setting, preview policy, QuietBox authentication gate and redacted public alert remain privacy boundaries.
3. Copy it via an explicit action that marks the Clipboard entry sensitive on Android.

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

## Current behavior

The chat’s explicit copy and text-selection copy paths mark SMS Clipboard entries sensitive. Android controls whether a sensitive entry shows a preview. Verification cleanup lists verification messages after scanning and allows selecting individual messages or grouping by sender. Deletion is restricted to the matching verification message records in any selected sender group.

## 3.2 acceptance (B01 / #111)

Use a synthetic verification SMS. Check its actual message in Inbox and the permitted private shade, then enable hide-code and repeat; also disable general preview, enable App Lock, move the sender and check the public lock-screen variant. The code-copy action must copy only the detected digits when eligible. Existing stored notification policies without an explicit hide-code flag retain the previous hidden-code behavior; a saved explicit opt-out remains visible. The new default applies when no saved policy exists. Device and upgrade behavior are not yet verified.

---

<sub>Made with ❤️ Hamid</sub>
