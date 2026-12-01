# Source Health Dashboard

**Feature ID** `source-health` · **Lifecycle** Baseline plus follow-up preview · [Sequence diagram](../SequenceDiagrams/source-health.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Understand where contacts came from and identify important cleanup issues. |
| Preconditions | Contacts read permission and source metadata are available. |
| Trigger | Open Contact Cleaner and view Source Health. |

## Main flow

1. Render a compact summary.
2. Expand details when requested.
3. Use single-line search and source/issue filters.

## Alternative flows

Collapse again; change the active filter; open permission guidance.

## Failure scenarios

No account or no results is a useful empty state; warnings remain visible when collapsed.

## Acceptance criteria

1. Summary and warnings survive collapse.
2. Search is single-line.
3. large fonts and narrow width avoid clipping.

## Related components and tests

- **Components** ContactsScreen, QuietBoxViewModel, ContactRepository.
- **Tests and scenarios** Source metrics unit coverage; manual compact width, font size and theme checks. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
