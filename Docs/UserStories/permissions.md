# Permission management

**Feature ID** `permissions` · **Lifecycle** Implemented in baseline · [Sequence diagram](../SequenceDiagrams/permissions.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Understand and recover required and optional Android permissions. |
| Preconditions | Android can display a role or permission prompt; access varies by version. |
| Trigger | Open the app or a permission-gated feature. |

## Main flow

1. Read the in-context access guide.
2. Grant only the relevant permission.
3. Return to QuietBox and refresh the feature.

## Alternative flows

Open app details when Android will no longer prompt; decline optional Contacts or notification access.

## Failure scenarios

Android or OEM policy may prevent access; revoked access keeps restricted features gated.

## Acceptance criteria

1. Return from settings updates permission state.
2. Contacts labels and reports degrade when denied.
3. Optional permission denial does not prevent local SMS use.

## Related components and tests

- **Components** SmsAccessGuide, PermissionRecovery, SmsNotificationAccess, QuietBoxViewModel.
- **Tests and scenarios** API 36 role smoke; physical OEM sideload and denial checks pending. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
