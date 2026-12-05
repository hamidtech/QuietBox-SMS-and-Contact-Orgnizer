# Iconography

QuietBox uses brand, feature and operational assets at different scales. The product mark has its own shape and Android system variants. Feature symbols identify destinations and organized categories. Operational controls keep the familiar Material form where it communicates the action clearly.

## Feature geometry

- Start with a 24-unit grid and an optical edge of about 2 units. Align visible mass by eye, then review the family together at the same size.
- Use rounded contours and a nominal optical outline weight of 1.75 dp in the navigation family. Selected navigation versions use a heavier silhouette around 2.4 dp along with the Material 3 selection indicator and the visible destination label.
- Use the feature glyph at 24 dp in navigation or feature controls and about 16 dp where a labeled category chip needs a supporting mark. Busy symbols can use a reduced detail version.
- The SVG masters carry the silhouette. Feature swatches communicate semantic groupings in the contact sheet. Runtime navigation and category glyphs inherit the relevant theme or semantic tint.

## Operational rules

The operational inventory maps the 44 baseline use cases and records differences driven by platform convention. Use theme-aware tint, supply a localized action name where the glyph is the control, and use a 48 dp interactive target where the app supplies the touch surface. An icon within a labeled navigation item or chip is decorative when that parent already exposes the accessible name.

Mirror Back, Reply, Send and other reading-order actions via the existing Material auto-mirrored vectors when appropriate. Keep the brand Q, phone, clock, SIM, numeric indicators and real contact photo stable in RTL. Retain textual send status, clear disabled states and accessible descriptions for warning, error and success signals. [Android accessibility principles](https://developer.android.com/guide/topics/ui/accessibility/principles)

## Settings rows

Use one semantic outlined icon per settings row under the theme's primary tint. Use the existing QuietBox feature glyph for a category, Cleanup, Focus Shield, or Contacts destination. Use the Material symbol for a platform action such as alarms, vibration, or visibility. Keep touch targets at least 48 dp and expose the row label and selected state to accessibility services without announcing the decorative glyph.

| Area | Settings glyphs |
| --- | --- |
| Inbox | Home for the start screen, magnifier for search matching, label for the startup category, directional swipe glyphs for each swipe action. |
| Conversations | Wallpaper for the background, paint roller for outgoing bubble color, reply arrow for swipe-to-reply, face for the quick reaction, touch for the gesture, distinct transition and animation symbols. |
| Notifications | Bell for app notification behavior, folder for category policies, person for sender overrides, eye for the preview, and a Do Not Disturb symbol for mute. |
| Appearance | Contrast for theme, palette for accent, typography size for font, and swatches for the Inbox chip palette. |

The directional swipe symbols describe the physical gesture and stay fixed in RTL. The surrounding navigation chevrons mirror with reading order.

---

<sub>Made with ❤️ Hamid</sub>
