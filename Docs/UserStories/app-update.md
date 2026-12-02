# Application update

**Feature ID** `app-update` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/app-update.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Find the official page for a newer QuietBox release. |
| Preconditions | Network access and an app that can open an HTTPS link. |
| Trigger | Choose the update action in About. |

## Main flow

1. In the GitHub build, choose **Check for updates**. QuietBox fetches metadata from the official repository and compares the available stable version with the installed version.
2. When a newer stable release is available, Android opens the page for that exact GitHub release. The page contains the release notes and signed APK. The user chooses whether to download and install it through Android.
3. A build configured for Google Play opens its Play listing. Google Play handles update availability and installation. QuietBox currently distributes through GitHub Releases.

## Alternative flows

If there is no newer stable release, QuietBox reports that it is up to date. Leave the external page to keep the installed version. The Privacy policy link in About is independent of the update action.

## Failure scenarios

If the GitHub request fails, release metadata is invalid or Android cannot open the link, QuietBox reports a failure. Android checks the package, signing certificate, version and applicable Play Protect requirements when the user installs a file. [Installation checks](../Development/Installation-and-Play-Protect.md)

## Acceptance criteria

1. A newer stable GitHub release opens its own official release page. An older release, equal version, draft or pre-release does not launch an external page.
2. QuietBox has no APK download or installer path and declares no package installation permission. A Play-configured build opens its own listing.
3. Update requests contain no message data.

## Related components and tests

- **Components** SettingsScreen and QuietBoxUpdates.
- **Tests and scenarios** Host release selection and version comparison, GitHub About smoke, and built APK permission inspection. The live store listing and signed real-device upgrade require separate verification. See the [regression baseline](../QA/Regression-Baseline.md) for recorded test results.

---

<sub>Made with ❤️ Hamid</sub>
