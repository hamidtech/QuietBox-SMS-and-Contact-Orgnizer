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
3. Submit when Android runs the eligible work within the two-minute dispatch tolerance. A missed send time produces an Overdue entry for review.
4. Reconcile the schedule with the exact outgoing SMS attempt. A confirmation moves it out of the queue. Failed and Unknown outcomes remain visible for review.

## Alternative flows

Edit the body or time, Cancel or use Send Now from the applicable queue. An Overdue alert offers Send Now and Delete when Android and the app permit those actions. The composer can choose a SIM when creating a schedule. An imported schedule enters the queue for review without a pending send or saved SIM. To re-arm it, choose a new future time and explicitly select an active SIM.

## Failure scenarios

Android may defer WorkManager jobs under battery and background restrictions. The two-minute dispatch tolerance applies during normal dispatch and boot recovery. Boot recovery puts a Pending entry in Overdue when the tolerance has elapsed. If the role or selected SIM becomes unavailable, a submission can require attention. If a submission is interrupted and its outcome cannot be proven, QuietBox keeps it as Unknown without retrying it automatically. Worker tasks and notification actions check the schedule revision after an edit. Recovery and device acceptance remain tracked in #82. Carrier delivery has separate evidence.

## Acceptance criteria

1. Schedule persists independently of UI.
2. Cancel removes pending work.
3. Actual send uses stable selected address and SIM.
4. The Android package and scheduling flow require no exact-alarm permission or settings prompt.
5. A pending queue entry created on an older version remains actionable after in-place upgrade and does not send twice.
6. Re-arming an imported entry requires an active SIM. A change in the system default after re-arming cannot change the selected line.

## Related components and tests

- **Components** SmsComposer, ScheduleSmsDialog, ScheduledSms, DeviceSms.
- **Tests and scenarios** Emulator schedule and cancel; real reboot, battery and dual-SIM tests pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Settings shows a global queue across all conversations. A compact row puts the saved contact name above the exact destination in smaller type when contact information is available. Unknown endpoints use the number alone. The chat scopes scheduled entries to its own destination. Verify compact sizing and text scale on a device.

[Restored schedule SIM benchmark](../UX/QuietBox-UI-Audit-Follow-up.md#android-and-sms-benchmark-follow-up).

---

<sub>Made with ❤️ Hamid</sub>
