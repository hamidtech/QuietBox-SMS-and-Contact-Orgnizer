# Calendar Ledger · Money Manager — implementation and acceptance contract

Reference: https://help.realbyteapps.com/hc/en-us/articles/360046150874-Home-tab
Design axis: Persian calendar daily/monthly transaction navigation

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] calendar
- [x] transactions
- [x] dashboard
- [x] reports
- [x] accounts
- [x] budgets
- [x] payees
- [x] recurring
- [x] review
- [x] sources
- [x] detail
- [x] settings

## Common acceptance criteria
- [ ] Open distinctive primary screen; navigate every specified route
- [ ] Same canonical raw SMS corpus with stable IDs, no independently generated financial data
- [ ] Income, withdrawal and incoming/outgoing card transfer totals derived from parser; duplicate and own-account pairs do not inflate totals
- [ ] Filter Persian date range, bank, account, counterparty, type and category; totals and chart/list recompute
- [ ] Inspect raw source, transaction classification, confidence, amount and balance; source backlink to exact message and reverse
- [ ] Review uncertain SMS; correct category/payee/type/amount; updates reflected in relevant finance screens
- [ ] Persist local changes; export CSV; no real SMS/account access
- [ ] Responsive layout; empty states; accept only fictional data

## Reference-specific acceptance criteria
- [ ] Persian monthly calendar
- [ ] Tap date for daily ledger
- [ ] Month movement
- [ ] Bank/account/payee filters
- [ ] Income/expense distinction

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 12 specified destinations plus filters. Month/day change, calendar rendering, filter dimensions and round-trip via live browser tested; no device-specific interaction testing.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
