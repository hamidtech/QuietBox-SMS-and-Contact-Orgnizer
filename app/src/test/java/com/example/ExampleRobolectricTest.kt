package com.example

import android.Manifest
import android.app.Application
import android.app.Notification
import android.app.NotificationManager
import android.content.Context
import com.example.util.LocalNotificationHelper
import org.robolectric.Shadows.shadowOf
import androidx.room.Room
import com.example.data.local.InboxMessageEntity
import com.example.data.local.CategoryNavigationState
import com.example.domain.CategoryDisplayPreset
import com.example.domain.CategoryFilter
import com.example.domain.CategoryPreferences
import com.example.domain.SmartView
import com.example.data.local.PendingSmsDeletion
import com.example.domain.SearchMatch
import com.example.domain.PersianSpamModel
import com.example.domain.CategoryColor
import com.example.domain.SmsCategory
import com.example.domain.SmsCategoryMatcher
import com.example.domain.SmsDirectory
import com.example.domain.SmsReaction
import com.example.ui.ConversationIndex
import org.junit.Assert.assertSame
import com.example.domain.SmsSourceCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import androidx.test.core.app.ApplicationProvider
import com.example.data.contacts.ContactRepository
import com.example.data.local.FilterRuleEntity
import com.example.data.local.QuietBoxDatabase
import com.example.domain.BlocklistExportItem
import com.example.domain.ContactSourceCategory
import com.example.domain.DeviceContact
import com.example.domain.FilterEngine
import com.example.domain.MessagePlatform
import com.example.domain.MessagePriority
import com.example.domain.QuietBoxJsonExporter
import com.example.domain.RuleAction
import com.example.domain.RuleTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `local backup round trips settings without exporting drafts`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val preferences = com.example.data.local.UserPreferencesRepository(context)
        val backupStore = com.example.data.local.LocalBackup(context)
        preferences.setThemeMode(com.example.data.local.ThemeMode.DARK)
        preferences.saveDraft("12345", "Draft text should stay on this phone")
        val navigation = CategoryNavigationState(
            preferences = CategoryPreferences(preset = CategoryDisplayPreset.BALANCED, pinned = listOf("bank")),
            smartViews = listOf(SmartView("saved", "Unread banking", CategoryFilter(categoryId = "bank", unread = true)))
        )
        preferences.updateCategoryNavigation { navigation }
        val file = backupStore.create()
        try {
            assertTrue(!file.readText().contains("Draft text should stay on this phone"))
            val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
            val backup = backupStore.read(uri)
            assertEquals(com.example.data.local.ThemeMode.DARK, backup.settings.appearance.mode)
            val localRule = com.example.data.local.FilterRuleEntity(
                name = "Local only", target = RuleTarget.KEYWORD.name, pattern = "local-only-pattern", action = RuleAction.MARK_SPAM.name
            )
            val dao = QuietBoxDatabase.getInstance(context).quietBoxDao()
            dao.insertRule(localRule)
            preferences.setThemeMode(com.example.data.local.ThemeMode.LIGHT)
            preferences.updateCategoryNavigation { CategoryNavigationState() }
            backupStore.restore(backup)
            assertEquals(navigation, preferences.categoryNavigation.first())
            // Pre-Category Experience backups leave the user's newer navigation settings intact.
            backupStore.restore(backup.copy(categoryNavigation = null))
            assertEquals(navigation, preferences.categoryNavigation.first())
            assertEquals(com.example.data.local.ThemeMode.DARK, preferences.prefsFlow.first().appearance.mode)
            assertEquals("Draft text should stay on this phone", preferences.getDraftForChat("12345", "12345"))
            assertTrue(dao.getAllFilterRulesOnce().any { it.name == localRule.name })
        } finally {
            file.delete()
            preferences.saveDraft("12345", "")
        }
    }

    @Test
    fun `inbox search handles Persian words, exact queries, and invalid patterns`() {
        assertTrue(com.example.domain.MessageSearch("بانك", SearchMatch.CONTAINS).matches("پیام بانک ملی"))
        assertTrue(com.example.domain.MessageSearch("ملی بانک", SearchMatch.ALL_WORDS).matches("بانک ملی"))
        assertEquals(false, com.example.domain.MessageSearch("بانک", SearchMatch.EXACT).matches("بانک ملی"))
        assertTrue(com.example.domain.MessageSearch("[۰-۹]{6}", SearchMatch.REGEX).matches("رمز ۱۲۳۴۵۶"))
        assertEquals(false, com.example.domain.MessageSearch("(", SearchMatch.REGEX).valid)
    }

    @Test
    fun `read reconciliation updates unread conversation counts without reimporting messages`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val old = InboxMessageEntity(
                sender = "Bank", senderHandle = "12345", platform = MessagePlatform.GOOGLE_MESSAGES.name,
                subject = "", body = "One", priority = MessagePriority.NORMAL.name,
                matchedRuleId = null, matchedRuleName = null, filterReason = "", externalSmsId = 12L,
                isRead = false
            )
            dao.insertMessage(old)
            dao.insertMessage(old.copy(body = "Two", externalSmsId = 13L, isRead = true))
            assertEquals(listOf(13L), dao.getReadSmsIds())
            dao.reconcileSmsRead(listOf(12L), listOf(13L))
            assertEquals(listOf(12L), dao.getReadSmsIds())
            val index = ConversationIndex.build(dao.observeActiveMessages().first(), emptyList(), emptyList(), emptyList())
            assertEquals(1, index.previews(null).single().unreadCount)
            dao.reconcileSmsRead(listOf(13L), emptyList())
            val readIndex = ConversationIndex.build(dao.observeActiveMessages().first(), emptyList(), emptyList(), emptyList())
            assertEquals(0, readIndex.previews(null).single().unreadCount)
        } finally {
            database.close()
        }
    }

    @Test
    fun `moving previous messages does not categorize future SMS unless a sender rule is set`() = runBlocking {
        val first = InboxMessageEntity(
            sender = "12345", senderHandle = "12345", platform = MessagePlatform.GOOGLE_MESSAGES.name,
            subject = "", body = "Before", priority = MessagePriority.NORMAL.name, receivedAtMillis = 100,
            matchedRuleId = null, matchedRuleName = null, filterReason = "", externalSmsId = 12L
        )
        val messages = listOf(first, first.copy(body = "After", receivedAtMillis = 200, externalSmsId = 13L))
        val category = SmsCategory("moved", "Moved", CategoryColor.BLUE, emptyList(), emptyList())
        val moved = ConversationIndex.build(messages, emptyList(), emptyList(), listOf(category),
            oneTimeMoves = mapOf("12345" to com.example.domain.CategoryMove(category.id, 150)))
        assertEquals("Before", moved.previews(category.id).single().body)
        val ruled = ConversationIndex.build(messages, emptyList(), emptyList(), listOf(category),
            rules = mapOf("12345" to category.id))
        assertEquals("After", ruled.previews(category.id).single().body)
    }

    @Test
    fun `delivery status is only shown on sent messages and emoji reactions still resolve`() {
        val status = android.provider.Telephony.Sms.STATUS_COMPLETE
        val original = com.example.data.sms.DeviceSmsMessage(1, "Hello", 1,
            android.provider.Telephony.Sms.MESSAGE_TYPE_SENT, "12345", true)
        assertEquals(false, original.isDelivered)
        assertEquals(true, original.copy(status = status).isDelivered)
        assertEquals(false, original.copy(type = android.provider.Telephony.Sms.MESSAGE_TYPE_FAILED, status = status).isDelivered)
        assertEquals(SmsReaction.LOVE, SmsReaction.fromSms("❤️"))
        assertEquals("123456", com.example.domain.VerificationCode.find("کد تایید شما: ۱۲۳۴۵۶"))
        assertEquals(null, com.example.domain.VerificationCode.find("شناسه واریز ۱۲۳۴۵۶"))
    }

    private fun assertSmsPresentation(notification: Notification, sender: String, bodies: List<String>) {
        val style = androidx.core.app.NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
        if (style != null) {
            assertEquals(bodies, style.messages.map { it.text.toString() })
            assertEquals(List(bodies.size) { sender }, style.messages.map { it.person?.name?.toString() })
            assertEquals(false, style.isGroupConversation)
        } else {
            assertEquals(bodies.joinToString("\n"), notification.extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString())
            assertEquals(sender, notification.extras.getCharSequence(Notification.EXTRA_TITLE_BIG)?.toString())
        }
        assertEquals(sender, notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
        assertEquals(bodies.last(), notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
    }

    @Test
    fun `incoming SMS keeps one conversation and targets only the latest message`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val notifications = LocalNotificationHelper(app)
        val manager = app.getSystemService(NotificationManager::class.java)
        notifications.showIncomingSms(41, "Hamid", "15551234567", "Meet at five", 1234)
        notifications.showIncomingSms(43, "Hamid", "15551234567", "Checking in", 1236)
        notifications.showIncomingSms(40, "Hamid", "15551234567", "Earlier", 1233)
        val first = manager.activeNotifications.single().notification
        assertSmsPresentation(first, "Hamid", listOf("Earlier", "Meet at five", "Checking in"))
        assertEquals(listOf("Read", "Delete", "Reply"), first.actions.map { it.title.toString() })
        assertEquals("sms_reply", first.actions[2].remoteInputs.single().resultKey)
        assertEquals("43", shadowOf(first.actions[0].actionIntent).savedIntent.data?.lastPathSegment)
        assertEquals(listOf(40L, 41L, 43L),
            shadowOf(first.actions[1].actionIntent).savedIntent.getLongArrayExtra("ids")?.toList())

        notifications.showIncomingSms(42, "MCI", "MCI", "Service message", 1235, spamCandidateEligible = true)
        val shortCode = manager.activeNotifications.single { it.tag == "incoming-sms-mci" }.notification
        assertEquals(listOf("Read", "Delete", "Spam"), shortCode.actions.map { it.title.toString() })
        notifications.showIncomingSms(44, "", "15551230000", "Unknown contact", 1237, spamCandidateEligible = true)
        val unknownContact = manager.activeNotifications.single { it.tag == "incoming-sms-15551230000" }.notification
        assertSmsPresentation(unknownContact, "15551230000", listOf("Unknown contact"))
        assertEquals(listOf("Read", "Delete", "Spam", "Reply"), unknownContact.actions.map { it.title.toString() })
        notifications.cancelIncomingSms(43)
        val remaining = manager.activeNotifications.single { it.tag == "incoming-sms-15551234567" }.notification
        assertSmsPresentation(remaining, "Hamid", listOf("Earlier", "Meet at five"))
        assertEquals(listOf("Read", "Delete", "Reply"), remaining.actions.map { it.title.toString() })
    }

    @Test
    fun `OTP action is private and preserves the old SMS channel choice`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val manager = app.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(android.app.NotificationChannel(
            LocalNotificationHelper.CHANNEL_SMS, "SMS", NotificationManager.IMPORTANCE_DEFAULT
        ).apply { enableVibration(false) })
        val helper = LocalNotificationHelper(app)
        val legacy = manager.getNotificationChannel(LocalNotificationHelper.CHANNEL_SMS)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, legacy.importance)
        assertEquals(false, legacy.shouldVibrate())
        assertEquals(LocalNotificationHelper.SmsAlertSettings(true, false, false), helper.smsAlertSettings())
        helper.showIncomingSms(51, "BANK", "BANK", "رمز پویا: ١٢٣٤٥٦", 1234,
            presentation = com.example.domain.SmsNotificationPresentation(hideVerificationCodes = true))
        val notice = manager.activeNotifications.single().notification
        assertEquals(listOf("Read", "Delete", "Copy code"), notice.actions.map { it.title.toString() })
        assertSmsPresentation(notice, "BANK", listOf("Verification code"))
        assertEquals(Notification.VISIBILITY_PRIVATE, notice.visibility)
        assertEquals("New SMS", notice.publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
        assertEquals(null, notice.publicVersion.extras.getCharSequence(Notification.EXTRA_TEXT))
        assertEquals("004321", com.example.domain.VerificationCode.find("004321 is your verification code"))
        assertEquals("004321", com.example.domain.VerificationCode.find("کد تایید شما: ۰۰۴۳۲۱"))
        assertEquals(null, com.example.domain.VerificationCode.find("Verification code fee: 123456"))
        assertEquals(null, com.example.domain.VerificationCode.find("OTP: 12000 تومان"))
        assertEquals(null, com.example.domain.VerificationCode.find("رمز پویا 1234-5678"))
        assertEquals(null, com.example.domain.VerificationCode.find("OTP: 1234. OTP: 5678"))
    }

    @Test
    fun `hidden preview never exposes the message text or OTP action`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val helper = LocalNotificationHelper(app)
        val address = "15551234567"
        helper.showIncomingSms(51, "Example sender", address, "Earlier body", 100)
        helper.showIncomingSms(52, "Example sender", address, "Verification code: 123456", 110,
            policy = com.example.domain.CategoryNotificationPolicy(preview = false))
        val notice = app.getSystemService(NotificationManager::class.java).activeNotifications.single().notification
        assertSmsPresentation(notice, "Example sender", listOf("New SMS", "New SMS"))
        assertEquals(listOf("Read", "Delete", "Reply"), notice.actions.map { it.title.toString() })
        assertEquals("New SMS", notice.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
        assertEquals("New SMS", notice.publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
        helper.cancelIncomingSms(52)
        val remaining = app.getSystemService(NotificationManager::class.java).activeNotifications.single().notification
        assertEquals("New SMS", remaining.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString())
    }

    @Test
    fun `OTP preview shows actual message unless explicitly hidden`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val helper = LocalNotificationHelper(app)
        val manager = app.getSystemService(NotificationManager::class.java)
        val body = "004321 is your verification code"
        try {
            helper.showIncomingSms(71, "Example", "15551234567", body, 100, urgent = true)
            val visible = manager.activeNotifications.single().notification
            assertSmsPresentation(visible, "Example", listOf(body))
            manager.cancelAll()
            helper.showIncomingSms(72, "Example", "15551234567", body, 110, urgent = true,
                presentation = com.example.domain.SmsNotificationPresentation(hideVerificationCodes = true))
            val hidden = manager.activeNotifications.single().notification
            assertTrue(hidden.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()?.contains("004321") != true)
        } finally { manager.cancelAll() }
    }

    @Test
    fun `enabling app lock immediately redacts existing grouped SMS notifications`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val helper = LocalNotificationHelper(app)
        val manager = app.getSystemService(NotificationManager::class.java)
        val presentation = com.example.domain.SmsNotificationPresentation(senderOnLockScreen = true)
        helper.showIncomingSms(61, "Example sender", "15551234567", "Earlier body", 100,
            urgent = true, presentation = presentation)
        helper.showIncomingSms(62, "Example sender", "15551234567", "Latest body", 110,
            urgent = true, presentation = presentation)
        val original = manager.activeNotifications.single()
        assertSmsPresentation(original.notification, "Example sender", listOf("Earlier body", "Latest body"))
        assertEquals("Example sender", original.notification.publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())

        try {
            assertTrue(com.example.ui.components.setQuietBoxAuthentication(app, true))
            val updated = manager.activeNotifications.single()
            assertEquals(original.tag, updated.tag)
            assertEquals(LocalNotificationHelper.CHANNEL_URGENT, updated.notification.channelId)
            assertSmsPresentation(updated.notification, "New SMS", listOf("New SMS", "New SMS"))
            assertEquals("New SMS", updated.notification.publicVersion.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString())
            assertEquals(listOf("Read", "Delete"), updated.notification.actions.map { it.title.toString() })
        } finally {
            com.example.ui.components.setQuietBoxAuthentication(app, false)
            manager.cancelAll()
        }
    }

    @Test
    fun `fresh SMS channel is high but denied notification permission posts nothing`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val manager = app.getSystemService(NotificationManager::class.java)
        val helper = LocalNotificationHelper(app)
        for (id in listOf(LocalNotificationHelper.CHANNEL_SMS, LocalNotificationHelper.CHANNEL_URGENT)) {
            val channel = manager.getNotificationChannel(id)
            assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)
            assertTrue(channel.shouldVibrate())
        }
        helper.showIncomingSms(71, "Test", "15551234567", "Never posted", 1234)
        assertTrue(manager.activeNotifications.isEmpty())
    }

    @Test
    fun `notification delete keeps one pending target with in-app undo`() = runBlocking {
        val app = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val database = Room.inMemoryDatabaseBuilder(app, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val window = com.example.data.sms.PendingSmsDeletes.WINDOW_MILLIS
            val batch = com.example.data.sms.PendingSmsDeletes.NOTIFICATION_BATCH_PREFIX + "notice"
            val target = PendingSmsDeletion(51, batch, "15551234567", 1, 1234 + window)
            val other = PendingSmsDeletion(52, "other", "15551234567", 2, 1234 + 300_000)
            dao.insertPendingSms(listOf(target, other))
            assertEquals(listOf(-1L), dao.insertPendingSms(listOf(target.copy(batchId = "duplicate"))))
            assertEquals(0, dao.undoPendingSms(batch, 1234 + window))
            assertEquals(1, dao.undoPendingSms(batch, 1234 + window - 1))
            assertEquals(listOf(other), dao.getAllPendingSms())
            val notifications = LocalNotificationHelper(app)
            notifications.showIncomingSms(51, "Example sender", target.address, "Synthetic SMS", 1234)
            notifications.cancelIncomingSms(51)
            assertTrue(app.getSystemService(NotificationManager::class.java).activeNotifications.isEmpty())
        } finally {
            database.close()
        }
    }

    @Test
    fun `notification suppression applies to confirmed rules and not model suspects`() {
        fun allowed(priority: MessagePriority, reason: String) = com.example.data.local.shouldNotifyIncomingSms(
            com.example.domain.FilterEvaluationResult(priority, null, null, reason, false)
        )
        assertEquals(true, allowed(MessagePriority.NORMAL, "Message"))
        assertEquals(true, allowed(MessagePriority.SPAM, PersianSpamModel.FLAG_REASON))
        assertEquals(false, allowed(MessagePriority.SPAM, "Confirmed sender rule"))
        assertEquals(false, allowed(MessagePriority.BLOCKED, "Focus shield"))
    }

    @Test
    fun `notification spam candidate survives the regular inbox import without training the model`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val sms = InboxMessageEntity(
                sender = "Shop", senderHandle = "12345", platform = MessagePlatform.GOOGLE_MESSAGES.name,
                subject = "", body = "test", priority = MessagePriority.NORMAL.name,
                matchedRuleId = null, matchedRuleName = null, filterReason = "", externalSmsId = 42
            )
            dao.keepSpamCandidate(sms)
            assertEquals(false, dao.insertSmsIfMissing(sms))
            val candidate = dao.observeActiveMessages().first().single()
            assertEquals(MessagePriority.SPAM.name, candidate.priority)
            assertEquals("Spam candidate from notification", candidate.filterReason)
            assertTrue(dao.getSpamFeedback().isEmpty())
        } finally {
            database.close()
        }
    }

    @Test
    fun `pending deletes hide indexed SMS and enforce the undo deadline`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val sms = InboxMessageEntity(
                sender = "Test", senderHandle = "12345", platform = MessagePlatform.GOOGLE_MESSAGES.name,
                subject = "", body = "test", priority = MessagePriority.NORMAL.name,
                matchedRuleId = null, matchedRuleName = null, filterReason = "", externalSmsId = 3L
            )
            val id = dao.insertMessage(sms)
            dao.insertPendingSms(listOf(PendingSmsDeletion(3L, "batch", "12345", sms.receivedAtMillis, 100L)))
            assertEquals(emptyList<InboxMessageEntity>(), dao.observeActiveMessages().first())
            assertEquals(0, dao.undoPendingSms("batch", 100L))
            assertEquals(1, dao.undoPendingSms("batch", 99L))
            assertEquals(id, dao.observeActiveMessages().first().single().id)
        } finally {
            database.close()
        }
    }

    @Test
    fun `Persian SMS training asset loads and retains banking and OTP protections`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val spamModel = requireNotNull(PersianSpamModel.load(context))
        assertEquals(false, spamModel.isSpam("بانک ملی ایران رمز پویا ۱۲۳۴۵۶", emptyList()))
        assertTrue(spamModel.isSpam("جشنواره فروش عینک آفتابی با تخفیف ۴۰ درصد برای خرید اول", emptyList()))
        val directory = SmsDirectory.get(context)
        assertEquals(SmsSourceCategory.BANK to "بانک ملی ایران", directory.identify("۱۰۰۰۶۴۱۴۰"))
        assertEquals(SmsSourceCategory.STORE to "دیجی‌کالا", directory.identify("300061930007"))
        assertEquals(SmsSourceCategory.OPERATOR to "ایرانسل", directory.identify("IRANCELL"))
    }

    @Test
    fun `default and custom categories match exact senders and Persian phrases`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val categories = SmsDirectory.get(context).defaultCategories()
        assertEquals(listOf("bank", "operator", "store", "service", "official", "promotions", "bulk"), categories.map { it.id })
        assertTrue(SmsCategoryMatcher(categories.first()).matches("۱۰۰۰۶۴۱۴۰", "مانده حساب"))
        assertTrue(SmsCategoryMatcher(categories[1]).matches("IRANCELL", "بسته اینترنت"))
        assertEquals(false, SmsCategoryMatcher(categories[1]).matches("unused", "بستهٔ ايرانسل"))
        assertEquals(false, SmsCategoryMatcher(categories[0]).matches("15551234567", "بانک ملی ایران"))
        assertEquals(null, SmsDirectory.get(context).identify("15551234567"))
        assertEquals(SmsSourceCategory.BANK to "بانک ملی ایران", SmsDirectory.get(context).identify("۳۰۰۰۹۴۱۷"))
        assertTrue(SmsCategoryMatcher(categories[2]).matches("300061930007", "سفارش"))
        val custom = SmsCategory("local", "Local", CategoryColor.BLUE, listOf("شهروند"), listOf("+989121234567"))
        val matcher = SmsCategoryMatcher(custom)
        assertTrue(matcher.matches("00989121234567", "متن"))
        assertTrue(matcher.matches("989121234567", "متن"))
        assertEquals(false, matcher.matches("9121234567", "شهروندی"))
    }

    @Test
    fun `conversation index reuses sender filtered previews across repeated switches`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val template = InboxMessageEntity(
            sender = "Generic", senderHandle = "12345", platform = MessagePlatform.GOOGLE_MESSAGES.name,
            subject = "", body = "بانک ملی ایران", priority = MessagePriority.NORMAL.name,
            matchedRuleId = null, matchedRuleName = null, filterReason = ""
        )
        val unrelated = List(12_000) { i ->
            template.copy(senderHandle = "1555%07d".format(java.util.Locale.ROOT, i), receivedAtMillis = i.toLong())
        }
        val bank = template.copy(senderHandle = "30009417", body = "مانده حساب", receivedAtMillis = 12_000)
        val operator = template.copy(senderHandle = "IRANCELL", body = "Data", receivedAtMillis = 12_001)
        val index = ConversationIndex.build(
            unrelated + bank + operator, emptyList(), emptyList(), SmsDirectory.get(context).defaultCategories()
        )
        val bankRows = index.previews("bank")
        assertEquals(listOf(bank.senderHandle), bankRows.map { it.address })
        assertEquals(listOf(operator.senderHandle), index.previews("operator").map { it.address })
        assertEquals(12_002, index.previews(null).size)
        repeat(200) {
            assertSame(bankRows, index.previews("bank"))
            assertEquals(1, index.previews("operator").size)
        }
        assertEquals(bankRows, index.search("bank", "مانده"))
        assertTrue(index.search("bank", "ملی").isEmpty())
    }

    @Test
    fun `SMS reactions retain their selection and bound long emoji quotes`() {
        SmsReaction.entries.forEach { reaction ->
            val body = reaction.legacySms("سلام 👋".repeat(30))
            assertTrue(body.length <= 70)
            assertEquals(reaction, SmsReaction.fromSms(body))
            assertTrue(body.endsWith("…”"))
        }
    }

    @Test
    fun `bulk SMS moves and deletes preserve unrelated messages and remember dismissed IDs`() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val database = Room.inMemoryDatabaseBuilder(context, QuietBoxDatabase::class.java).build()
        try {
            val dao = database.quietBoxDao()
            val message = InboxMessageEntity(
                sender = "Shop",
                senderHandle = "12345",
                platform = MessagePlatform.GOOGLE_MESSAGES.name,
                subject = "",
                body = "Flash sale",
                priority = MessagePriority.NORMAL.name,
                matchedRuleId = null,
                matchedRuleName = null,
                filterReason = "",
                externalSmsId = 8L
            )
            val first = dao.insertMessage(message)
            val second = dao.insertMessage(message.copy(externalSmsId = 9L))
            val other = dao.insertMessage(message.copy(externalSmsId = 10L, body = "Your receipt"))
            dao.insertMessage(message.copy(externalSmsId = null))

            assertEquals(2, dao.categorizeSmsMessages(listOf(first, second), "SPAM", "Manual"))
            assertEquals("SPAM", dao.getMessageById(first)?.priority)
            assertEquals("NORMAL", dao.getMessageById(other)?.priority)
            assertEquals(2, dao.deleteSmsMessages(listOf(first, second)))
            assertEquals(0, dao.deleteSmsMessages(listOf(first, second)))
            assertEquals(listOf(other), dao.observeActiveMessages().first().map { it.id })
            assertEquals(setOf(8L, 9L, 10L), dao.getSyncedExternalSmsIds().toSet())
        } finally {
            database.close()
        }
    }

    @Test
    fun `app name matches QuietBox`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("QuietBox", appName)
    }

    @Test
    fun `urgent keyword punches through active focus mode when VIP allowed`() {
        val rules = QuietBoxDatabase.defaultStarterRules
        val result = FilterEngine.evaluate(
            sender = "Director Lee",
            senderHandle = "+15550102",
            subject = "",
            body = "URGENT: client deadline moved to 3 PM today",
            platform = MessagePlatform.GOOGLE_MESSAGES,
            rules = rules,
            isFocusActive = true,
            focusStrictMode = true,
            focusAllowUrgentVip = true,
            focusDistractionKeywords = setOf("sale", "promo")
        )
        assertEquals(MessagePriority.NORMAL, result.priority)
        assertTrue(result.urgentAlert)
    }

    @Test
    fun `focus keyword shield blocks distraction message during focus`() {
        val result = FilterEngine.evaluate(
            sender = "ShopDeals",
            senderHandle = "77889",
            subject = "",
            body = "Weekend flash promo starts now!",
            platform = MessagePlatform.SAMSUNG_MESSAGES,
            rules = emptyList(),
            isFocusActive = true,
            focusStrictMode = true,
            focusAllowUrgentVip = true,
            focusDistractionKeywords = setOf("promo", "sale")
        )
        assertEquals(MessagePriority.BLOCKED, result.priority)
        assertTrue(result.blockedDuringFocus)
    }

    @Test
    fun `legacy platform scoped rule still matches its saved platform`() {
        val rules = listOf(FilterRuleEntity(
            name = "Saved caller filter",
            target = RuleTarget.KEYWORD.name,
            pattern = "spam likely",
            platformScope = MessagePlatform.TRUECALLER.name,
            action = RuleAction.BLOCK_DROP.name
        ))
        val result = FilterEngine.evaluate(
            sender = "Truecaller Alert",
            senderHandle = "+18005559999",
            subject = "",
            body = "Spam likely: Loan approved today",
            platform = MessagePlatform.TRUECALLER,
            rules = rules,
            isFocusActive = false,
            focusStrictMode = false,
            focusAllowUrgentVip = true,
            focusDistractionKeywords = emptySet()
        )
        assertEquals(MessagePriority.BLOCKED, result.priority)
    }

    @Test
    fun `sender regex rule blocks matching sender`() {
        val rules = listOf(
            FilterRuleEntity(
                id = 99L,
                name = "Block 800 numbers",
                target = RuleTarget.SENDER.name,
                pattern = """^\+?1?800\d+""",
                isRegex = true,
                platformScope = null,
                action = RuleAction.BLOCK_DROP.name,
                isEnabled = true
            )
        )
        val result = FilterEngine.evaluate(
            sender = "Unknown",
            senderHandle = "+18005551234",
            subject = "",
            body = "Hello",
            platform = MessagePlatform.GOOGLE_MESSAGES,
            rules = rules,
            isFocusActive = false,
            focusStrictMode = false,
            focusAllowUrgentVip = true,
            focusDistractionKeywords = emptySet()
        )
        assertEquals(MessagePriority.BLOCKED, result.priority)
    }

    @Test
    fun `contact dashboard groups by source and counts missing fields and duplicates`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo = ContactRepository(context)
        val sample = repo.markDuplicates(
            listOf(
                DeviceContact(
                    id = 1L,
                    primaryRawContactId = 10L,
                    displayName = "Alice",
                    phones = listOf("+15551112222"),
                    emails = emptyList(),
                    organization = "Acme",
                    sourceCategory = ContactSourceCategory.GOOGLE,
                    sourceAccountName = "alice@gmail.com",
                    sourceAccountType = "com.google"
                ),
                DeviceContact(
                    id = 2L,
                    primaryRawContactId = 20L,
                    displayName = "Alice",
                    phones = emptyList(),
                    emails = emptyList(),
                    organization = "",
                    sourceCategory = ContactSourceCategory.SAMSUNG,
                    sourceAccountName = "Samsung",
                    sourceAccountType = "com.osp.app.signin"
                ),
                DeviceContact(
                    id = 3L,
                    primaryRawContactId = 30L,
                    displayName = "Bob",
                    phones = emptyList(),
                    emails = listOf("bob@work.io"),
                    organization = "",
                    sourceCategory = ContactSourceCategory.GOOGLE,
                    sourceAccountName = "alice@gmail.com",
                    sourceAccountType = "com.google"
                )
            )
        )

        val summary = repo.computeDashboardSummary(sample)
        assertEquals(3, summary.totalContacts)
        assertEquals(2, summary.noPhoneCount)
        assertEquals(2, summary.noEmailCount)
        assertEquals(1, summary.incompleteCount)
        assertEquals(2, summary.duplicateCount)
        assertEquals(2, summary.sourceBreakdowns.size)
    }

    @Test
    fun `json exporters produce valid structured json for contacts and blocklist`() {
        val contactsJson = QuietBoxJsonExporter.exportContacts(
            listOf(
                DeviceContact(
                    id = 42L,
                    primaryRawContactId = 420L,
                    displayName = "Maya Chen",
                    phones = listOf("+15550194821"),
                    emails = emptyList(),
                    organization = "Studio",
                    sourceCategory = ContactSourceCategory.GOOGLE,
                    sourceAccountName = "maya@gmail.com",
                    sourceAccountType = "com.google"
                )
            )
        )
        assertTrue(contactsJson.contains("\"Maya Chen\""))
        assertTrue(contactsJson.contains("\"No Email\""))

        val blocklistJson = QuietBoxJsonExporter.exportBlocklist(
            listOf(
                BlocklistExportItem(
                    id = 1L,
                    name = "Block promo",
                    target = "KEYWORD",
                    pattern = "promo",
                    isRegex = false,
                    platformScope = null,
                    action = "BLOCK_DROP",
                    isEnabled = true,
                    hitCount = 4
                )
            )
        )
        assertTrue(blocklistJson.contains("\"promo\""))
        assertTrue(blocklistJson.contains("\"BLOCK_DROP\""))
    }

    @Test
    fun `stale contact analyzer flags 6+ month inactive contacts and protects starred VIPs and recent senders`() {
        val now = 1_800_000_000_000L
        val sevenMonthsAgo = now - (210L * 86_400_000L)
        val tenDaysAgo = now - (10L * 86_400_000L)

        val contacts = listOf(
            // 1. Stale & incomplete (inactive 210d + no phone/email) -> High Confidence
            DeviceContact(
                id = 1L,
                primaryRawContactId = 10L,
                displayName = "Old Vendor",
                phones = emptyList(),
                emails = emptyList(),
                organization = "",
                sourceCategory = ContactSourceCategory.DEVICE_LOCAL,
                sourceAccountName = "",
                sourceAccountType = "",
                lastTimeContactedMillis = sevenMonthsAgo
            ),
            // 2. Active via QuietBox local message 10d ago -> NOT flagged
            DeviceContact(
                id = 2L,
                primaryRawContactId = 20L,
                displayName = "Active Teammate",
                phones = listOf("+15550109999"),
                emails = listOf("team@work.io"),
                organization = "Work",
                sourceCategory = ContactSourceCategory.GOOGLE,
                sourceAccountName = "me@gmail.com",
                sourceAccountType = "com.google",
                lastTimeContactedMillis = sevenMonthsAgo
            ),
            // 3. Starred VIP -> Protected even with 0 activity
            DeviceContact(
                id = 3L,
                primaryRawContactId = 30L,
                displayName = "Mom",
                phones = listOf("+15550101111"),
                emails = emptyList(),
                organization = "",
                sourceCategory = ContactSourceCategory.GOOGLE,
                sourceAccountName = "me@gmail.com",
                sourceAccountType = "com.google",
                isStarred = true,
                lastTimeContactedMillis = sevenMonthsAgo
            )
        )

        val messages = listOf(
            com.example.data.local.InboxMessageEntity(
                id = 1L,
                sender = "Active Teammate",
                senderHandle = "+15550109999",
                platform = MessagePlatform.GOOGLE_MESSAGES.name,
                subject = "",
                body = "See you at standup",
                priority = MessagePriority.NORMAL.name,
                matchedRuleId = null,
                matchedRuleName = null,
                filterReason = "Clean",
                receivedAtMillis = tenDaysAgo
            )
        )

        val report = com.example.domain.StaleContactAnalyzer.analyze(
            contacts = contacts,
            messages = messages,
            rules = emptyList(),
            threshold = com.example.domain.StaleInactivityThreshold.SIX_MONTHS,
            nowMillis = now
        )

        assertEquals(1, report.protectedVipCount)
        assertEquals(1, report.suggestions.size)
        assertEquals(1L, report.suggestions.first().contact.id)
        assertTrue(report.suggestions.first().isHighConfidence)
    }

    @Test
    fun `stale contact analyzer treats recent device SMS activity as active contact`() {
        val now = 1_800_000_000_000L
        val eightMonthsAgo = now - (240L * 86_400_000L)
        val fiveDaysAgo = now - (5L * 86_400_000L)

        val contacts = listOf(
            DeviceContact(
                id = 101L,
                primaryRawContactId = 1001L,
                displayName = "Courier Partner",
                phones = listOf("+1 (555) 777-8899"),
                emails = emptyList(),
                organization = "",
                sourceCategory = ContactSourceCategory.DEVICE_LOCAL,
                sourceAccountName = "",
                sourceAccountType = "",
                lastTimeContactedMillis = eightMonthsAgo
            ),
            DeviceContact(
                id = 102L,
                primaryRawContactId = 1002L,
                displayName = "Dormant Lead",
                phones = listOf("+1 (555) 333-4455"),
                emails = emptyList(),
                organization = "",
                sourceCategory = ContactSourceCategory.DEVICE_LOCAL,
                sourceAccountName = "",
                sourceAccountType = "",
                lastTimeContactedMillis = eightMonthsAgo
            )
        )

        val report = com.example.domain.StaleContactAnalyzer.analyze(
            contacts = contacts,
            messages = emptyList(),
            rules = emptyList(),
            threshold = com.example.domain.StaleInactivityThreshold.SIX_MONTHS,
            nowMillis = now,
            smsActivityByPhone = mapOf("5557778899" to fiveDaysAgo)
        )

        assertEquals(1, report.suggestions.size)
        assertEquals(102L, report.suggestions.first().contact.id)
    }
}
