package com.example.data.local

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import com.example.data.sms.DeviceSms
import com.example.data.updates.FilterCatalog
import com.example.domain.ConversationOrganization
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.domain.SmsCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

@Serializable
data class BackupRule(
    val name: String, val target: RuleTarget, val pattern: String, val action: RuleAction,
    val enabled: Boolean, val regex: Boolean
) {
    fun toEntity() = FilterRuleEntity(name = name, target = target.name, pattern = pattern,
        action = action.name, isEnabled = enabled, isRegex = regex)
}

@Serializable
data class QuietBoxBackup(
    val version: Int,
    val settings: FocusAndPrivacyPrefs,
    val categories: List<SmsCategory>,
    val rules: List<BackupRule>,
    val organization: ConversationOrganization,
    val starredMessageKeys: Set<String> = emptySet(),
    val catalog: FilterCatalog? = null,
    val categoryNavigation: CategoryNavigationState? = null
)

class LocalBackup(private val context: Context) {
    private val prefs = UserPreferencesRepository(context)
    private val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    suspend fun create(): File = withContext(Dispatchers.IO) {
        val organization = prefs.organization.first()
        val keys = if (organization.starred.isEmpty()) emptySet() else readMessageKeys { it in organization.starred }.values.toSet()
        val config = prefs.prefsFlow.first().copy(
            focusEndTimeMillis = 0, focusStartedAtMillis = 0, focusBlockedCounter = 0, focusLabel = "Deep Work"
        )
        val backup = QuietBoxBackup(
            version = 1,
            settings = config,
            categories = prefs.categoriesFlow.first(),
            rules = dao.getAllFilterRulesOnce().mapNotNull { rule ->
                val target = RuleTarget.entries.firstOrNull { it.name == rule.target } ?: return@mapNotNull null
                val action = RuleAction.entries.firstOrNull { it.name == rule.action } ?: return@mapNotNull null
                if (rule.platformScope != null || target == RuleTarget.PLATFORM) return@mapNotNull null
                BackupRule(rule.name, target, rule.pattern, action, rule.isEnabled, rule.isRegex)
            },
            organization = organization.copy(starred = emptySet()),
            starredMessageKeys = keys,
            catalog = prefs.filterCatalog.first(),
            categoryNavigation = prefs.categoryNavigation.first()
        )
        val directory = File(context.cacheDir, "backups").apply { mkdirs() }
        File.createTempFile("QuietBox-backup-", ".json", directory).apply {
            writeText(json.encodeToString(backup))
        }
    }

    suspend fun read(uri: Uri): QuietBoxBackup = withContext(Dispatchers.IO) {
        require(uri.scheme == "content") { "Choose a backup file from Android Files." }
        val bytes = ByteArrayOutputStream()
        checkNotNull(context.contentResolver.openInputStream(uri)) { "Could not open this backup." }.use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(bytes.size() + count <= 2_000_000) { "This backup is too large." }
                bytes.write(buffer, 0, count)
            }
        }
        json.decodeFromString<QuietBoxBackup>(bytes.toString("UTF-8")).also { backup ->
            require(backup.version == 1) { "This backup version is unsupported." }
            require(backup.rules.size <= 2_000 && backup.categories.size <= 100)
            require(backup.rules.all { it.name.isNotBlank() && it.name.length <= 200 &&
                it.pattern.isNotBlank() && it.pattern.length <= 2_000 && it.target != RuleTarget.PLATFORM })
            require(backup.categories.map { it.id }.distinct().size == backup.categories.size)
            require(backup.categories.all { it.id.matches(Regex("[a-zA-Z0-9_-]{1,100}")) && it.id != "spam" &&
                it.name.isNotBlank() && it.name.length <= 100 &&
                (it.senders + it.keywords).all { value -> value.isNotBlank() && value.length <= 500 } })
            require(backup.settings.workStartHour in 0..23 && backup.settings.workEndHour in 0..23)
            require(backup.starredMessageKeys.all { it.matches(Regex("[0-9a-f]{64}")) })
            backup.catalog?.validate()
            backup.categoryNavigation?.let { navigation ->
                require(navigation.smartViews.size <= 200)
                require(navigation.smartViews.map { it.id }.distinct().size == navigation.smartViews.size)
                require(navigation.smartViews.all { it.schemaVersion == 1 && it.id.isNotBlank() &&
                    it.name.isNotBlank() && it.name.length <= 60 && it.filterDefinition.query.length <= 2000 })
            }
        }
    }

    suspend fun restore(backup: QuietBoxBackup): Int = withContext(Dispatchers.IO) {
        val stars = if (backup.starredMessageKeys.isEmpty()) emptySet()
        else readMessageKeys { true }.filterValues { it in backup.starredMessageKeys }.keys
        val local = prefs.organization.first()
        val organization = backup.organization.copy(starred = local.starred + stars)
        // Rule import is idempotent and preserves rules not present in the backup.
        dao.mergeBackupRules(backup.rules.map(BackupRule::toEntity))
        prefs.restoreBackup(backup.settings, backup.categories, organization, backup.catalog, backup.categoryNavigation)
        stars.size
    }

    private fun readMessageKeys(include: (Long) -> Boolean): Map<Long, String> {
        if (!DeviceSms.canRead(context)) return emptyMap()
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.BODY)
        val digest = MessageDigest.getInstance("SHA-256")
        return try {
            context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, null)?.use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        if (!include(id)) continue
                        val address = com.example.data.sms.DeviceSms.numberKey(cursor.getString(1).orEmpty())
                        val key = "$address\u0000${cursor.getLong(2)}\u0000${cursor.getString(3).orEmpty()}"
                        put(id, digest.digest(key.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) })
                    }
                }
            }.orEmpty()
        } catch (_: SecurityException) {
            emptyMap()
        }
    }
}
