# QuietBox

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="Docs/DesignSystem/Brand/Wordmark/quietbox-lockup-dark.svg">
  <img src="Docs/DesignSystem/Brand/Wordmark/quietbox-lockup.svg" alt="QuietBox wordmark and Q speech-bubble symbol" width="340">
</picture>

QuietBox is a local-first Android SMS and contact organizer. It puts conversations, Persian spam review and address-book cleanup in one app, so organizing the inbox does not require moving its contents to a separate service. [Project story](Docs/Product/Product-Story.md) · [Product principles](Docs/Product/Product-Principles.md)

## Install and compatibility

- **Stable release**. Download `QuietBox.apk` from [GitHub Releases](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest). GitHub's Latest link excludes pre-releases.
- **Release history**. The [releases list](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases) includes earlier stable builds and pre-releases. [Changelog](CHANGELOG.md)
- **Android requirements**. Android 7.0 (API 24) or later. Text messaging needs compatible SMS service and Android's default SMS role. Use an APK signed by the same certificate for an in-place update. [Default SMS setup](Docs/UserStories/default-sms.md) · [Update flow](Docs/UserStories/app-update.md)

In the app, **Settings → About → Check for updates** opens the official page when a newer stable version is available. Download and install the signed APK from that page.

If Android shows a Play Protect warning during installation, check the exact message and confirm you downloaded a signed release APK. [Installation checks and Play Protect](Docs/Development/Installation-and-Play-Protect.md)

## Features

| Area | What QuietBox supports |
| --- | --- |
| SMS management | Conversations, local search, automatic sender categories for matching SMS, Unread, pinning, per-number drafts, quoted replies, SIM choice, scheduled sending and available carrier delivery reports. [Inbox](Docs/UserStories/inbox.md) · [Categories](Docs/UserStories/categories.md) · [Send SMS](Docs/UserStories/send-sms.md) · [Scheduled SMS](Docs/UserStories/scheduled-sms.md) |
| Contact management | Find and edit device contacts, choose a recipient number, review duplicate links and export or remove selected contact records. [Contacts](Docs/UserStories/contacts.md) · [Multiple numbers](Docs/UserStories/multiple-numbers.md) |
| Cleanup | Review selected messages, stage deletions with Undo, scan verification codes and manage incoming sender or keyword rules. [Message Cleanup](Docs/UserStories/cleanup.md) · [Verification codes](Docs/UserStories/otp.md) |
| Persian spam detection | Bundled offline classifier with local feedback, candidate review and explicit rules. [Persian model](Docs/UserStories/persian-model.md) · [Model feedback](Docs/UserStories/model-feedback.md) |
| Focus and Insights | Use a timed Focus session and review local filtering and messaging counts. [Focus and Insights](Docs/UserStories/focus.md) |
| Notifications | See conversation alerts and use eligible actions such as Reply, Delete, Mark as read and Spam candidate for eligible messages. Configure per-category channels through Android. [Notifications and recovery](Docs/UX/Notifications-and-Recovery.md) · [Spam Candidate](Docs/UserStories/spam-candidate.md) |
| Customization | Adjust theme, chat appearance, gesture options, layout and startup destination. [Settings and privacy](Docs/UserStories/settings.md) · [Shared controls](Docs/UX/Shared-Controls-and-Conversation-Actions.md) |

## Privacy, permissions and offline use

QuietBox uses Android's SMS and Contacts providers. Inbox search, rules, model feedback, drafts, backups and Insights run locally. Sending text still requires carrier SMS service. Checking for app updates, refreshing the optional catalog and loading map tiles use the Internet. Exports go to the destination you choose. [Data ownership](Docs/Architecture/Data-Architecture.md) · [Internet access and data sent](Docs/Architecture/Internet-Access.md)

The app requests the default SMS role for provider writes. Contacts, notifications and current location request their associated permissions for the features that use them. [Permission setup](Docs/UserStories/permissions.md) · [Welcome and access](Docs/UX/Onboarding.md)

## Architecture and build

QuietBox uses Kotlin, Jetpack Compose, Material 3, Room, DataStore and WorkManager. Android's SMS Provider holds the original messages. QuietBox keeps its local index and preferences separately. [System architecture](Docs/Architecture/System-Architecture.md)

Open the project in Android Studio, or use JDK 25, the Gradle version in the repository's wrapper configuration, and the Android SDK packages declared in CI.

```sh
gradle :app:testDebugUnitTest :app:lintRelease :app:assembleDebug :app:assembleRelease
python3 .github/scripts/validate-docs.py
```

[Build setup and signing](Docs/Development/Development-Workflow.md) · [Android CI](.github/workflows/android-ci.yml) · [QA strategy](Docs/QA/QA-Strategy.md) · [2.8.1 QA report](Docs/QA/QuietBox-2.8.1-Report.md)

## Known limitations

- QuietBox supports text SMS. MMS and RCS are outside scope. Multi-recipient sends deliver a separate SMS per number, with optional local batch history. [Scope decisions](Docs/Product/Rejected-Features.md) · [Local SMS groups](Docs/UserStories/local-sms-groups.md)
- Notification presentation, vibration, and iPhone Tapback interoperability depend on system settings, device behavior and received SMS format. [Notification behavior](Docs/UX/Notifications-and-Recovery.md) · [Private notification audio](Docs/Architecture/Private-Notification-Audio.md) · [Tapback compatibility](Docs/UX/Shared-Controls-and-Conversation-Actions.md#iphone-tapback-over-sms)
- An SMS delivery report depends on the carrier. Recognized Iranian operator prefixes represent original allocation and may differ after number portability. [Delivery details](Docs/UserStories/message-details.md) · [Prefix references](Docs/Architecture/Iranian-Mobile-Prefixes.md)
- Direct assignment of individual Cleanup results to custom Inbox categories is outside the current flow. [Cleanup story](Docs/UserStories/cleanup.md)

## Release history and roadmap

Version 2.0 introduced QuietBox's public Android APK. The subsequent milestones cover default SMS handling, Persian spam detection, conversations, local backup and more precise cleanup and notification controls. [Changelog](CHANGELOG.md) · [Timeline](Docs/Product/Product-Evolution.md)

The 2.8.1 work addresses search, chat navigation, input, upgrade behavior and the QuietBox visual identity. The interactive tutorial remains a research proposal. [Design system](Docs/DesignSystem/README.md) [Feature inventory](Docs/Product/Feature-Inventory.md) · [Tutorial research](Docs/UX/Interactive-Tutorial-Research.md)

QuietBox uses a [proprietary license](LICENSE). Bundled resources and libraries retain their upstream terms. [Third-party resources and licenses](Docs/Development/Third-Party.md)

[Privacy policy](Docs/privacy-policy.md) · [Google Play submission audit](Docs/QA/Google-Play-Compliance.md), adapted from [Mirza Iqbal’s App Store Compliance Playbook](https://github.com/mjmirza/app-store-compliance).

---

<sub>Made with ❤️ Hamid</sub>
