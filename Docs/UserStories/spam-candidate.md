# Spam Candidate review

**Feature ID** `spam-candidate` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/spam-candidate.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Turn my suspicion into a deliberate sender or keyword decision. |
| Preconditions | The target SMS is available. The notification entry also requires current eligibility. |
| Trigger | Tap **Spam** in an eligible SMS notification or open the review from a message or conversation menu. |

## Main flow

1. Read the sender information and the full message in separate sections.
2. Review the shown scope. Use the primary Spam action or open the advanced controls to review a keyword rule and choose Spam or another available category.
3. Commit the reviewed choice. QuietBox reconciles the reviewed SMS and offers Undo where supported.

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

## Notification eligibility (3.0, N02)

A notification offers **Spam** only for an eligible unrecognized sender. Saved contacts, known exact directory/category sender mappings, explicit applicable sender assignments, allowlisted senders, active exact sender rules, confirmed spam and already-reviewed messages do not receive this unsolicited action. Keyword matches and fallback prefixes alone are not sender identity. Recheck on review entry and Apply; the existing deliberate in-chat workflow is separate. If the eligibility check fails or times out, omit the Spam suggestion rather than delay the SMS notification. Actual carrier/device and regression evidence remains tracked in #77.

---

<sub>Made with ❤️ Hamid</sub>
