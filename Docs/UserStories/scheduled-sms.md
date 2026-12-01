# Scheduled SMS

**Feature ID** `scheduled-sms` · **Lifecycle** Updated in 2.7.0 preview · [Sequence diagram](../SequenceDiagrams/scheduled-sms.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Send a message later on the selected SIM. |
| Preconditions | Valid address, text and scheduled time; default SMS role remains available. |
| Trigger | Long-press send and choose date/time. |

## Main flow

1. Save exact destination and text.
2. Schedule Android work and permitted exact alarm.
3. Submit when due and record result.

## Alternative flows

Cancel from conversation or Settings; switch SIM before confirming.

## Failure scenarios

Android can defer work; missing role, invalid SIM or failed send surfaces a failure; scheduling does not imply delivery.

## Acceptance criteria

1. Schedule persists independently of UI.
2. Cancel removes pending work.
3. Actual send uses stable selected address and SIM.

## Related components and tests

- **Components** SmsComposer, ScheduleSmsDialog, ScheduledSms, DeviceSms.
- **Tests and scenarios** Emulator schedule and cancel; real reboot, battery and dual-SIM tests pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## 2.7.0 preview

Settings shows a global queue across all conversations. A compact row puts the saved contact name above the exact destination in smaller type when contact information is available. Unknown endpoints use the number alone. The chat only shows pending SMS for its own destination. Verify compact sizing and text scale on a device.

---

<sub>Made with ❤️ Hamid</sub>
