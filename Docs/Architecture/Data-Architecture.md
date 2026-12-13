# Data architecture and privacy

| Authority | Stored data | Synchronization and privacy |
| --- | --- | --- |
| Android SMS Provider | Actual SMS address, body, time, subscription and read state. | QuietBox requires applicable system grants and the default SMS role for protected writes. Changes made via Android are reconciled into the app index. |
| Android Contacts Provider | Names, endpoints, source information and the device address book. | QuietBox egress is explicit export. Bulk deletion affects the device address book and requires review of the exact selected contacts. |
| Room | Search/classification index, rules, Focus sessions, learning feedback and staged delete metadata. | Use exported schemas and migration fixtures. The v2 schema migrates through v3 to v4. Synthetic fixture assertions cover existing messages, rules and focus data. |
| DataStore and app-private state | Theme, settings, category and thread organization, per-number drafts, handoff drafts and local operational state. Category navigation preferences and notification policies use separately versioned preference keys. | Preserve backward compatibility. An exact SMS destination owns its draft even when the contact has multiple numbers. |
| User-chosen backup | Settings, rules, categories, organization and keys that can restore stars for already existing messages. | JSON excludes raw SMS bodies, drafts, contact data and call history. Restore validates schema and merges matching rules; it restores backed-up preference and category values. |
| Packaged catalog and model | Sender reference data, synthetic-example model weights and category defaults. | Rules can be updated on request. SMS bodies and model feedback do not accompany catalog or release requests. |

Deletions and classification coordinate Room and provider IDs. When the provider and an app record can disagree, identify the authority explicitly and reconcile before reporting a completed operation. Notifications use Android platform controls and may be redacted by system policy. Never include real user records in exported debug fixtures, GitHub logs or product documentation.

See the [local backup flow](../UserStories/backup-restore.md), the [Internet access disclosure](Internet-Access.md), and the [model documentation](../../training/persian_sms/README.md).

---

<sub>Made with ❤️ Hamid</sub>
