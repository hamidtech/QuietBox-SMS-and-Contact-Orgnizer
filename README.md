# QuietBox

QuietBox is an Android app for organizing SMS, triaging shared messages, and managing device contacts. It runs locally with Kotlin, Jetpack Compose, Room, and DataStore.

## Features

- **Inbox** — Import device SMS with permission, paste text, or share text to QuietBox from another app. Search by sender, keyword, or filter rule.
- **Filters and blocklist** — Apply keyword, sender, and regular-expression rules to organize messages inside QuietBox. Preview rules against sample messages before saving.
- **Focus** — Start a timed focus session, hold eligible messages for a digest, and allow urgent rules through.
- **Contacts** — Search, edit, export selected contacts as JSON, and review cleanup candidates. Bulk removal deletes the selected contacts from the device address book.
- **Insights** — Review message and filtering activity.

QuietBox stores its inbox and settings on the device. It uses Android's share target for messages from other apps and opens the corresponding app for supported handoffs. SMS and contacts features depend on the permissions you grant and the device's Android settings.

## Install

Download **QuietBox.apk** from [GitHub Releases](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases). QuietBox requires Android 7.0 (API 24) or later. Open the APK and allow installation from your chosen installer if Android prompts you.

## Develop

Open the project in Android Studio or use JDK 25 and the Gradle version pinned in `gradle/wrapper/gradle-wrapper.properties`. Install Android SDK Platform 37.2 and Build Tools 36.0.0. To run the same checks as [Android CI](.github/workflows/android-ci.yml):

```sh
gradle :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

For a local signed release, provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` through your environment. The signing alias is `upload`. Keep the release keystore and passwords private.
