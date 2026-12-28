# QuietBox Design Lab v4.2

Live: https://quietbox-lab.hamidshelf.com/

Start at the landing page. Messaging provides 15 independent reference-inspired studies; Finance provides 5 studies on the same synthetic bank-SMS ledger. Open a transaction and choose its source message; tap View registered transaction to return. On messaging, use the Shared bank SMS evidence scenario (or Bank SMS filter in Expressive SMS). On mobile choose the study using the selector, then Info to see screen shortcuts.

## Source
- public/index.html — landing and two workspaces
- public/assets/ledger-v4.1.js — canonical SMS generation, parsing, source IDs, overrides, rules
- public/assets/finance-v4.1.js — finance routes and local state
- public/assets/app-v4.1.js, flows-v4.js, messaging-extra-v4.js — messaging state and routes
- public/assets/hub-v4.1.js — cross-lab routing
- public/assets/*.css — responsive visual styles and animation
- public/manifest.webmanifest, public/sw.js — install/offline shell
- docs/apps — 20 pre-implementation contracts and audited results
- docs/AUDIT.md and docs/TEST-RESULTS.txt — verification and remaining limitations
- test-model.js — executable tests

Run `node test-model.js`. To preview locally: `python3 -m http.server 8080 --directory public`. Open http://localhost:8080. Install from HTTPS deployment. Browser storage contains fictional test changes only. A separate standalone HTML build works without external assets (PWA installation is the hosted build only).

Persian typography: bundled Vazirmatn variable WOFF2 from https://github.com/rastikerdar/vazirmatn (SIL OFL 1.1; license in public/assets/fonts/OFL.txt). Arabic-script glyphs use Vazirmatn, Latin keeps existing UI fonts. The PWA caches the font for offline use. This branch contains only the lab snapshot and no GitHub Actions workflows.

No real financial or message account access. Independent, feature-inspired designs. No repository changes.
