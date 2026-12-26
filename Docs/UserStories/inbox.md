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
2. Choose All, Unread or a named category scope. Apply contact and advanced filters where needed.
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
5. The current category and quick filters remain selected on return from a chat. Tapping the active scope again returns to the newest conversations.

6. Switching a populated scope animates when allowed by Android. Category membership and the latest eligible preview text remain distinct.

## Related components and tests

- **Components** ConversationsScreen, ConversationIndex, QuietBoxViewModel.
- **Tests and scenarios** Unit indexing and mixed spam/clean tests; emulator Inbox and filter checks. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Next preview acceptance

Verify that pinning a conversation brings it into view after the pin is applied, within the current Inbox scope. In a conversation, show an unread-arrival count beside **Go to latest message** while the reader stays in older history. Update read status and the count after the reader sees the incoming messages. Keep the requested position across arrivals. See the [handoff](../Development/Handoff.md#approved-work-for-the-next-preview) for companion chat layout and composer checks.

## Current behavior

Main Inbox badges use the indexed conversation previews. Detailed category counts are calculated when Explorer or the category move picker needs them. Device timings for first content and interaction on a populated Inbox remain acceptance work.

Inbox places date and time at the lower edge of each row. The context menu follows the long press and fits the viewport, opening above or below as space allows. Users can choose an icon row or a text list for the same actions. In a regular SMS conversation, the initial page uses a bounded recent window and can extend to the first unread SMS or a saved reading anchor. **Older messages** loads another page before the oldest displayed SMS using its date and ID. Search and dedicated Spam history can load the full thread. Visible incoming rows are eligible to be marked read. **Go to latest message** appears as the user scrolls away from the newest end, with the button placed above the composer. New arrivals leave someone reading older messages in place. The local group history remains a batch view.

[Scoped selection, bulk restore, and Inbox timing](../UX/QuietBox-UI-Audit-Follow-up.md#android-and-sms-benchmark-follow-up).

## 3.2 performance follow-up (#95)

The development implementation avoids rebuilding the index for equal input snapshots and filters Moved messages off the main dispatcher. A read-only Room projection groups eligible incoming records by raw sender; QuietBox combines equivalent normalized numbers, the latest outgoing SMS per sender, contacts and privacy exclusions to show provisional previews in the ordinary unfiltered Inbox. The full index remains authoritative for category badges, search and history-dependent actions. No second SMS archive is persisted. The list renders an initial page of 50 conversations and extends near its boundary. The index can reuse unchanged local classification inputs; changed rules, overrides or external taxonomies must be recomputed.

The first nonempty rows and complete index are separately instrumented. These changes have no measured speedup yet. Retest cold and warm first content, first interaction, and populated Inbox scrolling on an actual device using the [performance protocol](../Development/Android-Agent-Skills.md#inbox-performance-protocol-95). Verify equal results after complete indexing, equivalent sender-address variants, incoming/outgoing ordering, unread counts, pin behavior, new arrivals, staged deletion, Moved filtering, permission removal, and full-history actions. Test crossing page boundaries and confirm select-all still applies to its full eligible scope rather than just rendered rows. CI and device results must be logged independently.

---

<sub>Made with ❤️ Hamid</sub>
