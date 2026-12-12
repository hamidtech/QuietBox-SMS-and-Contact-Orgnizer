# Shared filter catalog

**Feature ID** `shared-catalog` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/shared-catalog.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Review and apply updated categories and filtering rules. |
| Preconditions | Network can reach GitHub and a valid catalog is available. |
| Trigger | Tap Filter updates in Settings. |

## Main flow

1. Select **Refresh from GitHub** to fetch and validate the catalog.
2. Review the downloaded packages and choose which ones to apply. **Keep my changes** is on by default and preserves edited rules and categories.
3. Select **Apply catalog** to install the chosen updates.
4. With **Reclassify existing messages** enabled, QuietBox evaluates eligible existing SMS locally after installation. It saves the resulting classifications in one transaction. It skips any row removed, moved to Trash or reclassified after evaluation began. Manual decisions stay in place.

## Alternative flows

Leave **Reclassify existing messages** off to keep stored classifications. Dismiss the preview to leave the installed catalog in place. Refresh also stages catalogs without selectable packages. **Show catalog changes** controls the detail displayed in the preview.

## Failure scenarios

An offline connection, malformed download or older preview prevents applying the catalog. If the optional reclassification fails before the transaction commits, the existing classifications stay in place. A successfully installed catalog remains available to classify new messages. If saving catalog settings fails during Apply, the rule changes roll back. Check **Installed catalog** before retrying.

## Acceptance criteria

1. Refresh sends no SMS bodies. An existing installation can fetch and apply catalog data without reinstalling its APK.
2. A malformed or older catalog cannot replace an installed catalog. Leaving Keep my changes enabled protects locally edited rules and categories.
3. Reclassification requires an explicit opt-in. Applying it preserves manual spam decisions and skips rows removed, moved to Trash or reclassified since evaluation began.
4. A failure during the reclassification transaction leaves the affected messages at their prior classifications.

## Related components and tests

- **Components** FilterCatalog, CatalogUpdateWorker, FilterUpdateSettings, QuietBoxRepository and QuietBoxDao.
- **Host regression** The [data safety fixture](../../app/src/test/java/com/example/DataSafetyTest.kt) exercises the unchanged and manually reclassified rows in the same batch.
- **Device scenarios** Verify an installed v2-to-v3 refresh and apply, local overrides and reclassification rollback. Exercise offline, corrupt, interrupted and repeated updates on a device with an existing installation. See the [regression baseline](../QA/Regression-Baseline.md) for execution evidence.

## Sender research publication

[PR #9](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/9) records owner acceptance of the Rule Intelligence v0.4 research baseline for a limited rollout. Ongoing research does not gate the 2.9 app merge. Publish vetted public sender rules in a separate catalog PR. Installed clients should receive the supported data through Filter updates in Settings with their existing APK. The catalog change carries rule data only, with no SMS bodies, research export or manual file import. Verify that the published catalog is accepted by the client and test classification on existing and newly received synthetic SMS.

## Current behavior

WorkManager continues an accepted refresh or apply operation after you leave Settings. The app saves the preview for review and reports progress and the outcome on the **Filter catalog updates** channel when Android permits it. QuietBox also shows the result or failure reason in an **OK** dialog.

---

<sub>Made with ❤️ Hamid</sub>
