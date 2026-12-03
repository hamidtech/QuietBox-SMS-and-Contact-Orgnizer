# Export reliability and Rule Intelligence

Status: incremental implementation; not release-ready.

## Root cause audit
The prior exporter streams JSON directly to a SAF destination, uses a composition-bound coroutine, and materializes each conversation through loadConversation. A cancelled operation or provider write failure can leave truncated JSON. The observed incomplete UTF-8 sequence is consistent with byte truncation but does not identify its source. Two supplied damaged files were examined privately at byte level. Both end exactly on 4096-byte boundaries (1680 and 130 blocks); one ends mid-object and the other mid-string with an incomplete UTF-8 sequence. This is strong evidence of truncation, not proof of which layer caused it. No device logs or pre-transfer copies are available. No SMS content, sender identity or raw files were committed. Transfer and destination limits remain untested. The existing path uses CreateDocument, not Share Intent. loadConversation(null) excludes inbox rows and must not be used for all-history exports.

## Implemented first increment
Selected conversations: cursor iteration, local staging, strict UTF-8 and JSON parsing, record counts, metadata v2, destination SHA-256 readback, temporary file cleanup. SAF cannot promise atomic replacement; failed destination cleanup is best effort. Lifecycle ownership remains unresolved.

## Remaining release gates
- Durable lifecycle-independent job, cancellation, storage checks, progress, save/share.
- All five modes, filters, source snapshot and preview/exclusion.
- JSON/ZIP/split, manifest and checksums; explicitly handle a conversation exceeding a part limit without invalid JSON.
- Rule dataset: conservative organizational sender allowlist/evidence, exclude personal conversations by default, allow reviewed business mobile senders, preserve organizational short codes. Redact private identifiers, names, personal addresses, amounts, OTPs, link parameters and tokens; uncertain free text must be excluded or manually reviewed. Regex alone cannot guarantee anonymity.
- Synthetic tests for 0/100/1000/10000/30000/100000 messages, giant conversation, Unicode, invalid UTF-8, cancellation, disk exhaustion, process lifecycle, format integrity and anonymization. Never upload real SMS.
- CI, signed preview and physical device validation before publishing. No main merge or stable promotion.
