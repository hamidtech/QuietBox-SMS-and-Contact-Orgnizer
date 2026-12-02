# Release checklist

1. Review implementation, scope, privacy and migration risks.
2. Verify build, lint and automated checks on the candidate commit.
3. Execute functional, UX, regression and signed in-place upgrade cases. Record manual evidence.
4. For GitHub distribution, confirm the APK omits the package installer permission and that a newer stable release opens the correct page. For a future Play submission, use the [Google Play submission audit](Google-Play-Compliance.md).
5. Review QA report, Changelog and APK identity. Resolve blockers before owner approval.
6. After approval, tag the verified main commit, publish the signed APK as a stable GitHub Release, and verify the Latest link, release notes and asset download. Retain earlier releases and tags with their actual status.

Automated checks run in GitHub Actions. Explicit device evidence and approval cover the remaining gate.

---

<sub>Made with ❤️ Hamid</sub>
