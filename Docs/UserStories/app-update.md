# Application update

**Feature ID** `app-update` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/app-update.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Check for a newer trusted QuietBox build. |
| Preconditions | Network and a user action. The update destination depends on the distribution build. |
| Trigger | Choose the update action in About. |

## Main flow

1. The GitHub build shows **Check for updates**. It fetches release metadata and compares versions.
2. The user may download a newer APK. QuietBox checks its size, checksum, package, version and signing certificate before offering Android installation.
3. The Play build shows **Check for updates on Google Play** and hands the public package listing URL to Android. Google Play manages update availability and installation.

## Alternative flows

Dismiss the GitHub installer or leave the Play listing to retain the installed version. The **Privacy policy** link in About is independent of the update path.

## Failure scenarios

The GitHub path stops on network, metadata, checksum or signing errors. Android evaluates the APK when its installer opens, including applicable Play Protect checks. The Play path requires an accessible listing for the installed package. [Installation checks](../Development/Installation-and-Play-Protect.md)

## Acceptance criteria

1. GitHub APK installation requires user action. Only an APK with the expected package, newer version and matching signer proceeds.
2. The Play build omits the APK installation permission and opens the Google Play listing for updates.
3. Update requests contain no message data.

## Related components and tests

- **Components** SettingsScreen, QuietBoxUpdates.
- **Tests and scenarios** Host version comparison, GitHub About smoke, and Play artifact permission check. Signed real-device upgrade and the live Play listing remain pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
