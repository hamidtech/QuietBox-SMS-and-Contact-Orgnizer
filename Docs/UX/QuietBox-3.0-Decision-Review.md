# QuietBox 3.0 — remaining product decisions

Status: design review, not approved for implementation. D18 is approved and is not reopened here.

## D01 — conversation header interaction

![Five QuietBox contact interaction concepts](QuietBox-3.0-Contact-Concepts.svg)

The concepts use the existing Forest/Mint color roles, rounded surfaces and synthetic contacts. These are annotated wireframes, not screenshots or evidence of Android behavior.

| Option | Primary interaction | Secondary action | Trade-off |
| --- | --- | --- | --- |
| A | Tap header: horizontal Copy / Category / Spam / More | More opens compact details | Fast, visible; small screens need overflow |
| B | Tap header: compact bottom sheet | Expand details inside sheet | Thumb-friendly and accessible; occupies vertical space |
| C | Tap header: anchored context menu | More opens details | Minimal footprint; menu may obscure chat |
| D | Tap header: quick toolbar; More: details sheet | Long press on single number copies | Recommended candidate: quick actions plus scalable detail; must validate gestures |
| E | Tap opens details; long press opens quick toolbar | Explicit accessible More action | Familiar details behavior; long-press discoverability is weaker |

In every option, a single verified number can be copied directly. Multiple numbers require a clearly selected number; each row supports copy, call and message. Category chips and Save apply to the selected scope; Spam opens fast review. Contact edit opens Android Contacts; alert settings stay behind More. Unknown senders offer Add Contact; known categorized senders retain manual category/spam actions without unsolicited Spam suggestions. Never copy or mutate an ambiguous number silently.

Review the five options in a light/dark palette, Persian RTL and English LTR, saved single/multi-number and unknown senders, small/large screens, font scaling and TalkBack. The illustrated concepts do not establish device QA. Owner must select or combine options before C01 implementation.

## D20 — rule precedence (discussion only)

Keep sender identity, message intent, classification/disposition and notification policy separate. Test at least: explicit Spam vs explicit Allow, explicit Block vs Urgent, verified bank sender with promotional text, user-assigned category vs catalog, two conflicting custom rules, and ML-only uncertain candidates. Proposed approach: explicit user choices outrank catalog/heuristics; equally explicit contradictions must be shown rather than silently resolved. Urgent/Focus should affect alert policy after disposition, not bypass an explicit block by accident. Existing production precedence remains unchanged until owner confirms deterministic conflict behavior.

## D23 — weekly review (discussion only)

Proposed flow: local weekly candidate scan → Inbox notice only when new candidates exist → grouped sender review → Keep / Spam / Categorize / Skip → preview scope → Undo where supported. No autonomous irreversible deletion or silent ML move. Decide cadence/day, first scan coverage, threshold, treatment of previous dismissals, shared service numbers, batch scope and notification preferences. Use WorkManager approximate scheduling; do not promise exact weekly execution. A device-off or permission-denied scan remains pending rather than silently assumed complete. D23 remains gated.

---

<sub>Made with ❤️ Hamid</sub>
