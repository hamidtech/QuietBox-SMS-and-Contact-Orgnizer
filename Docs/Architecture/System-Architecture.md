# System architecture

QuietBox is a single Android app module. [MainActivity](../../app/src/main/java/com/example/MainActivity.kt) hosts the Compose navigation and connects Android intents to screens. [QuietBoxViewModel](../../app/src/main/java/com/example/ui/QuietBoxViewModel.kt) presents flows for conversation lists, contacts, settings, Focus and actions. It uses content observers and background indexing to refresh UI state.

| Layer | Responsibility |
| --- | --- |
| Compose UI | Welcome and permission surfaces, conversation list and chat, Cleanup and rules, Contact Cleaner, settings, Focus and Insights. The UI handles selection, validation and confirmation before calling a write operation. |
| ViewModel and domain | Compose state, normalized addresses, search and conversation indexing, sender categories, rules, Persian model and draft routing. |
| Android providers | SMS Provider holds messages and read/SIM state. Contacts Provider holds the device address book. SmsManager and delivery callbacks supply send and delivery outcomes. |
| QuietBox persistence | Room holds the local SMS index, rules, feedback, Focus and operation metadata. DataStore holds preferences, categories and per-destination drafts. |
| Background delivery | Android broadcasts deliver SMS and send results. WorkManager handles persistent cleanup, Focus, requested catalog refreshes and scheduled SMS. Android may defer scheduled SMS jobs under its background and battery policies. |
| User-triggered I/O | Settings can export/import a local JSON backup, fetch the shared rule catalog or check GitHub Releases. The update checker opens the official release page for a newer stable version. Android validates any APK the user installs from that page. The optional map picker fetches tile imagery. [Internet access and data sent](Internet-Access.md) |

Incoming messages enter in [SmsIncomingReceiver](../../app/src/main/java/com/example/data/sms/SmsIncomingReceiver.kt). [QuietBoxRepository](../../app/src/main/java/com/example/data/local/QuietBoxRepository.kt) evaluates rules and the local model. [LocalNotificationHelper](../../app/src/main/java/com/example/util/LocalNotificationHelper.kt) prepares notifications for Android. [SmsSyncRepository](../../app/src/main/java/com/example/data/sms/SmsSyncRepository.kt) reconciles provider and index content, including system read changes.

The activity is optional for incoming SMS, notification actions and durable work. Its UI state is not the message store. See [data ownership](Data-Architecture.md) and the [operation diagrams](../SequenceDiagrams/README.md).

---

<sub>Made with ❤️ Hamid</sub>
