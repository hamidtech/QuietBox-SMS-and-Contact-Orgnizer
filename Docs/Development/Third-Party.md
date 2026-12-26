# Third-party licenses and provenance

The [QuietBox Proprietary License](../../LICENSE) covers original work controlled by Hamid Jamali. It leaves third-party terms in force.

| Component or asset | License and origin | Local notice or handling |
| --- | --- | --- |
| Outfit | SIL Open Font License 1.1, the Outfit Project Authors | [OFL](../../app/src/main/assets/licenses/outfit-OFL.txt) |
| Plus Jakarta Sans | SIL Open Font License 1.1, the Plus Jakarta Sans Project Authors | [OFL](../../app/src/main/assets/licenses/plus-jakarta-sans-OFL.txt) |
| JetBrains Mono | SIL Open Font License 1.1, the JetBrains Mono Project Authors | [OFL](../../app/src/main/assets/licenses/jetbrains-mono-OFL.txt) |
| Lottie Android and Lottie Compose | Apache License 2.0, Airbnb | [Upstream license included in APK assets](../../app/src/main/assets/licenses/lottie-android-LICENSE.txt). Welcome compositions are original QuietBox artwork and load locally. |
| Kotlin, kotlinx.coroutines and kotlinx.serialization | Apache License 2.0, JetBrains and contributors | Pinned dependencies in the [version catalog](../../gradle/libs.versions.toml). Preserve dependency notices for redistribution. |
| AndroidX Compose, Room, WorkManager and DataStore | Apache License 2.0, Android Open Source Project and contributors | [AndroidX source and notices](https://github.com/androidx/androidx/blob/androidx-main/LICENSE.txt). See the version catalog and app Gradle configuration for dependencies selected by the build. |
| RE2/J | BSD 3-Clause, Google and contributors | [RE2/J LICENSE](https://github.com/google/re2j/blob/master/LICENSE). |
| OpenStreetMap tiles | OpenStreetMap contributor attribution and tile usage policy | [Map view](../../app/src/main/assets/location_picker.html) renders attribution. Tile retrieval follows [tile usage terms](https://operations.osmfoundation.org/policies/tiles/). |
| Persian model and synthetic dataset | Original QuietBox project artefacts | [Training provenance](../../training/persian_sms/README.md) distinguishes references from data used. No external SMS corpus or user messages are included. |
| QuietBox chat patterns | Original procedural QuietBox artwork under the project license | Rings, Grid and Doodles are rendered locally in [ChatWallpaper](../../app/src/main/java/com/example/ui/components/ChatWallpaper.kt). The app bundles no Telegram wallpaper files. |
| App Store Compliance Playbook | Mirza Iqbal (mjmirza), OpenRoots Agent License 2.3 | [Upstream notice](https://github.com/mjmirza/app-store-compliance/blob/d48a5e16b556d0f8b6cc41bca851fb9d1579c978/NOTICE) · [QuietBox audit and pinned revision](../QA/Google-Play-Compliance.md). Development use only. |
| Awesome Android AI Agent Skills | MIT, Prasad Vennam | [Pinned upstream revision](https://github.com/vennamprasad/Awesome-Android-AI-Agent-Skills/commit/86c8fd3cd4abee1dc2a5f6367271839f23789234) · [Local MIT notice](../../.agents/skills/LICENSE-Awesome-Android-AI-Agent-Skills). Development documents only; not included in the APK. | 
| Sender catalog references | Reference sources are credited individually | Read [filter catalog](../../filters/catalog.json) metadata. Source evidence supports directory entries and claims no ownership of external data. |

Telegram’s public wallpaper and theme documentation describes rendering and link sharing without a redistribution license for individual artwork. QuietBox uses original patterns for the offline background choices. [Telegram wallpapers](https://core.telegram.org/api/wallpapers) · [Telegram theme documentation](https://core.telegram.org/themes)

Font copyright names above were checked against the checked-in font metadata. The corresponding OFL text came from the Google Fonts distribution paths for those families. Source trees, SDKs, external data and research links remain subject to their owners' terms. When adding an asset, record its exact source, license, bundled notice and local modifications.

---

<sub>Made with ❤️ Hamid</sub>
