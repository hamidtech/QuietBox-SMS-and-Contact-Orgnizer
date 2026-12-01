# Persian promotional SMS model

**Feature ID** `persian-model` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/persian-model.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Review likely Persian promotional messages without uploading inbox data. |
| Preconditions | Packaged model and enabled preference are available. |
| Trigger | Process a new SMS or request a scan. |

## Main flow

1. Normalize Persian characters.
2. Score bundled model.
3. Apply protected patterns and local feedback.
4. Present candidate or label.

## Alternative flows

Turn model off; clean or suppress an explicit sender via a rule.

## Failure scenarios

Short or ambiguous texts may be missed; score is advisory; disabled model leaves explicit rules usable.

## Acceptance criteria

1. No SMS or feedback leaves device.
2. OTP and service safeguards remain in place.
3. synthetic metrics stay separate from real accuracy claims.

## Related components and tests

- **Components** PersianSpamModel, FilterEngine, QuietBoxRepository, training/persian_sms.
- **Tests and scenarios** Trainer --check, synthetic held-out evaluation, priority regression. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
