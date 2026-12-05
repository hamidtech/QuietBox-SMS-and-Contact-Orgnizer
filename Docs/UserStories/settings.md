# Settings and privacy

**Feature ID** `settings` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/settings.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Control app appearance, action defaults and privacy. |
| Preconditions | The app is accessible even when optional permissions are denied. |
| Trigger | Open Settings or follow a feature shortcut. |

## Main flow

1. Browse related destinations under section headings or search for a setting by name.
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
4. The QA checklist records Pass, Fail or Blocked for the active device profile and leaves other profiles' results intact. Opening and recording a check has no SMS side effects.
5. Every top-level destination has a leading icon and a text label. Opening it from a group or search reaches the same screen.

## Related components and tests

- **Components** SettingsScreen, MessageSettings, QuietBoxViewModel, UserPreferencesRepository.
- **Tests and scenarios** Emulator Settings and permission checks; appearance/RTL device review. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Settings can change Message metadata between operator name and phone number. Chat backgrounds include original offline patterns and an optional chosen photo. The former Gradient choice maps to Rings on upgrade. Settings search opens matching destinations and Welcome can be replayed. Swipe controls identify their scope: choose left and right actions for Inbox conversations or Cleanup messages, or toggle reply swiping for either direction inside a conversation. Notification settings use a compact, labeled status and link to Android settings.

The **QA checklist** lets a tester select a device profile and record observed outcomes for checks they perform separately. [Device matrix and recording guidance](../QA/Device-Compatibility-Matrix.md)

---

<sub>Made with ❤️ Hamid</sub>
