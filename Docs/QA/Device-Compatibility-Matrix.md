# Device compatibility matrix

| Environment | Coverage | Recorded baseline |
| --- | --- | --- |
| API 36 emulator | SMS role, send/receive, Cleanup typing, reply and navigation | [Candidate report](QuietBox-2.8.1-Report.md) |
| API 24 emulator | App identity, production Settings layout and search restoration | CI configuration added. See the API 24 report for the candidate run. Role, SMS transport and OEM behavior are tracked separately. |
| Samsung physical | Shade, AOD, lock screen, dual SIM and signed upgrade | Not run. |
| Other physical OEM | Shade and AOD, TalkBack and carrier status | Not run. |
| Wired/USB/Bluetooth | Stock behavior in Silent, Vibrate and DND, including route changes | Not run. Candidate introduces no private audio playback. |

## Running the checks

Use the [regression test suite](Regression-Test-Suite.md) and [3.0 acceptance matrix](../Product/QuietBox-3.0-Master-Backlog.md#10-qa--acceptance-matrix-and-definition-of-done) with synthetic data. Record Pass for the observed expected behavior, Fail for a mismatch, and Blocked when the environment cannot exercise the scenario.

| Environment | What to verify |
| --- | --- |
| CI emulator matrix | Exercise synthetic SMS role, send and receive, navigation, search and category filtering on each API configured in [Android CI](../../.github/workflows/android-ci.yml). Preserve the API and workflow result as evidence. |
| Samsung physical | Verify the expanded sender and contact or app photo, action order, heads-up, vibration, Do Not Disturb, lock-screen redaction and AOD. Post two sender alerts and use Read on each without reopening the shade. Repeat with a grouped Delete to confirm that scope selection still opens. |
| Other physical OEM | Repeat the notification and accessibility cases and record manufacturer and Android version with the results. |
| Carrier or dual-SIM device | Verify actual carrier delivery reports, outgoing SIM choice and operator-specific behavior. |
| Device with an earlier signed install | Verify an in-place upgrade with the production signing certificate and check persisted data. |

## Accessibility and interaction checks

Manual interaction checks cover visible and accessible selected states, focus return from menus and confirmations, 48 dp touch targets, Android animation settings, keyboard and system navigation insets, and Persian RTL text. The [UI Skills playbook](https://www.ui-skills.com/) informs interaction, touch targets and stable layouts. [Better Accessibility](https://aiuxplayground.com/skills/better-accessibility/) informs focus, assistive technology and reduced-motion checks.

Compose tests exercise compact (320 × 640 dp with 150% font size), large (480 × 900 dp), landscape (700 × 360 dp) and tablet (800 × 1100 dp) layouts. These are window configurations on Android emulators. The CI run uploads separate API 36 and API 24 instrumentation results. OEM, headset and real carrier checks use the manual checklist.

Mark physical-only scenarios **Blocked** when no representative device is available. A passing emulator case establishes the observed emulator behavior. Signed upgrade, carrier behavior and OEM notification presentation each need their own evidence. [Category Experience acceptance](Category-Experience.md)

---

<sub>Made with ❤️ Hamid</sub>
