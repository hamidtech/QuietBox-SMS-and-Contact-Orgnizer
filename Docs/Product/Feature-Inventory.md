# Feature inventory

Each ID names a stable product flow. Existing 2.5.2 behavior is marked baseline. Follow-up preview work belongs to the working branch and is not a public release claim. A research-only item has no live implementation. Find retired items in [removed and out-of-scope features](Rejected-Features.md).

| ID | Feature | Lifecycle | User need | Journey |
| --- | --- | --- | --- | --- |
| `first-launch` | First launch and Welcome | Follow-up preview; approved revision | Understand QuietBox before granting access | [Story](../UserStories/first-launch.md) · [Diagram](../SequenceDiagrams/first-launch.md) |
| `interactive-tutorial` | Interactive Tutorial | Research only | Learn QuietBox through real controls at my own pace | [Story](../UserStories/interactive-tutorial.md) · [Diagram](../SequenceDiagrams/interactive-tutorial.md) |
| `permissions` | Permission management | Implemented in baseline | Understand and recover required and optional Android permissions | [Story](../UserStories/permissions.md) · [Diagram](../SequenceDiagrams/permissions.md) |
| `default-sms` | Default SMS app setup | Implemented in baseline | Read and manage actual device SMS in QuietBox | [Story](../UserStories/default-sms.md) · [Diagram](../SequenceDiagrams/default-sms.md) |
| `inbox` | Inbox and conversation management | Baseline plus follow-up preview; approved revision | Scan my inbox and open a useful thread quickly | [Story](../UserStories/inbox.md) · [Diagram](../SequenceDiagrams/inbox.md) |
| `send-sms` | Send and retry SMS | Implemented in baseline; approved revision | Send my message to the selected destination and know what happened | [Story](../UserStories/send-sms.md) · [Diagram](../SequenceDiagrams/send-sms.md) |
| `receive-sms` | Receive SMS | Baseline plus follow-up preview | Receive a text message with consistent state and alerts | [Story](../UserStories/receive-sms.md) · [Diagram](../SequenceDiagrams/receive-sms.md) |
| `drafts` | Draft management | Implemented in baseline | Resume unsent text for the exact number I intended | [Story](../UserStories/drafts.md) · [Diagram](../SequenceDiagrams/drafts.md) |
| `contacts` | Contact management | Implemented in baseline; approved revision | Inspect, edit, export or safely remove selected contacts | [Story](../UserStories/contacts.md) · [Diagram](../SequenceDiagrams/contacts.md) |
| `multiple-numbers` | Multiple contact numbers | Baseline plus follow-up preview; approved revision | Choose a saved contact's exact endpoint and reply to it | [Story](../UserStories/multiple-numbers.md) · [Diagram](../SequenceDiagrams/multiple-numbers.md) |
| `search` | Inbox and chat search | Baseline plus follow-up preview; approved revision | Find messages without cluttering my inbox | [Story](../UserStories/search.md) · [Diagram](../SequenceDiagrams/search.md) |
| `cleanup` | Message Cleanup | Implemented in baseline; approved revision | Review and organize messages with a safe deletion preview | [Story](../UserStories/cleanup.md) · [Diagram](../SequenceDiagrams/cleanup.md) |
| `spam-detection` | Spam detection and alert suppression | Follow-up preview | Keep explicitly classified spam out of normal views and alerts | [Story](../UserStories/spam-detection.md) · [Diagram](../SequenceDiagrams/spam-detection.md) |
| `spam-candidate` | Spam Candidate review | Follow-up preview | Turn my suspicion into a deliberate sender or keyword decision | [Story](../UserStories/spam-candidate.md) · [Diagram](../SequenceDiagrams/spam-candidate.md) |
| `keyword-classification` | Keyword-based classification | Implemented plus candidate review changes | Automatically organize messages bearing intentional phrases | [Story](../UserStories/keyword-classification.md) · [Diagram](../SequenceDiagrams/keyword-classification.md) |
| `sender-classification` | Sender-based classification | Implemented plus candidate review changes | Classify future messages from this precise sender | [Story](../UserStories/sender-classification.md) · [Diagram](../SequenceDiagrams/sender-classification.md) |
| `persian-model` | Persian promotional SMS model | Implemented in baseline | Review likely Persian promotional messages without uploading inbox data | [Story](../UserStories/persian-model.md) · [Diagram](../SequenceDiagrams/persian-model.md) |
| `model-feedback` | User feedback and learning | Implemented in baseline | Correct a spam suggestion and improve later local results | [Story](../UserStories/model-feedback.md) · [Diagram](../SequenceDiagrams/model-feedback.md) |
| `categories` | Category management | Implemented in baseline | Group related messages and decide whether movement applies to future SMS | [Story](../UserStories/categories.md) · [Diagram](../SequenceDiagrams/categories.md) |
| `otp` | Verification codes and copy | Follow-up preview; approved revision | Recognize and copy a real verification code quickly | [Story](../UserStories/otp.md) · [Diagram](../SequenceDiagrams/otp.md) |
| `notifications` | Grouped conversation notifications | Follow-up preview with vibration defaults and access to Android channel settings; approved revision | See recent messages together and understand their source | [Story](../UserStories/notifications.md) · [Diagram](../SequenceDiagrams/notifications.md) |
| `notification-actions` | Notification reply, delete and spam review | Follow-up preview; approved revision | Act on the intended message directly from the shade | [Story](../UserStories/notification-actions.md) · [Diagram](../SequenceDiagrams/notification-actions.md) |
| `undo` | Undo and recovery | Baseline plus five-second notification preview | Undo a destructive or classification action for the correct scope | [Story](../UserStories/undo.md) · [Diagram](../SequenceDiagrams/undo.md) |
| `pinning` | Pinning and conversation preferences | Implemented in baseline | Keep an important thread easy to find | [Story](../UserStories/pinning.md) · [Diagram](../SequenceDiagrams/pinning.md) |
| `unread` | Unread management | Implemented plus Inbox spam changes | See an accurate count of unread legitimate messages | [Story](../UserStories/unread.md) · [Diagram](../SequenceDiagrams/unread.md) |
| `calls` | Calls and dialer handoff | Implemented in baseline | Call an actual number from contact context | [Story](../UserStories/calls.md) · [Diagram](../SequenceDiagrams/calls.md) |
| `backup-restore` | Local backup and restore | Implemented in baseline | Move QuietBox configuration without exporting my inbox | [Story](../UserStories/backup-restore.md) · [Diagram](../SequenceDiagrams/backup-restore.md) |
| `settings` | Settings and privacy | Implemented in baseline; approved revision | Control app appearance, action defaults and privacy | [Story](../UserStories/settings.md) · [Diagram](../SequenceDiagrams/settings.md) |
| `source-health` | Source Health Dashboard | Baseline plus follow-up preview | Understand where contacts came from and identify important cleanup issues | [Story](../UserStories/source-health.md) · [Diagram](../SequenceDiagrams/source-health.md) |
| `app-update` | Application update | Implemented in baseline | Check for a newer trusted QuietBox build | [Story](../UserStories/app-update.md) · [Diagram](../SequenceDiagrams/app-update.md) |
| `errors` | Error handling and recovery | Cross-cutting | Understand failures and retain a useful next action | [Story](../UserStories/errors.md) · [Diagram](../SequenceDiagrams/errors.md) |
| `focus` | Focus and Insights | Implemented in baseline | Reduce interruptions and review what was filtered | [Story](../UserStories/focus.md) · [Diagram](../SequenceDiagrams/focus.md) |
| `scheduled-sms` | Scheduled SMS | Implemented in baseline; approved revision | Send a message later on the selected SIM | [Story](../UserStories/scheduled-sms.md) · [Diagram](../SequenceDiagrams/scheduled-sms.md) |
| `operator-identification` | Iranian operator allocation and sender type | Follow-up preview | Recognize a number's original allocation while seeing its exact identity | [Story](../UserStories/operator-identification.md) · [Diagram](../SequenceDiagrams/operator-identification.md) |
| `message-details` | Message details and delivery information | Follow-up preview; approved revision | Inspect exact sender or recipient, time, SIM and verified send or delivery result | [Story](../UserStories/message-details.md) · [Diagram](../SequenceDiagrams/message-details.md) |
| `shared-catalog` | Shared filter catalog | Implemented in baseline; approved revision | Review and apply updated categories and filtering rules | [Story](../UserStories/shared-catalog.md) · [Diagram](../SequenceDiagrams/shared-catalog.md) |
| `message-reply` | Reply to a specific SMS | Approved follow-up; verification pending | Answer a message with a readable quote and a link when unambiguous | [Story](../UserStories/message-reply.md) · [Diagram](../SequenceDiagrams/message-reply.md) |
| `local-sms-groups` | Local SMS batch view | Approved follow-up; verification pending | Review separately sent SMS in one local group | [Story](../UserStories/local-sms-groups.md) · [Diagram](../SequenceDiagrams/local-sms-groups.md) |

The [conversation, cleanup and settings revision](../UX/Conversation-and-Cleanup-Revision.md) maps the owner’s approvals to acceptance criteria.

Link the feature ID to the [onboarding review](../UX/Onboarding.md) when discovery, first launch or permissions change.

---

<sub>Made with ❤️ Hamid</sub>
