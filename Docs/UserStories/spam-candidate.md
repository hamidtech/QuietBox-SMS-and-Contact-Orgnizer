# Spam Candidate review

**Feature ID** `spam-candidate` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/spam-candidate.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Turn my suspicion into a deliberate sender or keyword decision. |
| Preconditions | Eligible unknown sender and target SMS are available. |
| Trigger | Tap **Spam candidate** in an eligible SMS notification or open the action from a message or conversation menu. |

## Main flow

1. Review sender type and message.
2. Choose a sender rule to place matching SMS in Spam, or select matching keywords and choose Spam or another available category.
3. Confirm reviewed rule.
4. Mark current SMS read and update notification.

## Alternative flows

Cancel and keep existing state; choose a custom sufficiently specific phrase; keep independent rules.

## Failure scenarios

Known contacts are not candidate actions; malformed input or unavailable SMS fails safely.

## Acceptance criteria

1. Current and future behavior matches chosen rule.
2. No hidden inference of fraud.
3. Undo is scoped to the newly created effect.

## Related components and tests

- **Components** SmsNotificationActionReceiver, CandidateClassification, QuietBoxViewModel, QuietBoxRepository.
- **Tests and scenarios** Rules, eligibility and undo tests; notification entry and process recovery device validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
