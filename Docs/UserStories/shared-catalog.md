# Shared filter catalog

**Feature ID** `shared-catalog` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/shared-catalog.md)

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

## Sender research publication

[PR #9](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/9) records owner acceptance of the Rule Intelligence v0.4 research baseline for a limited rollout. Ongoing research does not gate the 2.9 app merge. Publish vetted public sender rules in a separate catalog PR. Installed clients should receive the supported data through Filter updates in Settings with their existing APK. The catalog change carries rule data only, with no SMS bodies, research export or manual file import. Verify that the published catalog is accepted by the client and test classification on existing and newly received synthetic SMS.

## Current behavior

WorkManager runs each accepted refresh or apply operation after you leave Settings. The app stores the preview for review and reports the outcome or failure reason. Android shows it on a separate **Filter catalog updates** channel when allowed. QuietBox also displays the result in an **OK** dialog.

---

<sub>Made with ❤️ Hamid</sub>
