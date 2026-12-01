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

A contact's different number forms a separate endpoint. A newly registered SMS or urgent channel requests a banner and vibration. When an existing channel is configured without either capability, the Inbox or Notifications settings can direct the user to its Android controls. [Notification settings and recovery](../UX/Notifications-and-Recovery.md)

## Failure scenarios

Permission denial, DND, channel muting or lock-screen privacy restrict presentation; inbox still updates.

## Acceptance criteria

1. One updating notification per endpoint.
2. The action targets the exact latest message and correct address.
3. New SMS and urgent channels start at high importance with vibration enabled. Existing channel choices are preserved.
4. The settings link opens Android controls when the channel needs attention. Android controls final heads-up and vibration behavior.

## Related components and tests

- **Components** LocalNotificationHelper, SmsIncomingReceiver, QuietBoxRepository.
- **Tests and scenarios** Host notification construction and channel defaults; emulator alerts; device heads-up, vibration and lock-screen validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved category mapping uses stable Android channel identities and English display names that follow QuietBox categories. Assign a message to one channel by category priority when matches overlap. The expanded shade should preserve sender and message content when Android privacy settings permit it.

---

<sub>Made with ❤️ Hamid</sub>
