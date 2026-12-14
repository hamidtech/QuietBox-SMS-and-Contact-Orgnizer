# Development workflow

## Branch and build

Prepare the 2.9.0 preview on `preview/quietbox-2.9.0`. The owner approves merge and publication separately. Keep evidence per work package, including the exact revised paths and tested behavior.

Open the project in Android Studio or use JDK 25 and the Gradle version pinned in [the wrapper configuration](../../gradle/wrapper/gradle-wrapper.properties). Follow [Android CI](../../.github/workflows/android-ci.yml) for the Android SDK and Build Tools. Run focused tests before a complete checkpoint build.

```sh
gradle :app:testDebugUnitTest
gradle :app:lintRelease :app:assembleRelease :app:assembleDebug
python3 .github/scripts/validate-docs.py
```

The release build uses R8 for code and resource optimization. The emulator smoke test installs that release build using the ephemeral Android debug key from the CI runner. Keep the Android application ID and signing certificate stable across updates and preserve component names referenced by pending alarms and WorkManager jobs.

Use `feature/category-experience` for the independent category experience draft pull request. Its base is `preview/quietbox-2.9.0`. For the GitHub distribution, `-PquietboxPreview=true` selects `2.9.0-rc.3` (version code 22). Check the built manifest against all previously distributed APKs before publishing. [Category Experience acceptance](../QA/Category-Experience.md)

The owner-maintained [signing workflow on main](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/main/.github/workflows/manual-apk-signing.yml) uses the existing repository secrets. Run the Android quality gates on the category branch, then use a `preview/` ref at the same verified commit if the trusted signing workflow requires a preview source run. Verify the resulting APK's package, version, checksum and certificate before sharing it. Keep the current stable release marked Latest and keep previously published tags and APKs intact. The separate research branch has no role in this build path.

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
