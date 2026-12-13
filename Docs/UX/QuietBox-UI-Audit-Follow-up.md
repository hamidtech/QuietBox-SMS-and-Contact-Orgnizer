# QuietBox UI audit follow-up

This ledger records source changes for UX-01 through UX-16 on `development/quietbox-3.0-audit-fixes`. Each acceptance item remains open. This round used source review only, with no build, emulator, physical-device, accessibility, or performance measurements. Prior alpha.2 evidence belongs to the baseline. See the [Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md) and [device matrix](../QA/Device-Compatibility-Matrix.md).

| ID | Source change | Acceptance still open |
| --- | --- | --- |
| UX-01 | The default active Inbox reuses indexed previews with archive exclusion and pinned ordering when needed. Other filters keep the full matching path. An Android 10+ async trace marks index construction. `ConversationIndex.kt` and `QuietBoxViewModel.kt`, #95. | Measure first visible content and input readiness at cold launch, warm open, and return from chat on the same populated installation. |
| UX-02 | Notification presentation refresh resolves the current sender photo and launcher fallback again. Inline actions retain broadcast delivery. Grouped deletion still opens scope confirmation. `LocalNotificationHelper.kt`, #83. | Verify photos, fallback, and two consecutive inline actions on the same shade across lock states and OEMs. |
| UX-03 | English and Persian resources cover the changed backup, notification, widget setup, review, and navigation labels and feedback. `audit_ux_strings.xml`, #96. | Verify formatting, mixed-script values, direction, and remaining untranslated controls beyond the changed surfaces. |
| UX-04 | The restore preview scrolls independently of Restore and Cancel. Scope, archive-only SMS, and draft and schedule notices remain in the preview. `BackupSettings.kt`, #97. | Reach every summary line and both actions at 200% font scale in portrait, landscape, and split screen. |
| UX-05 | The weekly category picker, alert category and intent pickers, and bulk contact deletion preview size their lists against the window height. #96. | Verify scroll to the last item, selection, and return focus when the window or keyboard reduces available space. |
| UX-06 | The pinned weekly review toolbar exposes the selection count, Select all or Clear selection, and one Actions menu. Scope confirmation still follows the selected action. `WeeklySpamReviewScreen.kt`, #93. | At 320 dp and 200% text, confirm the available actions and an interactive list row are reachable in Persian and English. |
| UX-07 | Inbox draft addresses are bidirectionally wrapped, conversation names align to the start edge, and chat metadata uses content-directed text. #96. | Inspect mixed RTL/LTR names, `+` phone numbers, timestamps, OTPs, and links in each affected surface. |
| UX-08 | Backup feedback uses the app snackbar host. Weekly review reports the applied count above the list in a polite live region. #96. | Verify progress, result visibility, announcements, and retry guidance while scrolled away from the start. |
| UX-09 | Inbox rows and ordinary chat bubbles expose an options button alongside existing gestures. The Inbox popup requests focus back on dismissal. #86, #96. | Verify menu access without gestures and focus restoration with TalkBack and a keyboard, including after selection and dismissal. |
| UX-10 | Insights offers textual hourly counts and lets a user choose the same hour from a menu. Chart tap lookup tolerates an absent bucket. `InsightsScreen.kt`, #96. | Compare the chart, text values, and reading order without relying on color. |
| UX-11 | Outgoing bubble ink checks a 4.5:1 ratio against its fill and switches to black or white when the preferred ink falls short. `ChatWallpaper.kt`, #96. | Verify actual rendered text, links, disabled controls, incoming bubbles, wallpaper, and custom color combinations. |
| UX-12 | Navigation, Inbox item and scroll motion, chat message motion, and the Focus progress ring respect disabled system animations in their updated paths. `QuietBoxMotion.kt`, #96. | Verify system duration zero, preference combinations, rapid Back, rotation, and scroll anchors. |
| UX-13 | Tutorial lessons now identify their guidance mode. The map below records the actual interaction or preview and its live flow. #21. | Verify all mapped scenarios, offline use before granting access, reset and exit, and no changes to real SMS, contacts, or settings. |
| UX-14 | Conversation, Cleanup, and grouped-notification confirmations label recoverable actions **Move to Trash**. Scope labels distinguish the latest items, represented notification messages, and optional full conversation history. #84, #96. | Verify exact counts and targets, the five-minute recovery window, and the separate permanent contact removal path. |
| UX-15 | Compact Inbox puts New message, Cleanup, and Settings in overflow while keeping Search and Weekly review available. `ConversationsScreen.kt`, #96. | Check the title, horizontal category chips, and all toolbar actions at 320 dp, 200% text, and with TalkBack. |
| UX-16 | Chat messages and composer share a centered content column up to 720 dp. Wallpaper remains full-screen. `SmsComposer.kt`, #96. | Verify readable width, control reach, keyboard insets, and scrolling on tablets and split screen. |

## Persian localization follow-up

The next source batch moves user-facing labels and selected formatted messages into English and Persian resources for Inbox selection and message management, chat filters and retry, SIM preference, scheduled actions, notification headers, privacy settings, and Trash. The mixed-language appearance sample remains intentional. This work does not establish complete locale coverage or runtime layout acceptance.

## Tutorial lesson evidence

The [lesson registry](../../app/src/main/java/com/example/ui/screens/InteractiveTutorial.kt) maps the 38 [feature IDs](../Product/Feature-Inventory.md) to ten lessons. A lesson labeled **Interactive practice** changes sample state or lets the user operate a sample control. It can also explain live features that have no equivalent in the sandbox. **Guided preview** presents a local explanation and result. Practice uses bundled fixtures and session state without access to platform launchers, permissions, or message and contact stores.

| Lesson | Sandbox interaction or preview | Corresponding live flow |
| --- | --- | --- |
| Access | Guided preview of access choices and their effects. | [Welcome](../UserStories/first-launch.md) and [permissions](../UserStories/permissions.md). |
| Inbox and search | Open sample threads to mark them read, search, and pin the sample conversation. Incoming delivery is explained. | [Inbox](../UserStories/inbox.md), [search](../UserStories/search.md), and [pinning](../UserStories/pinning.md). |
| Contacts | Browse the sample contact and switch its two endpoints. Dialer and device contact handoffs are described. | [Contacts](../UserStories/contacts.md) and [multiple numbers](../UserStories/multiple-numbers.md). |
| Communication | Compose and send a sample message in the practice view. The two endpoints have separate drafts and sent lists. Real SIM, delivery, schedule, and group behavior are explained. | [Send](../UserStories/send-sms.md), [drafts](../UserStories/drafts.md), and [schedules](../UserStories/scheduled-sms.md). |
| Categories | Filter sample banking messages and return to all messages. Smart Views and assignment options are explained. | [Categories](../UserStories/categories.md). |
| Alerts | Mark the sample verification-code alert read. Platform notification shade, reply, and widget handoffs are explained. | [Notifications](../UserStories/notifications.md), [notification actions](../UserStories/notification-actions.md), and [OTP](../UserStories/otp.md). |
| Spam | Move the sample offer to Spam and undo. Weekly actions and model feedback are explained. | [Spam review](../UserStories/spam-candidate.md) and [model feedback](../UserStories/model-feedback.md). |
| Rules | Guided preview of exact sender impact, rule scope, and catalog behavior. | [Sender rules](../UserStories/sender-classification.md), [keyword rules](../UserStories/keyword-classification.md), and [catalog](../UserStories/shared-catalog.md). |
| Cleanup | Move the sample message to Trash and undo. | [Cleanup](../UserStories/cleanup.md) and [Undo](../UserStories/undo.md). |
| Privacy | Guided preview of backup scope, Focus, and privacy settings with no export or restore. | [Settings](../UserStories/settings.md), [Focus](../UserStories/focus.md), and [backup](../UserStories/backup-restore.md). |

## Android and SMS benchmark follow-up

The [benchmark issue #102](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/102) tracks these findings in priority order. The alpha.3 source establishes the discrepancies below. Device and carrier results require separate evidence.

| Priority | Feature | Source finding | Regression acceptance |
| --- | --- | --- | --- |
| P1 | `send-sms`, `local-sms-groups` | A send can fail after a provider row exists and the Android handoff has begun. The group path currently puts that endpoint back into the retryable draft with definite failures. Treat a prepared but unconfirmed handoff as an uncertain attempt, retain its provider identity, and keep only known-unsent recipients in the retryable draft. | Submit a synthetic batch with one accepted handoff, one explicit pre-submit failure, and one uncertain handoff. Verify that the uncertain attempt remains visible, only the known-unsent endpoint is in the remaining draft, and a late callback reconciles the original attempt. |
| P1 | `scheduled-sms` | A restore intentionally clears the recorded subscription ID. Alpha.3 can re-arm the item through Edit without choosing a line, leaving dispatch to resolve the then-current preference or system default. Require an active SIM choice before re-arming a restored schedule and enforce it at the scheduling boundary. #81, #82. | Restore an entry and verify Edit requires an explicit active line. Confirm that dispatch uses the chosen line and does not fall back if the line is unavailable. Include missing phone access, a changed system default, and an unchanged legacy pending schedule. |
| P1 | `inbox`, `unread` | Select all currently extends the previous selection with rows from the current result. The retained selection can outlive the view that produced it. The bulk menu archives active conversations without offering the matching bulk restore for archived ones. Bind selection to its view, display a localized count and clear action, and scope archive and restore to the selected eligible rows. | Select from an active view and a filtered archived view. Change search, refresh rows, and verify stale or hidden selections cannot become action targets. Check that each archive or restore affects its confirmed scope, and that selected, current-view, and entire-Inbox Read remain distinct. |
| P2 | `contacts`, `multiple-numbers` | A contact Cleanup card exposes separate click and toggle handlers for the same selection; the recipient picker's label is outside its checkbox action. Use one checkbox-role selection target per row, with distinct actions for editing or opening a thread. | With touch and TalkBack, tap the label and checkbox separately and observe one state change each time. Verify exact number selection, search retention, visible-only bulk scope, and accessible Select all and Clear selection labels. |

Queued, sent, and delivered are different states. Android reports a send result through the send callback and supplies a separate delivery callback when available. Keep uncertain attempts visible for reconciliation and exclude them from the known-unsent recipients. [Android SmsManager reference](https://developer.android.com/reference/android/telephony/SmsManager)

Use one Compose toggleable row with checkbox semantics and a decorative checkbox. Keep row actions separate and preserve at least 48 dp target size. On compact screens, place less-used contextual actions in overflow while keeping selection count and clear control reachable. [Compose checkbox codelab](https://developer.android.com/codelabs/jetpack-compose-accessibility) · [Compose touch targets](https://developer.android.com/develop/ui/compose/accessibility/api-defaults) · [Material toolbar guidance](https://m3.material.io/components/toolbars/guidelines)

### Device and carrier follow-up

- SMS requires a physical run with controlled recipients and two active lines. Verify multipart and mixed-script SMS, late callbacks, real delivery reports, role or SIM changes, and restart during submission. On Samsung One UI and another available OEM, verify inline shade behavior and notification privacy separately.
- Verify restored schedule line selection with two SIMs. Remove the selected line after re-arming and check that it yields an actionable failure. Repeat after reboot and while Android defers jobs.
- Record first visible conversations and the point at which input responds on the same populated installation for cold launch, warm return, and return from chat. Record Android version, device, dataset size, and separate the index trace from display timing. Report measured outcomes against the [device matrix](../QA/Device-Compatibility-Matrix.md).

---

<sub>Made with ❤️ Hamid</sub>
