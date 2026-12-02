# Google Play submission audit

Audit baseline: QuietBox 2.8.1, December 2, 2026. QuietBox distributes through GitHub Releases. Retain this audit if a Google Play submission is considered later. Future Cafe Bazaar or Myket submissions need a separate review of the selected store’s requirements.

## Repeat the audit

Run from the repository root.

```bash
bash tools/play-compliance.sh install
bash tools/play-compliance.sh scan
gradle -PquietboxDistribution=play :app:bundleRelease
```

The installer pins the exact upstream revision and keeps it in local Git metadata. The repository Codex hook uses that copy. In Codex CLI, use `/hooks` to review and approve the repository hook. That user trust step is required before Codex invokes it automatically. With no local install, run the standalone scanner before attempting submission. The scanner may block release-style commands even for valid SMS apps because it sees the permission declaration and cannot read the Play Console decision. Keep the raw finding and record the actual declaration status. GitHub CI builds the default APK and a separate Play AAB. Inspect the generated manifests for absence of the package installer permission and presence of the core SMS read permission. The unsigned AAB is for verification.

## Code and scanner findings

The raw guard changed from 2 critical, 5 high and 1 medium to 1 critical, 4 high and 1 medium. The remaining SMS declaration is an open Play Console gate. The table below records the reasoning for other findings, including scanner heuristics.

| Finding | QuietBox disposition |
| --- | --- |
| `GOOGLE-PERM-SMS-CALLLOG` | Open for Play review. QuietBox's core function is default text SMS. The app retains its SMS role and the system `sms`, `smsto`, `mms`, and `mmsto` entry points. MMS payloads remain outside product scope. There is no call-log permission. Submit the SMS permissions declaration and confirm the approved use case in Play Console. |
| `ANDROID-USER-DATA-DISCLOSURE` | The baseline finding cleared after adding an affirmative, cancellable SMS disclosure before the role or permission prompt. Provider reads require the active SMS role and permission. The online map shows its own disclosure before initiating network requests. |
| Self-update via `REQUEST_INSTALL_PACKAGES` | QuietBox declares no package installation permission and does not download or install APK updates. The GitHub build opens the official page for the newer version. The Play-configured build directs updates to its Google Play listing. |
| `GOOGLE-MISSING-PRIVACY-POLICY` | Policy added in the repository and linked from About. The listing needs the live public policy URL after merge. Verify access while signed out. |
| `ANDROID-R8-OPTIMIZATION-MISSING` | Scanner heuristic misses AGP 9.3+'s `optimization { enable = true }` DSL. QuietBox uses AGP 9.5.3 and enables the current release DSL. |
| `BOTH-SECURE-STORAGE` | The cited line disables GitHub Actions checkout credential persistence. It is not an Android storage operation. QuietBox does not store login credentials. App-local SMS data uses private Android storage. Cloud backup and automatic device transfer rules explicitly exclude app-private files. User-initiated backups are separate. |
| `BOTH-UNSAFE-DEEPLINK` | The cited schemes are Android telephony hand-offs needed for the SMS role. They prepare an editable draft. Sending still requires a valid recipient and a user action. There is no custom inbound HTTPS domain to associate. |
| `ANDROID-RUNTIME-PERMISSIONS` | The cited Contacts screen checks the runtime grant and offers contextual onboarding or App info recovery. Review allow, deny and revoke cases on actual devices. |
| `GOOGLE-12-TESTER-RULE` | Account-dependent and pending. For affected personal accounts, complete the Play closed-testing requirement before asking for production access. |

[SMS permissions policy](https://support.google.com/googleplay/android-developer/answer/16558241) · [User data policy](https://support.google.com/googleplay/android-developer/answer/10144311) · [App update and package installer policy](https://support.google.com/googleplay/android-developer/answer/18265346) · [R8 configuration](https://developer.android.com/topic/performance/app-optimization/enable-app-optimization) · [Closed testing requirements](https://support.google.com/googleplay/android-developer/answer/14151465)

## Before any future Google Play submission

- [ ] Confirm owner identity, Play App Signing and package registration. Plan signing continuity with GitHub if the same app identity is distributed in both stores.
- [ ] Verify the final Play AAB, store-installed behavior, SMS role grant and loss, permission disclosures, signed in-place upgrade, readability and compact/foldable layouts.
- [ ] Submit the default SMS permissions declaration. Confirm target API, supported regions, eligible devices and any applicable identity, trader or age requirements against current Play guidance.
- [ ] Submit Data Safety based on the final bundle and its libraries. Check the online map's tile coordinates and connection metadata, GitHub catalog requests, carrier SMS, and user-initiated sharing against the console definitions. The [network inventory](../Architecture/Internet-Access.md) and [privacy policy](../privacy-policy.md) are evidence for the declaration.
- [ ] Publish and verify the public privacy link, listing support contact, rating and target audience questionnaires, listing copy and screenshots from the exact Play build.
- [ ] If required for the account, finish closed testing and obtain production access. Record review access steps for setting the default SMS role, testing with synthetic content and declining optional permissions. The app requires no demo login or backend account.

Unaudited Play Console forms, store account status, reviewer outcomes and physical-device checks stay open. The scan does not establish Play Protect's classification of a GitHub APK.

## Source and attribution

Adapted for QuietBox from the App Store Compliance Playbook by Mirza Iqbal (`mjmirza`), v2.5.6, pinned at `d48a5e16b556d0f8b6cc41bca851fb9d1579c978`. The playbook and scanner are development tools under OpenRoots Agent License 2.3, outside the app package. [Upstream checklist](https://github.com/mjmirza/app-store-compliance/blob/d48a5e16b556d0f8b6cc41bca851fb9d1579c978/docs/PRE-SUBMISSION-CHECKLIST.md) · [Upstream notice](https://github.com/mjmirza/app-store-compliance/blob/d48a5e16b556d0f8b6cc41bca851fb9d1579c978/NOTICE) · [QuietBox third-party credits](../Development/Third-Party.md)

---

<sub>Made with ❤️ Hamid</sub>
