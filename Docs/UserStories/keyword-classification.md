# Keyword-based classification

**Feature ID** `keyword-classification` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/keyword-classification.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Automatically organize messages bearing intentional phrases. |
| Preconditions | User has enough context to author a specific rule. |
| Trigger | Save a keyword rule or confirm candidate review. |

## Main flow

1. Trim and validate terms.
2. Choose action or category.
3. Persist and apply to eligible messages.

## Alternative flows

Choose a plain phrase or supported regex. Basic and Advanced share the same local rules. Advanced offers a dry run and overlap preview, and shows recent tracked changes.

## Failure scenarios

Reject broad candidate terms, invalid expressions and unsupported regex. A rollback is available only for the latest tracked change to that rule when its current configuration matches the recorded result. Verify that unrelated rules remain intact.

## Acceptance criteria

1. New matching messages follow the explicit rule.
2. Unrelated text does not match.
3. Unsupported patterns cannot silently become catch-alls.
4. Verify that tracked local create, toggle and delete operations appear in Advanced history. Rollback restores the previous rule configuration and records the reversal. Rule precedence remains subject to D20.

## Related components and tests

- **Components** FiltersScreen, FilterEngine, CandidateClassification, QuietBoxRepository.
- **Tests and scenarios** Pattern and case tests; candidate phrase validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
