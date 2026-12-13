# Contact management

**Feature ID** `contacts` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/contacts.md)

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

## Next preview acceptance

The Contacts surface opens a dedicated Duplicate Contacts page. Inspect the reason and source accounts for each suggestion. Confirm one pair or select multiple pairs that share no underlying record. A successful link displays an Undo action for five seconds. Undo restores the prior Android aggregation state. Check stale records and provider permission changes before applying or undoing a batch.

## Current behavior

In Contact Cleaner, open **Review duplicate contacts**. Suggestions compare normalized names, numbers and emails. Review both records, the reason for the suggestion and each source account. **Link contacts** requires Contacts edit access and asks Android to aggregate the reviewed raw records while preserving both source accounts. QuietBox rechecks that the source records still exist before requesting the link.

[Contact Cleanup selection and accessibility](../UX/QuietBox-UI-Audit-Follow-up.md#android-and-sms-benchmark-follow-up).

---

<sub>Made with ❤️ Hamid</sub>
