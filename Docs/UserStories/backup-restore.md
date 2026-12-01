# Local backup and restore

**Feature ID** `backup-restore` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/backup-restore.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Move QuietBox configuration without exporting my inbox. |
| Preconditions | Local file access via Android and valid JSON for restore. |
| Trigger | Tap local backup or restore in Settings. |

## Main flow

1. Create/read bounded JSON.
2. Validate fields and schema.
3. Restore configuration and merge matching rules.

## Alternative flows

Share exported file explicitly; cancel picker; restore existing star keys where possible.

## Failure scenarios

Reject corrupt or oversized input; require accessible file URI and avoid silent data loss.

## Acceptance criteria

1. No SMS bodies, drafts, contacts or call history are exported.
2. Valid settings and rules round-trip.
3. Repeat import does not duplicate matching rules.

## Related components and tests

- **Components** BackupSettings, LocalBackup, QuietBoxDao, UserPreferencesRepository.
- **Tests and scenarios** Robolectric backup round-trip; physical Android Files import/export pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
