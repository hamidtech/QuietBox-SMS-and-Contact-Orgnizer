# QuietBox

QuietBox is an Android app for organizing SMS and managing device contacts. It runs locally with Kotlin, Jetpack Compose, Room, and DataStore.

## Features

- **Inbox** — Set QuietBox as the default SMS app to receive and store text SMS on the phone. Read, reply, compose, and review sent or failed messages. Filter by keyword and delete or categorize matches in bulk.
- **Filters and blocklist** — Apply keyword, sender, and regular-expression rules to organize messages inside QuietBox.
- **Focus** — Start a timed focus session, hold eligible messages for a digest, and allow urgent rules through.
- **Contacts** — Search, edit, export selected contacts as JSON, and review cleanup candidates. Bulk removal deletes the selected contacts from the device address book.
- **Insights** — Review message and filtering activity.

The Android SMS database is the source of truth. Confirmed deletion permanently removes selected SMS from the phone. Categories, filters and Focus are QuietBox features. QuietBox uses the default SMS SIM and supports text SMS only. MMS attachments, MMS group messages, and RCS are unsupported.

## Inbox and cleanup

Change Inbox layout or swipe direction in SMS settings. Contact grouping uses the phone’s address book when permission is granted. Long-press a message to enter selection mode, or use **Select all** after searching. Deletion moves selected messages to **Cleanup → Pending deletions** for five minutes. The inline Undo bar is visible for five seconds. Android can defer final deletion until background work runs.

The optional Persian spam model runs offline. Categorize a message as **Spam** or **Clean** to provide feedback. **Cleanup → Scan for Persian spam** checks previously indexed messages. The model only labels messages. [Training data, results, and reproducible job](training/persian_sms/README.md)

Insights groups SMS by Iranian bank, service provider, and retailer. The [Central Bank directory](https://www.cbi.ir/BanksInstitutions/BankInstitute.aspx) and [2026 bank roster](https://irangaah.ir/blog/iranian-banks-list) inform the bundled list, including aliases for historical lenders. Sender and body matches are hints and do not verify sender identity. Some organizations have no known SMS alias.

## Install

Download **QuietBox.apk** from [GitHub Releases](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases). QuietBox requires Android 7.0 (API 24) or later. Open the APK and allow installation from your chosen installer if Android prompts you.

## Develop

Open the project in Android Studio or use JDK 25 and the Gradle version pinned in `gradle/wrapper/gradle-wrapper.properties`. Install Android SDK Platform 37.2 and Build Tools 36.0.0. To run the same checks as [Android CI](.github/workflows/android-ci.yml):

```sh
gradle :app:testDebugUnitTest :app:lintRelease :app:assembleRelease
```

For a local signed release, provide `KEYSTORE_PATH`, `STORE_PASSWORD`, and `KEY_PASSWORD` through your environment. The signing alias is `upload`. Keep the release keystore and passwords private.
