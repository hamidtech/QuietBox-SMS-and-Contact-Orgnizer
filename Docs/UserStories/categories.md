# Category management

**Feature ID** `categories` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/categories.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Group related messages and decide whether movement applies to future SMS. |
| Preconditions | Category settings or an eligible thread selection is available. |
| Trigger | Create/edit category or move selection. |

## Main flow

1. Choose category name, color and rules.
2. Move existing items when selected.
3. Create future sender rule only after explicit choice.

## Alternative flows

Restore default categories; preview catalog updates; remove local category.

## Failure scenarios

Invalid or missing category cannot break All; cleanup and protected spam remain individually reachable.

## Acceptance criteria

1. One-time movement leaves future classification unchanged.
2. Sender rule applies to later items.
3. existing personal edits survive preserve mode.

## Related components and tests

- **Components** CategorySettings, UserPreferencesRepository, ConversationIndex, FilterCatalog.
- **Tests and scenarios** Robolectric one-time and future category regression; emulator bank category. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
