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

Provider insert failure cannot be reported as a saved message; unsupported MMS remains out of scope. If policy resolution itself fails, the receiver may issue a generic processing notice without SMS content; complete failure recovery and verification of explicit block/mute policies during degraded processing remain tracked in #75.

## Acceptance criteria

1. Message is present once and has correct address.
2. Bounded classification timeout or exception does not prevent the eligible notification attempt; parent cancellation is not swallowed.
3. System and local read states reconcile.

## Related components and tests

- **Components** SmsIncomingReceiver, QuietBoxRepository, SmsSyncRepository, LocalNotificationHelper.
- **Tests and scenarios** Emulator synthetic receive; host classification and notification tests. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
