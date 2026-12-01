# Conversation, cleanup and settings revision

The owner approved this scope for the working preview branch. The rows below describe the intended behavior. Implementation and test evidence belong in the [feature inventory](../Product/Feature-Inventory.md) and [preview acceptance](../QA/Preview-Acceptance.md).

| Request | Surface | Approved behavior |
| --- | --- | --- |
| 1, 6 | Conversation header | Align the avatar and name, then put a known operator in parentheses after the saved name. Leave an unsaved number as the title. An operator can identify a saved endpoint in the number picker only when that contact has a single number for the operator. With repeated or unknown operators, show exact phone numbers. |
| 2 | Reply to one SMS | Offer Reply by button and swipe. Insert a short quote in the outbound SMS. When both devices use QuietBox, link the reply to its parent only if the original can be matched unambiguously. Ambiguous or unavailable originals still show the quote. |
| 3, 4 | Message chronology | Show a short date next to the time for messages outside today, and introduce a divider when the local calendar day changes. |
| 5 | Chat appearance | Offer adjustable background and bubble colors, with original wallpapers inspired by the general style of established messaging apps. Preserve the current appearance as the no-background option. |
| 7 | Search | Improve input and adjacent-control spacing and alignment in conversations and Inbox. Add search for Settings items with access to the matching destination. |
| 8 | Welcome replay | Offer replay in Settings without requiring the first-launch permission flow again. Welcome and the research-only interactive tutorial remain separate product flows. |
| 9, 17 | Cleanup and Blocking | Restore task-oriented filtering by sender or message body in Cleanup. Review matching messages before applying a category or deletion. Give Cleanup and Blocking separate responsibilities and remove duplicate routes where appropriate. |
| 10 | Inbox chronology | Place the row's date and time at the lower edge instead of centering them alongside content. |
| 11 | Recipient selection | Search permitted contacts, suggest recent SMS recipients and allow single or multiple selection. Offer individual conversations and a local group view of the batch. Each endpoint receives its own SMS and inbound replies stay in individual conversations. |
| 12 | Android notification channels | Reflect QuietBox categories in Android's notification settings with English channel names. Resolve each incoming SMS to one channel using category priority when several categories match. Category channel switches control alerts without changing the inbox contents. |
| 13 | Contact-name direction | Render Persian names right-to-left even if a number starts the name. Preserve the existing alignment and isolate the direction of embedded numbers. |
| 14, 15 | Notification shade | Add Mark as read. Keep sender and body visible when a notification expands in the unlocked shade while honoring lock-screen preview settings. |
| 16 | Verification code cleanup | Review detected verification messages after scanning, with an optional sender grouping and selectable results. Deleting a sender group targets only the selected verification messages from that sender. |
| 18 | Swipe settings | Name each affected screen and describe its supported swipe actions. |
| 19 | Filter updates | Continue accepted work after leaving the screen. Persist the success or failure with a reason and make the result dismissible after the user sees it. |
| 20 | Reactions | Show a button beside the message and an emoji-only horizontal picker. Long press continues to reveal message actions. |
| 21 | Contact merge suggestions | Suggest possible duplicates by name, normalized phone number or email. Show the records and account details for review. Treat names as weaker evidence and require the user to decide on cross-account records. |
| 22 | Notification settings | Use a compact, aligned single-row control with a visible permission status and a direct route to Android settings. State and accessibility labels accompany the status color. |
| 23 | Conversation context actions | Anchor the choice near the long press and fit it above or below the touch point to stay within the visible area. Use consistent action icons and offer a text-list preference. |
| Scheduled SMS follow-up | Settings → Scheduled messages | Show the saved contact name as the primary label and the exact destination number in smaller type below it. An unknown endpoint uses the number as its title. Keep the compact row height and leave the one-conversation schedule view distinct from the global queue. |

## Acceptance priorities

- Test the exact SMS endpoint when a contact has multiple numbers. Verify drafts, scheduled records and received replies continue to use that endpoint.
- Validate selection before deleting verification messages or merging contact records. Test one unrelated message from the same sender and one near-match contact in a different account.
- Test notification channel selection with overlapping categories, before and after changing Android preferences, and with the device locked and unlocked.
- Check group partial failures and recipient retry against Android's provider. Preserve successful sends and keep local grouping distinct from the underlying delivery records.
- Exercise every additional visual state at normal and enlarged text sizes in LTR and RTL. Confirm reply and long-press options remain accessible without a gesture.

---

<sub>Made with ❤️ Hamid</sub>
