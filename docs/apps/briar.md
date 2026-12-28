# Offline Circles · Briar — implementation and acceptance contract

Reference: https://briarproject.org/how-it-works/
Design axis: Connection status, offline path and asynchronous forum discussion

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] contacts
- [x] connect
- [x] forums
- [x] blogs
- [x] create
- [x] connectivity
- [x] requests
- [x] settings
- [x] profile
- [x] privacy
- [x] notifications
- [x] appearance
- [x] backup
- [x] onboard
- [x] info
- [x] members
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
- [ ] Toggle simulated Internet/Wi-Fi/Bluetooth
- [ ] Forum list and join
- [ ] Create local blog post
- [ ] Offline queue and sync simulation

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 18 specified destinations. All links disabled, outgoing queued, one link enabled and queue synced; forum/blog routes rendered; physical transport simulated.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
