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
2. Append eligible messages in chronological order. Replace the alert if its channel changes.
3. When previews are permitted, post with the sender identity and chronological SMS text. Use a circular, center-cropped contact photo when Android resolves the number to one contact. Repeated lookup rows for that same contact can still provide its photo. Use the round QuietBox launcher icon when the photo is unavailable or the contact is ambiguous. On Android 11 or later, use native conversation presentation when a shortcut can be published. Otherwise use the expanded text notification.

## Alternative flows

A contact's different number forms a separate alert endpoint. The **Read** action can reconcile multiple verified numbers of one contact according to D18. A newly registered SMS or urgent channel requests a banner and vibration. When an existing channel is configured without either capability, the Inbox or Notifications settings can direct the user to its Android controls. [Notification settings and recovery](../UX/Notifications-and-Recovery.md)

Enabling **App lock** silently refreshes incoming SMS alerts already in the shade. They keep their channel and show the generic SMS label and round QuietBox icon. The visible sender name, contact photo and message preview are hidden. QuietBox dismisses an older alert if its data cannot be rebuilt.

## Failure scenarios

Permission denial, Do Not Disturb, channel muting or lock-screen privacy can restrict alert presentation while Inbox still updates. Timed sender and conversation mute options cover 1, 8 or 24 hours, or Always.

## Acceptance criteria

1. One updating notification per endpoint.
2. The action targets the exact latest message and correct address.
3. New SMS and urgent channels start at high importance with vibration enabled. Existing channel choices are preserved.
4. The settings link opens Android controls when the channel needs attention. Android controls final heads-up and vibration behavior.
5. On an unlocked phone with previews enabled, identify each sender by the saved name or by its address in both collapsed and expanded alerts. Verify a circular portrait or the round QuietBox fallback and the Android app badge, including after an inline action rebuilds the alert.

6. Post two eligible incoming SMS alerts and enable App lock while they are still active. Both alerts should become generic without an additional sound or vibration. Verify collapsed and expanded views and the public lock-screen version.

## Related components and tests

- **Components** LocalNotificationHelper, SmsIncomingReceiver, QuietBoxRepository.
- **Tests and scenarios** Host checks for notification construction, channel defaults and App lock redaction of an active grouped alert. Emulator alert tests and physical-device checks for portraits, heads-up, vibration and lock-screen presentation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

On Android 8 and later, **Categories** in Android notification settings contains the built-in and any previously created category channels. Each alert uses a single eligible channel. A match without its own channel can fall back to the SMS or urgent channel. The expanded notification shows the sender above the latest text, subject to app preview settings and Android privacy controls. Grouped rebuilds retain the resolved policy. Settings can show the sender in the public lock-screen version, which keeps the message body private. Verification-code previews are hidden by default. Chat bubbles default to off and depend on Android’s conversation controls, a valid shortcut and an eligible visible non-code preview. App lock uses a generic alert and skips shortcut publication. Verify lock-screen actions, AOD, alert rebuilds and sender identity on Samsung One UI and another available OEM. [Policy precedence](../Architecture/Category-Experience.md#android-notification-policy) See the [Tapback behavior](../UX/Shared-Controls-and-Conversation-Actions.md#iphone-tapback-over-sms) for supported reactions.

---

<sub>Made with ❤️ Hamid</sub>
