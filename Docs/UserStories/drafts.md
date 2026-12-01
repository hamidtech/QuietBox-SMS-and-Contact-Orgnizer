# Draft management

**Feature ID** `drafts` · **Lifecycle** Updated in 2.7.0 preview · [Sequence diagram](../SequenceDiagrams/drafts.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Resume unsent text for the exact number I intended. |
| Preconditions | A destination-specific chat or a new-message draft is open. |
| Trigger | Enter or edit text. |

## Main flow

1. Bind text to destination.
2. Persist while editing.
3. Restore the relevant draft on returning. In New message, restore the selected group destinations with the message text.

## Alternative flows

Shared text and forwarded messages use a separate handoff draft; an addressless composer can retain a draft.

## Failure scenarios

Process death or navigation must not transfer a draft to a different address.

## Acceptance criteria

1. Restart restores the intended text.
2. Switching contact numbers retains independent drafts.
3. Successful queueing clears only submitted text. A group draft with a partial queue failure retains its text and known failed destinations, removing queued endpoints.

## Related components and tests

- **Components** QuietBoxViewModel, UserPreferencesRepository, SavedStateHandle.
- **Tests and scenarios** DataSafetyTest recipient binding; emulator draft restore. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
