# Keyword-based classification

**Feature ID** `keyword-classification` · **Lifecycle** Implemented plus candidate review changes · [Sequence diagram](../SequenceDiagrams/keyword-classification.md)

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

Choose a plain phrase or supported regex; preview catalog rules.

## Failure scenarios

Reject broad/invalid candidate terms and unsupported regex; retain unrelated rules.

## Acceptance criteria

1. New matching messages follow the explicit rule.
2. Unrelated text does not match.
3. unsupported patterns cannot silently become catch-alls.

## Related components and tests

- **Components** FiltersScreen, FilterEngine, CandidateClassification, QuietBoxRepository.
- **Tests and scenarios** Pattern and case tests; candidate phrase validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
