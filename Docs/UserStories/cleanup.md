# Message Cleanup

**Feature ID** `cleanup` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/cleanup.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Review and organize messages with a safe deletion preview. |
| Preconditions | SMS role and indexed history available. |
| Trigger | Open Cleanup from the Inbox app bar or Settings. |

## Main flow

1. Search or filter messages.
2. Select explicit targets.
3. Move, flag or stage deletion.

## Alternative flows

Open pending deletions; use swipe when enabled; review a suggested cleanup.

## Failure scenarios

An empty result or refused provider write changes no unrelated messages.

## Acceptance criteria

1. Latest-message delete is the safe default.
2. whole-thread deletion requires explicit scope.
3. pending deletes remain recoverable.

## Related components and tests

- **Components** InboxScreen, BlocklistScreen, QuietBoxViewModel, PendingSmsDeletes.
- **Tests and scenarios** Emulator Inbox safe-delete and Cleanup smoke; on-device deletion caveats. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved Cleanup flow supports filtering by sender and message text, selecting matching results and applying a category or deletion. The Cleanup and Blocking screens should each offer a clear purpose, with shared actions discoverable at a single appropriate entry point.

---

<sub>Made with ❤️ Hamid</sub>
