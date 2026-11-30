# QuietBox

QuietBox is an Android app for organizing SMS and managing device contacts. It runs locally with Kotlin, Jetpack Compose, Room, and DataStore.

[Download the latest APK](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest) · [Release notes and changelog](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.3)

## Features

- **Inbox** — Set QuietBox as the default SMS app to receive and store text SMS on the phone. Read and reply to conversations, compose SMS, and review sent or failed messages. The Messages tab shows a conversation list with contact names and previews. Open a conversation for its full history and reply box. Use the message action on a contact to choose one of their numbers.
- **Cleanup** — Open Cleanup from the Inbox header or Settings. Search and select specific messages, categorize or delete in bulk, or use a configurable swipe gesture. Manage pending deletions and Persian starter rules alongside your blocklist.
- **Persian spam detection** — An offline Naive Bayes model labels likely ads and adjusts to Spam and Clean feedback stored on the device.
- **Focus** — Start a timed focus session, hold eligible messages for a digest, and allow urgent rules through.
- **Contacts** — Search, edit, export selected contacts as JSON, and review cleanup candidates. Bulk removal deletes the selected contacts from the device address book.
- **Insights** — Review message and filtering activity, with separate counts for Iranian banks, service providers and stores.

QuietBox associates drafts with the exact destination number. Opening a forwarded or shared message starts a separate draft, leaving the existing draft available. The Android SMS database is the source of truth. Confirmed deletion permanently removes selected SMS from the phone. Categories, filters and Focus are QuietBox features. QuietBox uses the selected SMS SIM or the Android default and supports text SMS only. While QuietBox is the default SMS app, picture and group MMS are unavailable. RCS is unsupported.

## Inbox and cleanup

Inbox shows drafts alongside conversation previews. Use the **Unread**, **Contacts**, and **Non-Contacts** filters to narrow the list. Long-press a conversation and choose **Select conversations** to move or trash selected threads. Use **Move existing messages** for a one-time change, or **Create sender rule** to classify future messages from those senders.

Inbox and chat search support **Contains**, **Exact match**, **All words**, and **Regular expression**. Choose a default under **Settings → Messages**. Inbox chip styles and their live preview are under **Settings → Appearance**.

Choose the swipe direction in **Settings → Messages**. Go to **Cleanup → Manage individual SMS** and long-press a message to enter selection mode, or use **Select all** after searching. Deletion moves selected messages to **Cleanup → Pending deletions** for five minutes. The inline Undo bar is visible for five seconds. New SMS deletions use the same five-minute recovery window in Inbox, Chat, Cleanup, and notification actions. Android can defer final deletion until background work runs. The inline notice respects the accessibility timeout.

The optional Persian spam model runs offline. Categorize a message as **Spam** or **Clean** to provide feedback. **Cleanup → Scan for Persian spam** checks previously indexed messages. The model only labels messages. [Training data, results, and reproducible job](training/persian_sms/README.md)

Inbox chips filter conversations by Spam, Iranian banks, mobile operators, stores and marketplaces, and service providers. In **Settings → Message categories**, create or edit categories by name, color, keywords, and exact sender numbers or IDs. Insights also reports recognized organizations. Sources include the [Central Bank directory](https://cbi.ir/page/links_fa.aspx) and [Digikala’s official sender list](https://www.digikala.com/page/privacy/). Bank and operator categories match the exact sender number or ID shown by Android, and you can add new sender IDs in Settings. Other categories can also match message text. A category match does not verify sender identity.

Double-tap a received SMS to choose a reaction. QuietBox sends a short SMS quoting the message. Recipient apps may show that as text. Long-press the send button to schedule an SMS and choose the date and time. Scheduled messages can be canceled in the conversation or **Settings → Scheduled messages**. Android may send later if exact alarms are disabled.

New SMS notifications show the contact name or sender number, plus the message preview. Reply from the shade, move the message to Spam for review, or delete it with the existing Undo window in **Cleanup**. Enable SMS notifications in Android if prompted. Focus reminders remain optional.

**Settings → Appearance** controls light and dark mode, accent color, and font. QuietBox can display saved contact names and thumbnails after Android grants Contacts access.

## Install

1. Download **QuietBox.apk** from [GitHub Releases](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest). QuietBox requires Android 7.0 (API 24) or later. The APK uses the same release signing key as v2.2.
2. Open QuietBox and select **Set as default SMS app**, then confirm in Android.
3. If Android 13 or later blocks SMS access after sideloading, follow the in-app guide. **Open QuietBox App info** takes you to the app settings. If Android offers **Allow restricted settings** in its menu, allow it and return to QuietBox to retry.

QuietBox supports SMS. Use an MMS- or RCS-capable app if you need those formats.

## Check for updates

Open **Settings → About QuietBox → Check for updates**. QuietBox checks the public GitHub release when you tap the button. If an update is available, download it in the app. QuietBox verifies the APK checksum, package, version and signing certificate before opening Android’s installer. Your SMS and model feedback stay on your device.

## Develop

Open the project in Android Studio or use JDK 25 and the Gradle version pinned in `gradle/wrapper/gradle-wrapper.properties`. Install Android SDK Platform 37.2 and Build Tools 36.0.0. To run the same checks as [Android CI](.github/workflows/android-ci.yml):

```sh
gradle :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

For a local signed release, provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` through your environment. The signing alias is `upload`. Keep the release keystore and passwords private.

### Drafts and local backup

QuietBox saves unsent text separately for each conversation on your device. A blank new-message composer has its own draft. Successfully queued sends and scheduled sends clear the submitted draft.

Use **Settings → Local backup** to create a JSON backup, save it with Android Files, share it with an app you choose, or import it later. The file contains QuietBox preferences, rules, categories, pins, mute and archive choices, and matching keys for starred messages. It excludes SMS bodies, drafts, contacts, and call history. Stars can be restored for messages already on the phone. Import replaces the backed-up preferences and categories and merges matching filter rules.

### Updating the shared filter catalog

Edit [filters/catalog.json](filters/catalog.json) and increase its integer `version` before committing to `main`. It contains independently selectable sender categories, optional text rules, and the shared allow-list. Family prefixes for shared gateways only match the neutral bulk category. The Persian spam classifier stays on the device. The QuietBox preview uses the preview branch catalog while the file is unavailable on `main`.

Open **Settings → Filter updates** in the app to download the catalog directly from GitHub. Preview and preserving your local edits are on by default. Applying rules to past SMS is optional and keeps manual spam labels. No message content is included in the request.

SMS delivery ticks depend on carrier delivery reports. Reaction SMS can be sent as a plain emoji or as a quoted reaction. The receiver app controls how it displays them.


### Audit regression checks

The API 36 smoke test exercises system permission retention, Inbox selection, safe Trash defaults, search and category navigation, scheduled SMS cancellation, draft recovery, and backup creation. Host tests cover Room schema 2→4 with seeded messages, custom rules and Focus history, terminal multipart send results, recipient-specific drafts, unread reconciliation, category moves, backup round trips, focus completion and bounded rule patterns. A synthetic host scenario records median and p95 for indexing and finding messages in a 25,000-SMS archive with 2,000 contacts. The pre-optimization CI host baseline recorded 88 ms median and 194 ms p95. Host timings are distinct from device frame metrics.

Device acceptance still needs an installed v2.0 → preview upgrade, real carrier/SIM delivery and retry, deadline delivery during Doze and after reboot, map controls with TalkBack and Switch Access, and exporting and importing a backup through Android Files. Use synthetic data for deletion tests. Run accessibility and layout checks in Persian and English at large font size.
