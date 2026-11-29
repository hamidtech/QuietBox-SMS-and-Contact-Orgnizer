package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.domain.MessagePlatform
import com.example.domain.RuleAction
import com.example.domain.RuleTarget

@Database(
    entities = [
        InboxMessageEntity::class,
        FilterRuleEntity::class,
        FocusSessionEntity::class,
        DismissedSmsEntity::class,
        PendingSmsDeletion::class,
        SpamFeedback::class
    ],
    version = 4,
    exportSchema = false
)
abstract class QuietBoxDatabase : RoomDatabase() {
    abstract fun quietBoxDao(): QuietBoxDao

    companion object {
        @Volatile
        private var INSTANCE: QuietBoxDatabase? = null

        fun getInstance(context: Context): QuietBoxDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    QuietBoxDatabase::class.java,
                    "quietbox_local.db"
                )
                    .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS dismissed_sms (externalSmsId INTEGER NOT NULL PRIMARY KEY)")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE pending_sms_deletions (externalSmsId INTEGER NOT NULL PRIMARY KEY, batchId TEXT NOT NULL, address TEXT NOT NULL, receivedAtMillis INTEGER NOT NULL, undoUntilMillis INTEGER NOT NULL)")
                db.execSQL("CREATE INDEX index_pending_sms_deletions_batchId ON pending_sms_deletions (batchId)")
                db.execSQL("CREATE TABLE spam_feedback (messageId INTEGER NOT NULL PRIMARY KEY, features TEXT NOT NULL, isSpam INTEGER NOT NULL, recordedAtMillis INTEGER NOT NULL)")
                listOf(
                    "Persian sale offers" to "فروش ویژه, حراج استثنایی, پیشنهاد ویژه خرید, جشنواره تخفیف",
                    "Persian promo codes" to "کد تخفیف اختصاصی, فرصت خرید با تخفیف, تخفیف تا پایان امشب"
                ).forEach { (name, pattern) ->
                    db.execSQL(
                        "INSERT INTO filter_rules (name, target, pattern, isRegex, action, isEnabled, hitCount, createdAtMillis) VALUES (?, 'KEYWORD', ?, 0, 'MARK_SPAM', 1, 0, ?)",
                        arrayOf<Any>(name, pattern, System.currentTimeMillis())
                    )
                }
            }
        }

        val persianStarterRules = listOf(
            FilterRuleEntity(name = "Persian sale offers", target = RuleTarget.KEYWORD.name,
                pattern = "فروش ویژه, حراج استثنایی, پیشنهاد ویژه خرید, جشنواره تخفیف", action = RuleAction.MARK_SPAM.name),
            FilterRuleEntity(name = "Persian promo codes", target = RuleTarget.KEYWORD.name,
                pattern = "کد تخفیف اختصاصی, فرصت خرید با تخفیف, تخفیف تا پایان امشب", action = RuleAction.MARK_SPAM.name)
        )

        val defaultStarterRules: List<FilterRuleEntity> = persianStarterRules + listOf(
            FilterRuleEntity(
                name = "Urgent Deadlines & Alerts",
                target = RuleTarget.KEYWORD.name,
                pattern = "urgent, deadline, emergency, asap, action required",
                isRegex = false,
                platformScope = null,
                action = RuleAction.PRIORITIZE_URGENT.name,
                isEnabled = true
            ),
            FilterRuleEntity(
                name = "Promotional & Sale Noise",
                target = RuleTarget.KEYWORD.name,
                pattern = "unsubscribe, limited time offer, flash sale, % off, promo code",
                isRegex = false,
                platformScope = null,
                action = RuleAction.MARK_SPAM.name,
                isEnabled = true
            ),
            FilterRuleEntity(
                name = "Truecaller Telemarketer Shield",
                target = RuleTarget.KEYWORD.name,
                pattern = "telemarketer, spam likely, loan approved, lottery, win prize",
                isRegex = false,
                platformScope = MessagePlatform.TRUECALLER.name,
                action = RuleAction.BLOCK_DROP.name,
                isEnabled = true
            ),
            FilterRuleEntity(
                name = "OTP & Verification Digest",
                target = RuleTarget.KEYWORD.name,
                pattern = "verification code, one-time password, otp",
                isRegex = false,
                platformScope = null,
                action = RuleAction.MUTE_DIGEST.name,
                isEnabled = true
            )
        )
    }
}
