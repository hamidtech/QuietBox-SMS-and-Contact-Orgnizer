# Application update

**Feature ID** `app-update` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/app-update.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Check for a newer trusted QuietBox build. |
| Preconditions | Network and user-initiated request; public GitHub release may exist. |
| Trigger | Tap Check for updates in About. |

## Main flow

1. Fetch release metadata.
2. Check version and download checksum.
3. Verify package, Android API compatibility and signature.
4. Open Android installer.

## Alternative flows

Dismiss installer; keep installed version if there is no update.

## Failure scenarios

Broken URL, network, checksum or signing mismatch aborts the download or handoff. Android still evaluates the APK when the installer opens, including any applicable Play Protect checks. [Installation checks](../Development/Installation-and-Play-Protect.md)

## Acceptance criteria

1. No silent installation.
2. Only matching package and valid signature proceed.
3. No message data is sent.

## Related components and tests

- **Components** SettingsScreen, QuietBoxUpdates.
- **Tests and scenarios** Package, version and checksum validation; signed real-device upgrade pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
