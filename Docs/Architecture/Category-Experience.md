# Category Experience architecture

The category experience keeps sender classification, inbox navigation, saved views and alert delivery independent. A display change can reorder or collapse categories while existing messages, classification rules and notification settings retain their identities. The [category user story](../UserStories/categories.md) covers behavior, and the [test matrix](../QA/Category-Experience.md) tracks verification.

## Data ownership

| Data | Owner and lifecycle |
| --- | --- |
| SMS bodies, addresses and timestamps | Android SMS Provider supplies the records. The conversation index projects eligible messages without duplicating their bodies for categorization. |
| Existing rules and custom categories | Existing rule and category persistence owns creation, edits and mapping by category ID. Historical assignments remain readable after taxonomy display names change. |
| Taxonomy | A validated hierarchy supplies stable IDs, root and child relationships, display names and metadata. Legacy category IDs provide the local fallback. |
| Display preferences | Store separately from classification. The preset establishes defaults, while branch choices, hidden IDs and ordered shortcuts personalize navigation. |
| Filters and Smart Views | One current filter definition controls inbox projection. A saved definition can be referenced by a user-named Smart View with a stable ID, ordering and presentation metadata. |
| Notifications | App policies resolve optional overrides, then deliver a single logical alert through Android's existing channel and permission rules. |

```mermaid
flowchart TD
    Legacy["Bundled and local categories"] --> Adapter["Validated taxonomy adapter"]
    Future["Future Rule Intelligence provider"] --> Adapter
    Adapter --> Hierarchy["Category hierarchy"]
    Hierarchy --> Navigation["Picker and Explorer"]
    Hierarchy --> Filter["Compiled Inbox filter"]
    Hierarchy --> Alert["Notification policy"]
    Preferences["Display preferences"] --> Navigation
    Saved["Smart View definition"] --> Filter
    Index["Conversation index"] --> Filter
```

An example synthetic hierarchy can contain Financial → Banking → Retail → Example Bank → Account alerts. The exact depth is supplied by data. One conversation can match several descendants, so the parent count uses unique conversation IDs. Unread message counts use unique message IDs where that count is exposed. A disabled or hidden item needs predictable navigation and recovery behavior even when an existing saved filter still references it.

## Filters and view lifecycle

Filter dimensions use AND across independent constraints. A category accepts any of its selected descendant IDs when descendant inclusion is enabled. Compile the subtree membership once per filter and hierarchy snapshot, then test eligible rows against it. Search uses the selected scope and the app's current SMS and contact-search index. Selected, hidden and deleted filters each require distinct feedback. Appending a filter chip should preserve the existing constraints.

Current View search uses the selected category's candidate conversations and searches their historical SMS in the appropriate Inbox or Spam compartment. A non-empty All Messages search also looks in Archive and Spam, keeps independent filters, and emits a single row per conversation. Date, SIM and intent constraints apply to the same eligible SMS. A verified intent requires a supported provider result. Incoming SIM identity is read from the Android Inbox sync cursor and outgoing identity from the existing provider metadata. The app does not persist an extra copy of the subscription IDs. Messages without a valid subscription ID cannot match a specific SIM.

Counts roll up a matched message across its category paths once per ancestor and count each conversation once per ancestor. The index makes one pass per requested archive scope instead of scanning messages once for every visible category. The SMS and classification inputs still rebuild the index on source changes. Category selection and search reuse the current index, and superseded UI requests are canceled. A missing saved category produces an empty view until the category becomes available again or the filter is edited.

A Smart View saves a query definition, name, icon and color with ordering and timestamps. Live counts follow the current index and reflect incoming SMS. Duplicating creates a fresh ID. Removing a Smart View removes its saved definition. Legacy configuration restore must work when newer fields are absent, and an unavailable category requires an explicit fallback.

## Android notification policy

Notification settings operate per field. Each field resolves from conversation, sender, validated intent, most specific category or organization, ancestor, then global default. Where categories at the same depth disagree, the resolver uses the more restrictive value and the lowest explicit importance. Legacy category mute remains effective. Intent-level resolution requires a valid future classification result. The integration test matrix covers overlap, field inheritance and one alert per incoming SMS. Smart Views are query projections and do not participate in notification routing.

Android retains control of notification permissions, Do Not Disturb, lock-screen visibility and user-adjusted channel sound, vibration and importance. Use existing channels where possible. Expanded action order and layout can differ by OEM.

## Future Rule Intelligence contract

The future provider supplies a versioned snapshot and classification results keyed by stable IDs. Files used to produce a snapshot are an adapter detail. The UI reads the approved snapshot and its availability through the presentation contract.

| Contract element | Validation and fallback expectation |
| --- | --- |
| Snapshot version and ruleset version | Accept supported schema versions; retain bundled and local categories when the incoming schema is unsupported. |
| Taxonomy nodes and relationships | Reject duplicate or blank IDs, cycles and orphaned references. Preserve existing custom IDs. Resolve names through available locale data and then the default label. |
| Result metadata | Organization identity, sender classification, category assignments, intent and confidence belong to classification results. Preserve only available, valid references. |
| Unavailable classification | Continue opening All and eligible local categories. Intent-dependent controls need an availability state. Missing intent or low confidence alone does not suppress alerts. |
| Data update | Validate before making the snapshot visible. Existing rules, assignments, display preferences and saved views keep their IDs until a documented migration maps them. |

The research effort owns taxonomy content, sender and organization registries, gateway and intent rules, and model development. Fixtures for the category experience use fictional categories and messages.

## Implementation references

- [Hierarchy and counts](../../app/src/main/java/com/example/domain/CategoryHierarchy.kt) and [versioned provider](../../app/src/main/java/com/example/domain/CategoryTaxonomy.kt)
- [Filter and view models](../../app/src/main/java/com/example/domain/CategoryExperience.kt) and [conversation index](../../app/src/main/java/com/example/ui/ConversationIndex.kt)
- [Category navigation state](../../app/src/main/java/com/example/data/local/CategoryNavigationState.kt) and [preference persistence](../../app/src/main/java/com/example/data/local/UserPreferencesRepository.kt)
- [Policy resolution](../../app/src/main/java/com/example/domain/CategoryNotificationPolicies.kt) and [Android delivery](../../app/src/main/java/com/example/util/LocalNotificationHelper.kt)

## Migration verification

The category experience adds optional settings and backup fields without changing the Room schema. Use a fixture from an existing installation containing custom categories, category rules, organization state and notification settings. After in-place update, compare those records before adding new preferences and views. Verify that a rejected provider snapshot leaves the previous local state readable. Record APK upgrade evidence separately from schema and host tests. [Upgrade procedure](../QA/Upgrade-Migration-Tests.md)

---

<sub>Made with ❤️ Hamid</sub>
