# Welcome and onboarding

| Surface | User purpose | Behavior |
| --- | --- | --- |
| Welcome | Explain why QuietBox exists. | The Welcome introduces conversations, cleanup and contacts. The feature registry owns page identity. The user can go back, skip or finish. Completion persists and returning installations retain progress. |
| Android access setup | Enable operating-system features. | Explain the role and permission requested. A denied permission is recoverable in settings. The access guide is separate from Welcome. |
| Interactive Tutorial | Learn by acting on visible controls. | Research only. If approved, offer it at first launch, allow skipping before and during the tour, and allow replay from Settings. |

Welcome uses three locally bundled visual stories for conversations, cleanup and contacts. Each pairs a text-free vector with a decorative animation. A disabled animator or unavailable composition leaves the static vector and localized label visible. Device verification is recorded separately. [Illustration guidelines](../DesignSystem/Illustration-Guidelines.md) For a future tour, keep targets tied to stable feature IDs and actual Compose controls, respect semantic focus, and keep completion or dismiss state in app-local storage. Skipping a tour must not block ordinary access to Inbox or Setup. New features should be added to the feature inventory with an explicit decision about Welcome and Tutorial eligibility.

The Inbox can point the user to Android notification settings when the SMS channel lacks banner-capable importance or vibration. The channel settings can also be opened from QuietBox Notifications settings. [Alert setup](Notifications-and-Recovery.md)

The approved Settings addition lets the owner replay Welcome independently of the first-launch gate. It does not reset completion or request roles or permissions. See the [conversation, cleanup and settings revision](Conversation-and-Cleanup-Revision.md) for the approved flow.

See the [first-launch story](../UserStories/first-launch.md), [access setup](../UserStories/permissions.md) and [tutorial scope](../UserStories/interactive-tutorial.md).

---

<sub>Made with ❤️ Hamid</sub>
