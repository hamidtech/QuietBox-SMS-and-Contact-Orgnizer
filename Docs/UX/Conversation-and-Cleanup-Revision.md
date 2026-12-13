# Conversation, cleanup and settings revision

This historical revision records the conversation, cleanup and settings controls reviewed for the 2.8.0 release line. The category branch revises alert policy and recovery. [Current notification guide](Notifications-and-Recovery.md) See the [feature inventory](../Product/Feature-Inventory.md) for implementation status and [QA evidence](../QA/Regression-Baseline.md) for verified results.

| Request | Surface | Behavior |
| --- | --- | --- |
| 1, 6 | Conversation header | Align the avatar and name, then put a known operator in parentheses after the saved name. Leave an unsaved number as the title. An operator can identify a saved endpoint in the number picker only when that contact has a single number for the operator. With repeated or unknown operators, show exact phone numbers. |
| 2 | Reply to one SMS | Offer Reply through a message action and by swiping either direction when **Swipe to reply in chat** is enabled. Send a readable text quote of up to 48 characters. QuietBox links to an earlier message only when its excerpt uniquely matches in the displayed conversation. |
| 3, 4 | Message chronology | Show a short date next to the time for messages outside today, and introduce a divider when the local calendar day changes. |
| 5 | Chat appearance | Offer adjustable background and bubble colors, with original wallpapers inspired by the general style of established messaging apps. Preserve the current appearance as the no-background option. |
| 7 | Search | Improve input and adjacent-control spacing and alignment in conversations and Inbox. Add search for Settings items with access to the matching destination. |
| 8 | Welcome replay | Offer replay in Settings without requiring the first-launch permission flow again. Welcome and the research-only interactive tutorial remain separate product flows. |
| 9, 17 | Cleanup and Blocking | Open **Review messages** for Spam inbox, the Persian spam scan or search by sender and body. Review selected results before changing priority or staging deletion. **Blocklist** manages future incoming SMS, with separate switches and confirmation before rule deletion. |
| 10 | Inbox chronology | Place the row's date and time at the lower edge instead of centering them alongside content. |
| 11 | Recipient selection | Search permitted contacts, suggest recent SMS recipients and allow single or multiple selection. Offer individual sending or a local group history. Each endpoint receives its own SMS, and inbound replies stay in individual conversations. Group drafts retain selected destinations. Submitted destinations are removed from a partial draft, which retains the text and known queue failures for another attempt. The local group lists status by endpoint. |
| 12 | Android notification channels | Android 8 and later shows the English **Categories** group and channels named after QuietBox categories, including user-defined names. Each alert uses one channel. An explicit category assignment takes precedence, then the first sender match, prefix match or other category rule in that order. Channel switches affect alerts while leaving inbox contents intact. |
| 13 | Contact-name direction | Render Persian names right-to-left even if a number starts the name. Preserve the existing alignment and isolate the direction of embedded numbers. |
| 14, 15 | Notification shade | Mark only the latest notification entry as read. Use the sender and body in the expanded message notification, with a private lock-screen version. Android may show only the first three actions. For eligible senders, Spam candidate is also available from the Inbox conversation menu. |
| 16 | Verification code cleanup | Review detected verification messages after scanning, with an optional sender grouping and selectable results. Deleting a sender group targets only the selected verification messages from that sender. |
| 18 | Swipe settings | Name each affected screen and describe its supported swipe actions. |
| 19 | Filter updates | WorkManager continues a refresh or apply operation after leaving the screen. It reports completion or failure with a reason on the separate **Filter catalog updates** channel when Android notifications allow it. QuietBox also shows a result dialog with an **OK** button. |
| 20 | Reactions | Show a button beside the message and an emoji-only horizontal picker. Long press continues to reveal message actions. |
| 21 | Contact merge suggestions | Suggest possible duplicates by normalized name, phone number or email, with matches based on phone or email first. Show both records and their source accounts. On explicit confirmation with Contacts edit access, Android links the two underlying records and preserves their source accounts. |
| 22 | Notification settings | Use a compact, aligned single-row control with a visible permission status and a direct route to Android settings. State and accessibility labels accompany the status color. |
| 23 | Conversation context actions | Anchor the choice near the long press and fit it above or below the touch point to stay within the visible area. Use consistent action icons and offer a text-list preference. |
| Scheduled SMS follow-up | Settings → Scheduled messages | Show the saved contact name as the primary label and the exact destination number in smaller type below it. An unknown endpoint uses the number as its title. Keep the compact row height and leave the one-conversation schedule view distinct from the global queue. |

## Acceptance priorities

- Test the exact SMS endpoint when a contact has multiple numbers. Verify drafts, scheduled records and received replies continue to use that endpoint.
- Validate selection before deleting verification messages or merging contact records. Test one unrelated message from the same sender and one near-match contact in a different account.
- Test notification channel selection with overlapping categories, before and after changing Android preferences, and with the device locked and unlocked. Verify Spam candidate remains reachable from Inbox when the shade displays three earlier actions.
- Check group draft restoration and partial failure against Android’s SMS Provider. Verify the exact endpoint, queue failure or provider status for each recipient and the surviving draft destinations.
- Exercise every additional visual state at normal and enlarged text sizes in LTR and RTL. Confirm reply and long-press options remain accessible without a gesture.

## Reference apps and release check

| Reference | Expected interaction | QuietBox 2.8.0 |
| --- | --- | --- |
| [Google Messages spam review](https://support.google.com/messages/answer/9061432?hl=en) | Review spam in a recognizable destination with a recovery path. | Cleanup separates Spam inbox from the scan for likely spam and names each task. |
| [Samsung Messages blocking](https://www.samsung.com/us/support/answer/ANS10002869/) | Make the blocklist findable and distinguish general management from a conversation action. | Incoming rules have explicit switches and details. The user confirms deletion. |
| [Android touch targets](https://developer.android.com/guide/topics/ui/accessibility/apps) | Use meaningful labels and touch targets of at least 48 dp. | The composer and search share the input surface and control size. Cleanup uses Material list rows and action controls. |

The comparisons are based on documented behavior. The Android release check exercises the installed APK. Font scaling, TalkBack, physical-screen rendering and carrier behavior require separate verification. Cleanup changes priority for selected SMS. Direct assignment from those results to custom Inbox categories remains a product gap.


---

<sub>Made with ❤️ Hamid</sub>
