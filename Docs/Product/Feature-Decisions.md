# Feature decisions

| Owner decision or implemented choice | Product reason | Consequence |
| --- | --- | --- |
| Take the Android default SMS role | Reply, read-state changes and deletion should apply to the actual inbox. | Provider writes are role-gated. The setup explains the SMS-only scope. |
| Prioritize conversations | The most common action is finding and replying to a person. | Cleanup becomes a distinct destination. Pins, unread states and category tags support scanning. |
| Default to narrowly scoped destructive actions | A single accidental action should not remove unrelated messages or hidden contacts. | Confirm explicit scope, use reversible SMS operations and show the contact deletion target list. |
| Keep drafts by exact destination | A contact may have multiple numbers and a single display name. | Switching numbers retrieves the appropriate draft. Shared text and Forward use a separate editing path. |
| Keep automatic spam detection advisory | Service messages and verification codes may reuse promotional language. | Explicit user rules and candidate review are separate. Own-device feedback is local. |
| Keep welcome separate from training | Introduction and hands-on feature discovery serve different goals. | The Welcome can ship independently. Interactive Tutorial requires explicit approval and separate state. |
| Treat carrier indicators as evidence | SMS submission and carrier delivery have different meanings. | No read receipt is inferred. The UI displays only dates and subscription fields available to the application. |
| Consult numbering allocations when available | National and international forms can represent the same Iranian number. | Prefix denotes the initial allocation; portability can change the current operator. |
| Model grouped sending as a local view over individual SMS | A multi-recipient compose needs a single place to review the outgoing text and results. | Each phone number gets its own SMS. The local group can show status per endpoint, while incoming replies remain in independent conversations. |
| Use an interoperable quote for replies | A reply should remain understandable in an ordinary SMS app. | QuietBox can link a reply to a unique earlier message excerpt in the displayed conversation. |
| Require review before merging contact suggestions | A shared name can represent unrelated people, and records can be owned by different accounts. | Show evidence and source accounts. Require confirmation and Contacts edit access before Android links the records, preserving their accounts. |
| Resolve one notification channel per incoming SMS | Several classification rules can match the same message. | Existing channel selection remains distinct from inherited app policy. Smart Views do not create alerts and Android controls channel behavior. [Category architecture](../Architecture/Category-Experience.md#android-notification-policy) |
| Keep notification audio within Android policy | A connected output is insufficient evidence of private playback. | Silent-mode headphone audio requires a verified exclusive route and a safe disconnection path before it can be enabled. |
| Stage functionality and visual identity separately | Search, upgrades and core interaction defects require measurable regression coverage. | 2.8.1 is held for functional review. The broader redesign remains a later milestone. |

The owner approved the [conversation, cleanup and settings revision](../UX/Conversation-and-Cleanup-Revision.md). Its acceptance criteria identify device and interaction checks for the current implementation.

Scope comes from documented behavior, explicit requirements and the [decision log](../Architecture/ADRs/README.md). Where an early rationale is absent, the [story](Product-Story.md) treats it as an interpretation of available evidence.

---

<sub>Made with ❤️ Hamid</sub>
