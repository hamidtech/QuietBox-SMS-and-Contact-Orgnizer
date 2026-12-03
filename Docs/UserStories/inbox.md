# Inbox and conversation management

**Feature ID** `inbox` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/inbox.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Scan my inbox and open a useful thread quickly. |
| Preconditions | SMS access available and local index can load. |
| Trigger | Navigate to Inbox. |

## Main flow

1. Read latest eligible thread previews.
2. Switch between All, Unread, Contacts and categories.
3. Open a conversation.

## Alternative flows

Enter search from the app bar; long-press for selection or archive.

## Failure scenarios

Show loading, no conversation or access recovery states as appropriate.

## Acceptance criteria

1. Pinned threads stay identifiable.
2. Unread is identifiable without color.
3. A spam row cannot conceal a clean sibling.
4. A day divider appears above the first displayed SMS of that local day, including the newest day and filtered results.
5. A research export includes only explicitly selected threads and is available only in the opt-in preview build.

## Related components and tests

- **Components** ConversationsScreen, ConversationIndex, QuietBoxViewModel.
- **Tests and scenarios** Unit indexing and mixed spam/clean tests; emulator Inbox and filter checks. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Inbox places date and time at the lower edge of each row. The context menu follows the long press and fits the viewport, opening above or below as space allows. Users can choose an icon row or a text list for the same actions. In an SMS conversation, **Go to latest message** appears as the user scrolls away from the newest end, with the button placed above the composer. New arrivals leave someone reading older messages in place. The local group history remains a batch view.

## Category research export in the preview build

Select conversations in Inbox, tap **Export selected chats**, review the privacy notice, and choose **Save JSON**. Android asks where to save the file. The export reads device SMS history for the selected addresses, including equivalent forms of the same address. It excludes messages pending in Trash and Android provider drafts. A cancelled export leaves the conversations intact. Use synthetic messages for testing and review the file before sharing it. See the [privacy policy](../privacy-policy.md) for destination handling.

The JSON includes `schemaVersion`, `exportedAt`, and a `conversations` array. Each conversation has `name`, `address`, `categoryIds`, and `messages`. Messages are listed oldest first with `date`, `address`, `direction`, and `body`. Export and message timestamps use ISO 8601 in UTC.

---

<sub>Made with ❤️ Hamid</sub>
