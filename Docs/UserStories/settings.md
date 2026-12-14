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
4. Every top-level destination has a leading icon and a text label. Opening it from a group or search reaches the same screen.

## Related components and tests

- **Components** SettingsScreen, MessageSettings, QuietBoxViewModel, UserPreferencesRepository.
- **Tests and scenarios** Emulator Settings and permission checks; appearance/RTL device review. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

## Current behavior

Settings can change Message metadata between operator name and phone number. Chat backgrounds include original offline patterns and an optional chosen photo. The former Gradient choice maps to Rings on upgrade. Settings search opens matching destinations and Welcome can be replayed. Swipe controls identify their scope: choose left and right actions for Inbox conversations or Cleanup messages, or toggle reply swiping for either direction inside a conversation. Notification settings link to Android channel controls and expose lock-screen sender visibility, verification-code previews and optional chat bubbles. In Inbox settings, choose Compact, Default or Comfortable density and sort by activity, name or unread count.

Privacy settings include App lock, which uses Android authentication after leaving QuietBox, and a screen-content protection preference. Android and device behavior for Recents, screenshots and authentication still need device verification.

## App Lock prototype

The approved [privacy prototype](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/98) gives Privacy & Security separate controls for setting up or changing a QuietBox PIN, configured biometric authentication, manual lock, and automatic lock. App Lock remains opt-in and has a separate switch from PIN setup. A one-minute countdown starts when QuietBox enters the background. The available delays are Immediately, 30 seconds, 1 minute, 5 minutes, 15 minutes, 30 minutes, and 1 hour. The top-bar lock action is available with App Lock enabled. Background SMS receipt continues while the UI is locked.

The same PIN opens [Private Inbox](private-inbox.md), with independent authentication for App Lock and every Private Inbox entry. PIN setup creates a recovery code. Changing or resetting the PIN replaces the recovery code. The user can replace a forgotten PIN with a previously enabled biometric method or their recovery code. Repeated failed PIN or recovery attempts trigger a waiting period. Existing installations without a QuietBox PIN can still unlock with their device credential. The recovery screen instructs the user to store the code separately. Sharing requires an explicit action and warns that whoever receives the code can reset the PIN on this device. The share sheet gets the code and localized QuietBox copy only. PIN, recovery code and biometric configuration are excluded from regular backups.

Prototype acceptance covers setup, change and recovery, failed or canceled authentication, relock after backgrounding and process death, migration from device-credential-only App Lock, and notification deep links. Verify Persian RTL, dark theme, large text, TalkBack and Android Recent Apps separately. See the [regression baseline](../QA/Regression-Baseline.md#privacy-prototype-acceptance) for pending checks.

Record Pass, Fail or Blocked against the repository device matrix. Android CI targets the shipped Settings navigation for adaptive checks and checks that the retired QA checklist is absent. [Device matrix and recording guidance](../QA/Device-Compatibility-Matrix.md)

---

<sub>Made with ❤️ Hamid</sub>
