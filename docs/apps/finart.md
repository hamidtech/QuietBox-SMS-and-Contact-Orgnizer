# SMS Intelligence · FinArt — implementation and acceptance contract

Reference: https://finart.app/
Design axis: Automatic SMS review, confidence and actionable categorization

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] dashboard
- [x] transactions
- [x] review
- [x] accounts
- [x] reports
- [x] rules
- [x] sources
- [x] detail
- [x] payees
- [x] settings
- [x] budgets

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
- [ ] Parse raw SMS
- [ ] Review uncertain/duplicate SMS
- [ ] Accept and correct classification
- [ ] Bank/account filters
- [ ] Source backlinks

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 11 specified destinations plus filters. Raw SMS parser, registered/review/duplicate/ignored state, rules, classification edit, bank/account filters, evidence ID and browser round-trip verified.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
