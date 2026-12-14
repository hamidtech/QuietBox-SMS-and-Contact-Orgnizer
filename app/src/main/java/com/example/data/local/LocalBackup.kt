package com.example.data.local

import android.content.Context
import android.content.ContentValues
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.currentCoroutineContext
import android.net.Uri
import android.provider.Telephony
import com.example.data.privacy.MovedContact
import com.example.data.privacy.MovedConversations
import com.example.data.privacy.numberKeys
import com.example.data.sms.DeviceSms
import com.example.data.sms.ScheduledSms
import com.example.data.sms.ScheduledSmsStatus
import com.example.data.sms.SmsSchedule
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
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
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
    val sms: List<BackupSms>? = null,
    val drafts: BackupDrafts? = null,
    val schedules: List<ScheduledSms>? = null,
    val checksum: String? = null,
    val messageCategoryKeys: Map<String, String> = emptyMap(),
    @OptIn(kotlinx.serialization.ExperimentalSerializationApi::class)
    @kotlinx.serialization.EncodeDefault(kotlinx.serialization.EncodeDefault.Mode.NEVER)
    val movedContacts: List<MovedContact>? = null
)

@Serializable
data class BackupDrafts(val messages: Map<String, String>, val newRecipient: String?, val groupRecipients: List<String>)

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

internal fun countRestoreMatches(
    requested: Map<SmsIdentity, Int>,
    existing: Sequence<SmsIdentity>
): MutableMap<SmsIdentity, Int> {
    val matches = mutableMapOf<SmsIdentity, Int>()
    var remaining = requested.values.sum()
    if (remaining == 0) return matches
    for (identity in existing) {
        val limit = requested[identity] ?: continue
        val count = matches[identity] ?: 0
        if (count >= limit) continue
        matches[identity] = count + 1
        if (--remaining == 0) break
    }
    return matches
}

class LocalBackup(private val context: Context) {
    private val prefs = UserPreferencesRepository(context)
    private val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
    private val json = Json { prettyPrint = true; encodeDefaults = true; ignoreUnknownKeys = true }
    private val restoreJournal = context.getSharedPreferences("backup_restore_progress", Context.MODE_PRIVATE)

    fun interruptedRestore(): Boolean = restoreJournal.contains("checksum")

    private fun checksum(payload: JsonObject): String = MessageDigest.getInstance("SHA-256")
        .digest(json.encodeToString(JsonObject(payload - "checksum")).toByteArray(Charsets.UTF_8))
        .joinToString("") { "%02x".format(it) }

    private fun checksum(backup: QuietBoxBackup): String =
        checksum(json.encodeToJsonElement(QuietBoxBackup.serializer(), backup).jsonObject)

    private fun checkpoint(digest: String, phase: String) {
        check(restoreJournal.edit().putString("checksum", digest).putString("phase", phase).commit()) {
            "Could not save restore progress."
        }
    }

    companion object {
        private const val MAX_BYTES = 32_000_000
        private const val MAX_ROWS = 100_000
        private val restoreLock = Mutex()
    }

    suspend fun create(includeSms: Boolean = false, password: CharArray? = null,
        includeMoved: Boolean = false): File = withContext(Dispatchers.IO) {
        require(!includeMoved || (includeSms && password?.size?.let { it >= 8 } == true))
        val moved = MovedConversations(context).contacts()
        val excluded = if (includeMoved) emptySet() else moved.numberKeys()
        val original = prefs.organization.first()
        val organization = original.copy(pinned = original.pinned - excluded, muted = original.muted - excluded,
            archived = original.archived - excluded, categoryOverrides = original.categoryOverrides - excluded,
            categoryMoves = original.categoryMoves - excluded, categorySenderRules = original.categorySenderRules - excluded,
            muteUntil = original.muteUntil - excluded, futureCategoryMoves = original.futureCategoryMoves - excluded,
            simPreferences = original.simPreferences - excluded)
        val policies = prefs.notificationPolicies.first()
        val categories = prefs.categoriesFlow.first()
        val categoryIds = categories.mapTo(hashSetOf()) { it.id }
        val messageKeys = if (organization.starred.isEmpty() && organization.messageCategories.isEmpty()) emptyMap()
            else readMessageKeys { it in organization.starred || it in organization.messageCategories }
                .filterValues { DeviceSms.numberKey(it.address) !in excluded }
        val stars = organization.starred.mapNotNull { messageKeys[it]?.key }.toSet()
        val portableCategories = messageKeys.mapNotNull { (id, identity) ->
            organization.messageCategories[id]?.takeIf { it.category in categoryIds && it.matches(identity.address, identity.date) }
                ?.let { identity.key to it.category }
        }.toMap()
        val config = prefs.prefsFlow.first().copy(
            focusEndTimeMillis = 0, focusStartedAtMillis = 0, focusBlockedCounter = 0, focusLabel = "Deep Work"
        )
        val backup = QuietBoxBackup(
            version = 3,
            settings = config,
            categories = categories,
            rules = dao.getAllFilterRulesOnce().mapNotNull { rule ->
                val target = RuleTarget.entries.firstOrNull { it.name == rule.target } ?: return@mapNotNull null
                val action = RuleAction.entries.firstOrNull { it.name == rule.action } ?: return@mapNotNull null
                if (rule.platformScope != null || target == RuleTarget.PLATFORM) return@mapNotNull null
                BackupRule(rule.name, target, rule.pattern, action, rule.isEnabled, rule.isRegex)
            },
            organization = organization.copy(starred = emptySet(), messageCategories = emptyMap()),
            starredMessageKeys = stars,
            messageCategoryKeys = portableCategories,
            catalog = prefs.filterCatalog.first(),
            categoryNavigation = prefs.categoryNavigation.first(),
            notificationPolicies = policies.copy(conversations = policies.conversations - excluded,
                senders = policies.senders.filterKeys { DeviceSms.numberKey(it) !in excluded }),
            sms = if (includeSms) captureSms(excluded) else null,
            drafts = if (includeSms) prefs.backupDrafts().let { drafts ->
                val groupExcluded = drafts.groupRecipients.any { DeviceSms.numberKey(it) in excluded }
                val recipientExcluded = drafts.newRecipient?.let { DeviceSms.numberKey(it) in excluded } == true
                drafts.copy(messages = drafts.messages.filterKeys {
                    it !in excluded && (it != "new" || !(groupExcluded || recipientExcluded))
                }, newRecipient = drafts.newRecipient.takeUnless { recipientExcluded || groupExcluded },
                    groupRecipients = drafts.groupRecipients.takeUnless { groupExcluded }.orEmpty())
            } else null,
            schedules = if (includeSms) SmsSchedule.list(context).filterNot {
                DeviceSms.numberKey(it.recipient) in excluded
            }.map {
                it.copy(subscriptionId = null, status = ScheduledSmsStatus.REVIEW,
                    revision = 0, attemptId = null, attemptDate = null)
            } else null,
            movedContacts = moved.takeIf { includeMoved && it.isNotEmpty() }
        )
        val plain = json.encodeToString(backup.copy(checksum = checksum(backup))).toByteArray(Charsets.UTF_8)
        try {
            require(plain.size <= MAX_BYTES) { "This backup exceeds the current 32 MB limit." }
            val encoded = if (password == null) plain else BackupCipher.seal(plain, password)
            val directory = File(context.cacheDir, "backups").apply {
                mkdirs()
                val expiredBefore = System.currentTimeMillis() - 24 * 60 * 60_000L
                listFiles()?.filter { it.name.startsWith("QuietBox-backup-") && it.lastModified() < expiredBefore }
                    ?.forEach(File::delete)
            }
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
        val encrypted = BackupCipher.encrypted(encoded)
        val plain = try {
            if (encrypted) BackupCipher.open(encoded,
                requireNotNull(password) { "Enter the encrypted backup password." }) else encoded
        } finally { password?.fill('\u0000') }
        val decoded = try {
            val payload = json.parseToJsonElement(plain.toString(Charsets.UTF_8)).jsonObject
            json.decodeFromJsonElement(QuietBoxBackup.serializer(), payload).also {
                if (it.version == 3) require(it.checksum == checksum(payload)) { "The backup checksum is invalid." }
            }
        } finally { plain.fill(0); if (plain !== encoded) encoded.fill(0) }
        decoded.also { backup ->
            require(backup.version in 1..3) { "This backup version is unsupported." }
            require(backup.sms == null || backup.version >= 2)
            backup.movedContacts?.let { contacts ->
                require(encrypted && backup.version == 3 && backup.sms != null &&
                    contacts.size <= 10_000 && contacts.all { contact ->
                        contact.name.isNotBlank() && contact.name.length <= 512 &&
                            contact.addresses.size in 1..100 && contact.addresses.all { it.isNotBlank() && it.length <= 512 }
                    }) { "Invalid moved conversation archive." }
            }
            if (backup.drafts != null || backup.schedules != null) require(backup.version == 3 && backup.sms != null)
            backup.drafts?.let { drafts ->
                require(drafts.messages.size <= 10_000 && drafts.messages.all { (key, body) ->
                    key.isNotBlank() && key.length <= 512 && body.length <= 100_000 && key != "handoff"
                } && drafts.newRecipient.orEmpty().length <= 512 &&
                    drafts.groupRecipients.size <= 100 && drafts.groupRecipients.all(DeviceSms::canSendTo)) {
                    "Invalid draft archive."
                }
            }
            backup.schedules?.let { schedules ->
                require(schedules.size <= 10_000 && schedules.map { it.id }.distinct().size == schedules.size &&
                    schedules.all { it.id.matches(Regex("[a-zA-Z0-9_-]{1,120}")) &&
                        DeviceSms.canSendTo(it.recipient) && it.sendAt > 0 && it.body.isNotBlank() &&
                        it.body.length <= 100_000 }) { "Invalid schedule archive." }
            }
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
            val messageKeyPattern = Regex("[0-9a-f]{64}")
            require(backup.starredMessageKeys.all(messageKeyPattern::matches))
            require(backup.messageCategoryKeys.keys.all(messageKeyPattern::matches) &&
                backup.messageCategoryKeys.values.all { category -> backup.categories.any { it.id == category } })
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
            val digest = backup.checksum ?: checksum(backup)
            checkpoint(digest, "messages")
            val moved = MovedConversations(context)
            val restoredContacts = backup.movedContacts.orEmpty()
            restoredContacts.forEach { check(moved.add(it)) { "Could not restore moved contacts." } }
            if (restoredContacts.isNotEmpty()) {
                com.example.util.LocalNotificationHelper(context)
                    .hideMovedNotifications(restoredContacts.flatMap { it.addresses })
            }
            val messages = backup.sms
            val report = if (messages == null) Triple(0, 0, 0) else restoreSms(messages)
            val keys = if (backup.starredMessageKeys.isEmpty() && backup.messageCategoryKeys.isEmpty()) emptyMap()
                else readMessageKeys { true }
            val stars = keys.filterValues { it.key in backup.starredMessageKeys }.keys
            val categories = keys.entries.groupBy { it.value.key }.mapNotNull { (key, matches) ->
                val match = matches.singleOrNull() ?: return@mapNotNull null
                val category = backup.messageCategoryKeys[key] ?: return@mapNotNull null
                match.key to com.example.domain.MessageCategoryOverride(category, match.value.address, match.value.date)
            }.toMap()
            val local = prefs.organization.first()
            val organization = backup.organization.copy(starred = local.starred + stars,
                messageCategories = categories + local.messageCategories,
                simPreferences = backup.organization.simPreferences.mapValues { (_, preference) ->
                    // Subscription IDs are device-local. Require a new explicit choice after restore.
                    if (preference.mode == com.example.domain.SimMode.FIXED)
                        com.example.domain.SimPreference(com.example.domain.SimMode.ASK) else preference
                })
            checkpoint(digest, "configuration")
            // Rule import is idempotent and preserves rules not present in the backup.
            dao.mergeBackupRules(backup.rules.map(BackupRule::toEntity)) {
                prefs.restoreBackup(backup.settings, backup.categories, organization, backup.catalog,
                    backup.categoryNavigation, backup.notificationPolicies, backup.drafts)
            }
            checkpoint(digest, "reviewable_schedules")
            backup.schedules?.let { SmsSchedule.restoreForReview(context, it) }
            check(restoreJournal.edit().clear().commit()) { "Restore finished but its progress record could not be cleared." }
            BackupRestoreResult(report.first, report.second, report.third, stars.size)
        }
    }

    private suspend fun captureSms(excluded: Set<String>): List<BackupSms> {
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
                val address = cursor.getString(0).orEmpty()
                if (DeviceSms.numberKey(address) in excluded) continue
                val row = BackupSms(address, cursor.getString(1).orEmpty(),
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
        val wanted = rows.asSequence().filter(BackupSms::restorable).map(BackupSms::identity).groupingBy { it }.eachCount()
        if (wanted.isEmpty()) return Triple(0, 0, rows.size)
        val operation = currentCoroutineContext()
        val columns = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE, Telephony.Sms.TYPE)
        // Scan the destination without applying backup file limits to its existing history.
        val existing = checkNotNull(context.contentResolver.query(Telephony.Sms.CONTENT_URI, columns, null, null, null)) {
            "Could not check existing SMS history."
        }.use { cursor ->
            countRestoreMatches(wanted, sequence {
                while (cursor.moveToNext()) {
                    operation.ensureActive()
                    yield(SmsIdentity(cursor.getString(0).orEmpty(), cursor.getString(1).orEmpty(),
                        cursor.getLong(2), cursor.getInt(3)))
                }
            })
        }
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

    private data class MessageKey(val key: String, val address: String, val date: Long)

    private fun readMessageKeys(include: (Long) -> Boolean): Map<Long, MessageKey> {
        if (!DeviceSms.canRead(context)) return emptyMap()
        val projection = arrayOf(Telephony.Sms._ID, Telephony.Sms.ADDRESS, Telephony.Sms.DATE, Telephony.Sms.BODY)
        val digest = MessageDigest.getInstance("SHA-256")
        return try {
            context.contentResolver.query(Telephony.Sms.CONTENT_URI, projection, null, null, null)?.use { cursor ->
                buildMap {
                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(0)
                        if (!include(id)) continue
                        val address = cursor.getString(1).orEmpty()
                        val date = cursor.getLong(2)
                        val key = "${DeviceSms.numberKey(address)}\u0000$date\u0000${cursor.getString(3).orEmpty()}"
                        val hash = digest.digest(key.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
                        put(id, MessageKey(hash, address, date))
                    }
                }
            }.orEmpty()
        } catch (_: SecurityException) {
            emptyMap()
        }
    }
}
