# Pinning and conversation preferences

**Feature ID** `pinning` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/pinning.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Keep an important thread easy to find. |
| Preconditions | An indexed conversation exists. |
| Trigger | Tap Pin in conversation options. |

## Main flow

1. Store the pin by normalized SMS endpoint in DataStore. When reading legacy data, normalize stored pin, mute and archive numbers and ignore unrecognized organization fields.
2. Project pinned rows above unpinned rows.
3. Show pin state in Inbox.

## Alternative flows

Unpin, mute or archive independently.

## Failure scenarios

Renamed contact must preserve identity; deleted thread does not create a phantom row.

## Acceptance criteria

1. Pin, mute and archive resolve to the same endpoints after restart or a supported in-place update.
2. Only selected conversations move.
3. The pin indicator is accessible.

## Related components and tests

- **Components** ConversationsScreen, ConversationIndex, UserPreferencesRepository.
- **Tests and scenarios** Preference persistence and Inbox ordering tests. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
