# Interactive Tutorial

**Feature ID** `interactive-tutorial` · **Lifecycle** Sandbox implemented; [full scenario and device acceptance pending](../Product/QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p) · [Sequence diagram](../SequenceDiagrams/interactive-tutorial.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Practice QuietBox controls on synthetic examples at my own pace. |
| Preconditions | Practice is optional and can open before the SMS role or any permission is granted. |
| Trigger | Accept the invitation or replay from Settings. |

The flow below describes the alpha.2 sandbox. See P07 for its complete feature and device acceptance criteria.

## Main flow

1. Open practice from Welcome or replay from Settings. Continue to ordinary setup or Inbox when exiting.
2. Explore the sample Inbox and Contacts. Read or search sample messages, filter bank messages, switch numbers and send a practice draft.
3. Choose a guided lesson. Pin a sample conversation, mark a practice alert read, or move a sample to Spam or Trash and undo. Other topics offer guided previews, such as Android access, exact sender rules and backup scope.
4. Reset the examples or exit at any point. Only practice state changes.

## Alternative flows

Skip before starting, exit from any practice view, or replay manually. Practice is available offline before permission is granted.

## Failure scenarios

Practice keeps progress in the session. Rotation or process recreation must leave the user able to exit or reset. External Android and carrier actions are described or simulated inside practice.

## Acceptance criteria

1. Offline steps respect RTL, large fonts and reduced motion.
2. Skip has no product penalty.
3. Replay works without losing completed onboarding.
4. Practice creates no real SMS, rules, notification policy changes or Android permission requests.

## Related components and tests

- **Components** Compose practice screen with bundled localized samples, a lesson registry and Welcome and Settings entry points.
- **Tests and scenarios** The emulator smoke script covers Welcome entry, sample contact number switching, the pin lesson and exit. Verify all lessons and isolation, offline replay, reset, rotation, restart and accessibility separately. See the [regression baseline](../QA/Regression-Baseline.md) for execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
