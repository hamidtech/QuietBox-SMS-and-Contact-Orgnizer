# Android asset mapping

Treat the SVG files as masters. Android resources, Lottie payloads and PNG previews are derived delivery artifacts. Keep the Android resource ID stable when replacing its artwork so existing references continue to resolve.

| Surface | Design source or runtime ID | Android use |
| --- | --- | --- |
| Master symbol and About | `quietbox-master.svg`, `drawable/ic_quietbox_brand` | About presents the symbol beside the installed app label. Other branded surfaces use the graphic on its intended background. |
| Main and round launcher | `mipmap/ic_launcher`, `mipmap/ic_launcher_round` | The manifest points to these IDs. API 26+ uses adaptive foreground and background. Legacy resources carry the same mark. |
| Android themed icon | Adaptive monochrome layer | A single-color mark inherits launcher tint on devices that support themed icons. |
| Platform launch screen | `drawable/ic_quietbox_splash` | System launch screen on Android 12+. Welcome remains a separate product flow. |
| Notification and status | `drawable/ic_stat_quietbox` | White alpha silhouette used as the small icon. The builder's channel and actions keep their existing setup. |
| Navigation bar and rail | `drawable/qb_feature_*`, selected-state siblings | Destination configuration supplies the drawable pair. Material 3 supplies the indicator, semantics and layout. |
| Categories and feature entry points | `drawable/qb_feature_*` | Feature icons are tinted with existing palette roles. Category IDs and labels continue to own meaning. |
| Welcome | `drawable/ic_welcome_{conversations,cleanup,contacts}`, corresponding raw compositions | Static and animated options share the topic and visual geometry. |
| Permissions, tasks and empty states | `drawable/ill_*` | Local, text-free illustrations support actual actions and status. |
| Contacts | `ContactAvatar` | Existing photos retain their source. Fallbacks use a theme-aware Unicode initial, neutral unknown sender glyph or group glyph. |
| Wallpaper | `ChatWallpaper` | The Doodles option uses a low-contrast geometric Q pattern. Other wallpaper choices retain their existing behavior. |

## Export and naming

1. Edit the corresponding SVG master. Preserve its viewBox and check path bounds.
2. Generate runtime vectors and identity exports with the asset export scripts where provided. Avoid complex filters, custom fonts inside drawable XML and fixed semantic UI colors.
3. Confirm the legacy and adaptive icons fit the applicable Android masks. Use the separately drawn white notification mark on a transparent canvas. Check the small icon's silhouette at the real status-bar scale.
4. Regenerate raster previews after the source changes. Keep PNG screenshots, contact sheets and SVG masters in Docs. Package only referenced assets under `app/src/main/res`.
5. Use lower-case snake case for Android identifiers. Use kebab case for named SVG masters. Keep the reference, brand artwork, feature glyphs and illustrations in their own directories. Do not overwrite existing Lottie names that the Welcome registry expects.

## Regeneration tools

Run the generators from the project checkout for updated runtime assets and documentation previews.

```sh
python3 tools/generate_quietbox_brand.py
python3 Docs/DesignSystem/Icons/generate-features.py
python3 Docs/DesignSystem/Illustrations/generate.py
python3 tools/generate_quietbox_theme_previews.py
```

The brand and theme preview exporters use Inkscape and Pillow. The wordmark exporter also uses fontTools to retain the bundled typeface outlines. The SVG input files and generated PNGs are documentation assets.

[Manifest](../../app/src/main/AndroidManifest.xml) · [Runtime resource directory](../../app/src/main/res) · [Theme and accent implementation](../../app/src/main/java/com/example/ui/theme/Theme.kt)

---

<sub>Made with ❤️ Hamid</sub>
