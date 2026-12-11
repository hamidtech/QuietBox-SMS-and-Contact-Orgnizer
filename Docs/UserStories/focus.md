# Focus and Insights

**Feature ID** `focus` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/focus.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Reduce interruptions and review what was filtered. |
| Preconditions | Focus settings and duration set; local index exists. |
| Trigger | Start a Focus session or browse Insights. |

## Main flow

1. Store session and policy.
2. Evaluate message disposition and apply configured urgent and distraction preferences to alerts. Urgent can pass Focus filtering where allowed. Explicit Block and Spam still take precedence.
3. Schedule completion.
4. Show local aggregate activity.

## Alternative flows

Allow urgent overrides; pause session; opt out of reminders.

## Failure scenarios

WorkManager execution can be delayed; permission denial may prevent alert; unexpected reboot needs verification.

## Acceptance criteria

1. Countdown and settings work locally.
2. completion persists without requiring Activity.
3. Insights reports aggregate counts without exporting messages.

## Related components and tests

- **Components** FocusScreen, InsightsScreen, QuietBoxRepository, FocusCompletionWorker, FilterEngine.
- **Tests and scenarios** Robolectric focus checks; Doze/reboot and alert timing device validation. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
