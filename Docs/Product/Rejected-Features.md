# Removed, deferred and out-of-scope features

| Item | Lifecycle | Reason |
| --- | --- | --- |
| Pasted or shared non-SMS as Inbox rows | Removed | The SMS-only decision narrowed Inbox ingestion to the Android SMS Provider. Android share and Forward can still prefill an outbound composer. |
| Alternative message-pile Inbox layouts | Removed | The recorded change adopted a conversation-first Inbox and removed the obsolete layout switch. |
| Picture and group MMS | Out of scope by owner decision | Taking the default role means other SMS apps cannot be assumed to receive MMS for QuietBox. Installation and onboarding disclose the limitation. |
| Carrier-side group conversation for the local SMS batch | Out of scope for the SMS-only batch | The local batch view displays individual sends. Participants do not receive a shared conversation or each other’s replies. |
| RCS and standardized read receipts | Out of scope | The app uses Android's text SMS APIs and available carrier delivery reports. |
| Interactive product tutorial | Research and approval only | The owner explicitly separated framework research from implementation. |
| Cloud SMS or contact synchronization | Outside current implementation | Local backups store QuietBox settings and metadata. The repository contains no synchronization service or backend API for device messages. |
| Claiming current mobile network from prefix | Rejected by requirement | Original assignment and current operator can differ after mobile number portability. |

---

<sub>Made with ❤️ Hamid</sub>
