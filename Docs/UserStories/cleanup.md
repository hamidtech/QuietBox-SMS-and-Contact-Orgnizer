# Message Cleanup

**Feature ID** `cleanup` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/cleanup.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Review existing SMS and manage future filtering safely. |
| Preconditions | SMS role and indexed history for actions on messages. |
| Trigger | Open Cleanup from the Inbox app bar or Settings. |

## Main flow

1. In **Review messages**, choose **Spam inbox** to see existing spam, **Scan for Persian spam** to review likely promotional SMS, or **Manage individual SMS** to filter by sender or message text.
2. Review the matched rows. Query text stays visible while results update. Select exact messages before applying a priority or staging deletion.
3. If a deletion is staged, review the pending operation in Cleanup and undo it within the available window.

## Alternative flows

In **Blocklist**, add a sender or text rule, search by its display label or pattern, export rules, or open **All filter rules**. Use the row switch to turn a rule on or off. Hold a row to enter selection mode and use the explicit bulk action. Deleting a single rule or selected rules requires confirmation.

## Failure scenarios

An empty review result or a refused provider write leaves unrelated SMS unaffected. Rule selection changes only the explicitly chosen rule IDs. An ordinary row tap outside selection mode leaves the rule's enable state unchanged.

## Acceptance criteria

1. Review actions and future filtering rules are grouped separately on the same Cleanup screen.
2. Message filtering and select all are scoped to visible matches for the current input. A changed filter clears the previous selection. Pending message deletions remain recoverable.
3. Generated rule names use readable labels. Rules keep their stored identities for consistent enable, export and deletion operations.
4. Single and bulk rule deletion have distinct confirmation. Cancel preserves the rules.

## Related components and tests

- **Components** BlocklistScreen, InboxScreen, QuietBoxViewModel, PendingSmsDeletes.
- **Test scenarios** Open each review action, filter by sender and body, stage and undo an SMS deletion, and test explicit rule enable and confirmed single and bulk deletion. See the [regression baseline](../QA/Regression-Baseline.md) for execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
