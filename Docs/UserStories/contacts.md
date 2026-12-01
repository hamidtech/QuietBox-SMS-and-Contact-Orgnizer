# Contact management

**Feature ID** `contacts` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/contacts.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Inspect, edit, export or safely remove selected contacts. |
| Preconditions | Contacts read access for viewing and write access for edits. |
| Trigger | Open Contact Cleaner and select an action. |

## Main flow

1. Load device contacts.
2. Search or filter.
3. Confirm the exact edit, export or deletion scope.

## Alternative flows

Use the system contact editor; export only selected contacts.

## Failure scenarios

Permission denial prompts recovery; hidden selections require explicit inclusion; provider write can fail.

## Acceptance criteria

1. Show names and account/source before removal.
2. Never remove hidden selections implicitly.
3. Handle empty results without losing state.

## Related components and tests

- **Components** ContactsScreen, ContactRepository, QuietBoxViewModel.
- **Tests and scenarios** Data-safety checks and permission smoke; real device account sync pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved duplicate flow suggests records based on normalized phone, email or name, shows matching evidence and account information, and requires review before editing any records. Name-only and cross-account suggestions require particular care.

---

<sub>Made with ❤️ Hamid</sub>
