# Category Experience acceptance and evidence

Run the matrix on the exact commit used to build the candidate. Use synthetic SMS and label the test environment in every result. Keep this distinct from the [2.8.1 regression evidence](Regression-Baseline.md).

## Feature matrix

| Phase | Acceptance scenario | Required evidence |
| --- | --- | --- |
| 1. Inbox navigation | Select a category without scrolling sideways through all categories. Offer All and Unread as explicit Inbox scopes alongside category navigation. Tap an active scope again to scroll to the newest conversation. Return from a thread to the prior position. Keep Spam and Archived reachable independently. | Compose or emulator interaction, plus TalkBack and large text |
| 2. Picker and Explorer | Browse a five-level fixture, search for a leaf from the root, open and return from a branch, validate counts and use the same picker when moving conversations. | Host hierarchy fixture, Compose or emulator interaction, RTL and LTR review |
| 3. Hierarchy | Reject malformed taxonomy and preserve local fallback. Count a thread once when two assigned descendants share a parent. Rename a label and retain existing category rules. | Host provider, aggregation and legacy-compatibility cases |
| 4. Personalization | Change preset without discarding per-branch choices. Hide a category and confirm messages remain accessible via All. Pin, reorder, restart and verify settings. Reset one branch and retain others. | Host persistence, emulator restart and upgrade |
| 5. Filters | Combine category, unread and non-contact conditions. Clear each independently. Search within current view and across eligible messages. Show correct counts, including on a zero-result view and after multi-selection. | Host predicate and mixed-message fixtures plus emulator |
| 6. Smart Views | Create, preview, rename, customize, pin, reorder, duplicate and delete a saved filter. Receive another SMS and verify counts refresh. Restart and restore a configuration with missing older fields. | Host serialization and live-count fixtures, emulator and in-place upgrade |
| 7. Alerts | Verify inheritance, per-field overrides, overlapping categories and system channel controls. A Smart View match produces no additional alert. | Host policy resolver and notification intent tests, physical device checks |

## Regression checks

| ID | Scenario | Pass condition |
| --- | --- | --- |
| QB-01 | Select a new Inbox category, then tap the active shortcut. Scroll away, open a conversation and return. | The scope changes only when requested. A repeat tap goes to newest. Returning from chat restores the prior position and independent filters. |
| QB-09 | Switch All → Unread → a named category, then reselect each active scope while scrolled. | At most one Inbox scope is active. Repeating selection returns to the first visible conversation and retains the scope. |
| QB-10 | Rapidly change category, including a scope with zero results. Repeat with Android animations disabled. | The latest selection wins. Populated switches do not flash a loading placeholder. Empty states are reachable, and disabled animations are respected. |
| QB-11 | Seed a conversation with an older categorized SMS and a newer clean SMS. Open the older message’s category and receive a third SMS. | Category membership remains discoverable, and the Inbox row shows the latest eligible message without opening the thread. Check draft indicators and archived/spam separation. |
| QB-12 | Pin and repeatedly open a category, then browse and search the picker in RTL and LTR. | Each visible category has a clear label and navigable path. The root has no duplicated Recent group. |
| QB-13 | Start in Unread with a search query. Open Explorer through the sparkle button, enter a branch, then open a category with read and unread messages. | The selected category starts a fresh scope. Read and unread matches are visible. Existing Inbox search, contacts, archive and spam filters do not leak into it. A confirmed spam match and archived conversation are excluded. |
| QB-14 | From the category Inbox, open a chat and return. Use toolbar Back. Reopen the category and use Android Back. Reopen again and choose All messages. | Chat returns to the category Inbox. Each Back returns to the same Explorer parent. All messages opens the main Inbox with All selected. |
| QB-15 | Use Explorer to open Smart Views and return, then switch between normal category navigation and Spam. | A saved filter can still be opened. Category navigation changes no classification or rule. Spam remains separately reachable and a clean sibling remains visible in its eligible normal scope. |
| QB-02 | Send from the open chat with the keyboard visible, then during a later test read old history when an SMS arrives. | The sent bubble is above the composer and keyboard. An arrival preserves the old-history position. |
| QB-03 | Send two synthetic inbound messages while their conversation is open. | Both arrive in place once and need no navigation refresh. Repeat while the previous message is being marked read. |
| QB-04 | Delete from an expanded alert while another conversation's alert is visible. | Only the affected alert is updated or removed. No extra delete notification is posted. |
| QB-05 | Expand on a physical Samsung device and on another Android device. Exercise each available action. | Record actual action order and OEM truncation. Start Reply and verify Mark as read and Spam candidate eligibility. |
| QB-06 | Expand alerts from one named and one unnamed sender, then repeat with Android lock-screen content hidden. | The sender can be identified while unlocked, including in expanded view. Android privacy controls remain effective. |
| QB-07 | Reply to a multiline message and compare the sender's thread with another SMS application. | The outgoing fallback quotes the first line. In-app reply points to the original and behaves with RTL and LTR text. |
| QB-08 | Open Settings on light and dark themes and increase font scale. | Leading icons identify destinations consistently, with legible labels and sensible TalkBack focus. |

## Performance and visual evidence

Measure a cold index build separately from cached category switches, search, picker opening and count refresh after a single arrival. Reuse the same seeded dataset, device and release configuration for the baseline and the candidate. Include hundreds of categories with at least five levels, and enough mixed spam, active and archived conversations to exercise existing index constraints. Record dataset size, repeated timings, median and tail latency, and whether Android was actively rendering at the time. No comparison is available until both runs have completed on the same setup.

[The synthetic index test](../../app/src/test/java/com/example/CategoryConversationIndexTest.kt) exercises 1,000, 5,000, 30,000, 50,000 and 100,000 messages, with 500 or 1,000 category nodes, overlapping assignments and branches deeper than five levels. It records host measurements for index build, counter calculation, category switching and historical search. Device startup, memory, frame timing and recomposition measurements require a separate Android run.

A targeted host run with Gradle 9.9.3 and JDK 25 passed all eight hierarchy and conversation projection tests during implementation. The measurements below are from that run. They describe one developer-machine sample and exclude Android rendering.

| Synthetic messages | Nodes | Build (ms) | Counts (ms) | Median switch (ms) | Historical search (ms) |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 1,000 | 500 | 31 | 10 | <1 | 17 |
| 5,000 | 500 | 49 | 21 | 1 | 34 |
| 30,000 | 1,000 | 167 | 48 | 3 | 67 |
| 50,000 | 1,000 | 202 | 107 | 5 | 82 |
| 100,000 | 1,000 | 314 | 134 | 9 | 133 |

Capture equivalent baseline and candidate Inbox states, picker, deep Explorer branch, filter editor, Smart View, notification settings and empty state. Use synthetic identities and screenshots from the running app, including an RTL example. Label design illustrations separately from runtime captures.

## Verification record

| Check | Evidence on this review |
| --- | --- |
| Documentation validator | Passed. Checks maintained links, feature story and diagram pairs, and the repository footer. |
| Visual asset validator | Passed. This validates packaged asset references and resources. |
| Research-output source scan | Passed with [the source scanner](../../.github/scripts/check-research-export.py). APK inspection and emulator interaction need a built candidate. |
| Host fixtures | [Category tests](../../app/src/test/java/com/example/CategoryExperienceTest.kt) cover graph traversal, unique counts, invalid providers, filters and serialization. [Conversation projection tests](../../app/src/test/java/com/example/CategoryConversationIndexTest.kt) exercise scoped and cross-folder search, archived and spam rows, unread counts, synthetic intent and SIM metadata. [Reply tests](../../app/src/test/java/com/example/SmsReplyTest.kt) cover first-line and legacy excerpts. Fixture presence is source evidence. |
| Android build, Lint and emulator | [The rc.5 run](https://github.com/hamidtech/QuietBox-SMS-and-Contact-Orgnizer/actions/runs/47490023584) passed on head `2b7f448`. A new run on the final head is required for the follow-up regressions. |
| Performance, screenshots and device accessibility | Record results against a successfully built candidate. |

## Synthetic host measurements

The targeted Android Gradle build passed eight domain and projection tests on a JVM, including this fixture. Times are milliseconds for one run. Switching is the median across the synthetic selection sequence. Runtime UI and device performance require separate measurements.

| Messages | Nodes | Index build | Hierarchy counts | Switch median | Historical search |
| ---: | ---: | ---: | ---: | ---: | ---: |
| 1,000 | 500 | 31 | 10 | 0 | 17 |
| 5,000 | 500 | 49 | 21 | 1 | 34 |
| 30,000 | 1,000 | 167 | 48 | 3 | 67 |
| 50,000 | 1,000 | 202 | 107 | 5 | 82 |
| 100,000 | 1,000 | 314 | 134 | 9 | 133 |

The baseline Android build stopped when the Gradle daemon exited mid-compilation. A matched before/after baseline, device cold start, memory, frame time and recomposition measurements remain pending. The instrumentation suite covers deep RTL picker search, selection restoration, and Explorer pin and hide. The release smoke covers Inbox selection, research output exclusion, saving and reloading a view, chat delivery, and notification preview policy.

## Signed build and manual device pass

1. Run the host suite, release Lint, debug and release assembly, emulator SMS role smoke, visual asset validator and documentation validator on the candidate commit.
2. Use a signed baseline install with synthetic rules, categories, preferences, drafts and notification settings. Update in place with the candidate and compare stored behavior before and after restart. Record device and OS.
3. Check Inbox selection for any raw conversation-file output entry point. Verify the absence of application code, resources and executable paths for this research function before authorizing a candidate. Verify ordinary backup, contact export and Insights independently.
4. Check Android notification permission, settings channels, Do Not Disturb and lock-screen privacy. Record Samsung action order separately from emulator delivery and carrier behavior.
5. Check large text, TalkBack focus, RTL navigation, taps, keyboard insets and light and dark themes on a device. Retest a five-level category branch after configuration change.
6. Verify the signed artifact's application ID, version name and code, public certificate fingerprint and SHA-256. Record the Actions and artifact URLs. Keep release status experimental without changing the stable Latest release.

The feature is complete when all seven phases, regressions and compatibility checks have evidence, the independent draft pull request is reviewable, and the signed candidate has passed the release gates. Physical device, carrier, screenshots and performance results remain pending until run on the candidate.

---

<sub>Made with ❤️ Hamid</sub>
