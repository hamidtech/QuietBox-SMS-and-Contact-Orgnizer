# Calls and dialer handoff

**Feature ID** `calls` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/calls.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Call an actual number from contact context. |
| Preconditions | A dialable phone endpoint exists and Android has a dialer. |
| Trigger | Tap a call action. |

## Main flow

1. Read chosen phone number.
2. Open Android dialer with that number.
3. Leave actual calling to the user and dialer.

## Alternative flows

Choose another endpoint; close the dialer.

## Failure scenarios

Missing dialer or nonnumeric sender disables the handoff with appropriate feedback.

## Acceptance criteria

1. Never initiate a call blindly.
2. The displayed destination is the one passed to Android.
3. QuietBox collects no call history.

## Related components and tests

- **Components** ContactsScreen and the Android dialer handoff.
- **Tests and scenarios** Intent and endpoint review; physical dialer handoff smoke. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
