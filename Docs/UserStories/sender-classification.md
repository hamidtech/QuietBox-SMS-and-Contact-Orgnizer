# Sender-based classification

**Feature ID** `sender-classification` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/sender-classification.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Organize or block SMS from this precise sender. |
| Preconditions | User selected an actual normalized sender endpoint or ID. |
| Trigger | Create a sender rule or choose **Block sender** from a message in Cleanup. |

## Main flow

1. Show target sender.
2. Save exact sender decision.
3. Apply to the present SMS where the action requests it. **Block sender** applies to the selected SMS and uses one enabled exact-sender block rule for later matching messages.

## Alternative flows

Choose one-time category movement. In Blocklist, inspect, pause or remove sender rules. Rules previously created with substring or regular expression matching keep their saved scope.

## Failure scenarios

A contact’s other endpoint or a sender with a shared substring stays outside the exact block. Blocking preserves the original message in Android SMS storage. The operation skips a stale or pending-deletion snapshot. Pausing or removing a rule changes its future use. Review existing Blocked messages separately. [Spam and Blocked behavior](spam-detection.md)

## Acceptance criteria

1. Match profile uses exact sender identity.
2. Current and later behavior are clear.
3. Repeating **Block sender** reuses the already enabled identical exact block. The selected SMS records the rule that was applied.
4. A newly created exact block appears in rule history. Rule rollback follows the tracked change and current-rule checks.

## Related components and tests

- **Components** Cleanup, Blocklist, FilterEngine, QuietBoxRepository and QuietBoxDao.
- **Tests and scenarios** Normalization/category coverage and exact blocking scope, history and reuse regression. Device verification of the full Cleanup and alert flow remains pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
