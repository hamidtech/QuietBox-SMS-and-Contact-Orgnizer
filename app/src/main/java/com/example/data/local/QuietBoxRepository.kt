package com.example.data.local

import com.example.domain.FilterEngine
import com.example.domain.FilterEvaluationResult
import com.example.domain.HourlyBucket
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.MessagingAnalyticsSnapshot
import com.example.domain.PlatformStat
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import java.util.Calendar

class QuietBoxRepository(
    private val dao: QuietBoxDao,
    private val prefsRepo: UserPreferencesRepository,
    private val notificationHelper: LocalNotificationHelper
) {
    val activeMessages: Flow<List<InboxMessageEntity>> = dao.observeActiveMessages()
    val allMessages: Flow<List<InboxMessageEntity>> = dao.observeAllMessages()
    val filterRules: Flow<List<FilterRuleEntity>> = dao.observeFilterRules()
    val focusSessions: Flow<List<FocusSessionEntity>> = dao.observeFocusSessions()
    val prefsFlow: Flow<FocusAndPrivacyPrefs> = prefsRepo.prefsFlow

    val analyticsFlow: Flow<MessagingAnalyticsSnapshot> = combine(
        dao.observeAllMessages(),
        dao.observeFocusSessions()
    ) { messages, sessions ->
        computeAnalytics(messages, sessions)
    }

    suspend fun ensureStarterRulesSeeded() {
        if (dao.countFilterRules() == 0) {
            dao.insertRules(QuietBoxDatabase.defaultStarterRules)
        }
        val prefs = prefsRepo.prefsFlow.first()
        if (prefs.autoPurgeDays > 0) {
            val cutoff = System.currentTimeMillis() - prefs.autoPurgeDays * 86_400_000L
            dao.purgeOldFilteredMessages(cutoff)
        }
    }

    suspend fun getSyncedExternalSmsIds(): Set<Long> = dao.getSyncedExternalSmsIds().toSet()

    suspend fun ingestMessage(
        sender: String,
        senderHandle: String,
        subject: String,
        body: String,
        platform: MessagePlatform,
        receivedAtMillis: Long = System.currentTimeMillis(),
        externalSmsId: Long? = null,
        isRead: Boolean = false,
        triggerNotification: Boolean = true
    ): FilterEvaluationResult {
        val rules = dao.getAllFilterRulesOnce()
        val prefs = prefsRepo.prefsFlow.first()
        val isFocusNow = isFocusShieldActive(prefs, receivedAtMillis)

        val eval = FilterEngine.evaluate(
            sender = sender.ifBlank { "Unknown Sender" },
            senderHandle = senderHandle,
            subject = subject,
            body = body,
            platform = platform,
            rules = rules,
            isFocusActive = isFocusNow,
            focusStrictMode = prefs.focusStrictMode,
            focusAllowUrgentVip = prefs.focusAllowUrgentVip,
            focusDistractionKeywords = prefs.focusDistractionKeywords
        )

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
            isRead = isRead,
            isArchived = false,
            blockedDuringFocus = eval.blockedDuringFocus,
            receivedAtMillis = receivedAtMillis,
            externalSmsId = externalSmsId
        )
        dao.insertMessage(entity)

        eval.matchedRuleId?.let { dao.incrementRuleHitCount(it) }

        if (eval.blockedDuringFocus && prefs.isFocusActiveNow()) {
            prefsRepo.incrementFocusBlockedCounter()
        }

        if (triggerNotification && eval.priority == MessagePriority.URGENT && prefs.localAlertsEnabled) {
            notificationHelper.showUrgentAlert(
                sender = entity.sender,
                platformLabel = platform.shortLabel,
                preview = entity.body
            )
        }

        return eval
    }

    suspend fun previewEvaluation(
        sender: String,
        senderHandle: String,
        subject: String,
        body: String,
        platform: MessagePlatform
    ): FilterEvaluationResult {
        val rules = dao.getAllFilterRulesOnce()
        val prefs = prefsRepo.prefsFlow.first()
        return FilterEngine.evaluate(
            sender = sender,
            senderHandle = senderHandle,
            subject = subject,
            body = body,
            platform = platform,
            rules = rules,
            isFocusActive = isFocusShieldActive(prefs),
            focusStrictMode = prefs.focusStrictMode,
            focusAllowUrgentVip = prefs.focusAllowUrgentVip,
            focusDistractionKeywords = prefs.focusDistractionKeywords
        )
    }

    suspend fun updateMessagePriority(id: Long, priority: MessagePriority, reason: String) {
        dao.updateMessagePriority(id, priority.name, reason)
    }

    suspend fun markAsRead(id: Long) = dao.markAsRead(id)

    suspend fun setArchived(id: Long, archived: Boolean) = dao.setArchived(id, archived)

    suspend fun deleteMessage(id: Long) = dao.deleteMessageById(id)

    suspend fun blockSenderAndMarkBlocked(message: InboxMessageEntity) {
        val senderPattern = message.senderHandle.ifBlank { message.sender }.trim()
        if (senderPattern.isNotEmpty()) {
            dao.insertRule(
                FilterRuleEntity(
                    name = "Block ${message.sender.take(24)}",
                    target = RuleTarget.SENDER.name,
                    pattern = senderPattern,
                    isRegex = false,
                    platformScope = null,
                    action = RuleAction.BLOCK_DROP.name,
                    isEnabled = true,
                    hitCount = 1
                )
            )
        }
        dao.updateMessagePriority(
            message.id,
            MessagePriority.BLOCKED.name,
            "Blocked sender \"$senderPattern\" manually"
        )
    }

    suspend fun saveRule(rule: FilterRuleEntity): Long = dao.insertRule(rule)

    suspend fun setRuleEnabled(id: Long, enabled: Boolean) = dao.setRuleEnabled(id, enabled)

    suspend fun deleteRule(id: Long) = dao.deleteRuleById(id)

    suspend fun startFocusSession(label: String, durationMinutes: Int) {
        prefsRepo.startFocusSession(label, durationMinutes)
    }

    suspend fun finishFocusSession(completedNaturally: Boolean) {
        val prefs = prefsRepo.prefsFlow.first()
        if (prefs.focusStartedAtMillis > 0L) {
            val now = System.currentTimeMillis()
            val elapsedSeconds = ((now - prefs.focusStartedAtMillis) / 1000L)
                .toInt()
                .coerceAtLeast(1)
            val plannedSeconds = prefs.focusPlannedMinutes * 60
            val recordedSeconds = if (completedNaturally) plannedSeconds else elapsedSeconds.coerceAtMost(plannedSeconds)

            dao.insertFocusSession(
                FocusSessionEntity(
                    label = prefs.focusLabel,
                    plannedMinutes = prefs.focusPlannedMinutes,
                    actualFocusedSeconds = recordedSeconds,
                    blockedCount = prefs.focusBlockedCounter,
                    strictMode = prefs.focusStrictMode,
                    startedAtMillis = prefs.focusStartedAtMillis,
                    completedAtMillis = now
                )
            )

            if (completedNaturally && prefs.localAlertsEnabled) {
                notificationHelper.showFocusCompleted(
                    label = prefs.focusLabel,
                    minutes = prefs.focusPlannedMinutes,
                    blockedCount = prefs.focusBlockedCounter
                )
            }
        }
        prefsRepo.clearFocusSession()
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
    suspend fun setAutoPurgeDays(days: Int) {
        prefsRepo.setAutoPurgeDays(days)
        if (days > 0) {
            val cutoff = System.currentTimeMillis() - days * 86_400_000L
            dao.purgeOldFilteredMessages(cutoff)
        }
    }

    suspend fun wipeAllLocalData() {
        dao.deleteAllMessages()
        dao.deleteAllFocusSessions()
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

        val platformTotals = mutableMapOf<MessagePlatform, Int>()
        val platformUrgent = mutableMapOf<MessagePlatform, Int>()
        val platformFiltered = mutableMapOf<MessagePlatform, Int>()

        for (msg in messages) {
            val priority = MessagePriority.fromNameOrDefault(msg.priority)
            val platform = MessagePlatform.fromNameOrDefault(msg.platform)
            cal.timeInMillis = msg.receivedAtMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)

            platformTotals[platform] = (platformTotals[platform] ?: 0) + 1

            when (priority) {
                MessagePriority.URGENT -> {
                    urgentCount++
                    hourUrgent[hour]++
                    platformUrgent[platform] = (platformUrgent[platform] ?: 0) + 1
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
                    platformFiltered[platform] = (platformFiltered[platform] ?: 0) + 1
                }
                MessagePriority.BLOCKED -> {
                    blockedCount++
                    hourFiltered[hour]++
                    platformFiltered[platform] = (platformFiltered[platform] ?: 0) + 1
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

        val platformStats = platformTotals.entries
            .map { (platform, count) ->
                PlatformStat(
                    platform = platform,
                    totalCount = count,
                    urgentCount = platformUrgent[platform] ?: 0,
                    filteredCount = platformFiltered[platform] ?: 0
                )
            }
            .sortedByDescending { it.totalCount }

        val topNoisyPlatform = platformStats
            .filter { it.filteredCount > 0 }
            .maxByOrNull { it.filteredCount }
            ?.platform ?: platformStats.firstOrNull()?.platform

        val focusMinutes = sessions.sumOf { it.actualFocusedSeconds } / 60
        val deflected = sessions.sumOf { it.blockedCount } +
            messages.count { it.blockedDuringFocus }

        val summary = buildString {
            if (total == 0) {
                append("Share or import messages from Google Messages, Samsung Messages, Truecaller, or social apps to uncover your peak distraction hours.")
            } else {
                if (peakHour != null) {
                    val formattedHour = String.format("%02d:00", peakHour)
                    append("Peak messaging volume hits around $formattedHour. ")
                }
                if (topNoisyPlatform != null) {
                    val noisyStat = platformStats.firstOrNull { it.platform == topNoisyPlatform }
                    if (noisyStat != null && noisyStat.filteredCount > 0) {
                        append("${topNoisyPlatform.displayName} drives ${noisyStat.filteredCount} of your filtered distractions. ")
                    } else {
                        append("${topNoisyPlatform.displayName} is your highest-volume channel. ")
                    }
                }
                if (shieldPercent > 0) {
                    append("Your local rules shielded $shieldPercent% of incoming noise from interrupting you.")
                } else {
                    append("Add keyword or sender filters to start auto-shielding low-priority alerts.")
                }
            }
        }

        return MessagingAnalyticsSnapshot(
            totalMessages = total,
            cleanCount = cleanCount,
            urgentCount = urgentCount,
            digestCount = digestCount,
            spamCount = spamCount,
            blockedCount = blockedCount,
            distractionShieldPercent = shieldPercent,
            peakBottleneckHour = peakHour,
            topNoisyPlatform = topNoisyPlatform,
            totalFocusMinutes = focusMinutes,
            focusInterruptionsDeflected = deflected,
            hourlyBuckets = hourlyBuckets,
            platformStats = platformStats,
            bottleneckSummary = summary
        )
    }
}
