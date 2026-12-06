# Private notification audio

QuietBox uses native Android notification channels. The candidate adds no separate media audio, volume change or DND override.

AudioDeviceInfo classifies connected devices, not exclusive playback. A2DP and generic USB types alone do not establish a private endpoint. The public API does not establish support for reading Samsung's Headphones, Speaker and Others categories. Setting an AudioTrack preferred device is advisory, and routed devices can only be queried while the track is playing. Audio focus arbitrates playback and does not guarantee privacy. Callbacks can report a route change but provide no atomic no-fallback contract. Sound could leak during disconnect even after a successful check, so the proposed player remains disabled across wired, USB and Bluetooth routes.

The private alert shows the contact name or address as its title and message text as its body. The shade, banners, lock screen and AOD remain controlled by Android and the OEM. Read, delete and inline reply run in a receiver. Reply and delete post feedback before removing the incoming entry. The app does not open an Activity for those actions. Whether a device keeps the shade expanded must be checked on-device.

- [Android AudioTrack API](https://developer.android.com/reference/android/media/AudioTrack)
- [Android AudioDeviceInfo API](https://developer.android.com/reference/android/media/AudioDeviceInfo)
- [Android notifications and direct reply](https://developer.android.com/develop/ui/views/notifications/build-notification)

---

<sub>Made with ❤️ Hamid</sub>
