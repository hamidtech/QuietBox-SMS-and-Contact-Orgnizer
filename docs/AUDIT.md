# QuietBox Design Lab v4.1 — implementation audit
2026-12-28 · Cloudflare deployment: https://quietbox-lab.hamidshelf.com/

## Outcome
- 15 messaging and 5 financial independent UI studies, with real client-side interactions and simulated external integrations.
- 1,800 generated private conversation fixtures, 26,118 generated messages (including isolated demo bank fixtures not used by Finance); 697 canonical bank-SMS evidence records across 7 accounts.
- 665 registered, 14 review, 7 duplicate, 11 ignored. Duplicate/uncertain/nonfinancial excluded from regular totals; own-account transfers excluded from both income and expense.
- Finance uses the canonical raw SMS parser; corrections/rules shared across all finance designs.
- 279 messaging contract route renders, 61 finance route renders (56 declared + 5 filter views), earlier regression 296 route renders and 79 state assertions. Separate messaging special-feature assertions and finance model tests passed.
- Browser: landing visually checked; all 15 messaging and all 5 finance primary screens observed; exact sms-00697 finance→message→finance verified. V4.1 fix verified: reference visible in chat scroll viewport, highlight applied, page outer scroll = 0.
- Deployed v4.1 Worker deployment ID 911c4b63b75648b28fa257ea4ac033ff. Browser verified v4.1 script URLs after reload.
- No QuietBox GitHub code, issue, PR, or release changed.

## Per-study coverage
|Study|Specified screens|Render audit|Special-feature test evidence|
|---|---:|---|---|
| Fossify Messages | 13 | PASS | SMS fixture OTP preview/copy control, archive and undo state tested; scheduled, preferences and backup routes rendered (delivery/alarm and backup restore not individually exercised). |
| QUIK | 14 | PASS | Batch mute with undo, search and archive tested; gestures and scheduled routes rendered; phone swipe not tested. |
| Signal | 19 | PASS | Request acceptance, chat and saved state tested; call/story/device and disappearing routes rendered as simulations. |
| Element X | 21 | PASS | Group creation/member state tested; polls and thread routes rendered; actual Matrix networking not attempted. |
| Delta Chat | 19 | PASS | Profile switch and filter, create group, request acceptance tested; backup and invite are local simulations. |
| Telegram X | 21 | PASS | Group creation, saved message state, reply and archive tested; poll and gestures routes rendered. |
| SimpleX Chat | 18 | PASS | Profile switch and inbox filtering, requests and group flow tested; real invitation transport not attempted. |
| Session | 18 | PASS | Dark default and theme change, request acceptance and group flow tested; real session ID/community service not attempted. |
| FluffyChat | 23 | PASS | Profile switching, creation, membership and saved message state tested; threads/polls routes rendered. |
| Mattermost | 20 | PASS | Workspace filter, member management, save, and thread route rendered; server transport absent. |
| Expressive SMS · Google Messages | 18 | PASS | RCS toggle, local poll creation/vote, OTP preview, chat and scheduling routes tested for render/state as applicable; real RCS and device pairing simulated. |
| Unified Inbox · Beeper | 16 | PASS | Network disconnect/reconnect and filter, label creation, reminder creation tested; apply-label and scheduled routes available; no real network federation. |
| Community Hub · Discord | 21 | PASS | Server switch, join/leave voice state, thread route, group/member flow tested. Real audio and transport simulated. |
| Offline Circles · Briar | 18 | PASS | All links disabled, outgoing queued, one link enabled and queue synced; forum/blog routes rendered; physical transport simulated. |
| Topic Flow · Zulip | 20 | PASS | Topic follow and mark caught up tested; topic and thread routes rendered; real workspace transport simulated. |
| SMS Intelligence · FinArt | 11 | PASS | Raw SMS parser, registered/review/duplicate/ignored state, rules, classification edit, bank/account filters, evidence ID and browser round-trip verified. |
| Tonal Budget · Cashew | 11 | PASS | All dimensions filter; goal creation and contribution, shared correction, overview and budget routes tested; actual budget entry via DOM not independently exercised. |
| Envelope Ledger · Actual | 11 | PASS | Budget allocation model, month view, rules insertion/removal and recalculation, cashflow and recurring route rendered; actual budget input/save not independently exercised. |
| Account Ledger · MMEX | 11 | PASS | Account filter, reconcile toggle, shared correction, transfer exclusion and counterparty filter tested; CSV implemented, actual browser download not independently verified. |
| Calendar Ledger · Money Manager | 12 | PASS | Month/day change, calendar rendering, filter dimensions and round-trip via live browser tested; no device-specific interaction testing. |

## Fixes found during audit
- Default message-thread route lacked an anchor: chooses latest available message now.
- Date range normalization for short Persian dates; invalid/reversed dates rejected.
- Financial source chat action menu made read-only; cross-reference opens exact source and only scrolls the message container.
- Cache versioned assets so installed PWA updates; one reload was needed in cloud browser after v4.1 deployment.
- Finance header contrast and dedicated chart icon; numeric goal validation; bounded finance navigation history.
- Persian calendar conversion memoized.

## Remaining verification and limits
- Design studies are intentionally original visual interpretations, not exact copies or native apps.
- Network calls, RCS, device pairing, voice, notifications, encryption, chats, transport, schedules and bank services are local simulations. No real account, SMS, credentials or money is used.
- Financial parsing covers fictional structured/nonstandard samples; production Iranian bank template coverage and real corpus validation are out of scope. Real bank SMS may omit counterparty or transaction reference. No actual identity inference.
- Responsive CSS, service worker, manifest and app icons implemented; mobile device install, offline cold-start, OS gestures/notifications and accessibility on physical Android are not verified.
- Not every individual control was exercised in the live browser; the route audit is implementation/model coverage, not exhaustive native E2E or pixel-level verification. Individual contracts list unverified grouped criteria.
- No live bank or actual SMS permission; use fictional data only. CSV export implemented but download not independently browser-tested.
- Some original 10 app reference dates were carried forward from v3; 5 new messaging studies were selected for interaction/design diversity rather than recency, as requested.

## Run tests
`node test-model.js` (dependency-free Node VM state/render tests). See TEST-RESULTS.txt.
Serve public/ with HTTPS for installable PWA; local static server can be used for browser testing.

## v4.2 typography follow-up
- Bundled Vazirmatn variable WOFF2 (SIL OFL 1.1) for Persian glyphs in all designs; original Latin font retained.
- Service worker includes the local font and license.
- No original app logic changed.
