# Development workflow

## Branch and build

Branch approved work from main, and open a PR with the exact changed paths and verification evidence. The owner approves merge and publication separately.

Open the project in Android Studio or use JDK 25 and the Gradle version pinned in [the wrapper configuration](../../gradle/wrapper/gradle-wrapper.properties). Follow [Android CI](../../.github/workflows/android-ci.yml) for the Android SDK and Build Tools. Run focused tests before a complete checkpoint build.

```sh
gradle :app:testDebugUnitTest
gradle :app:lintRelease :app:assembleRelease :app:assembleDebug
python3 .github/scripts/validate-docs.py
```

The release build uses R8 for code and resource optimization. The emulator smoke test installs that release build using the ephemeral Android debug key from the CI runner. Keep the Android application ID and signing certificate stable across updates and preserve component names referenced by pending alarms and WorkManager jobs.

Version Android builds in [app/build.gradle.kts](../../app/build.gradle.kts). Check the release manifest against the last published APK before advancing the version. [Category Experience acceptance](../QA/Category-Experience.md)

PRs to main run host tests, Lint and a debug build for Android changes. Runtime-sensitive changes also run focused provider and scheduling instrumentation on Android 36. Superseded PR runs are cancelled. Main runs the full Android 36 SMS smoke, upgrade from the published 3.0.0 APK, and Android 24 checks. The unsigned candidate is uploaded after the full suite passes and retained for 21 days. Android diagnostic artifacts are retained for seven days.

[APK signing](../../.github/workflows/manual-apk-signing.yml) creates a signed APK and checksum from a successful main push run. Manual signing accepts the run ID and APK version and code. A reviewed test-delivery request pins the exact successful main push run and its source SHA. Both private signing paths require that source to be an ancestor of the signing revision; the complete tree diff may contain only Markdown under `Docs/`, the signing workflow itself, and the reviewed delivery JSON. Every other change, including Android source, build configuration, CI, tests and unknown paths, requires a new full main build. Both paths verify package, version and permanent certificate. Public publication still requires explicit owner authorization, the manual publication option and an exact match between CI and dispatch SHA. The published APK supplies the upgrade baseline.

The six historical workflow entries are manually disabled. Their YAML files were retired: **Prepare QuietBox 2.0**, **Publish QuietBox 2.0**, **Publish QuietBox 2.1**, **Publish QuietBox 2.2**, **Publish QuietBox 2.3** and **Remove confirmed QuietBox releases**.

## Backlog-to-completion traceability

Every actionable backlog item must become a GitHub issue **before implementation begins**. The issue is the canonical project record that connects the request and decisions to the delivered and verified result.

1. **Create the issue first.** State the user need, scope, priority, dependencies or unresolved decisions, and observable acceptance criteria. If scope is unclear, keep the issue open and resolve the questions there before implementation.
2. **Record decisions and changes.** Use the issue discussion to capture clarifications, scope changes, implementation choices, blockers and links to relevant design or handoff documents. Link the implementation pull request and commits to the issue.
3. **Implement and verify against the issue.** Keep the issue open while implementation or required device, carrier or other acceptance checks are outstanding. Record what was tested and what remains unverified; do not present planned checks as completed evidence.
4. **Update the project record and close.** Update affected feature inventory, user stories, diagrams, regression records or the handoff when the work changes them. Close the issue only after its acceptance criteria are met and the evidence is recorded.
5. **Keep management decisions distinct.** A decision such as whether or when to integrate a preview is not an implementation issue by itself. Record it in the relevant decision or handoff document; create an issue only for concrete work that follows from that decision.

A deferred or rejected item should retain its decision and reason in the issue or decision record so the project history remains understandable.

## Definition of done

1. Identify the feature ID, approved scope, data authority, alternative flows and failure cases before implementation.
2. Record the behavior in a focused test. Run the smallest useful suite while editing and the full build and emulator smoke at integration checkpoints.
3. Ask Product Storyteller to reconcile the inventory, corresponding story and sequence, decisions and onboarding impact against the diff and test evidence. Update README and the changelog when installation or public behavior changes.
4. Test material UI changes for real touch targets, large text, dark mode, right-to-left and accessibility behavior. List pending device, carrier or battery-management checks as pending.
5. Validate docs and summarize code, tests, limitations and unresolved decisions in the pull request.

The documentation check validates links, required coverage and footers. An Android workflow classifier skips build steps for known documentation-only changes; its named check is still reported. Unknown files and uninspectable diffs fall back to building Android.

## Shared sender catalog

Edit [filters/catalog.json](../../filters/catalog.json), increment the integer `version` and validate the applicable tests. Packages contain selectable sender categories, optional text rules and the shared allowlist. Family prefixes for gateways match the neutral bulk category. Apply the catalog via **Settings → Filter updates**. Preview and preserve local edits by default, and confirm separately before applying rules to past SMS. Manual spam outcomes are retained. A request fetches catalog data; no SMS body or learning feedback is sent.

---

<sub>Made with ❤️ Hamid</sub>
