# Expressive SMS · Google Messages — implementation and acceptance contract

Reference: https://support.google.com/messages/answer/13508703
Design axis: Expressive Material 3, SMS/RCS contrast, prominent rounded navigation

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] contacts
- [x] create
- [x] scheduled
- [x] saved
- [x] blocked
- [x] settings
- [x] profile
- [x] sms
- [x] notifications
- [x] appearance
- [x] devices
- [x] rcs
- [x] onboard
- [x] info
- [x] media
- [x] conversation
- [x] chatSearch
- [x] poll

## Common acceptance criteria
- [ ] Open app: main screen and distinctive navigation visible
- [ ] Search contact or text; contact priority before pinned hits
- [ ] Open chat, send local message, reply, copy, forward, edit outgoing, delete local copy
- [ ] Long press on chat, message and contact; pin, archive, mute and read state
- [ ] Open contact/room info and configure notifications
- [ ] Apply appearance preference and return; persist local changes
- [ ] Open financial SMS fixture; follow registered transaction to financial study
- [ ] Back navigation, empty-state, mobile touch target and keyboard reduced-motion checks

## Reference-specific acceptance criteria
- [ ] SMS/RCS mode preview
- [ ] Starred messages
- [ ] Schedule text
- [ ] Reaction
- [ ] Device pairing preview
- [ ] OTP copy

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 18 specified destinations. RCS toggle, local poll creation/vote, OTP preview, chat and scheduling routes tested for render/state as applicable; real RCS and device pairing simulated.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
