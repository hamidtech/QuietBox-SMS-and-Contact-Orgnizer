# Category Experience navigation

The Inbox remains the starting point for conversations. The sparkle button opens Category Explorer, with saved Smart Views available as a utility. The category selector also offers quick access. Settings owns rules and defaults. [Category Inbox decision](Category-Inbox-Decision.md)

| Destination | Primary task | Context on return |
| --- | --- | --- |
| Inbox | Read previews, search and apply frequent filters | Preserve the current scope, filters and scroll position on return from chat. Tapping the active category again goes to the newest conversations. |
| Picker | Find a category by search or hierarchy | Show the selected path and keep the current choice when dismissed. |
| Explorer | Browse roots, drill down, see counts and manage presentation | Preserve the branch while returning from its category Inbox. Nested search reaches any depth. |
| Category Inbox | Browse read and unread conversations for a category | Back returns to the Explorer parent. All messages returns to the main Inbox. |
| Settings | Manage categories, display defaults and notification rules | Show inherited settings and actionable system channel links where relevant. |

## Interaction map

```mermaid
flowchart TD
    Inbox --> Picker["Category picker"]
    Inbox --> Filters["Advanced filters"]
    Inbox --> Chat
    Inbox --> Explorer["Category Explorer"]
    Explorer --> CategoryInbox["Category Inbox"]
    CategoryInbox -->|Back| Explorer
    CategoryInbox -->|All messages| Inbox
    Explorer --> Views["Saved Smart Views"]
```

## Layout and states

| Surface | Reference layout | Interaction states |
| --- | --- | --- |
| Inbox | Header and search, current category, short row of frequent filters, conversations | All and Unread have separate shortcuts. The sparkle button beside the category row opens the Explorer. Show active criteria, current search scope and an empty-state recovery action. |
| Modal picker | Title, search, system scopes and branch results | Show a full category context when search matches nested items. When browsing, identify the current branch and provide a route back. Selected and unread labels remain usable with large text. |
| Explorer | Search above root cards, then one-column detail rows | Expose child navigation, view messages and manage through explicit controls. Pinning, hiding and adjusting order provide immediate feedback. |
| Advanced filters and Smart Views | Summarize current criteria, result count and apply or save actions | Keep filter chips individually clearable. Provide a distinct recovery path for missing categories and unavailable intent data. |

The previous flat row mixed taxonomy, contact status, unread state and system folders in one horizontal list. The new layout gives the current category a stable position and reserves a limited shortcut area. Explore and search keep the remainder of the hierarchy reachable. These layout descriptions are wireframes. Actual before/after screenshots and device results belong with the corresponding build evidence. [Test matrix](../QA/Category-Experience.md)

## Follow-up acceptance

The selected scope stays active on a repeat tap, and the list returns to its first conversation. A populated scope change transitions directly to updated results. When system animations are disabled, the new scope appears immediately. The picker presents one browse result per category. The Inbox preview follows the newest eligible SMS in a matching thread. See the [regression matrix](../QA/Category-Experience.md#regression-checks) for the candidate acceptance cases.

## Next preview acceptance

Put All, Unread and Category in that order. Treat category, Contacts, Non-Contacts, Spam and Archived as exclusive quick browsing scopes. Compose criteria intentionally in advanced filters and saved views. Explorer provides access to the dedicated Smart Views page with live counts, creation and editing. Pinning a conversation brings it into view after the updated ordering is available.

## Accessibility

Use QuietBox's Material theme colors and type scales for defaults, selected rows and errors. Pair counts and selection with speech-readable text or semantics. Ensure individual row actions are discoverable with TalkBack and remain distinguishable from navigation. Prefer 48 dp interaction targets and allow long names and breadcrumbs to truncate or wrap without hiding the active scope. Verify focus order, dismissal, RTL and LTR with large text, light and dark themes and a real keyboard. [Design system](../DesignSystem/README.md)

---

<sub>Made with ❤️ Hamid</sub>
