# Product story

QuietBox began as a place to organize an untidy inbox and contacts list. Its early README described importing device SMS alongside pasted or shared content and forwarding through other apps. That made it a useful organizer, yet a user still had to move between a place to sort and a place to reply. Hamid’s subsequent decision to keep device SMS and take Android’s default SMS role made QuietBox responsible for the actual messaging flow. [Original README](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/blob/95dcd89/README.md) · [Default SMS change](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/4a089ea)

Persian spam exposed a difference between filtering and deciding for the user. The product had to preserve bank, service and OTP messages whose phrasing can resemble promotions. The tested response was local rules, an advisory synthetic-data classifier, explicit feedback, bounded deletion and a route back from mistakes. Conversations later became the primary navigation, with Cleanup available when needed. [Persian classification](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/e9b6d58) · [Conversation-first navigation](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/68e8845)

As scheduling, notifications and replies moved into the app, new risks became visible. A draft for the second phone number had to remain tied to that number. A partially failed multipart SMS needed a truthful status. A filtered contacts list had to expose exactly who would be deleted, including any hidden selection. The 2.5.2 preview treats these as everyday product failures as well as engineering defects. [Audit fixes](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/commit/acb397f) · [Preview CI](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/46375441617)

## Hamid's review lenses

These lenses describe observed decisions and visible priorities. They are not undocumented job titles or claims about private intent.

| Lens | Observed decision or priority |
| --- | --- |
| Product owner | Keep SMS as the core, keep MMS out of scope and approve product expansion and release separately. |
| Product manager | Put conversation access first, separate Welcome from a guided tutorial, and make actions discoverable where users encounter them. |
| Software developer | Prefer Android contracts, local persistence, compatibility with existing backups and focused changes over unnecessary rewrites. |
| Technical tester | Ask for evidence at the right layer. A host test, emulator screenshot and real carrier receipt answer different questions. |
| UI/UX reviewer | Simplify Inbox hierarchy, retain touch and keyboard access, and keep Persian and right-to-left behavior intentional. |
| End user | See the exact recipient and result, undo an accidental action, and recover an existing draft, rule or setting. |

Incoming alerts gained category controls and scoped actions. Cleanup separated review of existing messages from rules for future arrivals. Moving more of the workflow into QuietBox also exposed its dependency on Android's notification, keyboard and SMS provider behavior. The 2.8.0 build and emulator program had passed, yet the next feedback still identified real interaction gaps and loss of a pinned conversation after upgrade. The 2.8.1 work prioritizes those functional and upgrade paths before a separate visual redesign. The guided tutorial remains in research. [2.8.0 pre-release](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/releases/tag/v2.8.0) · [Feature inventory](Feature-Inventory.md) · [Branch history](Branch-History.md)

---

<sub>Made with ❤️ Hamid</sub>
