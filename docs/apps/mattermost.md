# Mattermost — implementation and acceptance contract

Reference: https://docs.mattermost.com/end-user-guide/
Design axis: Workspace, channels, mentions, saved and threads

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] teams
- [x] directory
- [x] create
- [x] contacts
- [x] settings
- [x] profile
- [x] notifications
- [x] appearance
- [x] privacy
- [x] storage
- [x] threads
- [x] mentions
- [x] saved
- [x] onboard
- [x] info
- [x] members
- [x] media
- [x] conversation
- [x] messageThread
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
- [ ] Workspace filter
- [ ] Channel creation
- [ ] Thread reply and follow
- [ ] Saved post
- [ ] Mention navigation

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 20 specified destinations. Workspace filter, member management, save, and thread route rendered; server transport absent.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
