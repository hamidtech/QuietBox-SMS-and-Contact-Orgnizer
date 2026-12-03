# QuietBox privacy policy

QuietBox is maintained by Hamid Jamali. This policy covers the QuietBox Android app distributed through its GitHub repository and any Google Play build of the same app.

## Data QuietBox uses

- **SMS and phone numbers.** After you grant the default SMS role and Android access, QuietBox reads message text, phone numbers, timestamps and message status to show conversations, organize messages, filter spam and display alerts. Drafts, scheduled texts, filter rules and model feedback stay on your device. Sending a text passes the message and recipient to Android and your carrier. Your carrier handles delivery. QuietBox has no messaging server.
- **Contacts and SIM information.** Optional Contacts access shows names and photos, lets you pick people or export selected details, and supports contact cleanup. Write access is used for the contact changes you confirm. Android and your chosen contact account can handle synchronization under their own settings. Optional phone state access makes it possible to select a SIM.
- **Location.** Current location is requested only when you choose it and grant Android permission. It is used to draft a link. The optional online map uses OpenStreetMap tile requests, which reveal the approximate areas you browse and ordinary connection data such as IP address. QuietBox shows this before opening the map. If you send a location or contact link in an SMS, you share its contents with the recipient and carrier.
- **Network and SDKs.** Filter refresh requests the public rule catalog from GitHub. The GitHub build checks release metadata and opens the official page when a newer stable release is available. Optional APK downloads occur through the browser. A Play-configured build opens its Google Play listing. These services receive ordinary connection data and the requested resource path. QuietBox does not add SMS, contacts, drafts or spam feedback to those requests. QuietBox has no developer-operated backend, analytics, advertising or account system. [Network actions and data sent](Architecture/Internet-Access.md) · [OpenStreetMap privacy policy](https://osmfoundation.org/wiki/Privacy_Policy) · [GitHub privacy statement](https://docs.github.com/en/site-policy/privacy-policies/github-general-privacy-statement)

## Storage, control and deletion

QuietBox keeps app state in Android's private app storage. The in-app Privacy reset clears local labels, spam-model feedback, Focus history and local SMS groups. To remove all private app data, including drafts and settings, use Android’s Clear storage control or uninstall QuietBox. SMS in Android's message storage and contacts in Android's address book follow their own deletion controls. The app excludes its private files from automatic cloud backup and device transfer. Users can choose to export a local backup, share contact data, or save a file through Android. The selected destination handles the file according to its own settings. QuietBox cannot delete copies in destinations you selected. App permissions can be withdrawn through Android settings.

The opt-in category research preview can also save the SMS history of conversations you select as JSON. It may contain complete message text, dates, names, and numbers. QuietBox writes the file through Android to the destination you choose and does not upload it itself. Review and remove personal information, verification codes, and financial details before sharing a copy. Use a destination on your device when you want to keep the file local.

For privacy questions or requests, use the [QuietBox support page](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues). Keep message bodies, contacts and other private data out of public issues.

---

<sub>Made with ❤️ Hamid</sub>
