# Visual asset audit

Baseline commit `a70b7eb2cdf3` was inventoried before the visual refresh. The path tables describe the state at that commit and therefore still name files that the refresh may replace or remove.

## Packaged assets

Filenames in this table are relative to `app/src/main/res/`.

| Resource | Format | Baseline caller and status | Visual revision decision |
| --- | --- | --- | --- |
| `drawable/ic_launcher_background.xml` | Android vector | Background layer of both adaptive icons through `mipmap-anydpi-v26/`. | Replace with QuietBox brand backdrop shared across launcher masks. |
| `drawable/ic_launcher_foreground.xml` | Android vector | Foreground layer of both adaptive icons. | Replace with mark 08 and verify the adaptive safe area. |
| `mipmap-anydpi-v26/ic_launcher.xml` | Adaptive layer XML | Manifest application icon on API 26+. | Keep the resource name and make both adaptive layers use the new geometry. |
| `mipmap-anydpi-v26/ic_launcher_round.xml` | Adaptive layer XML | Manifest round icon mirrors the default adaptive layers. | Keep matching layers and confirm round-mask behavior. |
| `mipmap-anydpi/ic_launcher.xml` and `values/launcher.xml` | Legacy vector and resource alias | Pre-adaptive application icon and round alias. | Keep both entry points. Replace the legacy glyph and provide a circular version. |
| `drawable/ic_stat_quietbox.xml` | Small notification vector | All five `setSmallIcon` calls in `util/LocalNotificationHelper.kt`. | Replace geometry. Preserve a shared white alpha mask, resource name and every caller. |
| `drawable/ic_welcome_conversations.xml`, `ic_welcome_cleanup.xml`, `ic_welcome_contacts.xml` | Android vectors | `WelcomeScreen.kt` uses one per slide, including the static fallback. | Replace with narrative illustrations rather than duplicate navigation glyphs. |
| `raw/welcome_conversations.json`, `welcome_cleanup.json`, `welcome_contacts.json` | Lottie JSON | Matched illustrations on the three slides in `WelcomeScreen.kt`. | Replace and keep the static fallback and motion preference. |
| `drawable/img_focus_shield.jpg` | JPEG | Decorative hero image in `FocusScreen.kt`; no other resource caller. | Replace with vector after migrating that painter reference. |
| `font/outfit.ttf`, `font/plus_jakarta_sans.ttf`, `font/jetbrains_mono.ttf` | TTF | `ui/theme/Type.kt` assigns heading, body, and fixed-width roles. | Retain font resources, system fallbacks, preferences and licensing. |
| `values/themes.xml` | Platform theme XML | Main Activity inherits the Android DeviceDefault launch window; no dedicated splash art. | Add themed native splash with the master geometry, without a second Activity. |

## Code-drawn and external content

| Surface | Baseline location and implementation | Visual revision decision |
| --- | --- | --- |
| Startup and permission guidance | `AndroidManifest.xml`, `WelcomeScreen.kt`, `PermissionRecovery.kt`, `SmsAccessGuide.kt`, `SmsNotificationAccess.kt`, and contacts permission card in `ContactsScreen.kt`. | Use brand illustrations as redundant decoration. Preserve conditional actions, localization and system grant behavior. |
| Navigation | `QuietBoxDestinations.kt` defines four pairs of Material icons used by both `MainActivity.kt` bottom bar and navigation rail. | Share one geometry per feature, with distinct selection weight and Material indicator/state semantics. |
| Contacts and unknown senders | `ContactAvatar.kt` loads saved photos and uses initials or a generic Material person. `ConversationsScreen.kt` can render category identity in the same slot. | Preserve installed contact photos and initials. Reuse semantic avatar and category surfaces. |
| Categories and badges | `ConversationsScreen.kt` maps banks, operators, stores, promotions, services and spam to Material vectors. `CategorySettings.kt` and `PriorityBadge.kt` provide editors and priority accents. | Use shared brand glyphs for stable product and category identities. Retain theme tint, operator identity, localized labels and category options. |
| Loading and empty states | Compose indicators and copy in `ConversationsScreen.kt`, `InboxScreen.kt`, `ContactsScreen.kt`, `SettingsScreen.kt`, and download/refresh components. | Keep busy/error semantics. Add artwork only for the named prominent states; preserve text for accessibility. |
| Cleanup confirmations | `StaleCleanupSheet.kt` has a clean-results success glyph. `PendingDeletePanel.kt` uses live countdown/progress. `BlocklistScreen.kt` exposes blocked and review content. | Use the original success scene where it adds context. Preserve Undo, timing and read-only/pending visuals. |
| Chat | `SmsComposer.kt`, `ComposerExtras.kt`, `QuietBoxControls.kt`, and `SmsRecipients.kt`. Uses Material icons for Compose actions, direction-aware reply/send and attachments. | Retain standard action glyphs and their semantics; use themed feature artwork only for app identity or a prominent state. |
| Wallpapers | `ChatWallpaper.kt` draws Doodles, Rings and Grid with Compose Canvas. Optional user images use the platform document URI. No default forced light/dark wallpaper. | Keep existing persisted mode/URI and neutral default. Use low emphasis for any additional logo-derived geometry. |
| Notification action content | Native text actions, direct Reply and MessagingStyle entries in `LocalNotificationHelper.kt`. | Preserve platform controls, lock-screen treatment and the single shared small icon. |
| Charts and Focus progress | Data-driven Canvas in `InsightsScreen.kt` and composable timer ring in `FocusScreen.kt`. | Preserve quantitative chart and timer behavior; retain semantic theme colors. |
| Location picker | `assets/location_picker.html` loads an external map tile set; no project-specific marker asset to redesign. | Preserve map attribution and the existing privacy and networking behaviors. |
| Repository presentation | Git tracks no raster/SVG/ICO documentation assets in this baseline. README and Docs entries are text. | Add logo/wordmark, favicon pack, social preview and contact sheets under Docs only. |

The stable and round adaptive entries intentionally share layers. The three pairs of Lottie and vectors each provide a separate static equivalent for reduced-motion and failure states. Repeated operational actions can continue to share Material glyphs. Missing at baseline are recolorable monochrome launcher support, a separate vector source of truth, official social and favicon assets, reusable feature artwork, and dedicated silent/dark-safe illustrations for the requested welcome, state and permission surfaces.

## Material icon call-site inventory

These names are extracted from the baseline Kotlin source. Paths below are relative to `app/src/main/java/com/example/`. `Default` uses Material's filled family. Navigation and category slots were the main exceptions to the shared operational weight; default, filled, outlined and mirrored calls are all represented by this inventory.

| File | Distinct Material glyphs referenced in that file |
| --- | --- |
| `ui/components/ComposerExtras.kt` | Contacts, LocationOn, Map, Schedule |
| `ui/components/ContactAvatar.kt` | Person |
| `ui/components/QuietBoxControls.kt` | Close, Reply, Search |
| `ui/components/SmsComposer.kt` | Add, AddReaction, ArrowBack, Call, Check, Close, DoneAll, KeyboardArrowDown, Person, Schedule, Send, SimCard |
| `ui/components/StaleCleanupSheet.kt` | AutoDelete, CheckCircle, DeleteSweep, FileDownload, Shield |
| `ui/navigation/QuietBoxDestinations.kt` | BarChart, Contacts, Message, Shield |
| `ui/screens/BlocklistScreen.kt` | ArrowBack, Checklist, DeleteOutline, FileDownload, FilterAlt, Inbox, KeyboardArrowRight, ManageSearch |
| `ui/screens/ContactsScreen.kt` | AutoDelete, Block, CheckBox, CheckBoxOutlineBlank, Contacts, DeleteSweep, Edit, Email, ExpandLess, ExpandMore, FileDownload, Message, PersonAdd, Phone, Refresh, Share |
| `ui/screens/ConversationsScreen.kt` | AccountBalance, Add, Archive, Badge, CellTower, Checklist, CleaningServices, Close, Delete, Done, Group, Label, LocalOffer, MarkEmailUnread, NotificationsOff, PushPin, Search, Settings, ShoppingBag, Warning |
| `ui/screens/FiltersScreen.kt` | Add, ArrowBack, DeleteOutline |
| `ui/screens/FocusScreen.kt` | Add, Close, PlayArrow, Schedule, Shield, Stop |
| `ui/screens/InboxScreen.kt` | Edit, MoreVert, Settings |
| `ui/screens/InsightsScreen.kt` | Insights, Share |
| `ui/screens/SettingsScreen.kt` | ArrowBack, KeyboardArrowRight |

Use the baseline commit to retrieve deleted sources and the current Android asset mapping to locate their replacements. No user-supplied attachment is included in the application artifact.

---

<sub>Made with ❤️ Hamid</sub>
