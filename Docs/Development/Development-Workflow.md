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

For private category research, pass `-PquietboxPreview=true` to a local APK build to enable selected conversation export. The preview version is `2.9.0-rc.1` (`versionCode` 20). Standard builds leave the export disabled. Test with synthetic SMS and review JSON before sharing. See the [preview acceptance scenarios](../QA/Preview-Acceptance.md).

Only configure release signing in a private environment. The build accepts `KEYSTORE_PATH`, `STORE_PASSWORD` and `KEY_PASSWORD`; the alias is `upload`. Keep the keystore, passwords and device data outside repository files and CI logs.

## Definition of done

1. Identify the feature ID, approved scope, data authority, alternative flows and failure cases before implementation.
2. Record the behavior in a focused test. Run the smallest useful suite while editing and the full build and emulator smoke at integration checkpoints.
3. Ask Product Storyteller to reconcile the inventory, corresponding story and sequence, decisions and onboarding impact against the diff. Update README and the changelog when installation or public behavior changes.
4. Test material UI changes for real touch targets, large text, dark mode, right-to-left and accessibility behavior. List pending device, carrier or battery-management checks as pending.
5. Validate docs and summarize code, tests, limitations and unresolved decisions in the pull request.

The documentation check validates links, required coverage and footers. An Android workflow classifier skips build steps for known documentation-only changes; its named check is still reported. Unknown files and uninspectable diffs fall back to building Android.

## Shared sender catalog

Edit [filters/catalog.json](../../filters/catalog.json), increment the integer `version` and validate the applicable tests. Packages contain selectable sender categories, optional text rules and the shared allowlist. Family prefixes for gateways match the neutral bulk category. Apply the catalog via **Settings → Filter updates**. Preview and preserve local edits by default, and confirm separately before applying rules to past SMS. Manual spam outcomes are retained. A request fetches catalog data; no SMS body or learning feedback is sent.

---

<sub>Made with ❤️ Hamid</sub>
