# Settings and privacy

**Feature ID** `settings` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/settings.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Control app appearance, action defaults and privacy. |
| Preconditions | The app is accessible even when optional permissions are denied. |
| Trigger | Open Settings or follow a feature shortcut. |

## Main flow

1. Choose appearance, gestures, alerts, classifications or privacy.
2. Preview where available.
3. Persist the selection.

## Alternative flows

Reset a category or local state with explicit confirmation; access Android permission settings.

## Failure scenarios

Unsupported settings values choose safe fallback; privilege denial has a visible recovery path.

## Acceptance criteria

1. Preferences survive restart.
2. Changing a preference only affects its declared scope.
3. RTL and scaled text remain readable.

## Related components and tests

- **Components** SettingsScreen, MessageSettings, QuietBoxViewModel, UserPreferencesRepository.
- **Tests and scenarios** Emulator Settings and permission checks; appearance/RTL device review. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Approved follow-up

The approved revision adds Settings search and Welcome replay. Swipe options clearly identify their Inbox, conversation or cleanup scope. Notification settings use compact, labeled status and a direct Android settings route.

---

<sub>Made with ❤️ Hamid</sub>
