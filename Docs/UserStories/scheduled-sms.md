# Scheduled SMS

**Feature ID** `scheduled-sms` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/scheduled-sms.md)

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

## Approved follow-up

The approved Settings view is a global queue. Each compact result should use a saved contact’s name as its primary text and put the exact destination number beneath it in smaller type. Unknown endpoints use the number alone. Contact resolution should honor the existing permission state. The existing row height and cancellation semantics remain part of acceptance.

---

<sub>Made with ❤️ Hamid</sub>
