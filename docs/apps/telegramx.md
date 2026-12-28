# Telegram X — implementation and acceptance contract

Reference: https://telegram.org/blog/telegram-x
Design axis: Dense, swift drawer / channels and customization

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] contacts
- [x] create
- [x] calls
- [x] saved
- [x] directory
- [x] settings
- [x] profile
- [x] notifications
- [x] privacy
- [x] storage
- [x] appearance
- [x] gestures
- [x] devices
- [x] onboard
- [x] info
- [x] members
- [x] media
- [x] conversation
- [x] disappear
- [x] poll
- [x] chatSearch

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
- [ ] Create channel
- [ ] Saved note
- [ ] Bubble-free timeline
- [ ] Poll voting
- [ ] Gesture customizations

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 21 specified destinations. Group creation, saved message state, reply and archive tested; poll and gestures routes rendered.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
