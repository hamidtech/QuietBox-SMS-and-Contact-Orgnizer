# Notifications and recovery

Incoming SMS notifications identify the conversation and the latest actionable message. Recent messages are grouped by endpoint and ordered chronologically. When the channel changes, the new alert replaces the earlier one. The latest expanded message carries its sender name. The notification uses the saved contact photo for a uniquely resolved contact or the QuietBox launcher icon when the photo is unavailable. Android controls lock-screen redaction, and a category policy can hide the message preview.

On Android 8 and later, QuietBox creates the SMS and Urgent Message Alerts channels with high importance and vibration enabled when those channels are first registered. On upgrades, QuietBox keeps existing channel preferences, including the importance and vibration settings. Android controls whether an individual banner or vibration occurs based on notification permission, channel settings, Do Not Disturb and device settings. [Android notification channels](https://developer.android.com/develop/ui/views/notifications/channels)

If an existing install receives SMS alerts in the shade but does not show a banner or vibrate, open **QuietBox → Settings → Notifications → Android SMS settings** or the settings action on the Inbox notice. Enable the channel's banner and vibration controls, if available on that device. QuietBox Notifications settings also links to the separate urgent channel. Channel importance and vibration are configuration signals, so actual delivery should be checked with an incoming SMS while the screen is unlocked.

In Android notification settings, **Categories** lists built-in and previously created QuietBox category channels by name. Each alert uses one eligible channel. QuietBox falls back to an existing SMS or urgent channel when a category lacks its own. Open **QuietBox → Settings → Notifications → Default SMS policy** to set defaults. **Category alerts** lets you search the current category tree and override individual fields. Open a conversation and tap its name or number for conversation and sender overrides. Inherit clears the override for that field. Category display presets have no effect on alert policies. Message intent controls appear when a validated taxonomy provides intent IDs. **Filter catalog updates** controls background catalog results independently of incoming SMS.

| Action scope | User expectation |
| --- | --- |
| Delete | Stage the selected message in Settings → Trash for five minutes. Grouped alerts open a confirmation for the latest or all presented messages. |
| Read | Mark unread SMS received before the gesture across the verified numbers of this contact. For an unknown or ambiguous sender, use its own address. |
| Spam | Offer classification review for eligible senders. If Android shows only three shade actions, use the eligible conversation’s long-press menu in Inbox. |
| Spam Undo | The operation has a five-second window. It restores its own rule and message state. Older messages and a newer arriving message remain independently addressable. |
| Delete from app | Keep the existing five-minute application Trash recovery policy. Recover the selected records from Trash. |
| OTP copy | Copy the code found in the message. Preserve privacy and distinguish it from amounts and account numbers. |

Android documents up to three expanded actions in insertion order. QuietBox supplies Read and Delete first, then Copy code, eligible Spam or Reply. Verify actual placement and whether inline actions leave the shade open on Samsung One UI and another OEM. [Android notification API](https://developer.android.com/reference/android/app/Notification.Builder#addAction(android.app.Notification.Action))

Verify real heads-up presentation, vibration, lock-screen contents and action behavior separately from host tests of channel configuration and notification construction. See the [notification stories](../UserStories/notifications.md) and [baseline](../QA/Regression-Baseline.md).

---

<sub>Made with ❤️ Hamid</sub>
