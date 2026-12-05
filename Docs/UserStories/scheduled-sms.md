# Scheduled SMS

**Feature ID** `scheduled-sms` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/scheduled-sms.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Send a message later on the selected SIM. |
| Preconditions | Valid address, text and scheduled time; default SMS role remains available. |
| Trigger | Long-press send and choose date/time. |

## Main flow

1. Save exact destination and text.
2. Enqueue persistent WorkManager work for the requested time.
3. Submit when Android runs the eligible work and record the result.

## Alternative flows

Cancel from conversation or Settings; switch SIM before confirming.

## Failure scenarios

Android may defer delivery of WorkManager jobs under battery and background restrictions. If the SMS role or selected SIM becomes unavailable, or the send fails, the user sees the outcome. The carrier separately determines delivery.

## Acceptance criteria

1. Schedule persists independently of UI.
2. Cancel removes pending work.
3. Actual send uses stable selected address and SIM.
4. The Android package and scheduling flow require no exact-alarm permission or settings prompt.
5. A pending queue entry created on an older version remains actionable after in-place upgrade and does not send twice.

## Related components and tests

- **Components** SmsComposer, ScheduleSmsDialog, ScheduledSms, DeviceSms.
- **Tests and scenarios** Emulator schedule and cancel; real reboot, battery and dual-SIM tests pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Settings shows a global queue across all conversations. A compact row puts the saved contact name above the exact destination in smaller type when contact information is available. Unknown endpoints use the number alone. The chat only shows pending SMS for its own destination. Verify compact sizing and text scale on a device.

---

<sub>Made with ❤️ Hamid</sub>
