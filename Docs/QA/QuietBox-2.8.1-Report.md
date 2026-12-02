# QuietBox 2.8.1 QA report

The table records the earlier functional candidate built from commit [e413b3f](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/e413b3f741f5b79e85d5675a44a5d4020edcaba0). That signed candidate identifies as QuietBox 2.8.1, version code 19, with the application ID and signing certificate used by 2.8.0. See [PR #6](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/pull/6) and the [Android workflow](../../.github/workflows/android-ci.yml) for subsequent candidate checks.

| Check | Result | Evidence |
| --- | --- | --- |
| Debug and Release builds | Passed | [Android CI #69](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46686666306) |
| Unit tests | 50 passed, zero failures or skips | CI test reports, including literal mixed-script search and saved chat preferences |
| Release Lint | Zero errors, 37 warnings | CI Lint report |
| Android API 36 emulator smoke | Passed | SMS role, receive, Cleanup typing, reply through the long-press menu, send and navigation |
| Signed APK verification | Passed | Package name, versions, matching signing certificate and v2/v3 signatures |
| Signed in-place upgrade, physical notification UI and AOD, dual SIM, carrier delivery, TalkBack, and small-screen RTL/IME | Not run | [Device matrix](Device-Compatibility-Matrix.md) · [Upgrade plan](Upgrade-Migration-Tests.md) |
| Headphone-only sound | Excluded | [Android routing decision](../Architecture/Private-Notification-Audio.md) |

The reported lost pin still needs an in-place test on an existing installation. These results do not establish signing verification for a later APK.

---

<sub>Made with ❤️ Hamid</sub>
