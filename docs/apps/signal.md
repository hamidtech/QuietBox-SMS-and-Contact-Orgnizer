# Signal — implementation and acceptance contract

Reference: https://signal.org/
Design axis: Private conversation, clear three-tab navigation

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] contacts
- [x] create
- [x] calls
- [x] stories
- [x] requests
- [x] saved
- [x] profile
- [x] privacy
- [x] notifications
- [x] appearance
- [x] devices
- [x] storage
- [x] blocked
- [x] onboard
- [x] info
- [x] media
- [x] conversation
- [x] disappear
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
- [ ] Accept/decline requests
- [ ] Simulated calls
- [ ] Text story
- [ ] Link/unlink simulated device
- [ ] Disappearing preference

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 19 specified destinations. Request acceptance, chat and saved state tested; call/story/device and disappearing routes rendered as simulations.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
