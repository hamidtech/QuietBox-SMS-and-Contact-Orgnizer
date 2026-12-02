# Operational icon inventory

Material's filled family handles routine actions. Compose's `Default` aliases its filled family. Feature glyphs identify the product's destinations and categories; operational symbols retain their familiar action meanings. A dismiss control and an action that deletes or blocks data must remain visually and semantically distinct.

Use a 24dp drawing inside a 48dp interactive target where feasible; spacing and transparent minimum targets belong to Material controls rather than custom hit tests. Use 16–18dp only for non-interactive indicators beside a label. Directional navigation, send, and quote-reply use the auto-mirrored version. A downward arrow, archive box, and checkmark use the same orientation in RTL and LTR. Apply Material roles for ink, use a separate semantic description for icon-only actions, and let adjacent text supply a name for decorative icons. Distinguish the checked and unchecked states by shape as well as color.

| ID | Use case | Export glyph | Runtime decision and consumer |
| --- | --- | --- | --- |
| O01 | Send | send | AutoMirrored Filled Send, SMS composer. |
| O02 | Reply | reply | AutoMirrored Filled Reply on quote preview, and existing text action in the conversation menu. |
| O03 | Sent | check | Check, SMS bubble status. |
| O04 | Delivered | done_all | DoneAll, SMS bubble status. |
| O05 | New SMS | add | Add, ConversationsScreen and individual SMS InboxScreen. |
| O06 | Schedule | schedule | Schedule, composer and send options. |
| O07 | Reaction | add_reaction | AddReaction, action; use actual Unicode emoji for the reaction itself. |
| O08 | Unread | mark_email_unread | MarkEmailUnread, conversation swipe and action; unread count remains semantic. |
| O09 | Delete | delete_outline | DeleteOutline, per-item destructive action on conversations and rule surfaces. Batch cleanup keeps DeleteSweep. |
| O10 | Archive | archive | Archive, conversation action; the QuietBox archive glyph marks the destination chip. |
| O11 | Pin | push_pin | PushPin, active badge and Pin/Unpin action. |
| O12 | Mute | notifications_off | NotificationsOff, conversation Mute/Unmute. |
| O13 | Select | checklist | Checklist, selection entry; checkboxes and text report actual selection. |
| O14 | Label | label | Label, move-to-category action; feature glyphs identify category types. |
| O15 | Filter | feature:smart_filters | QuietBox Smart Filters marks the named destination. Search options use accessible text and radio state. |
| O16 | Cleanup | feature:cleanup | QuietBox Cleanup identifies the named Inbox and review destinations. |
| O17 | Person | person | Person, existing avatar fallback and sender-detail action. |
| O18 | Add Contact | person_add | PersonAdd, contact creation action. |
| O19 | Group | group | Group, local SMS groups and group-messaging avatar. |
| O20 | Call | call | Call/Phone share the Material handset form in composer and Contacts. |
| O21 | Email | email | Email, contact email action. |
| O22 | Block | block | Block, contact sender action; Blocklist has its own destination glyph. |
| O23 | Import | file_upload | Reference for future icon use. Current “Import backup” stays a text button because it names the operation explicitly. |
| O24 | Share | share | Share, Contacts and Insights exports. |
| O25 | Search | search | Search, Inbox toggle and shared search input. |
| O26 | Settings | settings | Settings, Inbox and individual SMS navigation. |
| O27 | More Menu | more_vert | MoreVert, individual SMS action menu. |
| O28 | Back | arrow_back | AutoMirrored Filled ArrowBack, detail navigation. |
| O29 | Close | close | Close, search and reply-quote dismissal. |
| O30 | Add | add | Add, composer extras, filter creation and new SMS. |
| O31 | Edit | edit | Edit, actual contact-edit action. |
| O32 | Refresh | refresh | Refresh, Contacts data refresh. |
| O33 | Expand | expand_more | ExpandMore, collapsible contact details. |
| O34 | Collapse | expand_less | ExpandLess, collapsible contact details. |
| O35 | Navigate | keyboard_arrow_right | AutoMirrored Filled KeyboardArrowRight, Settings and Cleanup rows. |
| O36 | Checked | check_box | CheckBox, bulk selection control; standard Compose checkbox elsewhere. |
| O37 | Unchecked | check_box_outline_blank | CheckBoxOutlineBlank, bulk selection control. |
| O38 | Location | location_on | LocationOn, current location action; appearance does not grant permission. |
| O39 | Map | map | Map, choose-on-map action. |
| O40 | SIM Card | sim_card | SimCard, SIM selection in chat. |
| O41 | Start | play_arrow | PlayArrow, start a Focus session. |
| O42 | Stop | stop | Stop, finish a Focus session. |
| O43 | Warning | warning | Warning for message actions that require review; text carries the reason. |
| O44 | Success | check_circle | CheckCircle for stale-cleanup success; use accompanying state text. |

Additional current symbols retain the same Material family. `AutoDelete` communicates time-based removal, `DeleteSweep` signals a batch action, `FileDownload` marks export, `Contacts` marks contact payloads, and `KeyboardArrowDown` jumps to the latest SMS. A standard progress indicator signals work in progress. Trash and pending-deletion surfaces continue to show an explicit Undo action. The Android status-bar mask belongs to the brand assets and is shared by notification builders; Read, Reply, Delete and Spam candidate use the system's action labels.

[Operational icon grid](../../Previews/Operational-Icons-Grid.png) · [Feature source files](../Features/)

Material symbols in this documentation preview are rendered from Google's Material Icons font under Apache License 2.0. Individual app operational glyphs are provided by the existing Compose Material Icons dependency. [Material Icons source and license](https://github.com/google/material-design-icons/tree/master/font) · [Apache License 2.0](https://www.apache.org/licenses/LICENSE-2.0)

---

<sub>Made with ❤️ Hamid</sub>
