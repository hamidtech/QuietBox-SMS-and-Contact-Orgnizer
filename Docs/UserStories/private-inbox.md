# Private Inbox

The prototype labels this screen **Moved** and its Settings entry **Manage Moved**.

**Feature ID** `private-inbox` · **Lifecycle** Approved prototype, verification pending · [Sequence diagram](../SequenceDiagrams/private-inbox.md)

| Field | Value |
| --- | --- |
| Actor | Android device owner using QuietBox |
| User goal | Hide a contact's SMS from ordinary QuietBox views and review them after authentication. |
| Preconditions | Set a QuietBox PIN and optionally enable biometric authentication. |
| Trigger | Open Private Inbox from the Inbox header or authenticated management in Privacy & Security. |

## Main flow

1. Long-press a conversation or contact and choose to move the contact to Private Inbox. Move all linked numbers together, including their existing SMS. Subsequent SMS to those threads follow the private routing.
2. Hold the QuietBox name in the Inbox header for five seconds or use its accessible equivalent. Open the read-only message history only after fresh authentication. The header sits at the start edge in LTR and RTL.
3. Choose **Manage Moved** in Privacy & Security. Ask for fresh authentication before displaying the private list or its metadata. Select a contact to restore its numbers and SMS to ordinary QuietBox views.

## Alternative flows

Use authenticated Privacy & Security management to view and restore contacts. Choose the private notification preference there.

## Failure scenarios

Canceled or failed authentication keeps the private view closed. A forgotten PIN follows the recovery route in [App Lock](settings.md#app-lock-prototype).

## Privacy behavior

The approved defaults exclude private SMS and sender details from ordinary Inbox, search, badges and widgets. A generic **New message** alert carries no private identifier or message preview. The authenticated **Silent alerts** setting keeps a generic alert visible without sound or vibration. Private settings explain what each visibility option changes.

Messages remain in the Android SMS Provider and contacts remain in the Android Contacts Provider. Other apps with appropriate Android access can still read those provider records. Private Inbox operates inside QuietBox.

The approved backup design includes private SMS only through an explicit selection in an encrypted QuietBox backup and restores their private status with the content. Keep authentication and recovery material outside the backup.

## Acceptance criteria

1. An unlocked app still gates opening Private Inbox and its management screen separately. Failed or canceled authentication keeps private details hidden.
2. With a two-number contact, verify the scope of move, subsequent delivery and restore. Restart and upgrade before restoring and repeat with an unrelated sender.
3. Verify ordinary search, counts, shortcuts/widgets, notifications, exported content and Recent Apps for private identity and message visibility.
4. Verify the header action and accessible alternative in English LTR, Persian RTL and TalkBack.

## Related components and tests

Inbox and contact menus, Privacy & Security authentication, incoming notifications and local backup. Implementation and verification status are tracked in [#98](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/98). See the [regression baseline](../QA/Regression-Baseline.md#privacy-prototype-acceptance) for acceptance targets.

## 3.2 privacy follow-up (#105)

Ordinary widget setup filters out a favorite contact if any linked number is Moved. A selected hidden number is cleared, and saving it is not allowed. Ordinary Trash and Cleanup consume only visible pending records; the full deletion queue remains available internally for processing and visibility suppression. Test moving a favorite with two numbers, moving a contact after staging deletion, restoration, and that unrelated records remain available. Device verification is pending.

---

<sub>Made with ❤️ Hamid</sub>
