# Local backup and restore

**Feature ID** `backup-restore` · **Lifecycle** Implemented, recovery incomplete · [Sequence diagram](../SequenceDiagrams/backup-restore.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Back up configuration separately or explicitly include my SMS history. |
| Preconditions | Android document access. SMS history requires SMS access and the default SMS role. |
| Trigger | Open **Local backup** in Settings and choose the Export or Import section. |

## Main flow

1. In **Export**, choose whether to include SMS history, drafts and schedules and whether to protect the file with a password. Create the backup and save it through Android Files. Configuration backups can also be shared explicitly.
2. In **Import**, supply the password for an encrypted file and open a supported file. Review the restore scope and counts before applying it. Current backups include an integrity checksum. Legacy backup versions remain readable.
3. Confirm replacement of backed-up preferences and categories. QuietBox merges matching rules, restores eligible historical messages with exact-content deduplication, and keeps any already existing draft or schedule. Restored schedules enter the queue for review without being armed.

## Alternative flows

Share a configuration backup explicitly, cancel the picker or decline the restore preview. QuietBox matches stars where it can identify the corresponding messages and converts restored fixed SIM preferences to Ask.

## Failure scenarios

Validation rejects invalid, oversized or unreadable files and incorrect passwords before applying the preview. The backup payload limit is 32 MB, with up to 100,000 SMS records and an additional export text-size limit. Destination history can exceed the archive limits. Restore counts only eligible exact identities that occur in the archive, so its retained matching state is bounded by the archive size.

If writing preferences fails after merging rules, QuietBox attempts to reverse the rule changes made by that restore. The progress marker remains available after an interrupted restore. Settings directs the user to import the same file to reconcile. Inserted SMS remain in the provider. Process death between storage writes can leave partial state across the SMS Provider, rules, preferences and schedules.

## Acceptance criteria

1. A configuration backup excludes SMS bodies, drafts and schedules. A full backup requires explicit opt-in and does not include Contacts or call history.
2. Verify settings, categories, rules, pins, archives, Smart Views, matching stars and notification policy across a backup and restore. Verify the encrypted path on API 24 and API 36.
3. Repeat import preserves matching messages and their original duplicate counts and avoids duplicate matching rules. Inbox, Sent and Failed rows are eligible for historical restore. Queued, Outbox and provider Draft rows remain archive-only.
4. Imported drafts keep their recorded destinations and cannot overwrite existing drafts. Restored schedules require review and a new future time before being armed. Confirm that restore never transmits SMS.
5. Verify reimport into a destination with unrelated history exceeding the archive limits. Count only eligible matching rows and preserve duplicate multiplicity. Verify that a preference-write failure reverses only the imported rule changes.
6. Record recovery evidence for interrupted restores and role loss.
7. Verify the separate Export and Import groups on a small display with large fonts and the keyboard visible. Saving and sharing stay with Export. Restore preview and confirmation stay with Import. Configuration sharing remains available after creation; SMS archives can be saved to Files.

## Related components and tests

- **Components** BackupSettings, LocalBackup, QuietBoxDao, UserPreferencesRepository.
- **Tests and scenarios** Host backup/cipher cases and configuration backup creation in SMS smoke. Larger destination, repeat import and preference-write compensation require regression evidence. Process-death recovery, physical Android Files and API 24 encryption portability are pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
