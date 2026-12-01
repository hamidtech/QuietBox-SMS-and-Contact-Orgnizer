# Draft management

**Feature ID** `drafts` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/drafts.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Resume unsent text for the exact number I intended. |
| Preconditions | A destination-specific chat or a new-message draft is open. |
| Trigger | Enter or edit text. |

## Main flow

1. Bind text to destination.
2. Persist while editing.
3. Restore the relevant draft on returning.

## Alternative flows

Shared text and forwarded messages use a separate handoff draft; an addressless composer can retain a draft.

## Failure scenarios

Process death or navigation must not transfer a draft to a different address.

## Acceptance criteria

1. Restart restores the intended text.
2. Switching contact numbers retains independent drafts.
3. successful queueing clears only submitted text.

## Related components and tests

- **Components** QuietBoxViewModel, UserPreferencesRepository, SavedStateHandle.
- **Tests and scenarios** DataSafetyTest recipient binding; emulator draft restore. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
