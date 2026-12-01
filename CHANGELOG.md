# Changelog

## 2.7.1 preview

- Added a shared oval search field, bottom chat search, inline attachment cards and reply cards that jump to a resolved original.
- Added contextual Inbox read/unread swipe feedback, Tapback emoji notifications and reaction timestamps in Message details. QuietBox accepts compatible incoming custom iPhone Tapbacks and sends the six classic choices and 🎀 with the full original quote.

[Shared controls and conversation actions](Docs/UX/Shared-Controls-and-Conversation-Actions.md) · [Scenario coverage](Docs/QA/Preview-Acceptance.md)

## 2.7.0 preview

- Added quoted replies via a message action or optional swipe, day dividers, short dates, chat wallpapers, bubble colors, and a separate reaction picker. QuietBox can open the original message when its excerpt matches a single earlier message in the conversation.
- Added contact and recent-recipient selection, group drafts, and optional local group history with status per recipient. Each destination receives an individual SMS.
- Added Android category channels, a latest-message read action in the shade, and Spam candidate in the Inbox conversation menu. Added reviewed Android contact linking, sender or text cleanup, and sender-grouped verification-code review.
- Added searchable Settings, Welcome replay, a dedicated status channel for background catalog updates, and compact contact names and numbers in Scheduled Messages.

[Scenario coverage](Docs/QA/Preview-Acceptance.md)

## 2.6.1 preview

- Enabled vibration for newly registered SMS and urgent notification channels. The Inbox and notification settings surface a shortcut for reviewing banner and vibration preferences on the existing SMS channel. [Notification setup](Docs/UX/Notifications-and-Recovery.md)

## 2.6.0 preview

The [working pull request](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/5) carries the next product iteration. See the [feature inventory](Docs/Product/Feature-Inventory.md) for the status of notifications, spam handling, conversation UI, sender details and onboarding.

## 2.5.2 preview

- Added safeguards around bulk contact deletion, multipart send results, per-recipient drafts and Room upgrades.
- Applied a five-minute recovery window to SMS deletes, improved accessibility and translated core screens into Persian.
- Moved contact export and reaction processing off the UI thread and scheduled Focus completion for background execution.

[Build and test evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46375441617)

## 2.3, 2.2 and 2.1 tags

The tags record the development milestones for conversation-first navigation, Persian classification and the Android default SMS role. Their GitHub Release entries were removed by the owner. The tags remain in Git. [Tags and history](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tags)

## 2.0 release

The first public release distributed the signed Android APK with the inbox, filtering, contact organization and Focus features. [Release](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.0)

---

<sub>Made with ❤️ Hamid</sub>
