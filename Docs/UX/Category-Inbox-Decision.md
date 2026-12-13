# Category Inbox navigation decision

## Owner-approved interaction

The sparkle button in Inbox opens **Category Explorer**. Select a category to see its messages in the category Inbox. This starts a fresh scope with both read and unread conversations. Normal category eligibility still applies, so confirmed spam and archived conversations stay in their own folders. The title shows the category path, including when there are no messages.

The toolbar Back action and Android Back return to the Explorer parent that was visible before selection. A separate **All messages** action returns to the main Inbox with All selected. Opening a conversation from the category Inbox and returning first takes the user back to that category Inbox. Saved Smart Views remain accessible through the Explorer utility.

## Scope and intent

| User intent | Destination | Effect |
| --- | --- | --- |
| Browse active conversations | **All** | Shows eligible conversations regardless of read state or category. |
| Catch up on unread conversations | **Unread** | Selects the global unread scope. A second tap keeps Unread selected and returns to the first conversation. |
| Inspect messages grouped by sender or topic | **Category Explorer → category Inbox** | Opens its own message list. Existing quick filters and searches from the main Inbox do not narrow this list. |
| Reuse a deliberate combination | **Category Explorer → Smart Views** | Opens the saved-view utility. Its criteria can intentionally combine category, unread and other supported filters. |
| Review messages classified as spam | **Spam** | Opens the existing spam folder and its review or restore actions. It does not change the category rules. |
| Decide how to handle a suspicious message | **Spam candidate** | Opens a review action for an eligible message. The user can choose a spam action or a keyword rule scoped to a normal category. |

Selecting a category is a read-only navigation action. Moving messages, changing rules and reviewing a Spam candidate are explicit actions with their own consequences. A mixed thread can appear in both ordinary Inbox and Spam, with the respective message eligibility applied in each place.

## Research and rationale

Android's navigation model returns to the prior destination when the user goes Back. Preserving the Explorer parent applies the same principle when the user inspects multiple categories in a branch. [Android navigation basics](https://developer.android.com/guide/navigation/navigation-3/basics)

Gmail presents categories as a way to organize messages within an Inbox. Google Messages gives spam review a distinct destination. These are interaction references for keeping a read-only category browse action separate from a spam judgment. QuietBox retains its own local classification, alert and rule behavior. [Gmail categories](https://support.google.com/mail/answer/3094499) · [Google Messages spam and blocked](https://support.google.com/messages/answer/7029021)

The design inference is that users can predict which state will change when destination labels name the task and Back restores their place. Verify this by observing users who need to inspect two categories under the same parent and then return to All.

## Verification

Exercise the [Category Experience matrix](../QA/Category-Experience.md#regression-checks) with synthetic messages in the candidate. Verify TalkBack announces the scope and Back/All messages actions separately. Repeat at compact width, large font and with Persian RTL. Record each result against the tested commit. A design decision establishes expected behavior; runtime verification requires evidence from the candidate.

---

<sub>Made with ❤️ Hamid</sub>
