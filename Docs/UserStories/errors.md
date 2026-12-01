# Error handling and recovery

**Feature ID** `errors` · **Lifecycle** Cross-cutting · [Sequence diagram](../SequenceDiagrams/errors.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Understand failures and retain a useful next action. |
| Preconditions | A platform action, request or validation can fail. |
| Trigger | Fail a write, query, permission, download or send. |

## Main flow

1. Detect failure.
2. Retain current good state where possible.
3. Display specific feedback.
4. Offer retry or recovery route.

## Alternative flows

Cancel the action; retry when role, receiver or network becomes available.

## Failure scenarios

Process death and stale target mean operation resumes or declines safely; unknown delivery is not success.

## Acceptance criteria

1. No collateral deletion or unintended send.
2. Error can be understood without technical logs.
3. Retries are scoped to the intended action.

## Related components and tests

- **Components** UI entry points, QuietBoxViewModel, DeviceSms, PendingSmsDeletes, QuietBoxUpdates.
- **Tests and scenarios** Invalid regex, corrupt backup, missing role, wrong signer, process and send failure scenarios. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
