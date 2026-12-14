package com.example.data.local

import android.content.Context
import com.example.data.privacy.MovedConversations
import com.example.data.privacy.numberKeys
import com.example.domain.CategoryClassificationInput
import com.example.domain.CategoryNotificationPolicy
import com.example.domain.CategoryTaxonomy
import com.example.domain.CategoryPolicyResolver
import com.example.domain.PersianSpamModel
import com.example.domain.CandidateClassification
import com.example.domain.isConfirmedSpam
import com.example.data.sms.DeviceSms
import com.example.data.sms.SpamCandidateWorkflow
import com.example.data.sms.optionalIncomingStep
import com.example.domain.SmsCategoryMatcher
import com.example.domain.SmsDirectory
import com.example.data.updates.FilterCatalog
import com.example.domain.normalizedSmsSender
import com.example.domain.normalizedSmsWords
import com.example.domain.SmsSourceCategory
import com.example.domain.SmsOrganizationCount
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flowOn
import com.example.domain.FilterEngine
import com.example.domain.FilterEvaluationResult
import com.example.domain.HourlyBucket
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.MessagingAnalyticsSnapshot
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Calendar

class QuietBoxRepository(
    private val dao: QuietBoxDao,
    private val prefsRepo: UserPreferencesRepository,
    private val notificationHelper: LocalNotificationHelper,
    private val context: Context
) {
    private val spamModel by lazy { PersianSpamModel.load(context) }

    val activeMessages: Flow<List<InboxMessageEntity>> = dao.observeActiveMessages()
    val allMessages: Flow<List<InboxMessageEntity>> = dao.observeAllMessages()
    val filterRules: Flow<List<FilterRuleEntity>> = dao.observeFilterRules().map { rules ->
        rules.filter { it.platformScope == null || it.platformScope == MessagePlatform.GOOGLE_MESSAGES.name }
            .filter { it.target != RuleTarget.PLATFORM.name }
    }
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val prefsFlow: Flow<FocusAndPrivacyPrefs> = prefsRepo.prefsFlow

    val analyticsFlow: Flow<MessagingAnalyticsSnapshot> = combine(
        dao.observeAllMessages(),
        dao.observeFocusSessions(),
        MovedConversations(context).changes
    ) { messages, sessions, moved ->
        val hidden = moved.numberKeys()
        computeAnalytics(messages.filterNot { DeviceSms.numberKey(it.senderHandle) in hidden }, sessions)
    }.flowOn(Dispatchers.Default)

    suspend fun ensureStarterRulesSeeded() {
        if (dao.countFilterRules() == 0) {
            dao.insertRules(QuietBoxDatabase.defaultStarterRules)
        }
    }

    suspend fun getReadSmsIds(): Set<Long> = dao.getReadSmsIds().toHashSet()

    suspend fun reconcileSmsRead(read: List<Long>, unread: List<Long>) = dao.reconcileSmsRead(read, unread)

    suspend fun getSyncedExternalSmsIds(): Set<Long> = dao.getSyncedExternalSmsIds().toSet()

    suspend fun clearLegacyDismissals() = dao.deleteDismissedSmsIds()

    suspend fun removeMissingSms(present: Set<Long>, candidates: Set<Long>? = null) {
        (candidates ?: dao.getIndexedSmsIds().toSet()).filterNot(present::contains)
            .chunked(500).forEach { dao.deleteIndexedSms(it) }
    }

    internal suspend fun findIndexedSms(id: Long): InboxMessageEntity? = dao.findIndexedMessage(id)

    internal suspend fun removeIndexedSmsIdentity(row: InboxMessageEntity) {
        row.externalSmsId?.let { dao.deleteIndexedSmsIdentity(it, row.senderHandle, row.receivedAtMillis) }
    }

    suspend fun indexedSms(ids: List<Long>): List<InboxMessageEntity> =
        ids.chunked(500).flatMap { dao.indexedSmsByLocalIds(it) }

    suspend fun classifyIncomingSms(sender: String, address: String, body: String, receivedAt: Long,
        includeModel: Boolean = true): FilterEvaluationResult =
        evaluateSms(sender, address, "", body, MessagePlatform.GOOGLE_MESSAGES, receivedAt, prefsRepo.prefsFlow.first(),
            includeModel = includeModel)

    suspend fun refreshActiveSmsNotifications() = withContext(Dispatchers.IO) {
        if (!DeviceSms.canRead(context)) return@withContext
        val sync = com.example.data.sms.SmsSyncRepository(context)
        for (target in notificationHelper.activeIncomingTargets().sortedBy { it.date }) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            optionalIncomingStep(1_500) {
                val row = com.example.data.sms.SpamCandidateWorkflow.readIncoming(context, target.id)
                if (row == null || row.address != target.address || row.receivedAt != target.date || row.read) {
                    notificationHelper.cancelIncomingSms(target.id)
                } else {
                    val sender = sync.resolveContactName(row.address)
                    val classification = classifyIncomingSms(sender, row.address, row.body, row.receivedAt, includeModel = false)
                    notifyIncomingSms(row.id, sender, row.address, row.body, row.receivedAt,
                        classification, alert = false, onlyIfActive = true)
                }
            }
        }
    }

    suspend fun notifyIncomingSms(
        id: Long, sender: String, address: String, body: String, receivedAt: Long,
        result: FilterEvaluationResult, reactionEmoji: String? = null, alert: Boolean = true,
        allowSpamCandidate: Boolean = true,
        forcePrivatePreview: Boolean = false,
        onlyIfActive: Boolean = false
    ) {
        if (!DeviceSms.isDefault(context) || !notificationHelper.hasNotificationPermission()) return
        if (dao.findIndexedMessage(id)?.isRead == true) {
            if (onlyIfActive) notificationHelper.cancelIncomingSms(id)
            return
        }
        val key = DeviceSms.numberKey(address)
        val organization = prefsRepo.organization.first()
        if (!shouldNotifyIncomingSms(result)) {
            if (onlyIfActive) notificationHelper.cancelIncomingSms(id)
            return
        }
        val categories = prefsRepo.categoriesFlow.first()
        val taxonomy = CategoryTaxonomy.resolve(categories)
        val configured = (organization.messageCategories[id]?.takeIf { it.matches(address, receivedAt) }?.category
            ?: organization.categoryMoves[key]?.takeIf { receivedAt <= it.beforeOrAt }?.category
            ?: organization.futureCategoryMoves[key]?.filter { receivedAt > it.after }?.maxByOrNull { it.after }?.category
            ?: organization.categorySenderRules[key] ?: organization.categoryOverrides[key]
            ?: CandidateClassification.assignedCategory(result.reason))
            ?.takeIf { taxonomy.hierarchy.node(it)?.enabled == true }
        val senderKey = normalizedSmsSender(address)
        // A scored classifier prediction is suitable for browsing, but cannot mute an SMS.
        val classified = taxonomy.classification(CategoryClassificationInput(address, body))
            ?.takeIf { it.confidence == null }
        val externalIds = classified?.categoryIds.orEmpty() + listOfNotNull(classified?.organizationId)
        val categoryIds = when {
            configured != null -> setOf(configured)
            externalIds.isNotEmpty() -> externalIds
            else -> {
                val matchers = categories.associate { it.id to SmsCategoryMatcher(it) }
                val exact = matchers.filterValues { it.matchesSender(senderKey) }.keys
                val senderIds = exact.ifEmpty { matchers.filterValues { it.isFallback && it.matchesPrefix(senderKey) }.keys }
                val words = " ${normalizedSmsWords(body)} "
                senderIds + matchers.filterValues { it.hasKeywords && it.matchesWords(words) }.keys
            }
        }
        val policies = prefsRepo.notificationPolicies.first()
        val conversation = policies.conversations[key]
        val policy = CategoryPolicyResolver(taxonomy.hierarchy, policies.global, policies.categories).resolve(
            categoryIds = categoryIds,
            intent = (classified?.messageIntent ?: com.example.domain.LocalMessageIntent.detect(body))
                ?.let(policies.intents::get),
            sender = policies.senders[senderKey],
            conversation = if (organization.isMuted(key)) {
                (conversation ?: CategoryNotificationPolicy()).copy(muted = true)
            } else conversation
        )
        if (policy.enabled == false || policy.muted == true) {
            if (onlyIfActive) notificationHelper.cancelIncomingSms(id)
            return
        }
        notificationHelper.syncCategoryChannels(categories)
        notificationHelper.showIncomingSms(id, sender, address, reactionEmoji ?: body, receivedAt,
            categoryId = categories.firstOrNull { it.id in categoryIds }?.id,
            policy = if (forcePrivatePreview) policy.copy(preview = false) else policy,
            alert = alert,
            presentation = policies.presentation,
            onlyIfActive = onlyIfActive,
            urgent = result.urgentAlert || result.priority == MessagePriority.URGENT,
            spamCandidateEligible = allowSpamCandidate && reactionEmoji == null &&
                optionalIncomingStep(750) {
                    SpamCandidateWorkflow.isNotificationEligible(context, id, address, receivedAt)
                } == true)
        // The chat may have displayed the SMS while this notification was being prepared.
        if (dao.findIndexedMessage(id)?.isRead == true) notificationHelper.cancelIncomingSms(id)
    }

    private data class FilterSnapshot(
        val allowed: Set<String>,
        val rules: List<FilterRuleEntity>,
        val bundledIds: Set<Long>
    )

    private suspend fun filterSnapshot(): FilterSnapshot {
        val catalog = prefsRepo.filterCatalog.first()
        val rules = dao.getAllFilterRulesOnce()
        val baseline = catalog?.rules?.map { it.entity() }.orEmpty() +
            QuietBoxDatabase.defaultStarterRules + QuietBoxDatabase.persianStarterRules
        val bundledIds = rules.filter { rule ->
            baseline.any {
                it.name == rule.name && it.target == rule.target && it.pattern == rule.pattern &&
                    it.action == rule.action && it.isRegex == rule.isRegex && it.platformScope == rule.platformScope
            }
        }.mapTo(hashSetOf()) { it.id }
        return FilterSnapshot(
            catalog?.allowedSenders.orEmpty().map(::normalizedSmsSender).filter(String::isNotBlank).toSet(),
            rules, bundledIds
        )
    }

    private suspend fun evaluateSms(
        sender: String,
        address: String,
        subject: String,
        body: String,
        platform: MessagePlatform,
        receivedAt: Long,
        prefs: FocusAndPrivacyPrefs,
        snapshot: FilterSnapshot? = null,
        feedback: List<SpamFeedback>? = null,
        includeModel: Boolean = true,
        forceModelReview: Boolean = false
    ): FilterEvaluationResult {
        val eligibleForModel = PersianSpamModel.eligible(body)
        val filters = snapshot ?: filterSnapshot()
        val senderKey = normalizedSmsSender(address)
        val catalogAllowed = senderKey in filters.allowed
        val allowed = catalogAllowed || filters.rules.any {
            it.isEnabled && it.action == RuleAction.ALLOW_SENDER.name && it.target == RuleTarget.EXACT_SENDER.name &&
                FilterEngine.matchesRule(it, sender, address, body, platform)
        }
        val rules = filters.rules.asSequence()
            .filterNot { allowed && it.id in filters.bundledIds &&
                it.action in setOf(RuleAction.MARK_SPAM.name, RuleAction.BLOCK_DROP.name) }
            .filter { rule -> eligibleForModel || QuietBoxDatabase.persianStarterRules.none {
                it.name == rule.name && it.pattern == rule.pattern
            } }
            .map { it to (it.id in filters.bundledIds) }
            .sortedWith(compareBy<Pair<FilterRuleEntity, Boolean>> { it.second }
                .thenBy { it.first.target != RuleTarget.EXACT_SENDER.name }
                .thenByDescending { it.first.createdAtMillis }
                .thenByDescending { it.first.id })
            .map { it.first }.toList()
        val focus = !catalogAllowed && isFocusShieldActive(prefs, receivedAt)
        fun evaluate(rules: List<FilterRuleEntity>) = FilterEngine.evaluate(
            sender = sender.ifBlank { "Unknown Sender" },
            senderHandle = address,
            subject = subject,
            body = body,
            platform = platform,
            rules = rules,
            isFocusActive = focus,
            focusStrictMode = prefs.focusStrictMode,
            focusAllowUrgentVip = prefs.focusAllowUrgentVip,
            focusDistractionKeywords = prefs.focusDistractionKeywords
        )
        val decision = evaluate(rules)
        if (allowed && decision.priority == MessagePriority.NORMAL && decision.matchedRuleId == null) {
            return decision.copy(reason = "Allowed sender")
        }

        if (includeModel && (prefs.persianSpamEnabled || forceModelReview) && decision.priority == MessagePriority.NORMAL && decision.matchedRuleId == null && eligibleForModel &&
            spamModel?.isSpam(body, feedback ?: dao.getSpamFeedback()) == true
        ) {
            return decision.copy(reason = PersianSpamModel.FLAG_REASON)
        }
        return decision
    }

    suspend fun weeklySpamSuggestions(messages: Sequence<InboxMessageEntity>): List<InboxMessageEntity> {
        val prefs = prefsRepo.prefsFlow.first()
        val snapshot = filterSnapshot()
        val feedback = dao.getSpamFeedback()
        val candidates = mutableListOf<InboxMessageEntity>()
        for (sms in messages) {
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            val decision = evaluateSms(sms.sender, sms.senderHandle, sms.subject, sms.body,
                MessagePlatform.GOOGLE_MESSAGES, sms.receivedAtMillis, prefs, snapshot, feedback,
                forceModelReview = true)
            if (decision.reason == PersianSpamModel.FLAG_REASON) candidates.add(sms)
        }
        return candidates
    }

    suspend fun recordSpamFeedback(ids: List<Long>, isSpam: Boolean) {
        val model = spamModel ?: return
        indexedSms(ids).forEach { sms ->
            val features = model.feedbackFeatures(sms.body)
            if (features.isNotEmpty()) {
                dao.updateSpamFeedback(SpamFeedback(sms.id, features, isSpam, System.currentTimeMillis()))
            }
        }
    }

    suspend fun installCatalog(catalog: FilterCatalog, preserve: Boolean, reapply: Boolean,
        progress: (String, Int, Int) -> Unit = { _, _, _ -> }) {
        progress("Applying catalog", 0, 2)
        val previous = prefsRepo.filterCatalog.first()
        val baseline = (previous?.rules?.map { it.entity() } ?: QuietBoxDatabase.defaultStarterRules).associateBy { it.name }
        dao.installCatalogRules(catalog.rules.map { it.entity() }, baseline, preserve) {
            progress("Applying catalog", 1, 2)
            prefsRepo.installCatalog(catalog, preserve)
        }
        progress("Applying catalog", 2, 2)
        if (!reapply) return
        val prefs = prefsRepo.prefsFlow.first()
        val filters = filterSnapshot()
        val feedback = dao.getSpamFeedback()
        val messages = dao.observeAllMessages().first()
            .filterNot { it.filterReason.contains("manually") || it.filterReason.startsWith("Spam candidate") }
        progress("Evaluating existing SMS", 0, messages.size)
        val interval = (messages.size / 100).coerceAtLeast(1)
        val updates = messages.mapIndexedNotNull { index, sms ->
            kotlinx.coroutines.currentCoroutineContext().ensureActive()
            val result = evaluateSms(sms.sender, sms.senderHandle, sms.subject, sms.body,
                MessagePlatform.GOOGLE_MESSAGES, sms.receivedAtMillis, prefs, filters, feedback)
            if ((index + 1) % interval == 0 || index + 1 == messages.size) {
                progress("Evaluating existing SMS", index + 1, messages.size)
            }
            val changed = result.priority.name != sms.priority || result.reason != sms.filterReason ||
                result.matchedRuleId != sms.matchedRuleId || result.matchedRuleName != sms.matchedRuleName
            if (changed) CatalogClassificationUpdate(sms, result) else null
        }
        progress("Applying SMS classifications", 0, updates.size)
        dao.applyCatalogClassifications(updates)
        progress("Applying SMS classifications", updates.size, updates.size)
    }

    suspend fun reviewExistingSms() {
        val model = spamModel ?: return
        val prefs = prefsRepo.prefsFlow.first()
        if (!prefs.persianSpamEnabled) return
        val feedback = dao.getSpamFeedback()
        dao.getUnreviewedNormalSms().forEach { sms ->
            if (model.isSpam(sms.body, feedback)) {
                dao.markModelSpam(sms.id, PersianSpamModel.FLAG_REASON)
            }
        }
    }

    suspend fun ingestMessage(
        sender: String,
        senderHandle: String,
        subject: String,
        body: String,
        platform: MessagePlatform,
        receivedAtMillis: Long = System.currentTimeMillis(),
        externalSmsId: Long? = null,
        isRead: Boolean = false,
        evaluated: FilterEvaluationResult? = null
    ): FilterEvaluationResult {
        val prefs = prefsRepo.prefsFlow.first()
        val eval = evaluated ?: evaluateSms(sender, senderHandle, subject, body, platform, receivedAtMillis, prefs)

        val entity = InboxMessageEntity(
            sender = sender.ifBlank { "Unknown Sender" },
            senderHandle = senderHandle.trim(),
            platform = platform.name,
            subject = subject.trim(),
            body = body.trim(),
            priority = eval.priority.name,
            matchedRuleId = eval.matchedRuleId,
            matchedRuleName = eval.matchedRuleName,
            filterReason = eval.reason,
            isRead = isRead || isConfirmedSpam(eval.priority.name, eval.reason),
            isArchived = false,
            blockedDuringFocus = eval.blockedDuringFocus,
            receivedAtMillis = receivedAtMillis,
            externalSmsId = externalSmsId
        )
        if (externalSmsId == null) dao.insertMessage(entity)
        else if (!dao.insertSmsIfMissing(entity)) return eval

        eval.matchedRuleId?.let { dao.incrementRuleHitCount(it) }

        if (eval.blockedDuringFocus && prefs.isFocusActiveNow()) {
            prefsRepo.incrementFocusBlockedCounter()
        }

        return eval
    }

    suspend fun markAsRead(id: Long) = dao.markAsRead(id)

    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)

    suspend fun deleteSmsMessages(ids: List<Long>): Int = dao.deleteSmsMessages(ids)

    suspend fun categorizeSmsMessages(ids: List<Long>, priority: MessagePriority): Int =
        dao.categorizeSmsMessages(ids, priority.name, "Moved to ${priority.label} manually")

    suspend fun blockSenderAndMarkBlocked(message: InboxMessageEntity): Boolean {
        val senderKey = normalizedSmsSender(message.senderHandle)
        if (senderKey.isBlank()) return false
        val smsId = dao.blockSmsSender(
            message,
            FilterRuleEntity(
                name = "Block ${message.sender.take(24)}",
                target = RuleTarget.EXACT_SENDER.name,
                pattern = senderKey,
                action = RuleAction.BLOCK_DROP.name
            )
        ) ?: return false
        notificationHelper.cancelIncomingSms(smsId)
        return true
    }

    suspend fun saveRule(rule: FilterRuleEntity): Long = dao.saveTrackedRule(rule)

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) = dao.setTrackedRuleEnabled(id, enabled)

    suspend fun deleteRule(id: Long) = dao.deleteTrackedRule(id)

    suspend fun startFocusSession(label: String, durationMinutes: Int) = focusLock.withLock {
        prefsRepo.startFocusSession(label, durationMinutes)
        recoverFocusSession()
    }

    suspend fun recoverFocusSession() {
        val end = prefsRepo.prefsFlow.first().focusEndTimeMillis
        if (end > 0L) FocusCompletionWorker.schedule(context, end)
    }

    suspend fun finishFocusSession(completedNaturally: Boolean, expectedEnd: Long? = null): Boolean =
        focusLock.withLock {
            val prefs = prefsRepo.prefsFlow.first()
            val now = System.currentTimeMillis()
            if (prefs.focusStartedAtMillis <= 0L ||
                (expectedEnd != null && prefs.focusEndTimeMillis != expectedEnd) ||
                (completedNaturally && prefs.focusEndTimeMillis !in 1..now)
            ) return@withLock false

            val newCompletion = !dao.hasFocusSession(prefs.focusStartedAtMillis)
            if (newCompletion) {
                val plannedSeconds = prefs.focusPlannedMinutes * 60
                val elapsedSeconds = ((now - prefs.focusStartedAtMillis) / 1000L).toInt().coerceAtLeast(1)
                dao.insertFocusSession(FocusSessionEntity(
                    label = prefs.focusLabel,
                    plannedMinutes = prefs.focusPlannedMinutes,
                    actualFocusedSeconds = if (completedNaturally) plannedSeconds else elapsedSeconds.coerceAtMost(plannedSeconds),
                    blockedCount = prefs.focusBlockedCounter,
                    strictMode = prefs.focusStrictMode,
                    startedAtMillis = prefs.focusStartedAtMillis,
                    completedAtMillis = now
                ))
            }
            if (completedNaturally && prefs.localAlertsEnabled) {
                // Replacing this notification's stable ID also covers an interruption after the history write.
                notificationHelper.showFocusCompleted(prefs.focusLabel, prefs.focusPlannedMinutes, prefs.focusBlockedCounter)
            }
            prefsRepo.clearFocusSession()
            newCompletion
        }

    private companion object {
        val focusLock = Mutex()
    }

    suspend fun setFocusStrictMode(enabled: Boolean) = prefsRepo.setFocusStrictMode(enabled)
    suspend fun setFocusAllowUrgentVip(enabled: Boolean) = prefsRepo.setFocusAllowUrgentVip(enabled)
    suspend fun setFocusDistractionKeywords(keywords: Set<String>) =
        prefsRepo.setFocusDistractionKeywords(keywords)
    suspend fun setWorkSchedule(enabled: Boolean, startHour: Int, endHour: Int) =
        prefsRepo.setWorkSchedule(enabled, startHour, endHour)
    suspend fun setPrivacyRedactOverview(enabled: Boolean) =
        prefsRepo.setPrivacyRedactOverview(enabled)
    suspend fun setLocalAlertsEnabled(enabled: Boolean) =
        prefsRepo.setLocalAlertsEnabled(enabled)
    suspend fun wipeAllLocalData() {
        dao.deleteAllMessages()
        dao.deleteDismissedSmsIds()
        dao.deleteAllFocusSessions()
        dao.clearSpamFeedback()
        dao.clearRuleChanges()
        prefsRepo.clearFocusSession()
    }

    private fun isFocusShieldActive(
        prefs: FocusAndPrivacyPrefs,
        nowMillis: Long = System.currentTimeMillis()
    ): Boolean {
        if (prefs.isFocusActiveNow(nowMillis)) return true
        if (!prefs.workScheduleEnabled) return false
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        return if (prefs.workStartHour <= prefs.workEndHour) {
            hour in prefs.workStartHour until prefs.workEndHour
        } else {
            hour >= prefs.workStartHour || hour < prefs.workEndHour
        }
    }

    private fun computeAnalytics(
        messages: List<InboxMessageEntity>,
        sessions: List<FocusSessionEntity>
    ): MessagingAnalyticsSnapshot {
        val total = messages.size
        var urgentCount = 0
        var cleanCount = 0
        var digestCount = 0
        var spamCount = 0
        var blockedCount = 0

        val hourClean = IntArray(24)
        val hourUrgent = IntArray(24)
        val hourFiltered = IntArray(24)
        val cal = Calendar.getInstance()

        for (msg in messages) {
            val priority = MessagePriority.fromNameOrDefault(msg.priority)
            cal.timeInMillis = msg.receivedAtMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)


            when (priority) {
                MessagePriority.URGENT -> {
                    urgentCount++
                    hourUrgent[hour]++
                }
                MessagePriority.NORMAL -> {
                    cleanCount++
                    hourClean[hour]++
                }
                MessagePriority.DIGEST -> {
                    digestCount++
                    hourClean[hour]++
                }
                MessagePriority.SPAM -> {
                    spamCount++
                    hourFiltered[hour]++
                }
                MessagePriority.BLOCKED -> {
                    blockedCount++
                    hourFiltered[hour]++
                }
            }
        }

        val filteredTotal = spamCount + blockedCount
        val shieldPercent = if (total > 0) ((filteredTotal + digestCount) * 100) / total else 0

        val hourlyBuckets = (0..23).map { h ->
            HourlyBucket(
                hour = h,
                cleanCount = hourClean[h],
                urgentCount = hourUrgent[h],
                filteredCount = hourFiltered[h]
            )
        }

        val peakHour = hourlyBuckets
            .filter { it.total > 0 }
            .maxByOrNull { it.filteredCount * 2 + it.cleanCount }
            ?.hour

        val focusMinutes = sessions.sumOf { it.actualFocusedSeconds } / 60
        val deflected = sessions.sumOf { it.blockedCount } +
            messages.count { it.blockedDuringFocus }

        val summary = buildString {
            if (total == 0) {
                append("Sync SMS from your phone to see when you receive the most messages.")
            } else {
                if (peakHour != null) {
                    val formattedHour = String.format("%02d:00", peakHour)
                    append("Peak messaging volume hits around $formattedHour. ")
                }

                if (shieldPercent > 0) {
                    append("Your local rules shielded $shieldPercent% of incoming noise from interrupting you.")
                } else {
                    append("Add keyword or sender filters to start auto-shielding low-priority alerts.")
                }
            }
        }

        val directory = SmsDirectory.get(context)
        val sources = messages.groupingBy {
            directory.identify(it.senderHandle) ?: (SmsSourceCategory.OTHER to "Unclassified")
        }.eachCount().map { (organization, count) -> SmsOrganizationCount(organization.first, organization.second, count) }

        return MessagingAnalyticsSnapshot(
            totalMessages = total,
            cleanCount = cleanCount,
            urgentCount = urgentCount,
            digestCount = digestCount,
            spamCount = spamCount,
            blockedCount = blockedCount,
            distractionShieldPercent = shieldPercent,
            peakBottleneckHour = peakHour,
            totalFocusMinutes = focusMinutes,
            focusInterruptionsDeflected = deflected,
            hourlyBuckets = hourlyBuckets,
            organizationCounts = sources,
            bottleneckSummary = summary
        )
    }
}

internal fun shouldNotifyIncomingSms(result: FilterEvaluationResult): Boolean = when (result.priority) {
    MessagePriority.NORMAL, MessagePriority.URGENT -> true
    MessagePriority.SPAM -> !isConfirmedSpam(result.priority.name, result.reason)
    MessagePriority.BLOCKED, MessagePriority.DIGEST -> false
}
