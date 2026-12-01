# QuietBox

QuietBox is a local-first Android SMS and contact organizer built with Kotlin and Jetpack Compose. It brings conversations, Persian spam triage and contact cleanup into one app.

- Read, reply to and organize text messages with local search, categories, drafts and scheduled sending.
- Review likely Persian spam, sender rules, verification codes and pending deletions.
- Manage contacts, protect focus time and export QuietBox settings and rules as a local backup.

## Install

Download `QuietBox.apk` from [GitHub Releases](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest). QuietBox requires Android 7.0 (API 24) or later. On first launch, follow the in-app instructions to grant the default SMS role. Allow Contacts access to see saved names and manage your address book. When QuietBox holds the default SMS role, picture and group MMS are unavailable. RCS is outside the app's scope.

## Project status

The 2.8.0 release focuses on a compact SMS composer and a clearer Cleanup workspace. [Changelog](CHANGELOG.md)

[Product documentation](Docs/README.md) covers features, onboarding, architecture and testing.

QuietBox uses a [proprietary license](LICENSE). [Third-party components](Docs/Development/Third-Party.md) retain their upstream terms.

[Internet access and data flow](Docs/Architecture/Internet-Access.md) explains when QuietBox connects, which services it contacts, and what information is sent.

---

<sub>Made with ❤️ Hamid</sub>
