# QuietBox QA strategy

Use host tests for deterministic logic, emulator tests for user journeys, and physical Android devices for OEM UI and telecom behavior. Use synthetic data. Record the exact commit, APK, environment, results and evidence. Unexecuted cases remain Not run.

Earlier smoke tests entered Cleanup and Filters but did not type a complete query across asynchronous filtering or focus the bottom-sheet input with IME shown. A fresh install cannot detect a pin lost in an in-place update. Inspecting notification actions in dumpsys does not exercise the actual shade, expanded header or AOD. The [release gate](Release-Checklist.md) requires separate evidence for those surfaces.

---

<sub>Made with ❤️ Hamid</sub>
