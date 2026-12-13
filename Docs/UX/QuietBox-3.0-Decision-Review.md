# QuietBox 3.0 — product decisions

The owner approved the decisions below on 2026-12-12 (Tehran). Implementation and acceptance evidence are tracked separately in the [Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md). D18 remains approved.

## D01 — conversation header interaction

![Five QuietBox contact interaction concepts](QuietBox-3.0-Contact-Concepts.svg)

The concepts use the existing Forest/Mint color roles, rounded surfaces and synthetic contacts. These are annotated wireframes, not screenshots or evidence of Android behavior.

| Option | Primary interaction | Secondary action | Trade-off |
| --- | --- | --- | --- |
| A | Tap header: horizontal Copy / Category / Spam / More | More opens compact details | Fast, visible; small screens need overflow |
| B | Tap header: compact bottom sheet | Expand details inside sheet | Thumb-friendly and accessible; occupies vertical space |
| C | Tap header: anchored context menu | More opens details | Minimal footprint; menu may obscure chat |
| D | Tap header: quick toolbar; More: details sheet | Long press on single number copies | Recommended candidate: quick actions plus scalable detail; must validate gestures |
| E | Tap opens details; long press opens quick toolbar | Explicit accessible More action | Familiar details behavior; long-press discoverability is weaker |

In every option, a single verified number can be copied directly. Multiple numbers require a clearly selected number; each row supports copy, call and message. Category chips and Save apply to the selected scope; Spam opens fast review. Contact edit opens Android Contacts; alert settings stay behind More. Unknown senders offer Add Contact; known categorized senders retain manual category/spam actions without unsolicited Spam suggestions. Never copy or mutate an ambiguous number silently.

Review the five options in a light/dark palette, Persian RTL and English LTR, saved single/multi-number and unknown senders, small/large screens, font scaling and TalkBack. The illustrated concepts do not establish device QA. **Approved:** Option D. Tap opens the quick actions toolbar. More opens the compact details sheet. Long-press copies the single verified number. Multiple numbers require an explicit choice. The installed-alpha follow-up for the number picker is tracked in [C01 in the Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md#5-conversation-ux-20-c).

## D10 — overdue schedules

The approved dispatch tolerance is two minutes. A missed send becomes Overdue and remains available for Send Now or Delete. Android WorkManager scheduling remains approximate.

## D14 — notification actions

Use Read and Delete as the first two logical actions. Copy code takes the third position when eligible. Otherwise show Spam there for an eligible candidate or Reply for a regular sender where supported. Other eligible actions follow. Android controls how the actions are displayed and how many fit.

## D20 — rule precedence

An explicit Block or Spam rule wins over a simultaneous Allow. Show the conflict. Allow prevents automatic Spam and preserves sender identity and message intent. Urgent changes alert policy only. The category precedence is manual per-message assignment, exact sender rule, general user rule, verified catalog, then text inference. Model output suggests review.

## D23 — weekly review

Scan on-device once a week. Scan the last 30 days first, then new unreviewed SMS. The Inbox entry, new-candidate count and dedicated review screen follow [S03 in the Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md#7-spam-rule-intelligence--review-s). Offer Keep, Spam, Categorize and Skip. Keep excludes that item from future suggestions. Skip leaves manual review available. Bulk actions require explicit selection and scope preview. Provide a Settings switch. The scan does not automatically move or delete messages.

## D30 — interactive tutorial

The December 12 decision approved the three-step pilot, optional entry after Welcome, Settings replay and practice isolation. The December 13 follow-up expands the scope. See [P07 in the Master Backlog](../Product/QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p) for the current Welcome and practice sandbox requirements. [Issue #21](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/21)

---

<sub>Made with ❤️ Hamid</sub>
