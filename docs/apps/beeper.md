# Unified Inbox · Beeper — implementation and acceptance contract

Reference: https://www.beeper.com/faq
Design axis: Network-aware unified inbox and deliberate triage

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] contacts
- [x] networks
- [x] labels
- [x] reminders
- [x] scheduled
- [x] saved
- [x] settings
- [x] profile
- [x] notifications
- [x] appearance
- [x] gestures
- [x] onboard
- [x] info
- [x] media
- [x] conversation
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
- [ ] Filter by network
- [ ] Toggle fake network connection
- [ ] Create label and apply it
- [ ] Reminder queue
- [ ] Send later

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 16 specified destinations. Network disconnect/reconnect and filter, label creation, reminder creation tested; apply-label and scheduled routes available; no real network federation.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
