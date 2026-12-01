# Grouped conversation notifications

**Feature ID** `notifications` · **Lifecycle** Follow-up preview · [Sequence diagram](../SequenceDiagrams/notifications.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | See recent messages together and understand their source. |
| Preconditions | Default SMS role, notification permission and channel configuration. |
| Trigger | Receive one or more eligible SMS on an endpoint. |

## Main flow

1. Build notification for normalized endpoint.
2. Append eligible messages in chronological order.
3. Post using Android's MessagingStyle.

## Alternative flows

A contact's different number forms a separate endpoint; alerts may be silent under device controls.

## Failure scenarios

Permission denial, DND, channel muting or lock-screen privacy restrict presentation; inbox still updates.

## Acceptance criteria

1. One updating notification per endpoint.
2. action targets exact latest message and correct address.
3. Android controls final heads-up behavior.

## Related components and tests

- **Components** LocalNotificationHelper, SmsIncomingReceiver, QuietBoxRepository.
- **Tests and scenarios** Host notification construction; emulator alerts; device heads-up and lock-screen validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
