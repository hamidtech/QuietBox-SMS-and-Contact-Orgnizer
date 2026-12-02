# Permission management

**Feature ID** `permissions` · **Lifecycle** Implemented · [Sequence diagram](../SequenceDiagrams/permissions.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Understand and recover required and optional Android permissions. |
| Preconditions | Android can display a role or permission prompt; access varies by version. |
| Trigger | Open the app or a permission-gated feature. |

## Main flow

1. Open the SMS access guide from Inbox.
2. Choose **Set as default SMS app** or **Allow SMS access**. QuietBox explains why it reads message text and phone numbers, how local processing works, and what the carrier receives when the user sends a text.
3. Choose **Continue** to open the Android role or permission request. QuietBox requests the SMS role first if it is not the default SMS app.
4. Return to QuietBox and refresh access. Reading the Android SMS provider requires both the default SMS role and the read permission.

## Alternative flows

Cancel or dismiss the disclosure to return to the guide without opening an Android dialog. Optional Contacts and notification access remain independent. The GitHub build can offer app details and restricted-settings help on supported Android versions. The Play build shows the standard SMS role instructions.

## Failure scenarios

Android or OEM policy may prevent access. When the SMS role or read permission is lost, QuietBox stops reading conversation history and the device inbox, and skips SMS-provider lookups when processing contact activity or local backup references.

## Acceptance criteria

1. The disclosure is readable before the Android role or permission request. Cancel leaves the access state unchanged. Check that the dialog title, body and actions are available with TalkBack and larger text.
2. Return from Android settings updates permission state. Revoke the default SMS role and confirm provider reads stop.
3. Contacts labels and reports degrade when Contacts access is denied. Optional permission denial leaves local SMS use available.

## Related components and tests

- **Components** SmsAccessGuide, PermissionRecovery, SmsNotificationAccess, QuietBoxViewModel.
- **Tests and scenarios** API 36 smoke includes disclosure and Cancel checks before assigning the role. Affirmative role handoff, role revocation, TalkBack and OEM sideload behavior still require device evidence. See the [regression baseline](../QA/Regression-Baseline.md) for actual execution evidence.

---

<sub>Made with ❤️ Hamid</sub>
