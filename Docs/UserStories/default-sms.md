# Default SMS app setup

**Feature ID** `default-sms` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/default-sms.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Read and manage actual device SMS in QuietBox. |
| Preconditions | QuietBox installed; Android supports SMS role; user understands text-only scope. |
| Trigger | Tap Set as default SMS app. |

## Main flow

1. QuietBox opens the role chooser.
2. User selects QuietBox.
3. QuietBox refreshes provider access and loads SMS.

## Alternative flows

Decline the role and reopen the access guide later.

## Failure scenarios

Android may deny the role or restrict access after sideloading; show Android settings instructions.

## Acceptance criteria

1. The setup states the MMS limitation.
2. Failed or declined role leaves writes gated.
3. Switching default app disables protected writes.

## Related components and tests

- **Components** SmsAccessGuide, DeviceSms, SmsSyncRepository, Android RoleManager.
- **Tests and scenarios** API 36 role smoke; sideload and default-handler change on device. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
