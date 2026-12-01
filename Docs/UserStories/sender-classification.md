# Sender-based classification

**Feature ID** `sender-classification` · **Lifecycle** Implemented plus candidate review changes · [Sequence diagram](../SequenceDiagrams/sender-classification.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Classify future messages from this precise sender. |
| Preconditions | User selected an actual normalized sender endpoint or ID. |
| Trigger | Create a sender rule. |

## Main flow

1. Show target sender.
2. Save exact sender decision.
3. Apply to the present SMS where action requests it.

## Alternative flows

Choose one-time category movement instead; inspect or remove the sender rule.

## Failure scenarios

A contact's other endpoint remains separate; short codes and IDs may still be legitimate.

## Acceptance criteria

1. Match profile uses exact sender identity.
2. Current and later behavior are clear.
3. Only a rule created by an undone action is rolled back.

## Related components and tests

- **Components** FilterEngine, SmsDirectory, UserPreferencesRepository, QuietBoxRepository.
- **Tests and scenarios** Normalization/category tests; exact sender rule regression. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
