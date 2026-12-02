# Color system

The QuietBox UI continues to use the Compose light and dark palettes and optional user accent. The exported brand artwork has fixed colors for recognition across launchers and documentation. A custom accent changes interactive primary roles in the app. It has no effect on the standalone master mark, splash identity or semantic colors.

| Role | Light | Dark | Use |
| --- | --- | --- | --- |
| Background | `#F7F7F4` | `#0E1312` | Base workspace |
| Surface | `#FFFFFF` | `#171E1C` | Cards and bars |
| Surface variant | `#ECEEE9` | `#212A28` | Neutral supporting areas |
| On surface | `#141A18` | `#EDF2F0` | Main text and symbols |
| On surface variant | `#535E5A` | `#A2B0AB` | Secondary information |
| Outline | `#D5DAD4` | `#36423F` | Borders with additional focus/selection cues where needed |
| Forest/mint | `#164E43` | `#6ED6BE` | Brand-aligned actions, messaging, cleanup, success |
| Indigo | `#374285` | `#9DA8FF` | Focus and concentration |
| Amber/gold | `#B36B00` | `#FFBE5C` | Spam and review |
| Terracotta/coral | `#C84B31` | `#FF8A70` | Errors and urgency |

The master artwork uses the fixed stops `#36C59D`, `#107660` and `#083C37`. Those stops belong to the identity artwork. Use `MaterialTheme.colorScheme` and `LocalQuietBoxColors` for Compose UI roles, including the relevant on-container token when rendering readable text. Treat saturated semantic hues as indicators and pair them with meaningful icons or labels. Borders and background hues do not communicate selection on their own. Verify contrast at displayed sizes with a non-Forest accent as well as the default.

[Runtime colors](../../app/src/main/java/com/example/ui/theme/Color.kt) · [Theme and shape roles](../../app/src/main/java/com/example/ui/theme/Theme.kt)

---

<sub>Made with ❤️ Hamid</sub>
