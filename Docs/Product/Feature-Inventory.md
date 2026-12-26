# Feature inventory

Each ID names a stable product flow. “Implemented” describes the current app source. Public release history is in the [changelog](../../CHANGELOG.md). Consult [QA evidence](../QA/Regression-Baseline.md) for verified builds and scenarios. Find retired items in [removed and out-of-scope features](Rejected-Features.md).

| ID | Feature | Lifecycle | User need | Journey |
| --- | --- | --- | --- | --- |
| `first-launch` | First launch and Welcome | Implemented | Understand QuietBox, automatic categories, Inbox personalization and local data handling before granting access | [Story](../UserStories/first-launch.md) · [Diagram](../SequenceDiagrams/first-launch.md) · [Artwork](../DesignSystem/Illustration-Guidelines.md) |
| `interactive-tutorial` | Interactive Tutorial | Sandbox implemented; [full scenario and device acceptance pending](QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p) | Practice QuietBox controls on synthetic examples at my own pace | [Story](../UserStories/interactive-tutorial.md) · [Diagram](../SequenceDiagrams/interactive-tutorial.md) |
| `permissions` | Permission management | Implemented | Review SMS data use before consent and recover required or optional Android access | [Story](../UserStories/permissions.md) · [Diagram](../SequenceDiagrams/permissions.md) |
| `default-sms` | Default SMS app setup | Implemented | Read and manage actual device SMS in QuietBox | [Story](../UserStories/default-sms.md) · [Diagram](../SequenceDiagrams/default-sms.md) |
| `inbox` | Inbox and conversation management | Implemented; 3.2 performance verification pending | Scan my inbox, control bulk read scope and open older SMS when needed | [Story](../UserStories/inbox.md) · [Diagram](../SequenceDiagrams/inbox.md) |
| `private-inbox` | Private Inbox | Approved prototype; verification pending | Hide a whole contact and its messages from ordinary QuietBox surfaces and review them after authentication | [Story](../UserStories/private-inbox.md) · [Diagram](../SequenceDiagrams/private-inbox.md) |
| `send-sms` | Send and retry SMS | Implemented | Open the exact recipient from the composer or Quick Message widget, and know the outcome of an explicit send | [Story](../UserStories/send-sms.md) · [Diagram](../SequenceDiagrams/send-sms.md) |
| `receive-sms` | Receive SMS | Implemented | Receive a text message with consistent state and alerts | [Story](../UserStories/receive-sms.md) · [Diagram](../SequenceDiagrams/receive-sms.md) |
| `drafts` | Draft management | Implemented | Resume unsent text for the exact number I intended | [Story](../UserStories/drafts.md) · [Diagram](../SequenceDiagrams/drafts.md) |
| `contacts` | Contact management | Implemented | Inspect, edit, export or safely remove selected contacts | [Story](../UserStories/contacts.md) · [Diagram](../SequenceDiagrams/contacts.md) |
| `multiple-numbers` | Multiple contact numbers | Implemented; 3.2 verification pending | Choose a saved contact's exact endpoint and reply to it | [Story](../UserStories/multiple-numbers.md) · [Diagram](../SequenceDiagrams/multiple-numbers.md) |
| `search` | Inbox and chat search | Implemented; 3.2 verification pending | Find messages without cluttering my inbox | [Story](../UserStories/search.md) · [Diagram](../SequenceDiagrams/search.md) |
| `cleanup` | Message Cleanup | Implemented | Review and organize messages with a safe deletion preview | [Story](../UserStories/cleanup.md) · [Diagram](../SequenceDiagrams/cleanup.md) |
| `spam-detection` | Spam detection and alert suppression | Implemented | Apply explicit Spam and Blocked decisions while preserving the original SMS | [Story](../UserStories/spam-detection.md) · [Diagram](../SequenceDiagrams/spam-detection.md) |
| `spam-candidate` | Spam Candidate review | Implemented | Review an individual SMS or open the counted weekly review from Inbox and confirm which messages change | [Story](../UserStories/spam-candidate.md) · [Diagram](../SequenceDiagrams/spam-candidate.md) |
| `keyword-classification` | Keyword-based classification | Implemented | Organize messages by local rules, inspect sender conflicts and reverse tracked changes | [Story](../UserStories/keyword-classification.md) · [Diagram](../SequenceDiagrams/keyword-classification.md) |
| `sender-classification` | Sender-based classification | Implemented | Organize or block SMS from the exact selected sender | [Story](../UserStories/sender-classification.md) · [Diagram](../SequenceDiagrams/sender-classification.md) |
| `persian-model` | Persian promotional SMS model | Implemented | Review likely Persian promotional messages without uploading inbox data | [Story](../UserStories/persian-model.md) · [Diagram](../SequenceDiagrams/persian-model.md) |
| `model-feedback` | User feedback and learning | Implemented | Correct a spam suggestion and improve later local results | [Story](../UserStories/model-feedback.md) · [Diagram](../SequenceDiagrams/model-feedback.md) |
| `categories` | Category management | Implemented | Separate sender identity from message intent and choose the exact scope of a category assignment | [Story](../UserStories/categories.md) · [Diagram](../SequenceDiagrams/categories.md) · [Category Experience acceptance](../QA/Category-Experience.md) |
| `otp` | Verification codes and copy | Implemented; 3.2 verification pending | Recognize and copy a real verification code quickly | [Story](../UserStories/otp.md) · [Diagram](../SequenceDiagrams/otp.md) |
| `notifications` | Grouped conversation notifications | Implemented | See grouped messages with compatible conversation alerts, optional bubbles and configurable privacy | [Story](../UserStories/notifications.md) · [Diagram](../SequenceDiagrams/notifications.md) |
| `notification-actions` | Notification reply, delete, mark as read and spam review | Implemented | Act on the intended message directly from the shade | [Story](../UserStories/notification-actions.md) · [Diagram](../SequenceDiagrams/notification-actions.md) |
| `undo` | Undo and recovery | Implemented | Undo a destructive or classification action for the correct scope | [Story](../UserStories/undo.md) · [Diagram](../SequenceDiagrams/undo.md) |
| `pinning` | Pinning and conversation preferences | Implemented | Keep an important thread easy to find | [Story](../UserStories/pinning.md) · [Diagram](../SequenceDiagrams/pinning.md) |
| `unread` | Unread management | Implemented | Open a dedicated Inbox scope and see an accurate count of unread legitimate messages | [Story](../UserStories/unread.md) · [Diagram](../SequenceDiagrams/unread.md) |
| `calls` | Calls and dialer handoff | Implemented | Call an actual number from contact context | [Story](../UserStories/calls.md) · [Diagram](../SequenceDiagrams/calls.md) |
| `backup-restore` | Local backup and restore | Implemented, recovery incomplete | Back up configuration separately or explicitly include my SMS history | [Story](../UserStories/backup-restore.md) · [Diagram](../SequenceDiagrams/backup-restore.md) |
| `settings` | Settings and privacy | Implemented; App Lock prototype verification pending | Control app appearance, action defaults and privacy. | [Story](../UserStories/settings.md) · [Diagram](../SequenceDiagrams/settings.md) |
| `source-health` | Source Health Dashboard | Implemented | Understand where contacts came from and identify important cleanup issues | [Story](../UserStories/source-health.md) · [Diagram](../SequenceDiagrams/source-health.md) |
| `app-update` | Application update | Implemented | Check for a newer stable GitHub release and open its page, or open the listing from a Play-configured build | [Story](../UserStories/app-update.md) · [Diagram](../SequenceDiagrams/app-update.md) |
| `errors` | Error handling and recovery | Cross-cutting | Understand failures and retain a useful next action | [Story](../UserStories/errors.md) · [Diagram](../SequenceDiagrams/errors.md) |
| `focus` | Focus and Insights | Implemented | Reduce interruptions and review what was filtered | [Story](../UserStories/focus.md) · [Diagram](../SequenceDiagrams/focus.md) |
| `scheduled-sms` | Scheduled SMS | Implemented | Send a message later on the selected SIM | [Story](../UserStories/scheduled-sms.md) · [Diagram](../SequenceDiagrams/scheduled-sms.md) |
| `operator-identification` | Iranian operator allocation and sender type | Implemented | Recognize a number's original allocation while seeing its exact identity | [Story](../UserStories/operator-identification.md) · [Diagram](../SequenceDiagrams/operator-identification.md) |
| `message-details` | Message details and delivery information | Implemented | Inspect exact sender or recipient, time, SIM and verified send or delivery result | [Story](../UserStories/message-details.md) · [Diagram](../SequenceDiagrams/message-details.md) |
| `shared-catalog` | Shared filter catalog | Implemented | Review and apply updated categories and filtering rules | [Story](../UserStories/shared-catalog.md) · [Diagram](../SequenceDiagrams/shared-catalog.md) |
| `message-reply` | Reply to a specific SMS | Implemented; 3.2 verification pending | Answer a message with a readable quote and a link when unambiguous | [Story](../UserStories/message-reply.md) · [Diagram](../SequenceDiagrams/message-reply.md) |
| `local-sms-groups` | Local SMS batch view | Implemented | Review separately sent SMS in local groups from Conversations settings | [Story](../UserStories/local-sms-groups.md) · [Diagram](../SequenceDiagrams/local-sms-groups.md) |

## 2.9.0 preview review scope

| Journey | Acceptance target |
| --- | --- |
| [Notifications](../UserStories/notifications.md) | Keep the saved name or sender address visible when an unlocked notification expands, including on Samsung One UI. |
| [Inbox](../UserStories/inbox.md) | Place each day divider above its first displayed SMS. Preserve category, filter and scroll state on return from chat. |
| [Categories](../UserStories/categories.md) | Verify the seven phases against the [Category Experience matrix](../QA/Category-Experience.md). |
| [Settings](../UserStories/settings.md) | Group related destinations, give all destinations clear icons with labels, and preserve search and navigation. |

## 2.8.1 review scope

| Journey | Release acceptance target |
| --- | --- |
| [Search](../UserStories/search.md) and [Cleanup](../UserStories/cleanup.md) | Keep the query stable through filtering and recomposition. Preserve access to filter inputs with the software keyboard open. |
| [Message reply](../UserStories/message-reply.md) and [Inbox](../UserStories/inbox.md) | Move the full message row during reply swipes, preserve long-press reply and support a direct return to the newest SMS. |
| [First launch](../UserStories/first-launch.md), [Categories](../UserStories/categories.md) and [Spam Candidate](../UserStories/spam-candidate.md) | Show automatic sender grouping and the notification or chat entry points for sender and keyword review before access setup. |
| [Send SMS](../UserStories/send-sms.md) | Keep wrapped Persian and English drafts aligned to their reading edge across interface directions. |
| [Operator identification](../UserStories/operator-identification.md) | Let the user change metadata between original operator allocation and exact remote number, with a number fallback. |
| [Multiple numbers](../UserStories/multiple-numbers.md) and [Local groups](../UserStories/local-sms-groups.md) | Offer Android's contact picker alongside manual entry. Keep group sends as independent SMS and local history. |
| [Settings and privacy](../UserStories/settings.md), [Pinning](../UserStories/pinning.md), and [App update](../UserStories/app-update.md) | Preserve existing conversation organization and preferences when installing a signed update. Package offline wallpapers with documented provenance. |
| [Notifications](../UserStories/notifications.md) and [Notification actions](../UserStories/notification-actions.md) | Preserve identity and act only on the intended alert. Check heads-up, lock-screen and AOD behavior by Android settings and device. |

The [conversation, cleanup and settings revision](../UX/Conversation-and-Cleanup-Revision.md) maps the owner’s approvals to implemented behavior and acceptance criteria.

Link the feature ID to the [onboarding review](../UX/Onboarding.md) when discovery, first launch or permissions change.

## QuietBox 3.2 development acceptance

The existing feature IDs cover the new behavior: `otp` (B01, #111), `search` (B02, #110), `multiple-numbers` (B03, #86), `message-reply` (B04, #109), `inbox` (performance, #95), and `private-inbox` (#98; privacy review #105). Code changes are not a device pass. See [3.2 acceptance](QuietBox-3.2-Acceptance.md) for owner and regression checks.

---

<sub>Made with ❤️ Hamid</sub>
