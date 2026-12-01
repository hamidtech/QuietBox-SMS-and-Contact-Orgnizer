# Shared filter catalog

**Feature ID** `shared-catalog` · **Lifecycle** Updated in 2.7.0 preview · [Sequence diagram](../SequenceDiagrams/shared-catalog.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Review and apply updated categories and filtering rules. |
| Preconditions | Network can reach GitHub and a valid catalog is available. |
| Trigger | Tap Filter updates in Settings. |

## Main flow

1. Fetch and validate newer catalog.
2. Preview packages and opts.
3. Preserve local rules by default.
4. Apply selected updates.

## Alternative flows

Apply to past messages only when requested; cancel after preview.

## Failure scenarios

Network, malformed catalog or version mismatch leaves working local rules intact.

## Acceptance criteria

1. No SMS bodies are sent.
2. Version validation and preview work.
3. manual spam decisions are preserved.

## Related components and tests

- **Components** FilterCatalog, SettingsScreen, QuietBoxViewModel, QuietBoxRepository.
- **Tests and scenarios** Version, preserve and classify regression tests; offline failure scenario. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## 2.7.0 preview

WorkManager runs each accepted refresh or apply operation after you leave Settings. The app stores the preview for review and reports the outcome or failure reason. Android shows it on a separate **Filter catalog updates** channel when allowed. QuietBox also displays the result in an **OK** dialog.

---

<sub>Made with ❤️ Hamid</sub>
