# Grouped conversation notifications

**Feature ID** `notifications` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/notifications.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | See recent messages together and understand their source. |
| Preconditions | Default SMS role, notification permission and channel configuration. |
| Trigger | Receive one or more eligible SMS on an endpoint. |

## Main flow

1. Build notification for normalized endpoint.
2. Append eligible messages in chronological order while the endpoint still uses the same channel.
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
5. On an unlocked phone with previews enabled, identify each sender by the saved name or by its address in both collapsed and expanded alerts.

## Related components and tests

- **Components** LocalNotificationHelper, SmsIncomingReceiver, QuietBoxRepository.
- **Tests and scenarios** Host notification construction and channel defaults; emulator alerts; device heads-up, vibration and lock-screen validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

On Android 8 and later, **Categories** in Android notification settings contains a channel for each QuietBox category. Each channel uses its category’s name. An explicit assignment wins, followed by sender, prefix and other matching rules in order. The message uses one channel, including the fallback SMS or urgent channel when it has no category match. If a new SMS changes the channel for its endpoint, QuietBox replaces the preceding alert with the new channel. The expanded notification uses the sender and text, subject to Android privacy controls. See the [Tapback behavior](../UX/Shared-Controls-and-Conversation-Actions.md#iphone-tapback-over-sms) for supported reactions.

---

<sub>Made with ❤️ Hamid</sub>
