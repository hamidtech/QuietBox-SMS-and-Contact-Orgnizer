# Receive SMS

**Feature ID** `receive-sms` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/receive-sms.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Receive a text message with consistent state and alerts. |
| Preconditions | QuietBox holds default SMS role and Android dispatches delivery. |
| Trigger | SMS_DELIVER broadcast arrives. |

## Main flow

1. Decode and join parts.
2. Persist the SMS in Android SMS Provider before optional processing.
3. Attempt bounded local classification, with a second explicit-rules path if the full classifier is unavailable. Index a real classification when available.
4. Resolve notification policy and alert if eligible. Classification or optional reaction/index failures must not by themselves skip the alert attempt.

## Alternative flows

Confirmed spam may bypass notification; notification permission denial still stores the SMS. On classifier failure, use a notification-only normal decision with no unsolicited Spam action and preserve resolved category/sender/conversation policies. Later provider reconciliation can classify an unindexed SMS.

## Failure scenarios

A provider insert failure is reported separately from a saved SMS. If the regular notification step fails after saving the message, a known Blocked, Digest or confirmed Spam outcome remains quiet. When classification is unavailable or the outcome allows an alert, the receiver can show a generic notice without SMS content. It checks for an existing alert, known conversation mute and current SMS access. Recovery when policy data itself is unavailable, plus process-death and device behavior, remain tracked in #75.

## Acceptance criteria

1. Message is present once and has correct address.
2. Bounded classification timeout or exception does not prevent the eligible notification attempt; parent cancellation is not swallowed.
3. The generic notice follows the same classification eligibility as the regular alert. Confirmed Spam, Blocked and Digest stay quiet if the regular notification step fails.
4. System and local read states reconcile.

## Related components and tests

- **Components** SmsIncomingReceiver, QuietBoxRepository, SmsSyncRepository, LocalNotificationHelper.
- **Tests and scenarios** Emulator synthetic receive and host coverage for unavailable classification, eligibility of known quiet outcomes, and cancellation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
