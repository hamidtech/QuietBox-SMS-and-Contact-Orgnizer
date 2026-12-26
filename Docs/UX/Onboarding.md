# Welcome and onboarding

| Surface | User purpose | Behavior |
| --- | --- | --- |
| Welcome | Explain why QuietBox exists. | The Welcome introduces conversations, automatic categories, cleanup, contacts, Inbox personalization and local data handling. The feature registry owns page identity. The expanded Welcome discovery scope is tracked under [P07](../Product/QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p). The user can go back, skip or finish. Completion persists and returning installations retain progress. |
| Android access setup | Enable operating-system features. | Explain the SMS role and required permissions. The access guide is separate from Welcome. A focused disclosure describes how SMS text and phone numbers are used before the user chooses whether to continue to Android. |
| Interactive Tutorial | Learn by acting on visible controls. | The offline practice Inbox and Contacts include guided lessons for scheduling, weekly review, the Quick Message widget and Moved conversations. Welcome and Settings both offer entry. [P07](../Product/QuietBox-3.0-Master-Backlog.md#9-privacy-backup-and-onboarding-p) tracks complete per-feature and device acceptance. Welcome replay is separate. |

The conversations, cleanup and contacts pages use bundled artwork with static fallbacks for reduced motion, dark mode or unavailable animations. The categories page uses wrapping Material chips to show examples from the default categories. After the user enables SMS access, QuietBox groups matching messages by its built-in sender catalog. Unmatched messages remain accessible in Inbox. The page introduces rule review in eligible notifications and in the conversation. The notification action is labeled **Spam** in 3.0. Quick Message widget setup remains in the Android launcher. Conversation alerts and their privacy options are discoverable from Notifications settings. The final Welcome page previews local handling, SMS-only support and access setup, with an optional entry to practice. [Illustration guidelines](../DesignSystem/Illustration-Guidelines.md) · [Categories](../UserStories/categories.md) · [Spam candidate](../UserStories/spam-candidate.md)

The Inbox personalization page introduces the category picker, pinned category shortcuts and Smart Views for reopening saved filter combinations. The category Inbox review makes Explorer the sparkle destination and keeps Smart Views available inside Explorer. Verify the Welcome wording and icon against the shipped route. The examples are illustrative and can be shown before SMS access. The page leaves the Inbox and its preferences as they were. [Category navigation](Category-Experience.md)

The approved [privacy prototype](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/98) adds an optional Welcome introduction to App Lock and [Private Inbox](../UserStories/private-inbox.md). The explanation and setup entry are available on first launch and when replaying Welcome. Merely viewing or skipping the page leaves the features opt-in. Verify that optional PIN setup introduces recovery and returns to the appropriate Welcome flow. Practice uses the existing synthetic tutorial.

Practice uses bundled examples and isolates its session from actual SMS, contacts, settings and Android access. Lessons use stable feature IDs. Skipping leaves Inbox and access setup available. Add new features to the feature inventory with an explicit decision about Welcome and Tutorial eligibility. [Tutorial story](../UserStories/interactive-tutorial.md)

Keep the SMS disclosure visible before opening the system role or permission prompt. It describes local message handling and the carrier handoff for sends. Cancel and Android Back return to the guide without granting access. The GitHub build offers restricted-settings help on supported Android versions. The Play build uses standard role instructions. [Access setup story](../UserStories/permissions.md)

The Inbox can point the user to Android notification settings when the SMS channel lacks banner-capable importance or vibration. The channel settings can also be opened from QuietBox Notifications settings. [Alert setup](Notifications-and-Recovery.md)

The approved Settings addition lets the owner replay Welcome independently of the first-launch gate. It does not reset completion or request roles or permissions. See the [conversation, cleanup and settings revision](Conversation-and-Cleanup-Revision.md) for the approved flow.

See the [first-launch story](../UserStories/first-launch.md), [access setup](../UserStories/permissions.md) and [tutorial scope](../UserStories/interactive-tutorial.md).

## 3.2 impact

Existing tutorial entry points remain unchanged. The next content review should verify that any sample chat header or reply preview explains the floating title actions and reply indicator. Explain the verification preview default in the existing Notifications and privacy guidance; no new onboarding screens or tutorial implementation are authorized by these changes.

---

<sub>Made with ❤️ Hamid</sub>
