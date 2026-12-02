# Typography

| Role | QuietBox typeface | Examples |
| --- | --- | --- |
| Display, heading, larger title | Outfit | Screen titles and prominent numbers |
| Smaller titles, body and labels | Plus Jakarta Sans | SMS controls, descriptions and action labels |
| Compact technical labels | JetBrains Mono | Compact metadata where a monospaced layout helps |
| Editorial signature | Outlined QuietBox wordmark | Documentation and social preview lockups |

Keep the wordmark's casing `QuietBox` and its supplied spacing. The outline is a graphic for brand placements. Content, permissions, navigation labels and settings use localized live text. Standard app font settings still work through the existing Material typography mapping for System, Serif and Monospace. Use Android's glyph fallback for text the bundled typefaces do not cover.

Use responsive layout constraints, respect system font scaling and keep mixed Persian/English text on the app's existing content-aware direction rules. The brand mark and spelling stay fixed in RTL. Directional actions mirror when their meaning follows reading order. Use a meaningful description for a standalone image of the wordmark and omit redundant descriptions when nearby text already names the app.

[Typography tokens](../../app/src/main/java/com/example/ui/theme/Type.kt) · [Font notices](../Development/Third-Party.md)

---

<sub>Made with ❤️ Hamid</sub>
