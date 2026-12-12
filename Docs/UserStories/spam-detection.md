# Spam detection and alert suppression

**Feature ID** `spam-detection` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/spam-detection.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Keep explicitly classified spam out of normal views and alerts. |
| Preconditions | Local rules and optional model have loaded; incoming SMS is identified. |
| Trigger | Ingest or reclassify a message. |

## Main flow

1. Evaluate explicit rules. Exact user rules precede general user rules and bundled rules within the same decision.
2. Apply explicit Block or Spam before Urgent alert handling. An exact Allow suppresses bundled Block or Spam matches and model suggestions. A conflicting explicit Block or Spam still applies.
3. Keep model-only suggestions in their normal message disposition. Place confirmed Spam separately and apply its alert/read policy.

## Alternative flows

Open Spam to review or restore classified items. Legitimate parts of a mixed conversation remain available in their normal scopes. Opening a normal category only changes the displayed list. Cleanup offers a separate Blocked scope for retained messages. Blocklist manages whether its rules remain active. See [Spam Candidate review](spam-candidate.md) for choosing an explicit rule.

## Failure scenarios

Missing model or uncertain sender is not conclusive spam; retain reachable SMS.

## Acceptance criteria

1. Confirmed spam is kept out of All, Unread and category counts.
2. A clean message in the same conversation remains visible.
3. Advisory matches alone do not suppress a normal message. Verify that explicit Block and Spam win against Urgent and against a conflicting Allow.
4. **Block sender** in Cleanup records a Blocked classification and a rule for the exact sender without deleting the SMS. A future SMS evaluated as Blocked is suppressed from normal alerts. D20 keeps message disposition and Urgent alert behavior separate.

## Related components and tests

- **Components** FilterEngine, QuietBoxRepository, SmsSyncRepository, ConversationIndex.
- **Tests and scenarios** Host classification and mixed-thread regressions, including explicit restrictions, exact Allow and advisory model outcomes. Android alert behavior remains pending device confirmation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
