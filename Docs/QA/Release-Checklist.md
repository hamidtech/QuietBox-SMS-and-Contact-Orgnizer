# Release checklist

1. Review implementation, scope, privacy and migration risks.
2. Verify build, lint and automated checks on the candidate commit.
3. Execute functional, UX, regression and signed in-place upgrade cases. Record manual evidence.
4. Confirm the release APK retains the SMS permission and omits the package installer and exact-alarm permissions. Verify that a newer stable release opens the correct page. If Play submission is planned, complete the [submission audit](Google-Play-Compliance.md) and Play Console requirements for that submission.
5. Review QA report, Changelog and APK identity. Resolve blockers before owner approval.
6. After approval, tag the verified main commit, publish the signed APK as a stable GitHub Release, and verify the Latest link, release notes and asset download. Retain earlier releases and tags with their actual status.

## Version numbering

Use [Semantic Versioning](https://semver.org/) as a release convention for QuietBox's documented app behavior and upgrade compatibility. Compare the candidate with the previous public build in the release line and review the full change since the latest stable release before promoting a preview to stable.

| Increment | When to use it | Example from 2.8.1 |
| --- | --- | --- |
| Patch | Backward-compatible bug fixes, with no new user-facing capabilities | `2.8.2` |
| Minor | New backward-compatible capabilities or substantial compatible improvements | `2.9.0` |
| Major | An intentional break in documented compatibility, such as removing supported upgrade or restore paths | `3.0.0` |

- Before publishing a stable release, match the APK's `versionName` and release notes to the numeric Git tag with a `v` prefix. Increase Android's `versionCode` above every previously distributed APK that uses the same application ID, including installable previews.
- For future public release candidates, plan a separate tag such as `v2.9.0-rc.1` and use GitHub's **Pre-release** flag. Verify in-app checks from the installed candidate to its stable counterpart before distributing APKs with suffixed version names. Only verified stable releases qualify for **Latest**.
- Keep published numbers, tags and signed APKs as historical records. The already published `2.8.1` includes feature changes that would normally warrant a minor increment. Apply the convention to new releases.

Automated checks run in GitHub Actions. Explicit device evidence and approval cover the remaining gate.

---

<sub>Made with ❤️ Hamid</sub>
