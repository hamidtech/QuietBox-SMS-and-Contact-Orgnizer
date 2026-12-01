# Notifications and recovery

Incoming SMS notifications identify the conversation and the latest actionable message. The preview requirements call for grouping by endpoint, chronological ordering, visible sender identity, and private lock-screen behavior. Heads-up presentation remains subject to permission, channel importance, DND, system UI and user controls. The original channel must be treated as user-owned. Use the app’s notification settings entry point to make system controls discoverable.

| Action scope | User expectation |
| --- | --- |
| Latest-message Delete | Stage only the presented incoming message. Quick action state and Undo appear in the conversation notification. |
| Spam Candidate | Offer classification review only for eligible senders. Choose exact sender or selected keywords with an explicit category. |
| Undo from notification | The action has a five-second window. Restoration is attached to this operation, including its own rule if applicable. Older messages and a newer arriving message remain independently addressable. |
| Delete from app | Keep the existing five-minute application Trash recovery policy. This applies independently of notification Undo. |
| OTP copy | Copy the code found in the message. Preserve privacy and distinguish it from amounts and account numbers. |

Verify real heads-up presentation, lock-screen contents and action behavior separately from host tests of notification construction. See the [notification stories](../UserStories/notifications.md) and [baseline](../QA/Regression-Baseline.md).

---

<sub>Made with ❤️ Hamid</sub>
