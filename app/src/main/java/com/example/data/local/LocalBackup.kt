package com.example.data.local

import android.content.Context
import android.content.ContentValues
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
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
    val categoryNavigation: CategoryNavigationState? = null,
    val notificationPolicies: com.example.domain.CategoryNotificationPolicies? = null,
    val sms: List<BackupSms>? = null
)

@Serializable
data class BackupSms(val address: String, val body: String, val date: Long,
    val type: Int, val read: Boolean, val seen: Boolean, val sentAt: Long) {
    // Exact provider content plus type: no fuzzy dedupe by display name or prefix.
    fun identity() = SmsIdentity(address, body, date, type)
    val restorable: Boolean get() = type in setOf(Telephony.Sms.MESSAGE_TYPE_INBOX,
        Telephony.Sms.MESSAGE_TYPE_SENT, Telephony.Sms.MESSAGE_TYPE_FAILED)
}

data class SmsIdentity(val address: String, val body: String, val date: Long, val type: Int)
data class BackupRestoreResult(val inserted: Int, val matched: Int, val archiveOnly: Int, val stars: Int)

class LocalBackup(private val context: Context) {
    private val prefs = UserPreferencesRepository(context)
    private val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }

    companion object {
        private const val MAX_BYTES = 32_000_000
        private const val MAX_ROWS = 100_000
        private val restoreLock = Mutex()
    }

    suspend fun create(includeSms: Boolean = false, password: CharArray? = null): File = withContext(Dispatchers.IO) {
        val organization = prefs.organization.first()
        val keys = if (organization.starred.isEmpty()) emptySet() else readMessageKeys { it in organization.starred }.values.toSet()
        val config = prefs.prefsFlow.first().copy(
            focusEndTimeMillis = 0, focusStartedAtMillis = 0, focusBlockedCounter = 0, focusLabel = "Deep Work"
        )
        val backup = QuietBoxBackup(
            version = 2,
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
            categoryNavigation = prefs.categoryNavigation.first(),
            notificationPolicies = prefs.notificationPolicies.first(),
            sms = if (includeSms) captureSms() else null
        )
        val plain = json.encodeToString(backup).toByteArray(Charsets.UTF_8)
        try {
            require(plain.size <= MAX_BYTES) { "This backup exceeds the current 32 MB limit." }
            val encoded = if (password == null) plain else BackupCipher.seal(plain, password)
            val directory = File(context.cacheDir, "backups").apply { mkdirs() }
            val file = File.createTempFile("QuietBox-backup-", if (password == null) ".json" else ".qbe", directory)
            try { file.writeBytes(encoded); file } catch (error: Exception) { file.delete(); throw error }
        } finally { plain.fill(0); password?.fill('\u0000') }
    }

    suspend fun read(uri: Uri, password: CharArray? = null): QuietBoxBackup = withContext(Dispatchers.IO) {
        require(uri.scheme == "content") { "Choose a backup file from Android Files." }
        val bytes = ByteArrayOutputStream()
        checkNotNull(context.contentResolver.openInputStream(uri)) { "Could not open this backup." }.use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                require(bytes.size() + count <= MAX_BYTES + 128) { "This backup is too large." }
                bytes.write(buffer, 0, count)
            }
        }
        val encoded = bytes.toByteArray()
        val plain = try {
            if (BackupCipher.encrypted(encoded)) BackupCipher.open(encoded,
                requireNotNull(password) { "Enter the encrypted backup password." }) else encoded
        } finally { password?.fill('\u0000') }
        val decoded = try { json.decodeFromString<QuietBoxBackup>(plain.toString(Charsets.UTF_8)) }
        finally { plain.fill(0); if (plain !== encoded) encoded.fill(0) }
        decoded.also { backup ->
            require(backup.version in 1..2) { "This backup version is unsupported." }
            require(backup.sms == null || backup.version == 2)
            backup.sms?.let { rows ->
                require(rows.size <= MAX_ROWS && rows.all {
                    it.address.length <= 512 && it.body.length <= 100_000 && it.date >= 0 &&
                        it.sentAt >= 0 && it.type in 1..6
                }) { "Invalid SMS archive." }
            }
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
                require(navigation.smartViews.map { it.id }.distinct().size == navigation.smartViews.size)
                require(navigation.smartViews.all { it.schemaVersion == 1 && it.id.isNotBlank() &&
                    it.name.isNotBlank() && it.name.length <= 60 && it.filterDefinition.query.length <= 2000 })
            }
        }
    }

    suspend fun restore(backup: QuietBoxBackup): Int = restoreDetailed(backup).stars

    suspend fun restoreDetailed(backup: QuietBoxBackup): BackupRestoreResult = withContext(Dispatchers.IO) {
        restoreLock.withLock {
        val messages = backup.sms
        val report = if (messages == null) Triple(0, 0, 0) else restoreSms(messages)
        val stars = if (backup.starredMessageKeys.isEmpty()) emptySet()
        else readMessageKeys { true }.filterValues { it in backup.starredMessageKeys }.keys
        val local = prefs.organization.first()
        val organization = backup.organization.copy(starred = local.starred + stars,
            simPreferences = backup.organization.simPreferences.mapValues { (_, preference) ->
                // Subscription IDs are device-local. Require a new explicit choice after restore.
                if (preference.mode == com.example.domain.SimMode.FIXED)
                    com.example.domain.SimPreference(com.example.domain.SimMode.ASK) else preference
            })
        // Rule import is idempotent and preserves rules not present in the backup.
        dao.mergeBackupRules(backup.rules.map(BackupRule::toEntity))
        prefs.restoreBackup(backup.settings, backup.categories, organization, backup.catalog,
            backup.categoryNavigation, backup.notificationPolicies)
        BackupRestoreResult(report.first, report.second, report.third, stars.size)
        }
    }

    private suspend fun captureSms(): List<BackupSms> {
        check(DeviceSms.canRead(context)) { "Set QuietBox as the default SMS app and grant SMS access." }
        val sms = Telephony.Sms.CONTENT_URI
        val columns = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE,
            Telephony.Sms.TYPE, Telephony.Sms.READ, Telephony.Sms.SEEN, Telephony.Sms.DATE_SENT)
        val rows = mutableListOf<BackupSms>()
        var textUnits = 0L
        checkNotNull(context.contentResolver.query(sms, columns, null, null, null)) {
            "Could not read SMS history."
        }.use { cursor ->
            while (cursor.moveToNext()) {
                currentCoroutineContext().ensureActive()
                val row = BackupSms(cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(),
                    cursor.getLong(2), cursor.getInt(3), cursor.getInt(4) != 0, cursor.getInt(5) != 0,
                    cursor.getLong(6).coerceAtLeast(0))
                textUnits += row.address.length + row.body.length
                require(rows.size < MAX_ROWS && textUnits <= 12_000_000) { "SMS archive exceeds the current size limit." }
                rows.add(row)
            }
        }
        return rows
    }

    private suspend fun restoreSms(rows: List<BackupSms>): Triple<Int, Int, Int> {
        check(DeviceSms.canRead(context)) { "Set QuietBox as default SMS app before restoring messages." }
        // Preserve duplicate multiplicity instead of collapsing identical rows to one.
        val existing = captureSms().filter { it.restorable }.groupingBy { it.identity() }.eachCount().toMutableMap()
        var inserted = 0
        var matched = 0
        var archiveOnly = 0
        for (row in rows) {
            currentCoroutineContext().ensureActive()
            if (!row.restorable) { archiveOnly++; continue }
            val key = row.identity()
            val count = existing[key] ?: 0
            if (count > 0) { existing[key] = count - 1; matched++; continue }
            check(DeviceSms.canRead(context)) { "SMS access changed. Restore interrupted; retry to reconcile." }
            val target = when (row.type) {
                Telephony.Sms.MESSAGE_TYPE_INBOX -> Telephony.Sms.Inbox.CONTENT_URI
                Telephony.Sms.MESSAGE_TYPE_SENT -> Telephony.Sms.Sent.CONTENT_URI
                else -> Telephony.Sms.CONTENT_URI
            }
            // Never create OUTBOX/QUEUED rows or call SmsManager from restore.
            checkNotNull(context.contentResolver.insert(target, ContentValues().apply {
                put(Telephony.Sms.ADDRESS, row.address)
                put(Telephony.Sms.BODY, row.body)
                put(Telephony.Sms.DATE, row.date)
                put(Telephony.Sms.DATE_SENT, row.sentAt)
                put(Telephony.Sms.TYPE, row.type)
                put(Telephony.Sms.READ, if (row.read) 1 else 0)
                put(Telephony.Sms.SEEN, if (row.seen) 1 else 0)
                put(Telephony.Sms.STATUS, Telephony.Sms.STATUS_NONE)
            })) { "Restore stopped after $inserted insertions. Retry the same backup to reconcile." }
            inserted++
        }
        return Triple(inserted, matched, archiveOnly)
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
