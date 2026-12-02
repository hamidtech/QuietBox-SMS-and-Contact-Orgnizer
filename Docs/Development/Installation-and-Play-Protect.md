# Installing QuietBox and diagnosing a block

QuietBox distributes `QuietBox.apk` through GitHub Releases. The Android CI artifact named `QuietBox-release-candidate` contains `app-release-unsigned.apk`. That file is a build output for QA and requires release signing before distribution. The CI emulator uses a temporary test certificate to exercise installation and app behavior. [GitHub Releases](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases) · [Android CI](../../.github/workflows/android-ci.yml)

## Updating from QuietBox

Open **Settings → About → Check for updates**. If a newer stable version is available, QuietBox opens its exact GitHub Releases page. Download the signed `QuietBox.apk` from there and open it from your browser or file manager. Android evaluates the file for installation and enforces signing continuity for updates. The updated app can keep its existing data when the application ID and signing certificate match.

## What the phone may show

| Device message or behavior | What to check |
| --- | --- |
| Android asks whether the browser or file manager may install apps | This is Android's permission for the installer source. Record which source is opening the signed release file. |
| Android rejects an update and reports a conflicting package or signature | Check the installed version and the new APK's package and signing certificate. Preserve the installed copy and app data while checking. |
| Play Protect offers a scan or explicitly blocks installation | Record the exact message and whether it offers a scan. Play Protect evaluates APKs from outside Play and can block unverified APKs that request certain sensitive permissions. |
| QuietBox opens but Android will not grant the SMS role or a permission | Installation succeeded. Use QuietBox's access guide to identify the role or permission at issue. |

[Google Play Protect help](https://support.google.com/googleplay/answer/2812853/) · [Android signing documentation](https://developer.android.com/studio/publish/app-signing) · [QuietBox access guide](../UserStories/permissions.md)

Google identifies `READ_SMS` and `RECEIVE_SMS` among the declarations checked by enhanced fraud protection for APKs installed from internet sources. QuietBox declares both for its default SMS workflow. The public source and build logs make the app auditable. Android separately checks its signing certificate and Play Protect can evaluate the installed binary. The reported block has no confirmed cause without the exact warning, APK and device details. [Google's description of the fraud protection checks](https://security.googleblog.com/2024/02/piloting-new-ways-to-protect-Android-users-from%20financial-fraud.html) · [QuietBox Android manifest](../../app/src/main/AndroidManifest.xml)

## Verification and reporting

1. Record the release tag or APK source, Android version, device model, country and whether the attempt was a first install or an update. Include the exact warning or a cropped screenshot with personal details removed.
2. Compare the downloaded APK with the release digest when available. Run Android SDK Build Tools' `apksigner verify --verbose --print-certs QuietBox.apk` and compare the signing certificate SHA-256 fingerprint with the previous official APK for an in-place update.
3. Follow any Play Protect scan prompt offered by Android. If it explicitly blocks the verified release and the maintainer believes the classification is incorrect, the maintainer can appeal with the package name, exact signed release, APK digest, certificate fingerprint and device message. [Report a QuietBox issue](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues) · [Android apksigner](https://developer.android.com/tools/apksigner) · [Google Play Protect appeal](https://support.google.com/googleplay/android-developer/answer/2992033)

GitHub Actions builds the APK under the project's build workflow. The release signing certificate is the identity Android checks when updating the app. Android developer verification is a separate Google program. For distribution outside Google Play, the maintainer can use Android Developer Console to verify the developer and register the existing package and signing key. Registration has its own rollout and is independent of a Play Protect appeal. [Android developer verification](https://developer.android.com/developer-verification)

---

<sub>Made with ❤️ Hamid</sub>
