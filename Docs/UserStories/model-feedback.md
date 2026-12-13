# User feedback and learning

**Feature ID** `model-feedback` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/model-feedback.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Correct a spam suggestion and improve later local results. |
| Preconditions | An indexed message can be classified as Spam or Clean. |
| Trigger | Choose a feedback label. |

## Main flow

1. Save the manual decision.
2. Persist local feedback weights or cues.
3. Apply it during later evaluation.

## Alternative flows

Mark the item clean, disable the optional model, or preserve intentional catalog edits. Open **Settings → Spam & blocking → Local Spam Learning** to review model status, feedback totals and saved review rules. Return with Back.

## Failure scenarios

Avoid replacing a prior deliberate manual decision during optional rescan; no data leaves device.

## Acceptance criteria

1. Feedback changes local behavior only.
2. Manually corrected messages remain discoverable.
3. Training assets contain synthetic SMS.
4. Local Spam Learning scrolls from model status through the final saved rule. Verify empty and long lists, large fonts, portrait and landscape, and Back navigation.

## Related components and tests

- **Components** QuietBoxViewModel, QuietBoxRepository, PersianSpamModel, QuietBoxDao.
- **Tests and scenarios** Robolectric Spam/Clean feedback and rescan checks. Settings scroll and navigation acceptance is pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
