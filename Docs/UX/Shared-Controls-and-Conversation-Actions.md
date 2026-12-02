# Shared controls and conversation actions

QuietBox uses shared search and composer controls with Material theme roles. Conversations support reaction previews and contextual read-state swipes. Check the [acceptance scenarios](../QA/Preview-Acceptance.md) for pending device and accessibility verification.

## Search and action controls

QuietBoxSearch and QuietBoxMessageInput share QuietBoxInputSurface, a rounded Material surface. Search uses a compact oval query field with a search icon, clear action and inline error message. Chat can dock search at the bottom in place of the composer while the results remain above it. Message searches expose the match mode and a close action. The same field appears in Inbox, Cleanup, Settings, Contacts, blocking rules and the recipient and contact pickers. Each screen supplies its own scope.

QuietBoxControls defines a 48 dp touch baseline, a 16 dp shared inset and an 8 dp gap. Search uses the surface container high role, with an error container variant and a visible error label for invalid queries. ReplyQuoteCard uses the secondary container and has static, dismissible and jump variants. The inline attachment cards use the same spacing and surface roles, with an enabled or disabled state. The named variants share labels, content-directed text direction, and Material cursor and surface colors. QuietBoxFormInput labels its field and asks its scroll container to bring the focused input into view. Form inputs reuse the same design in rule editors, New message, Focus and other settings and dialogs. The Filters rule sheet also accounts for keyboard insets. Check system bar insets, keyboard clearance and large text on-device.

## Quoted replies

Select **Reply** from the long-press menu or use the enabled conversation reply swipe. During a horizontal swipe, the message bubble, its reaction control and its metadata follow the finger together and return to rest at the end. The composer shows the excerpt in a removable quote card. The quote marker is part of the outbound SMS text and stays out of the card. Tapping the displayed quote jumps to its unique earlier message at the same phone number, clears active chat filters and briefly highlights the original. If the original is missing or more than one earlier excerpt matches, the quote stays readable as a non-interactive card. A standard SMS app can display the plain-text quote.

## iPhone Tapback over SMS

QuietBox sends the six classic reaction choices and 🎀 as text SMS with the full original quote. A long quote can use more than one SMS segment. QuietBox can recognize supported classic iPhone reaction phrases and incoming custom emoji such as 🎀 when iPhone sends a compatible quoted SMS. The parser accepts straight or curved quotation marks and can read a Persian multiline or nested quote. The reaction must match one earlier sent message at the same phone number. When that original is unavailable or several messages are equally plausible, the original SMS remains visible.

The notification shows the emoji for a reaction that QuietBox can resolve during receipt. Standard Android notification and lock-screen settings still apply. Open **Message details** on the original to see the displayed reaction emoji and its received or sent timestamp, when recorded. The supported SMS wrapper phrases are in English. Actual interoperability depends on what the sending app and carrier deliver. See the [paired-device checks](../QA/Preview-Acceptance.md#shared-controls-and-conversation-interaction-checks).

## Inbox swipe

Assign **Toggle read/unread** to either Inbox swipe direction in Settings. Swiping an unread row marks the unread incoming SMS at that phone number read. Swiping a read row marks the latest eligible incoming SMS at that number unread, skipping messages pending deletion and confirmed spam. QuietBox updates the Android SMS Provider before changing its local read state. The icon and label distinguish the two swipe outcomes. Mark as unread uses the tertiary container and the unread count badge uses the same theme role. Individual message swipe in a conversation is a separate reply gesture.

## Chat metadata and backgrounds

Use **Message metadata** in chat settings to show the original operator allocation or exact phone number. The setting changes display only. Choose **Rings** or **Grid** for original patterns rendered offline using theme colors. Existing Gradient settings display Rings.

## Composer attachments

Press **Add to message** next to the entry field to open the panel beneath the composer row. The oval message input shows the SMS placeholder when empty and can grow to four lines. Persian content starts at the right edge, including wrapped lines, and English content starts at the left edge. The field follows the draft text direction independently of the surrounding interface controls. The plus and Send buttons align with the center of the field. The panel offers Current location, Choose on map, Contact details and Schedule SMS. Contact details lets you select fields, and location and selected contact details enter the draft as SMS text. The segment counter reflects the draft. Current location requests permission when needed. Schedule SMS is available for a valid single-recipient draft.

---

<sub>Made with ❤️ Hamid</sub>
