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
3. Preview how to browse and pin categories and reopen saved filter combinations with Smart Views.
4. Review local data handling, SMS-only support and what Android access enables. Choose optional practice or continue to access setup.

## Alternative flows

Back changes the current page; Skip records completion; returning installations are not interrupted.

## Failure scenarios

Missing animation or reduced motion leaves the matching static illustration visible. The page title, description and controls carry the accessible content independent of the art. A denied SMS role remains recoverable. [Illustration guidelines](../DesignSystem/Illustration-Guidelines.md)

## Acceptance criteria

1. Next, Back, Skip, indicator and final action work offline.
2. Restart after Skip and completion opens the regular app.
3. An updated page registry does not re-show the carousel.
4. The category examples and Spam candidate guidance remain reachable when the chips wrap and when the user increases the font size.
5. The Inbox personalization page explains saved filters and shortcuts with sample content before the app requests SMS access. Settings replay shows the same page.

## Related components and tests

- **Components** WelcomeScreen, MainActivity, persisted onboarding state.
- **Tests and scenarios** Stable Welcome page IDs, plus smoke coverage for the privacy page, practice entry, a sample number change and a guided pin action. Fresh install, replay, skip, restart and update remain acceptance scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

The Settings entry replays Welcome without changing first-launch completion or triggering the separate tutorial.

---

<sub>Made with ❤️ Hamid</sub>
