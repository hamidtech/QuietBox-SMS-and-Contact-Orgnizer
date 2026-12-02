# Product principles

1. Make the daily text-message journey simple. Organizing and diagnosing messages should be accessible from the conversation list without burying core messaging.
2. Keep SMS, draft text, contact data, rules and model feedback on the device. Exports, link insertion, catalog refresh and app update checks each have a distinct user-facing entry point. APK downloads are initiated on GitHub Releases.
3. Treat suspicion as a review signal. A prefix, sender type or text pattern is weak evidence of identity and cannot establish fraud. Apply user-confirmed policy and preserve a way to recover.
4. Show precise consequences. Distinguish latest message from whole thread, application Trash from quick notification Undo, Sent from Delivered, and a draft's name from its actual destination.
5. Explain Android constraints at the point of need. QuietBox respects role, permissions, notification channel controls, DND and the system scheduler.
6. Verify the app where it actually runs. Synthetic inputs support repeatable tests. Physical-device and carrier checks remain separate evidence.
7. Preserve usability across Persian and English direction, font scaling, dark mode, accessibility controls and reduced motion.

See [feature decisions](Feature-Decisions.md) for the application of these principles.

---

<sub>Made with ❤️ Hamid</sub>
