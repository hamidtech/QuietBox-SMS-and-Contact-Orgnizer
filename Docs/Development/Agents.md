# Agents and responsibilities

The [Product Storyteller](../../.codex/agents/product-storyteller.toml) is a reusable project agent. A maintainer or implementation agent invokes it at the beginning of product work for context and again before handoff to update decisions and journeys against the final diff and test evidence. It is a project definition, with no scheduled job or unsupervised repository access.

| Role used in development | Contribution |
| --- | --- |
| Product Storyteller | Traces the product to Git, code, test and release evidence. Updates the feature lifecycle, decisions, user stories, sequences and onboarding inventory together. |
| Android audit | Reviewed SMS role, permission handling, local persistence, provider scheduling, notifications, dependencies and migration risks. |
| UI and UX audit | Reviewed navigation, accessibility states, empty/error behavior and interactions including RTL and destructive action confirmation. |
| Independent QA | Compared source claims against host tests, an API 36 emulator and checks that need real devices or carrier support. |
| Persian model research and training | Investigated promotional-SMS patterns and trained and tested a small model on synthetic examples. |
| Sender and category research | Investigated reference sources for Persian bank, service and operator senders. A directory match is not sender verification. |
| Tutorial research | Compares Compose approaches, verifies access and licensing and provides an implementation recommendation for later approval. |

Agent task outputs are draft evidence. The primary contributor reconciles discrepancies, checks public provenance, records test results and obtains approval for releases and tutorial implementation.

---

<sub>Made with ❤️ Hamid</sub>
