# Changelog

## 2.8.0

- The message composer shares the search field’s filled design and shows a short hint only when empty.
- Cleanup groups message review and rule management. Rules have readable titles, an explicit switch, a detail view and a deletion confirmation.
- Release APK optimization removes unreachable code and resources. Earlier template metadata and code for sharing text from other apps were removed.
- Added a network and data inventory.

### Known limitations

- SMS reactions on the original message in iPhone Messages and Android heads-up alerts vary by phone, carrier and alert settings. Physical-device verification is pending.
- Cleanup supports filtering individual SMS and updating their priority. Assigning those results directly to custom Inbox categories is pending.
- Group sends use individual SMS, with optional QuietBox-local history. QuietBox supports text SMS and its default role therefore does not handle MMS or RCS.

[Internet access](Docs/Architecture/Internet-Access.md) · [Acceptance scenarios](Docs/QA/Preview-Acceptance.md)

## 2.7.1 preview

Known limitations: in-person Tapback display on iPhone and real Android heads-up alerts were pending. The composer still used a floating field label, and Cleanup mixed unrelated actions and rule controls.

- Added a shared oval search field, bottom chat search, inline attachment cards and reply cards that jump to a resolved original.
- Added contextual Inbox read/unread swipe feedback, Tapback emoji notifications and reaction timestamps in Message details. QuietBox accepts compatible incoming custom iPhone Tapbacks and sends the six classic choices and 🎀 with the full original quote.

[Shared controls and conversation actions](Docs/UX/Shared-Controls-and-Conversation-Actions.md) · [Scenario coverage](Docs/QA/Preview-Acceptance.md)

## 2.7.0 preview

Known limitations: iPhone Tapbacks such as custom emoji and reactions to multiline replies could appear as raw SMS and ignore the intended target. The next preview added recognition and matching.

- Added quoted replies via a message action or optional swipe, day dividers, short dates, chat wallpapers, bubble colors, and a separate reaction picker. QuietBox can open the original message when its excerpt matches a single earlier message in the conversation.
- Added contact and recent-recipient selection, group drafts, and optional local group history with status per recipient. Each destination receives an individual SMS.
- Added Android category channels, a latest-message read action in the shade, and Spam candidate in the Inbox conversation menu. Added reviewed Android contact linking, sender or text cleanup, and sender-grouped verification-code review.
- Added searchable Settings, Welcome replay, a dedicated status channel for background catalog updates, and compact contact names and numbers in Scheduled Messages.

[Scenario coverage](Docs/QA/Preview-Acceptance.md)

## 2.6.1 preview

Known limitation: Android retains existing alert-channel settings, so prior installs may require enabling banners and vibration in system settings.

- Enabled vibration for newly registered SMS and urgent notification channels. The Inbox and notification settings surface a shortcut for reviewing banner and vibration preferences on the existing SMS channel. [Notification setup](Docs/UX/Notifications-and-Recovery.md)

## 2.6.0 preview

- Added a first-launch Welcome, richer sender details and grouped SMS notifications with inline reply, delete and Spam candidate review.
- Known issue: existing SMS alert channels could remain quiet or lack vibration. Preview 2.6.1 added a path to check the channel settings.

[Preview feature inventory](Docs/Product/Feature-Inventory.md)

## 2.5.2 preview

- Added safeguards around bulk contact deletion, multipart send results, per-recipient drafts and Room upgrades.
- Applied a five-minute recovery window to SMS deletes, improved accessibility and translated core screens into Persian.
- Moved contact export and reaction processing off the UI thread and scheduled Focus completion for background execution.

[Build and test evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46375441617)

## 2.5.1 preview

- Added contact and non-contact views, editable categories, unread reconciliation, and one-time conversation moves.
- The audit found a draft-overwrite risk during temporary compose handoffs and gaps in Room upgrade and RTL verification. Preview 2.5.2 added draft isolation and more migration and accessibility coverage.

## 2.5.0 preview

- Added persistent drafts, startup destinations, system contact editing, and local backup and restore.
- Later previews protected compose handoffs and refined read-state handling.

## 2.4.0 preview

- Added SMS status and retry, SIM choice, chat search and stars, and a refreshable filter catalog.
- Operator delivery required a physical test. Later previews continued work on draft recovery.

## 2.3.4 preview

- Added quick reply, delete and Spam candidate notification actions independently of Focus alerts.
- Preview 2.6.1 subsequently added vibration defaults and guidance for existing notification channels.

## 2.3.3 preview

- Added bank and operator classification by sender prefix and moved Inbox category indexing off the UI thread.
- Later previews expanded category editing and read-state handling.

## 2.3.2 preview

- Added contact photos, selectable reactions, appearance customization, scheduled SMS and Inbox categories.
- Later previews added per-SIM delivery status and refined chat controls.

## 2.3.1 preview

- Stabilized chat when the keyboard opened and added double-tap likes.
- Later previews added selectable reactions and better matching for incoming iPhone Tapbacks.

## 2.3 archive

- Refined conversations, Settings and the update experience. The keyboard and reaction refinements followed in 2.3.1.

## 2.2 archive

- Added the conversation-first view and structured Settings. Later versions refined composition and scheduling.

## 2.1 archive

- Added offline Persian classification and reversible SMS cleanup. Later versions reorganized the inbox and expanded notification and contact tools.

## 2.0 release

The first public release distributed the signed Android APK with the inbox, filtering, contact organization and Focus features. [Release](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.0)

---

<sub>Made with ❤️ Hamid</sub>
