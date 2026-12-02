# Release checklist

1. Review implementation, scope, privacy and migration risks.
2. Verify build, lint and automated checks on the candidate commit.
3. Execute functional, UX, regression and signed in-place upgrade cases. Record manual evidence.
4. For Play, run the [Google Play submission audit](Google-Play-Compliance.md), build the Play AAB and record console and physical-device evidence.
5. Review QA report, Changelog and APK identity. Resolve blockers before owner approval.
6. Create or promote releases only after approval. Keep 2.8.1 unpublished until the separate visual revision is ready.

Automated checks run in GitHub Actions. Explicit device evidence and approval cover the remaining gate.

---

<sub>Made with ❤️ Hamid</sub>
