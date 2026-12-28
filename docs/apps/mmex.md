# Account Ledger · MMEX — implementation and acceptance contract

Reference: https://github.com/moneymanagerex/android-money-manager-ex
Design axis: Account-first ledger, reconciliation, compact accounting report

Scope: independent interactive design study; not pixel-identical clone or a real network/banking client.

## Required screens — model/render verified
- [x] accounts
- [x] transactions
- [x] dashboard
- [x] reports
- [x] payees
- [x] reconcile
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
- [ ] Per-account ledger
- [ ] Mark reconciled
- [ ] Transfers excluded from income/expense
- [ ] CSV export
- [ ] Counterparty grouping

## Evidence and audit
Pre-implementation contract retained above. Checked routes mean successful model/render tests, not complete native parity.

**Audit v4.1:** Browser primary-screen rendering observed. Model route test verified 11 specified destinations plus filters. Account filter, reconcile toggle, shared correction, transfer exclusion and counterparty filter tested; CSV implemented, actual browser download not independently verified.

**Shared cross-reference:** All source IDs and raw text match in model tests. Real browser exact round-trip verified with sms-00697, including corrected inner scrolling.

**Not claimed:** Physical Android installation/offline launch, individual browser interaction of every listed control, actual messaging/network services, real bank detection. Unchecked grouped criteria above are not comprehensively verified. See ../AUDIT.md and ../TEST-RESULTS.txt.
