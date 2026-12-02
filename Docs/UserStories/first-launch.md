# First launch and Welcome

**Feature ID** `first-launch` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/first-launch.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Understand QuietBox before granting access. |
| Preconditions | A fresh installation has no saved onboarding completion or upgrade marker. |
| Trigger | Launch QuietBox. |

## Main flow

1. View the first carousel page.
2. Browse Conversations, Cleanup and Contacts.
3. Use Get Started to continue to permission setup.

## Alternative flows

Back changes the current page; Skip records completion; returning installations are not interrupted.

## Failure scenarios

Missing animation or reduced motion leaves the matching static illustration visible. The page title, description and controls carry the accessible content independent of the art. A denied SMS role remains recoverable. [Illustration guidelines](../DesignSystem/Illustration-Guidelines.md)

## Acceptance criteria

1. Next, Back, Skip, indicator and final action work offline.
2. Restart after Skip and completion opens the regular app.
3. An updated page registry does not re-show the carousel.

## Related components and tests

- **Components** WelcomeScreen, MainActivity, persisted onboarding state.
- **Tests and scenarios** Fresh install, skip, completion, restart and update scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

The Settings entry replays Welcome without changing first-launch completion or triggering the separate tutorial.

---

<sub>Made with ❤️ Hamid</sub>
