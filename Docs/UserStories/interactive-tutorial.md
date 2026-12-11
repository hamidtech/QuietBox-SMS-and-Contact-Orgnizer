# Interactive Tutorial

**Feature ID** `interactive-tutorial` · **Lifecycle** Pilot design review · [Sequence diagram](../SequenceDiagrams/interactive-tutorial.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Practice QuietBox controls on synthetic examples at my own pace. |
| Preconditions | D30 approves optional participation, skipping and replay. The pilot interaction requires owner review in #21 before app integration. |
| Trigger | Accept the invitation or replay from Settings. |

## Main flow

1. Offer the pilot after Welcome. Continue to ordinary setup or Inbox when the user skips.
2. Practice browsing a category and previewing a Spam decision using the bundled examples. Explain SMS role, notification permission, local handling and SMS-only support.
3. Record the choice by tutorial version. A separate Settings entry can replay the pilot.

## Alternative flows

Skip before or during the tour, replay manually, or use the plain presentation when a practice target is unavailable. Practice is available offline before permission is granted.

## Failure scenarios

A missing, offscreen or disabled target can be bypassed with a focusable explanation and Next, Back and Skip. Rotation or process recreation must leave the user able to exit.

## Acceptance criteria

1. Offline steps respect RTL, large fonts and reduced motion.
2. Skip has no product penalty.
3. Replay works without losing completed onboarding.
4. Practice creates no real SMS, rules, notification policy changes or Android permission requests.

## Related components and tests

- **Components** Proposed app-owned Compose pilot, with Welcome and Settings entry points. [Pilot steps and synthetic fixtures](../UX/Interactive-Tutorial-Research.md#synthetic-pilot-proposal-for-issue-21)
- **Tests and scenarios** Proposed offline, no-mutation, skip, replay, missing target, rotation and restart checks on API 24 and API 36. Tests await implementation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
