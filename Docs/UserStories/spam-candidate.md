# Spam Candidate review

**Feature ID** `spam-candidate` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/spam-candidate.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Turn my suspicion into a deliberate sender or keyword decision. |
| Preconditions | The target SMS is available. The notification entry also requires current eligibility. |
| Trigger | Tap **Spam** in an eligible SMS notification or open the review from a message or conversation menu. |

## Main flow

1. Read the sender information and the full message in separate sections.
2. Review the shown scope. Use the primary Spam action or open the advanced controls to review a keyword rule and choose Spam or another available category.
3. Commit the reviewed choice. QuietBox reconciles the reviewed SMS and offers Undo where supported.

## Alternative flows

Cancel and keep existing state; choose a custom sufficiently specific phrase; keep independent rules.

## Failure scenarios

Known contacts are not candidate actions; malformed input or unavailable SMS fails safely.

## Acceptance criteria

1. Current and future behavior matches chosen rule.
2. No hidden inference of fraud.
3. Undo is scoped to the newly created effect.

## Related components and tests

- **Components** SmsNotificationActionReceiver, CandidateClassification, QuietBoxViewModel, QuietBoxRepository.
- **Tests and scenarios** Rules, eligibility and undo tests; notification entry and process recovery device validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Weekly review

The weekly scan runs on the device on an approximate WorkManager schedule. It checks up to 30 days of indexed SMS initially and new eligible items since the last successful scan thereafter. The Inbox toolbar opens the weekly review. Its compact badge shows the new-candidate count when it is above zero. In **Settings → Spam & blocking**, the weekly review switch controls scheduled scans and **Open weekly review** also reaches items set aside with **For later**.

The dedicated review groups candidates by sender. Each message card shows its full text, reason, timestamp and selection state. The pinned selection area offers **Select all** for the current candidate set and **Clear selection** when all current candidates are selected. Review or adjust individual messages, choose **Keep**, **Spam**, **Category** or **For later**, then review the count and confirm. Keep removes the item from the queue. For later retains it for deliberate review without adding it to the new-candidate count. A category assignment targets only the selected SMS. The background scan prepares suggestions without moving messages, writing to Android SMS storage or creating sender rules. Confirmed weekly actions do not create a future sender rule.

Verify first and subsequent scan boundaries, the toolbar entry with zero and multiple candidates, skipped-item access, stale targets and Settings opt-out. For bulk selection, confirm the selected count across sender groups and while scrolling. A candidate arriving after Select all should require a new selection. Confirm and cancel should affect only the reviewed scope. Check card legibility with long mixed-direction messages, large fonts and light and dark themes. Physical and integrated device acceptance remains pending.

## Notification eligibility (3.0, N02)

A notification offers **Spam** only for an eligible unrecognized sender. Saved contacts, known exact directory/category sender mappings, explicit applicable sender assignments, allowlisted senders, active exact sender rules, confirmed spam and already-reviewed messages do not receive this unsolicited action. Keyword matches and fallback prefixes alone are not sender identity. Recheck on review entry and Apply; the existing deliberate in-chat workflow is separate. If the eligibility check fails or times out, omit the Spam suggestion rather than delay the SMS notification. Actual carrier/device and regression evidence remains tracked in #77.

---

<sub>Made with ❤️ Hamid</sub>
