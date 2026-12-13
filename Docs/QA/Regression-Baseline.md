# Regression baseline

The previous [2.5.2 preview CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46375441617) passed 32 host tests and the Android API 36 emulator smoke suite. Lint recorded zero errors and 79 warnings. That run predates the current work packages.

## 2.7.0 preview evidence

Initial preview commit `7ad88fd` passed build, host tests and lint. Its emulator smoke test failed while exercising a notification action. The [run for commit `3bca617`](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46596305512) passed build, host tests and lint. The API 36 emulator verified notifications and continued into Settings, where the one-direction test helper missed Local backup. The follow-up navigation helper searches in both directions.

## 2.7.1 optimized preview

[Android CI, optimized 2.7.1 build](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46633108908).

## Regression coverage

| Coverage | Evidence |
| --- | --- |
| SMS role, receive, compose, permissions, Inbox actions and the basic navigation smoke | [Emulator script](../../.github/scripts/sms-role-smoke.py) |
| Room, staged delete, draft isolation, retry metadata, feedback and local backup | [Data safety tests](../../app/src/test/java/com/example/DataSafetyTest.kt) and [Robolectric integration](../../app/src/test/java/com/example/ExampleRobolectricTest.kt) |
| Synthetic 25,000 SMS and 2,000 contact benchmark | [Inbox scale test](../../app/src/test/java/com/example/InboxScaleTest.kt) |

Older CI host snapshots recorded p95 samples of 194 ms and 72 ms for scale scenarios. These were separate CI runs and do not measure responsiveness on a particular phone. Repeat known synthetic fixtures when investigating a regression. The alpha.2 badge calculation defers detailed category counts. Measure time to first visible conversations and responsive input on the same populated fixture before attributing a latency improvement to that change.

An in-place update with the public signed APK, real SIM delivery and retry, DND and lock-screen presentation, reboot scheduling, TalkBack and OEM permission behavior require device verification. Maintain that list separately from the build pass.

---

<sub>Made with ❤️ Hamid</sub>
