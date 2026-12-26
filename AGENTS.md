# QuietBox contributor instructions

- Carry approved product changes on a versioned development branch while its pull request is in review. The owner approves a merge to `main`, public releases and implementation of the interactive tutorial separately.
- Invoke the [Product Storyteller](.codex/agents/product-storyteller.toml) for changes to a product flow, permissions, data handling, a user-visible default or onboarding. Ask it to compare the actual diff and tests with the feature inventory. It may update documentation independently, including user stories and diagrams. Review its changes with the implementation.
- Put new material in [Docs](Docs/README.md). Write English documentation, label informed inferences as such, and distinguish code evidence from actual test results. Use fictional phone numbers, synthetic SMS and anonymized examples. Keep real SMS, contact data, secrets and signing material out of public code, documentation and logs.
- Track every actionable backlog item as a GitHub issue before implementation starts. The issue is the canonical record of scope, priority, acceptance criteria, decisions, blockers and verification evidence; link related PRs and commits, update the issue as work progresses, and close it only after acceptance is verified. Record management decisions that do not require implementation in the relevant decision or handoff documentation instead.
- Keep a stable feature ID from the [feature inventory](Docs/Product/Feature-Inventory.md) when changing a flow. Update its lifecycle, linked story and sequence, the [onboarding surface](Docs/UX/Onboarding.md) if affected, accessibility and failure behavior, and applicable regression coverage. Update README or the changelog when installation, public behavior or supported scope changes.
- Run `python3 .github/scripts/validate-docs.py` for documentation. Use targeted host tests while implementing Android changes, then build, Lint and run the emulator suite at integration checkpoints. Record physical device and carrier checks separately.
- Keep documentation and README files ending with the QuietBox footer. Preserve third-party terms and notices alongside upstream assets. For additional details, see the [development workflow](Docs/Development/Development-Workflow.md).
 
- For Android work, read the relevant pinned skill documents listed in [Android agent skills](Docs/Development/Android-Agent-Skills.md) before implementation. Use the performance/benchmark skills for #95, design/token/accessibility skills for UI, privacy/lifecycle skills for SMS and Moved, and regression/verification gates for every implementation PR. These are advisory development references; project constraints, existing tooling and owner approvals take precedence. Record actual skill usage and test evidence, and do not execute unreviewed third-party commands or modify AET.

---

<sub>Made with ❤️ Hamid</sub>
