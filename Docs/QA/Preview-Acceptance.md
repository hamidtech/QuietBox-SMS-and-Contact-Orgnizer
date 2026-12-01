# Preview acceptance

Use synthetic SMS and disposable contacts on an emulator or test phone. The baseline was QuietBox 2.5.2 on API 36. Record the tested commit, Android version, device or emulator, locale, SMS app role, and notification settings alongside any result.

| Scenario | Expected result | Verification |
| --- | --- | --- |
| First launch with motion on and off | Welcome appears with its available controls; skipping or completing it survives restart. The SMS role guide follows it independently. | Host and emulator; manually check TalkBack, RTL and large text. |
| Notification from saved, unknown, service and short-code senders | Eligible unknown senders have a Spam candidate action. Reply is unavailable when QuietBox cannot address a valid reply. | Host eligibility and notification tests; verify carrier and contacts-provider cases. |
| Three SMS from one number and one from a second number of the same contact | The first three appear chronologically in one updating alert, and the second number gets its own alert. | Host MessagingStyle tests and Android emulator. |
| Notifications enabled and denied, DND, screen locked, legacy channel | Permission denial does not interrupt SMS receipt. Lock screen hides private text. An existing channel keeps its importance and vibration choice even after the app is updated. | Host checks for channel and content; real Android settings and OEM behavior. |
| Fresh and upgraded SMS alert channels | Newly created SMS and urgent channels report high importance and vibration enabled. An older SMS channel without these settings exposes a shortcut to Android settings. After enabling both options, receive a synthetic SMS with the screen unlocked and check the banner and vibration. | Host tests can inspect channel configuration. On-device verification covers the actual banner and vibration, including a repeat with Do Not Disturb enabled. |
| OTP in Persian, Arabic and Latin digits; amount and reference controls | Recognized OTP can be copied when unlocked; unrelated numbers are not proposed as codes. | Host parser and notification action tests; check clipboard on an unlocked phone and on lock screen. |
| Notification Delete and Undo | Undo within five seconds restores the exact SMS; after the deadline background deletion can proceed. Restoring one pending message does not delete or replace a newly arrived SMS. | Host deadlines and smoke; check process restart and scheduler delays on a phone. |
| Spam Candidate, sender and keyword choices | The selected rule is applied and current SMS becomes read. Undo reverts only the operation and its own rule when applicable. | Host rule tests plus manual notification action, duplicate action and concurrent-change scenarios. |
| Mixed spam and valid messages from one sender | All and Unread show only valid messages; Spam shows spam messages; every valid message is still accessible. | Host index and emulator. |
| Number selection and details | A formatted Iranian destination is normalized, the second saved number keeps its own draft, and message details report factual timestamps and SIM when known. | Host normalization and identity tests; carrier delivery and multi-SIM on device. |
| Pinned, unread and categorized conversations | Pin and unread are visibly identifiable without relying on color; tags describe actual classification. Search opens on demand and can be closed. | Emulator plus TalkBack and high font-scale review. |
| Contacts source health | Summary and warnings remain visible when collapsed. Expanded rows filter by source, and search stays a single line. | Manual with a populated synthetic address book, 320dp and font at 200%. |
| Interactive tutorial | Implementation is pending owner approval. | Research and recommended design in [Interactive tutorial research](../UX/Interactive-Tutorial-Research.md). |
| Per-message reply and reaction picker | Reply by button and swipe with the same quote; an unambiguous original opens from the quote; repeated text remains a plain quote. A separate reaction button presents an emoji row. | Planned host matching checks and manual gestures with accessibility. |
| Chat chronology, name and customization | Dividers use the displayed local day. Older message times show a short date. Duplicate operator labels retain recognizable endpoints. Persian names and wallpaper remain readable across theme and text settings. | Planned UI verification in LTR and RTL, including a Persian name starting with Latin digits. |
| New message and local group | Search permitted contacts and recent endpoints. Single and multiple recipients retain exact numbers. A local group shows each send outcome. Replies stay in the incoming contact threads. | Planned host address and partial-failure checks, and physical multi-SIM testing. |
| Scheduled SMS in Settings | The known contact’s name sits above the smaller exact number, within the current row height. An unknown recipient uses the number as its main label. The global list can display items from different conversations. | Planned compact-layout checks for saved, unknown and multi-number contacts. |
| Context actions and scoped settings | A long press opens the menu near the touch location. The menu fits near both viewport edges. Icon and text presentations have the same available actions. Settings search finds relevant destinations and labels each swipe scope. | Planned manual and accessibility verification. |
| Category channels and mark read | One category channel is selected for each alert, including overlapping categories. Mark as read updates the correct message. Expanded alerts show the sender and text when permitted. | Planned host routing and intent checks plus physical Android channel and lock-screen verification. |
| OTP and cleanup scope | After grouping OTP by sender, an unrelated ordinary SMS from that sender survives. Cleanup can filter by sender and body, and offers one discoverable path per operation. | Planned host data selection and manual review tests. |
| Persistent filter update | Leaving and reopening the screen does not interrupt accepted work. Successful completion and failure with a reason both have a dismissible result. | Planned worker, navigation and process recreation checks. |
| Duplicate contact review | Name-only suggestions need review, and identical normalized numbers or emails show their evidence. Cross-account combinations require a deliberate decision. | Planned matching and on-device address-book review. |

The emulator cannot establish carrier delivery times, dual-SIM routing, aggressive OEM battery policy, DND behavior across vendor skins, or physical-device accessibility. Keep these as independent checks.

---

<sub>Made with ❤️ Hamid</sub>
