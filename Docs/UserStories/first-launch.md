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
2. Browse Conversations, Cleanup, Contacts and automatic categories. The categories page introduces sender-based grouping for matching SMS and shows how to review an eligible spam candidate by sender or keyword.
3. Use Get Started to continue to permission setup.

## Alternative flows

Back changes the current page; Skip records completion; returning installations are not interrupted.

## Failure scenarios

Missing animation or reduced motion leaves the matching static illustration visible. The page title, description and controls carry the accessible content independent of the art. A denied SMS role remains recoverable. [Illustration guidelines](../DesignSystem/Illustration-Guidelines.md)

## Acceptance criteria

1. Next, Back, Skip, indicator and final action work offline.
2. Restart after Skip and completion opens the regular app.
3. An updated page registry does not re-show the carousel.
4. The category examples and Spam candidate guidance remain reachable when the chips wrap and when the user increases the font size.

## Related components and tests

- **Components** WelcomeScreen, MainActivity, persisted onboarding state.
- **Tests and scenarios** Fresh install, category examples, skip, completion, restart and update scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

The Settings entry replays Welcome without changing first-launch completion or triggering the separate tutorial.

---

<sub>Made with ❤️ Hamid</sub>
