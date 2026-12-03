# Internet access and data sent

QuietBox uses Android's SMS and Contacts APIs for its main features. Inbox search, contact lookup and cleanup, category rules, the Persian spam model and its feedback, drafts, and Insights are processed on the device. QuietBox does not embed advertising, remote usage analytics or crash-reporting clients. The network connections below are initiated by a feature the user opens or an action they choose.

| Action | Destination and purpose | Information sent |
| --- | --- | --- |
| **About → Check for updates (GitHub build)** | `api.github.com/repos/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/latest` reads metadata about the latest public release. | HTTPS GET for the public repository's release path, with a `QuietBox Android` user agent and ordinary connection metadata. The device compares the installed version locally. |
| **About → Newer stable release found (GitHub build)** | Android opens the version-specific page at `github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/<tag>`. | The browser receives the public release URL and handles the connection. The user can choose to download the signed APK on GitHub. Android checks the package and signer during installation. |
| **Filter updates → Refresh from GitHub** | `raw.githubusercontent.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/main/filters/catalog.json` fetches the public catalog. If main returns HTTP 404, QuietBox requests the same file under `preview/chat-composer`. | HTTPS GET for the catalog path with ordinary HTTP and connection metadata. The request does not contain message text, phone numbers, personal rules, package selections or model feedback. Selected packages and any reclassification of existing SMS are applied locally. |
| **Add to message → Choose on map** | `tile.openstreetmap.org/{z}/{x}/{y}.png` supplies imagery to the map picker as the displayed region changes. | Tile zoom and coordinates, the WebView user agent with the QuietBox version and public repository URL, and ordinary connection metadata. Tile coordinates reveal the region being viewed. QuietBox shows the network and location disclosure before opening the picker. The picker starts from a fixed view and does not ask Android for your current position. |
| **About → Check for updates on Google Play** | Android opens the app listing for the Play build. | The registered app receives the public listing URL and handles the connection. |
| **About → Privacy policy** | Android opens the public QuietBox policy. | The registered app handles the browser connection. |
| **About → View source on GitHub** | Android opens `github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer` in the app registered for that URL. | QuietBox hands off the public URL. The receiving browser or app manages the connection with its own settings and account state. |

The receiving web services can see request details and the connection's source IP. QuietBox includes no SMS records, address book, draft contents, or user account identifier in its GitHub or map-tile requests. Catalog refresh runs with WorkManager, so a refresh started in Settings can finish after the user leaves the screen. Applying a downloaded preview reads the saved local file.

## SMS, location and explicit sharing

- Text SMS, scheduled SMS, quoted replies and Tapbacks use the Android telephony stack and the available SIM/carrier service. They do not call a QuietBox server or a web messaging API. The carrier handles the recipient number and message text. These operations can work with mobile data disabled when SMS service is available. Carrier connectivity and any Wi-Fi SMS support depend on the phone and plan.
- **Current location** asks Android for a location only after the user invokes it and the required permission is granted. Android may use GPS or its network location provider. QuietBox formats the returned coordinates as plain text, without sending them to a map server through this action.
- Both location actions put a `https://maps.google.com/?q=<latitude>,<longitude>` link into the draft. Sending that draft shares the coordinates in the SMS. Someone opening that link sends the coordinates to the map service through the app that opens it.
- Local backup creation and the generation of contact exports and Insights summaries run on-device. When the user saves, imports or shares a file, Android hands it to the chosen document provider or destination app. Those services may transfer data under their own settings. The same applies to contact account synchronization managed by Android and to files chosen through a document picker.
- In the opt-in category research preview, QuietBox generates a JSON export on-device from conversations selected in Inbox. The resulting file follows the same Android document-provider handoff. QuietBox sends no conversation history to the GitHub filter update endpoint.

## Code reference

- [Manifest and declared permissions](../../app/src/main/AndroidManifest.xml)
- [GitHub release metadata check](../../app/src/main/java/com/example/data/updates/QuietBoxUpdates.kt)
- [Catalog requests and validation](../../app/src/main/java/com/example/data/updates/FilterCatalog.kt) and [background catalog work](../../app/src/main/java/com/example/data/updates/CatalogUpdateWorker.kt)
- [Location actions and WebView](../../app/src/main/java/com/example/ui/components/ComposerExtras.kt) and [local map picker](../../app/src/main/assets/location_picker.html)
- [Android SMS operations](../../app/src/main/java/com/example/data/sms/DeviceSms.kt), [backup UI](../../app/src/main/java/com/example/ui/screens/BackupSettings.kt), and [explicit exports](../../app/src/main/java/com/example/util/PlatformIntents.kt)

---

<sub>Made with ❤️ Hamid</sub>
