# Notifications and recovery

Incoming SMS notifications identify the conversation and the latest actionable message. They are grouped by endpoint, ordered chronologically and use private lock-screen presentation.

On Android 8 and later, QuietBox creates the SMS and Urgent Message Alerts channels with high importance and vibration enabled when those channels are first registered. On upgrades, QuietBox keeps existing channel preferences, including the importance and vibration settings. Android controls whether an individual banner or vibration occurs based on notification permission, channel settings, Do Not Disturb and device settings. [Android notification channels](https://developer.android.com/develop/ui/views/notifications/channels)

If an existing install receives SMS alerts in the shade but does not show a banner or vibrate, open **QuietBox → Settings → Notifications → Android SMS settings** or the settings action on the Inbox notice. Enable the channel's banner and vibration controls, if available on that device. QuietBox Notifications settings also links to the separate urgent channel. Channel importance and vibration are configuration signals, so actual delivery should be checked with an incoming SMS while the screen is unlocked.

| Action scope | User expectation |
| --- | --- |
| Latest-message Delete | Stage only the presented incoming message. Quick action state and Undo appear in the conversation notification. |
| Spam Candidate | Offer classification review only for eligible senders. Choose exact sender or selected keywords with an explicit category. |
| Undo from notification | The action has a five-second window. Restoration is attached to this operation, including its own rule if applicable. Older messages and a newer arriving message remain independently addressable. |
| Delete from app | Keep the existing five-minute application Trash recovery policy. This applies independently of notification Undo. |
| OTP copy | Copy the code found in the message. Preserve privacy and distinguish it from amounts and account numbers. |

Verify real heads-up presentation, vibration, lock-screen contents and action behavior separately from host tests of channel configuration and notification construction. See the [notification stories](../UserStories/notifications.md) and [baseline](../QA/Regression-Baseline.md).

---

<sub>Made with ❤️ Hamid</sub>
