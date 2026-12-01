# Feature inventory

Each ID names a stable product flow. Baseline refers to 2.5.2 behavior. “Updated in 2.7.0 preview” and “New in 2.7.0 preview” describe code on the working branch. Public release history is in the [changelog](../../CHANGELOG.md). A research-only item has no live implementation. Find retired items in [removed and out-of-scope features](Rejected-Features.md).

| ID | Feature | Lifecycle | User need | Journey |
| --- | --- | --- | --- | --- |
| `first-launch` | First launch and Welcome | Updated in 2.7.0 preview | Understand QuietBox before granting access | [Story](../UserStories/first-launch.md) · [Diagram](../SequenceDiagrams/first-launch.md) |
| `interactive-tutorial` | Interactive Tutorial | Research only | Learn QuietBox through real controls at my own pace | [Story](../UserStories/interactive-tutorial.md) · [Diagram](../SequenceDiagrams/interactive-tutorial.md) |
| `permissions` | Permission management | Implemented in baseline | Understand and recover required and optional Android permissions | [Story](../UserStories/permissions.md) · [Diagram](../SequenceDiagrams/permissions.md) |
| `default-sms` | Default SMS app setup | Implemented in baseline | Read and manage actual device SMS in QuietBox | [Story](../UserStories/default-sms.md) · [Diagram](../SequenceDiagrams/default-sms.md) |
| `inbox` | Inbox and conversation management | Updated in 2.7.0 preview | Scan my inbox and open a useful thread quickly | [Story](../UserStories/inbox.md) · [Diagram](../SequenceDiagrams/inbox.md) |
| `send-sms` | Send and retry SMS | Updated in 2.7.0 preview | Send my message to the selected destination and know what happened | [Story](../UserStories/send-sms.md) · [Diagram](../SequenceDiagrams/send-sms.md) |
| `receive-sms` | Receive SMS | Baseline plus follow-up preview | Receive a text message with consistent state and alerts | [Story](../UserStories/receive-sms.md) · [Diagram](../SequenceDiagrams/receive-sms.md) |
| `drafts` | Draft management | Updated in 2.7.0 preview | Resume unsent text for the exact number I intended | [Story](../UserStories/drafts.md) · [Diagram](../SequenceDiagrams/drafts.md) |
| `contacts` | Contact management | Updated in 2.7.0 preview | Inspect, edit, export or safely remove selected contacts | [Story](../UserStories/contacts.md) · [Diagram](../SequenceDiagrams/contacts.md) |
| `multiple-numbers` | Multiple contact numbers | Updated in 2.7.0 preview | Choose a saved contact's exact endpoint and reply to it | [Story](../UserStories/multiple-numbers.md) · [Diagram](../SequenceDiagrams/multiple-numbers.md) |
| `search` | Inbox and chat search | Updated in 2.7.0 preview | Find messages without cluttering my inbox | [Story](../UserStories/search.md) · [Diagram](../SequenceDiagrams/search.md) |
| `cleanup` | Message Cleanup | Updated in 2.7.0 preview | Review and organize messages with a safe deletion preview | [Story](../UserStories/cleanup.md) · [Diagram](../SequenceDiagrams/cleanup.md) |
| `spam-detection` | Spam detection and alert suppression | Follow-up preview | Keep explicitly classified spam out of normal views and alerts | [Story](../UserStories/spam-detection.md) · [Diagram](../SequenceDiagrams/spam-detection.md) |
| `spam-candidate` | Spam Candidate review | Follow-up preview | Turn my suspicion into a deliberate sender or keyword decision | [Story](../UserStories/spam-candidate.md) · [Diagram](../SequenceDiagrams/spam-candidate.md) |
| `keyword-classification` | Keyword-based classification | Implemented plus candidate review changes | Automatically organize messages bearing intentional phrases | [Story](../UserStories/keyword-classification.md) · [Diagram](../SequenceDiagrams/keyword-classification.md) |
| `sender-classification` | Sender-based classification | Implemented plus candidate review changes | Classify future messages from this precise sender | [Story](../UserStories/sender-classification.md) · [Diagram](../SequenceDiagrams/sender-classification.md) |
| `persian-model` | Persian promotional SMS model | Implemented in baseline | Review likely Persian promotional messages without uploading inbox data | [Story](../UserStories/persian-model.md) · [Diagram](../SequenceDiagrams/persian-model.md) |
| `model-feedback` | User feedback and learning | Implemented in baseline | Correct a spam suggestion and improve later local results | [Story](../UserStories/model-feedback.md) · [Diagram](../SequenceDiagrams/model-feedback.md) |
| `categories` | Category management | Implemented in baseline | Group related messages and decide whether movement applies to future SMS | [Story](../UserStories/categories.md) · [Diagram](../SequenceDiagrams/categories.md) |
| `otp` | Verification codes and copy | Updated in 2.7.0 preview | Recognize and copy a real verification code quickly | [Story](../UserStories/otp.md) · [Diagram](../SequenceDiagrams/otp.md) |
| `notifications` | Grouped conversation notifications | Updated in 2.7.0 preview | See recent messages together and understand their source | [Story](../UserStories/notifications.md) · [Diagram](../SequenceDiagrams/notifications.md) |
| `notification-actions` | Notification reply, delete, mark as read and spam review | Updated in 2.7.0 preview | Act on the intended message directly from the shade | [Story](../UserStories/notification-actions.md) · [Diagram](../SequenceDiagrams/notification-actions.md) |
| `undo` | Undo and recovery | Baseline plus five-second notification preview | Undo a destructive or classification action for the correct scope | [Story](../UserStories/undo.md) · [Diagram](../SequenceDiagrams/undo.md) |
| `pinning` | Pinning and conversation preferences | Implemented in baseline | Keep an important thread easy to find | [Story](../UserStories/pinning.md) · [Diagram](../SequenceDiagrams/pinning.md) |
| `unread` | Unread management | Implemented plus Inbox spam changes | See an accurate count of unread legitimate messages | [Story](../UserStories/unread.md) · [Diagram](../SequenceDiagrams/unread.md) |
| `calls` | Calls and dialer handoff | Implemented in baseline | Call an actual number from contact context | [Story](../UserStories/calls.md) · [Diagram](../SequenceDiagrams/calls.md) |
| `backup-restore` | Local backup and restore | Implemented in baseline | Move QuietBox configuration without exporting my inbox | [Story](../UserStories/backup-restore.md) · [Diagram](../SequenceDiagrams/backup-restore.md) |
| `settings` | Settings and privacy | Updated in 2.7.0 preview | Control app appearance, action defaults and privacy | [Story](../UserStories/settings.md) · [Diagram](../SequenceDiagrams/settings.md) |
| `source-health` | Source Health Dashboard | Baseline plus follow-up preview | Understand where contacts came from and identify important cleanup issues | [Story](../UserStories/source-health.md) · [Diagram](../SequenceDiagrams/source-health.md) |
| `app-update` | Application update | Implemented in baseline | Check for a newer trusted QuietBox build | [Story](../UserStories/app-update.md) · [Diagram](../SequenceDiagrams/app-update.md) |
| `errors` | Error handling and recovery | Cross-cutting | Understand failures and retain a useful next action | [Story](../UserStories/errors.md) · [Diagram](../SequenceDiagrams/errors.md) |
| `focus` | Focus and Insights | Implemented in baseline | Reduce interruptions and review what was filtered | [Story](../UserStories/focus.md) · [Diagram](../SequenceDiagrams/focus.md) |
| `scheduled-sms` | Scheduled SMS | Updated in 2.7.0 preview | Send a message later on the selected SIM | [Story](../UserStories/scheduled-sms.md) · [Diagram](../SequenceDiagrams/scheduled-sms.md) |
| `operator-identification` | Iranian operator allocation and sender type | Follow-up preview | Recognize a number's original allocation while seeing its exact identity | [Story](../UserStories/operator-identification.md) · [Diagram](../SequenceDiagrams/operator-identification.md) |
| `message-details` | Message details and delivery information | Updated in 2.7.0 preview | Inspect exact sender or recipient, time, SIM and verified send or delivery result | [Story](../UserStories/message-details.md) · [Diagram](../SequenceDiagrams/message-details.md) |
| `shared-catalog` | Shared filter catalog | Updated in 2.7.0 preview | Review and apply updated categories and filtering rules | [Story](../UserStories/shared-catalog.md) · [Diagram](../SequenceDiagrams/shared-catalog.md) |
| `message-reply` | Reply to a specific SMS | New in 2.7.0 preview | Answer a message with a readable quote and a link when unambiguous | [Story](../UserStories/message-reply.md) · [Diagram](../SequenceDiagrams/message-reply.md) |
| `local-sms-groups` | Local SMS batch view | New in 2.7.0 preview | Review separately sent SMS in one local group | [Story](../UserStories/local-sms-groups.md) · [Diagram](../SequenceDiagrams/local-sms-groups.md) |

The [conversation, cleanup and settings revision](../UX/Conversation-and-Cleanup-Revision.md) maps the owner’s approvals to implemented behavior and acceptance criteria.

Link the feature ID to the [onboarding review](../UX/Onboarding.md) when discovery, first launch or permissions change.

---

<sub>Made with ❤️ Hamid</sub>
