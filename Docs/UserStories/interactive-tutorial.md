# Interactive Tutorial

**Feature ID** `interactive-tutorial` · **Lifecycle** Research only · [Sequence diagram](../SequenceDiagrams/interactive-tutorial.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Learn QuietBox through real controls at my own pace. |
| Preconditions | Owner approval to implement a tutorial; stable UI targets; app permissions only where needed. |
| Trigger | Accept the invitation or replay from Settings. |

## Main flow

1. Offer tour once.
2. Attach each step to a real control.
3. Record completion by version.

## Alternative flows

Skip before or during the tour; replay manually; continue without required permission.

## Failure scenarios

A missing, offscreen or disabled target pauses or skips safely and never blocks Inbox.

## Acceptance criteria

1. Offline steps respect RTL, large fonts and reduced motion.
2. Skip has no product penalty.
3. Replay works without losing completed onboarding.

## Related components and tests

- **Components** Planned integration with Welcome registry, MainActivity and Settings.
- **Tests and scenarios** Approval gate, skip, replay, missing target, rotation and restart; pending implementation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
