# Android agent skills — QuietBox

Installed for project development in the proposed `development/quietbox-3.2.0` branch on 2026-12-26; [issue #107](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/issues/107). Source: [Awesome Android AI Agent Skills](https://github.com/vennamprasad/Awesome-Android-AI-Agent-Skills) at [pinned revision 86c8fd3](https://github.com/vennamprasad/Awesome-Android-AI-Agent-Skills/commit/86c8fd3cd4abee1dc2a5f6367271839f23789234). The upstream catalog lists 82 skills; this project selects 31. The [MIT license](../../.agents/skills/LICENSE-Awesome-Android-AI-Agent-Skills) is retained. Only SKILL.md reference documents are vendored, not upstream scripts, packages, dependencies or an installer. Local links to uninstalled skills are redirected to the pinned upstream revision; selected skill content and front matter are otherwise unmodified. Treat third-party guidance as advisory and inspect linked material before use; never blindly run commands or add packages from examples.

## Activation

For every issue, use the repository AGENTS.md and existing QuietBox workflow first. Read only the matching skill files before planning or changing the relevant code. Record the names actually used in the implementation PR and the test evidence. Installed does not mean used. Agents that discover .agents/skills automatically can select the same files; others use the explicit links here. No global installation or account-wide skill registration is implied.

### Performance and diagnosis (first for #95)

- [android-performance-audit](../../.agents/skills/android-performance-audit/SKILL.md) — Use when profiling Android apps, debugging memory leaks, optimizing Compose UI, or improving app startup time.
- [android-macrobenchmark](../../.agents/skills/android-macrobenchmark/SKILL.md) — Use when evaluating App Startup Time, frame timing, and writing Baseline Profiles.
- [android-coroutines-expert](../../.agents/skills/android-coroutines-expert/SKILL.md) — Use when enforcing safe concurrency, correct Dispatcher usage, and proper Channel vs StateFlow patterns in ViewModels.
- [android-room-datastore](../../.agents/skills/android-room-datastore/SKILL.md) — Use when implementing local persistence in Android with Room databases (entities, DAOs, migrations, Flow queries) or DataStore (Preferences and Proto) for settings and small structured data.
- [android-offline-first](../../.agents/skills/android-offline-first/SKILL.md) — Use when implementing local data persistence, offline synchronization, or background data fetching for Android.
- [android-debugging-expert](../../.agents/skills/android-debugging-expert/SKILL.md) — Use when diagnosing an Android crash, ANR, lifecycle bug, or coroutine or Flow failure, where the fix must start from logcat, stack traces, and a reproduction rather than trial-and-error code changes.

### Native UI, brand and accessibility (#86, #87, #89, #96, B01–B04)

- [android-jetpack-compose](../../.agents/skills/android-jetpack-compose/SKILL.md) — Use when creating, refactoring, or optimizing Android UI components using Jetpack Compose.
- [android-compose-design-system](../../.agents/skills/android-compose-design-system/SKILL.md) — Use when auditing or refactoring Jetpack Compose screens to replace hardcoded colors, dp and sp values, shapes, fonts, and strings with centralized design-system tokens and reusable components.
- [android-design-system-m3](../../.agents/skills/android-design-system-m3/SKILL.md) — Use when creating Material 3 design systems, custom themes, or dynamic color implementations in Android apps with Jetpack Compose.
- [android-motion-animations](../../.agents/skills/android-motion-animations/SKILL.md) — Use when creating advanced Compose animations, shared element transitions, or physics-based motions for Android.
- [android-adaptive-layouts](../../.agents/skills/android-adaptive-layouts/SKILL.md) — Use when supporting tablets, foldables, and different screen sizes in Android apps with Jetpack Compose.
- [android-localization-per-app-language](../../.agents/skills/android-localization-per-app-language/SKILL.md) — Use when adding translations to an Android app, including string resources, plurals, RTL layouts, per-app language selection with AppCompatDelegate, and the locale config for Android 13 and later.
- [android-accessibility](../../.agents/skills/android-accessibility/SKILL.md) — Use when improving app accessibility, ensuring WCAG compliance, or fixing TalkBack navigation for Android.

### SMS lifecycle and privacy (#75, #81, #82, #85, #98)

- [android-notifications](../../.agents/skills/android-notifications/SKILL.md) — Use when posting notifications in Android apps: notification channels, the POST_NOTIFICATIONS runtime permission on Android 13+, PendingIntent mutability, notification styles, and full-screen intent restrictions.
- [android-background-execution](../../.agents/skills/android-background-execution/SKILL.md) — Use when implementing background work in Android apps (API 30+), including WorkManager tasks, foreground services, and exact alarms, while respecting Doze mode and background execution limits.
- [android-process-lifecycle](../../.agents/skills/android-process-lifecycle/SKILL.md) — Use when state must survive activity recreation or process death, when choosing between ViewModel, SavedStateHandle, rememberSaveable, and persistent storage, or when testing how the app restores after the system kills it in the background.
- [android-api-compatibility](../../.agents/skills/android-api-compatibility/SKILL.md) — Use when code calls Android APIs newer than the app's minSdk, when raising minSdk or targetSdk, or when fixing NewApi and ObsoleteSdkInt lint issues by guarding calls or choosing AndroidX and desugared alternatives.
- [android-privacy-compliance](../../.agents/skills/android-privacy-compliance/SKILL.md) — Use when auditing or implementing privacy and data protection in an Android app: sensitive data storage, permission scope, logging of personal data, backup and export exposure, data leakage, and alignment of the Play Data safety form with the app's actual behavior.
- [android-security-hardened](../../.agents/skills/android-security-hardened/SKILL.md) — Use when securing Android applications, implementing Biometric auth, or encrypting sensitive data locally.

### Implementation and verification (all issues, including #21, #91, #94)

- [agent-codebase-navigation](../../.agents/skills/agent-codebase-navigation/SKILL.md) — Use when an agent must find the files relevant to a change and trace how a symbol, route, or data flow connects across modules, including its definitions, callers, dependencies, and tests.
- [agent-regression-analysis](../../.agents/skills/agent-regression-analysis/SKILL.md) — Use when an agent must identify what a code change could break, by finding its callers, public API changes, shared state, and the tests that cover the affected behavior, either before or after the change.
- [agent-verification-gates](../../.agents/skills/agent-verification-gates/SKILL.md) — Use when an agent is about to report a change as complete, fixed, or passing, so that the claim is backed by named checks that were actually run and whose results are reported as they came out.
- [android-feature-implementation](../../.agents/skills/android-feature-implementation/SKILL.md) — Use when implementing a new Android feature end to end in an existing project: clarifying requirements, identifying affected modules, planning, implementing UI, domain, and data layers, adding tests, and verifying the build.
- [android-code-review-expert](../../.agents/skills/android-code-review-expert/SKILL.md) — Use when performing a code review for Android pull requests, focusing on architecture, memory safety, and UI excellence.
- [android-test-strategy](../../.agents/skills/android-test-strategy/SKILL.md) — Use when deciding which layer of an Android app should test a behavior, which test tool fits each layer, how much coverage to aim for, and how to keep the suite fast and reliable enough to run on every pull request.
- [android-compose-ui-testing](../../.agents/skills/android-compose-ui-testing/SKILL.md) — Use when writing or fixing Jetpack Compose UI tests with ComposeTestRule, including finders, semantics, test tags, synchronization, and Hilt-enabled instrumented tests.
- [android-unit-testing](../../.agents/skills/android-unit-testing/SKILL.md) — Use when writing or fixing unit tests, mocking objects, or testing reactive flows in Android.
- [android-screenshot-testing](../../.agents/skills/android-screenshot-testing/SKILL.md) — Use when implementing visual regression tests, verifying UI layouts, or using Paparazzi/Roborazzi for Android.
- [android-build-verification](../../.agents/skills/android-build-verification/SKILL.md) — Use when you change any file in an Android project and need to confirm it still compiles. MANDATORY after every change: run an assembledDebug build to catch compilation or schema errors.
- [android-gradle-expert](../../.agents/skills/android-gradle-expert/SKILL.md) — Use when configuring Gradle builds, managing dependencies, or modularizing Android applications.
- [android-ci-cd-expert](../../.agents/skills/android-ci-cd-expert/SKILL.md) — Use when setting up continuous integration/deployment (GitHub Actions), Gradle Play Publisher, Fastlane, or R8 Proguard rules for Release builds.

## QuietBox-specific constraints

- Preserve application ID, permanent signing lineage, existing app data and the separate merge/publication approval gates. Existing Gradle catalog, architecture and CI are authoritative. Examples do not authorize migrating to Hilt, changing SDK/dependency versions, adding LeakCanary or other dependencies, or publishing to Play. Add a dependency only if evidence justifies it and scope is approved.
- Keep a single existing Material theme and QuietBox design tokens; AET is a read-only preview tool. No modifications to AET. Do not duplicate a theme or introduce generic styling.
- Local SMS, contact data, OTP, PIN, recovery codes and signing secrets must never enter logs, CI artifacts, external services or documents. Use synthetic data and existing local safety mechanisms. Do not add telemetry, cloud sync, root/emulator blocking, network pinning or Play Integrity as a side effect of a generic skill. Preserve owner-approved encrypted local backup and supported emulator tests. Do not disable privacy checks to obtain a passing test.
- Verify official Android API behavior and compatibility at the time of implementation; examples are not authoritative documentation. Existing unit, Robolectric, API 24/36 emulator checks, release smoke and exact-commit signing remain the baseline. Device and carrier checks are separate. No auto-closing issues; the owner decides after acceptance.
- Use the build and verification skills for actual application changes. This tooling-only change requires repository documentation/skill validation; no app runtime fix is claimed. If CI classifies .agents paths as unknown, allow it to run the normal checks; do not bypass checks or modify the classifier here.

## Inbox performance protocol (#95)

Start with traces and a reproducible release-like baseline, before rewriting code. Compare cold launch, warm launch/return, and chat-to-Inbox navigation separately. Measure time to first meaningful visible conversation rows and first responsive gesture, median and p95 of repeated runs, and frame timing. Use identical fixture/device, history size, permissions, build mode, and relevant conditions. Isolate provider reads, contacts, Room/Flow invalidations, ConversationIndex building, badge/category counts, Compose recomposition and rendering. Prefer bounded reads, cached or incrementally updated indexes and cancellation only where measurements justify changes; do not hide stale state or remove correctness checks. Record no SMS content or real identities. Macrobenchmark is an acceptance technique, not proof of improvement by itself. Compare before/after on the same physical device when available; record emulator results separately.

## Floating menu design (#86 / B03)

Header tap opens a horizontal floating anchored popup with Copy, Category and Spam, floating over chat without expanding the header or moving content. Long-press preserves the existing multi-number chooser and exact number actions, but uses curved shapes, existing tonal surface/elevation, typography, icon and spacing tokens. Support outside tap, Back, viewport fitting, large font, RTL/LTR, dark/light, focus and TalkBack. Preview through AET without changing the AET repository. Verify the two gestures and exact-number actions separately.

## 3.2.0-alpha.1 implementation evidence

| Skill family | Applied work | Assessment |
| --- | --- | --- |
| Compose design system, M3, adaptive layout, accessibility | Shared focusable anchored popup, existing tonal surface and shapes, directional clamping, labeled actions and 48 dp targets. | Useful for keeping B03 coherent; actual RTL, large font and TalkBack checks remain pending. |
| Notification, privacy, security | OTP preview respects app lock and explicit hiding; older serialized policies lacking the field remain protected. Ordinary Trash and widget favorite picker exclude Moved. | High value for avoiding privacy regression; synthetic tests and device checks still required. |
| Coroutines, Room, Compose performance, performance audit, Macrobenchmark | Distinct inputs, off-main filtering, read-only Room sender summary, latest outgoing per sender, staged default Inbox rendering, bounded visible rows, compatible local classification reuse, first-row trace and ReportDrawnWhen for full-index readiness. | Useful for separating display latency from full-history readiness and reducing redundant work. The sender projection still scans eligible data and the provider cursor; no measured startup or frame-time gain is claimed. No baseline profile or separate benchmark module added without a device baseline. |
| Regression analysis, unit testing, verification gates, build/CI | Added exact/partial/body ranking, unchanged reply transport, warm-index parity, and OTP notification regression tests; existing CI is the required build gate. | Useful acceptance discipline; distinguish local static validation from actual CI and device results. |

The 31 pinned references are selectively applied, not automatically activated for every task. Android guidance: [startup timing](https://developer.android.com/topic/performance/vitals/launch-time), [Macrobenchmark](https://developer.android.com/topic/performance/benchmarking/macrobenchmark-overview), and [Compose performance best practices](https://developer.android.com/develop/ui/compose/performance/bestpractices). These are methodology references, not measured QuietBox results.

## Updating the skill pack

Review changes to a new upstream commit, check the MIT notice and every selected document, keep the whitelist and link pinning, then update via a reviewed PR. Never use an unpinned bulk installer or automatically activate irrelevant skills. Keep the project's own instructions and upstream references distinct.

---

<sub>Made with ❤️ Hamid</sub>
