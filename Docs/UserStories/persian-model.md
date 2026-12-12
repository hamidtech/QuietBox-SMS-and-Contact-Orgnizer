# Persian promotional SMS model

**Feature ID** `persian-model` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/persian-model.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Review likely Persian promotional messages without uploading inbox data. |
| Preconditions | The packaged model is available. Incoming recommendations and the weekly scan use their respective Settings controls. |
| Trigger | Process a new SMS or request a scan. |

## Main flow

1. Normalize Persian characters.
2. Score bundled model.
3. Apply protected patterns and local feedback.
4. Keep model-only matches in the normal Inbox and record a recommendation for review. The weekly scan can include eligible recommendations in its candidate list.

## Alternative flows

Turn model off; clean or suppress an explicit sender via a rule.

## Failure scenarios

Short or ambiguous texts may be missed. Model scores are advisory. Explicit rules remain available when incoming model recommendations are disabled. The weekly scan has its own switch.

## Acceptance criteria

1. No SMS or feedback leaves device.
2. OTP and service safeguards remain in place.
3. Synthetic metrics stay separate from real accuracy claims.
4. Model-only scoring creates no confirmed Spam status or blocking rule.

## Related components and tests

- **Components** PersianSpamModel, FilterEngine, QuietBoxRepository, training/persian_sms.
- **Tests and scenarios** Trainer --check, synthetic held-out evaluation, priority regression. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
