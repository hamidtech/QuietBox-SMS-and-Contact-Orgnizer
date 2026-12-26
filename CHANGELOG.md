# Changelog

## 3.2.0 development (unreleased)

- Rank Inbox search matches by exact contact identity, partial identity, then message matches; retain pins in the ordinary Inbox.
- Open the contact quick actions as a horizontal floating overlay and use a rounded, theme-colored multiple-number chooser without shifting the chat layout.
- Display a reply indicator and the reply text in ordinary Inbox previews without changing the transmitted SMS.
- Allow verification message previews by default for new notification policies; preserve prior saved privacy defaults, explicit hide-code settings, the authentication gate and redacted public notification.
- Exclude Moved contacts from ordinary widget favorites and exclude their pending deletions from ordinary Trash and Cleanup.
- Keep private-message filtering off the main dispatcher and avoid rebuilding the conversation index for equal inputs.
- Show provisional default Inbox conversation previews from a read-only local sender summary and the latest outgoing SMS per sender while the full history index completes. Defer history-dependent actions, reuse compatible local classifications, and reveal more conversation rows near the end of the visible page.

These are development-branch changes, not a release or physical-device acceptance result.

## 3.1.0 (32)

- Add optional QuietBox PIN, biometric and recovery flows, manual locking, configurable background lock, and authenticated Moved conversations.
- Keep moved contacts and messages out of ordinary Inbox previews and add an encrypted backup opt-in.
- Keep Inbox sorting off the UI thread and use fresh provider snapshots on short foreground returns.
- Keep private notification presentation when the incoming SMS pipeline falls back.
- Move weekly review into the compact Inbox menu to preserve the title and lock affordance. Keep its count visible.
- Preview disposition, category and urgency changes in the local rule simulator.
- Add offline practice topics for scheduling, weekly review, the Quick Message widget and Moved conversations.

## 3.0.0 (31)

- Show circular, center-cropped contact photos in SMS notifications and use the round QuietBox icon when a photo is unavailable.
- Redact existing incoming SMS alerts as soon as App lock is enabled.
- Keep incomplete SMS handoffs visible in conversation history and retain only known-unsent group recipients in the retry draft.
- Require a new active SIM choice before scheduling an SMS restored from backup.
- Make Inbox bulk Read, Archive, Restore and Trash actions reflect the visible selection. Improve selection controls for contacts and recipients.
- Include the Inbox, spam review, local backup, notification and tutorial improvements documented in the previews below.

## QuietBox 3.0 preview history

### 3.0.0-alpha.3 (30)

- Add bulk selection to Weekly Spam Review, with a compact Actions menu and QuietBox message cards.
- Open Local spam learning as a full settings page. Separate Backup import from export and keep restore actions reachable beside a scrollable preview.
- Refine Inbox sorting and compact navigation, refresh notification portraits, add conversation and message menu buttons, and center the chat layout on wider screens.
- Expand Persian UI copy for SMS, review, rules, privacy and backup. Add an hourly data alternative in Insights and label tutorial lessons by interaction type.

### 3.0.0-alpha.2 (29)

- Preview SMS access and local data handling in Welcome. Practice in an offline sample Inbox and Contacts view, or choose a guided lesson. Simulated actions stay in the practice session.
- Use the saved contact photo when the number resolves to one contact, with the QuietBox app icon as fallback. Avoid an unnecessary authentication prompt for eligible inline notification actions while the device is unlocked. Grouped Delete still offers scope confirmation.
- Open a floating chooser for contacts with multiple numbers. Each row offers Call, SMS and Contacts actions, and tapping the number copies it.
- Open weekly Spam review from an Inbox toolbar badge. Keep actions visible while scrolling through selected messages. Find local SMS groups under Settings → Conversations.
- Calculate the main Inbox badges from indexed previews and defer detailed category counts until Explorer or the move picker needs them.
- Use a localized Back arrow without a visible label across the updated navigation controls.

### Earlier 3.0 development

- Keep Read and Delete first in incoming SMS notifications. The next action matches the message type and sender.
- Apply explicit Spam and Block before urgent alerts. Add exact sender Allow and surface conflicts in rules.
- Add on-device weekly Spam review with a 30-day first scan and explicit, scoped actions.
- Add the approved conversation header with exact-number copying, scoped sender categories, Spam review and a compact details sheet.
- Offer an optional offline tutorial in Welcome and a full replay from Settings.
- Apply the approved two-minute scheduled dispatch tolerance to pending messages during normal execution and boot recovery.

- Attempt an eligible notification even if incoming SMS classification fails; keep a notification-only fallback separate from actual indexed classification (#75, initial increment).
- Suppress the generic incoming alert when an existing block, digest, or confirmed spam decision requires silence, even if notification setup fails (#75).
- Use **Read** for all unread messages across verified numbers of the same contact (D18, #76). Preserve unrelated senders and post-action arrivals.
- Shorten the notification review action to **Spam** and exclude known sender identities. Recheck eligibility at review entry and Apply (#77).
- Preserve incoming SMS before optional classification; retain original send attempts on retry; expose Unknown when no send callback confirms success.
- Add explicit scheduled Edit, Send Now and Overdue actions; never silently send a missed message outside the provisional grace interval.
- Add configurable Inbox density/sorting, unread-first chat navigation, cancellable send delay, multi-message selection, search highlighting and bulk Inbox actions.
- Add contact avatars to SMS notifications, catalog progress, grouped notification deletion confirmation and a dedicated spam-review page.
- Keep QA controls out of production Settings; mark sensitive clipboard content.
- The 3.0.0-alpha.1 (28) test APK uses the same permanent signing certificate as Stable 2.8.1. [Signing evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/48931534770)
- Add persistent timed mute and dated future-only category assignments.
- Add optional encrypted local backup, opt-in SMS archive and non-transmitting historical restore.
- Add device-authenticated app lock, Basic/Advanced rule matching previews and lighter SMS synchronization.
- Add Quick Message home-screen widget, contact SIM preferences, and in-chat date/content search filters. Prepare five contact-header design alternatives for review.
- Recover incoming provider receipts through durable background work. Match send callbacks to the provider row and retain per-part failure state for manual retry.
- Protect scheduled actions with a revision and reconcile each dispatch with its exact provider row. A restored schedule starts in review and requires rescheduling.
- Reconcile Trash batches one provider row at a time against the recorded address and date. Mark messages read from Inbox selection within the requested filter or with an explicit entire-Inbox confirmation.
- Use Android conversation notifications when a shortcut is available. Add opt-in bubbles, sender-only lock-screen previews, and verification-code redaction with a generic **Copy code** action.
- Revalidate widget favorites before opening chat and add the option to hide their name on the home screen.
- Assign a category to one message and filter by local message intent independently of sender identity. Restore portable category assignments only when they match one SMS.
- Page older conversation history, load full history on search, and use precise provider events for incremental synchronization when available.
- Add a recent local rule-change history with guarded Undo. Back up QuietBox drafts and reviewable schedules with an opt-in SMS archive, a checksum and a restore progress marker.
- Match archived SMS against large destination inboxes without imposing the export cap on existing history. Roll back imported rule changes if saving restored settings fails (#97).
- Block a single exact sender from a message and retain both the message and the recorded rule for review (#94).
- Show the recorded classification and matched rule in Message details, alongside current sender categories, inferred intent, and available multipart callback results.
- Reject stale or corrupt staged catalogs. Commit optional SMS reclassification in one transaction while preserving newer decisions. Mask scheduled notifications when QuietBox authentication is enabled.
- Add an emulator provider fixture for contact-wide Read above the notification history cap. Exercise production Settings on the minimum Android version and verify Inbox Trash scope and Undo in the smoke script.
- See [handoff](Docs/Development/Handoff.md) for test evidence and remaining checks.

## 2.9.0-rc.3 · Release candidate

### Added

- Browse and search the Inbox category hierarchy, pin shortcuts, and choose how branches appear.
- Combine category, contact, unread, date, sender and conversation controls. Save a reusable Smart View and pin it for quick access.
- Set an alert policy for a category and its descendants. Conversation settings can override inherited defaults. Android still controls channel-level behavior.

### Changed

- Group related Settings destinations and give each destination a distinctive leading icon.
- Keep quick filters independent when switching Inbox categories. Selecting the active scope again returns to the newest conversation.

### Fixed

- Carry the contact name or sender address in the expanded conversation notification.
- Update a conversation with incoming SMS while it stays open and reveal newly sent SMS above the composer.
- Place chat day dividers above the first message for their displayed local date.
- Limit outbound SMS reply quotes to the first line while retaining the original-message link in QuietBox.

## 2.8.1

### Added

- **Go to latest message** returns to the newest end of the SMS conversation when reading older messages. New arrivals leave that reading position in place.
- **Message metadata** in chat settings offers **Operator name** and **Phone number**. The default uses the known original allocation of the SMS endpoint, with the original number as fallback. The selected local SIM remains separate.
- New message now offers Android's phone-number picker in addition to manual numbers, recent recipients and the in-app recipient list.
- Original Rings and Grid chat backgrounds render offline with the selected theme. [Resource provenance](Docs/Development/Third-Party.md)
- Welcome introduces automatic categories and shows where to review an eligible message as a spam candidate. [Welcome and access](Docs/UX/Onboarding.md)

### Changed

- Added consent before SMS access or opening the online map, and linked the privacy policy from About. The optional Play build uses store-managed updates. [Play submission audit](Docs/QA/Google-Play-Compliance.md)
- **Check for updates** opens the official GitHub page for a newer stable release. The browser handles any APK download, and Android handles installation. [Update flow](Docs/UserStories/app-update.md)
- Rebuilt the QuietBox Q and speech-bubble identity across launcher, Android themed icon, notifications, splash, About and project documentation. Added a coherent feature icon and illustration family with refreshed Welcome playback and static fallbacks. [Design system](Docs/DesignSystem/README.md)
- Swipe to Reply moves the full message row, including the reaction control and metadata, with the horizontal drag. The row returns to rest on completion or cancellation. Reply remains available from the long-press menu.
- New message uses a plus icon. Search, composer and rule forms share the rounded input surface and content-aware text direction.
- Incoming notifications supply a sender name or address to Android's standard MessagingStyle. Reply queued and Delete Undo feedback are posted before removing the relevant incoming alert.

### Fixed

- Multiline Persian drafts start at the right edge of the composer even when QuietBox uses a left-to-right interface. English drafts use the left edge.
- Cleanup keeps the editable search text independent of filtering results. Pending matches are clearly indicated and older results are withheld when the query changes.
- Plain-text message search treats Persian, Arabic and Latin digits consistently. Regex continues to match the original text.
- The Filters rule sheet retains its fields while open, accounts for IME insets and brings the focused input into view.
- Legacy conversation organization normalizes stored pin, mute and archive endpoints on read, and preserves recognized fields when newer metadata is present. Verifying the reported lost pin still requires a signed in-place upgrade.

### Removed

- In-app APK downloading, installer handoff and the package installation permission.
- The separate Reply button next to the message bubble. Use a swipe or the long-press menu.
- The Gradient background. Existing saved Gradient choices display Rings.

### Known limitations

- Operator labels describe original allocations and can differ from the current network after number portability. Multi-recipient SMS remain individual sends, with an optional device-local batch view.
- Android and device settings control shade behavior, lock-screen presentation and AOD. Headphone-only Silent audio was left out because public Android APIs cannot guarantee exclusive playback and prevent fallback on disconnect. [Private audio decision](Docs/Architecture/Private-Notification-Audio.md)

### Technical

- Documented signed APK checks and the differences between an installer prompt, a signing mismatch and a Play Protect block. [Installation checks](Docs/Development/Installation-and-Play-Protect.md)
- Kept the Android application ID and existing Room and DataStore storage. The new message metadata option defaults to the operator label for older settings.

### QA & testing

Automated checks cover host behavior, release Lint and the Android API 36 emulator. Carrier delivery, dual SIM, AOD, TalkBack and the reported pin migration still need real-device evidence. [Visual implementation report](Docs/DesignSystem/Implementation-Report.md) · [2.8.1 QA report](Docs/QA/QuietBox-2.8.1-Report.md) · [Regression baseline](Docs/QA/Regression-Baseline.md)

## 2.8.0 · Pre-release

- The message composer shares the search field’s filled design and shows a short hint only when empty.
- Cleanup groups message review and rule management. Rules have readable titles, an explicit switch, a detail view and a deletion confirmation.
- Release APK optimization removes unreachable code and resources. Earlier template metadata and code for sharing text from other apps were removed.
- Added a network and data inventory.

### QA & testing

The Android workflow passed release and debug builds, Lint and API 36 emulator smoke for merge commit `ec29911`. The public notes record 48 host tests. [Run](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46642068260) · [Pre-release](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.8.0)

### Known limitations

- SMS reactions on the original message in iPhone Messages and Android heads-up alerts vary by phone, carrier and alert settings. Physical-device verification is pending.
- Cleanup supports filtering individual SMS and updating their priority. Assigning those results directly to custom Inbox categories is pending.
- Group sends use individual SMS, with optional QuietBox-local history. QuietBox supports text SMS and its default role therefore does not handle MMS or RCS.

[Internet access](Docs/Architecture/Internet-Access.md) · [Acceptance scenarios](Docs/QA/Preview-Acceptance.md)

## 2.7.1 · Pre-release

Known limitations: in-person Tapback display on iPhone and real Android heads-up alerts were pending. The composer still used a floating field label, and Cleanup mixed unrelated actions and rule controls.

- Added a shared oval search field, bottom chat search, inline attachment cards and reply cards that jump to a resolved original.
- Added contextual Inbox read/unread swipe feedback, Tapback emoji notifications and reaction timestamps in Message details. QuietBox accepts compatible incoming custom iPhone Tapbacks and sends the six classic choices and 🎀 with the full original quote.

[Shared controls and conversation actions](Docs/UX/Shared-Controls-and-Conversation-Actions.md) · [Build and test evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46628692830)

## 2.7.0 · Pre-release

Known limitations: iPhone Tapbacks such as custom emoji and reactions to multiline replies could appear as raw SMS and ignore the intended target. The next preview added recognition and matching.

- Added quoted replies via a message action or optional swipe, day dividers, short dates, chat wallpapers, bubble colors, and a separate reaction picker. QuietBox can open the original message when its excerpt matches a single earlier message in the conversation.
- Added contact and recent-recipient selection, group drafts, and optional local group history with status per recipient. Each destination receives an individual SMS.
- Added Android category channels, a latest-message read action in the shade, and Spam candidate in the Inbox conversation menu. Added reviewed Android contact linking, sender or text cleanup, and sender-grouped verification-code review.
- Added searchable Settings, Welcome replay, a dedicated status channel for background catalog updates, and compact contact names and numbers in Scheduled Messages.

[Scenario coverage](Docs/QA/Preview-Acceptance.md) · [Build and test evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46598163268)

## 2.6.1 · Pre-release

Known limitation: Android retains existing alert-channel settings, so prior installs may require enabling banners and vibration in system settings.

- Enabled vibration for newly registered SMS and urgent notification channels. The Inbox and notification settings surface a shortcut for reviewing banner and vibration preferences on the existing SMS channel. [Notification setup](Docs/UX/Notifications-and-Recovery.md)

## 2.6.0 · Pre-release

- Added a first-launch Welcome, richer sender details and grouped SMS notifications with inline reply, delete and Spam candidate review.
- Known issue: existing SMS alert channels could remain quiet or lack vibration. Preview 2.6.1 added a path to check the channel settings.

[Preview feature inventory](Docs/Product/Feature-Inventory.md)

## 2.5.2 · Pre-release

- Added safeguards around bulk contact deletion, multipart send results, per-recipient drafts and Room upgrades.
- Applied a five-minute recovery window to SMS deletes, improved accessibility and translated core screens into Persian.
- Moved contact export and reaction processing off the UI thread and scheduled Focus completion for background execution.

[Build and test evidence](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46375441617)

## 2.5.1 · Pre-release

- Added contact and non-contact views, editable categories, unread reconciliation, and one-time conversation moves.
- The audit found a draft-overwrite risk during temporary compose handoffs and gaps in Room upgrade and RTL verification. Preview 2.5.2 added draft isolation and more migration and accessibility coverage.

## 2.5.0 · Pre-release

- Added persistent drafts, startup destinations, system contact editing, and local backup and restore.
- Later previews protected compose handoffs and refined read-state handling.

## 2.4.0 · Pre-release

- Added SMS status and retry, SIM choice, chat search and stars, and a refreshable filter catalog.
- Operator delivery required a physical test. Later previews continued work on draft recovery.

## 2.3.4 · Pre-release

- Added quick reply, delete and Spam candidate notification actions independently of Focus alerts.
- Preview 2.6.1 subsequently added vibration defaults and guidance for existing notification channels.

## 2.3.3 · Pre-release

- Added bank and operator classification by sender prefix and moved Inbox category indexing off the UI thread.
- Later previews expanded category editing and read-state handling.

## 2.3.2 · Pre-release

- Added contact photos, selectable reactions, appearance customization, scheduled SMS and Inbox categories.
- Later previews added per-SIM delivery status and refined chat controls.

## 2.3.1 · Pre-release

- Stabilized chat when the keyboard opened and added double-tap likes.
- Later previews added selectable reactions and better matching for incoming iPhone Tapbacks.

## 2.3 · Pre-release

- Refined conversations, Settings and the update experience. The keyboard and reaction refinements followed in 2.3.1.

## 2.2 · Pre-release

- The v2.2 source includes Persian spam detection, bulk message selection and an optional conversation view. Full conversation-first navigation and structured Settings were committed in the work leading to v2.3. [v2.2 source](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/v2.2) · [Conversation-first change](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/68e8845)

## 2.1 · Pre-release

- The v2.1 source adds the Android default SMS role, carrier sends and keyword bulk actions. Persian classification and undoable cleanup landed afterward, in the work that produced v2.2. [v2.1 source](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/tree/v2.1) · [Persian model change](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/e9b6d58)

## 2.0 · Stable release

The first public release distributed the signed Android APK with device SMS import, pasted and shared text, rule-based filtering, contact organization and Focus. Its release notes record host tests, Android Lint, signature verification and an emulator install and launch check. [Release](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.0)

See the [product timeline](Docs/Product/Product-Evolution.md) and [branch and source audit](Docs/Product/Branch-History.md) for the paths from the early public APK to the current code.

---

<sub>Made with ❤️ Hamid</sub>
