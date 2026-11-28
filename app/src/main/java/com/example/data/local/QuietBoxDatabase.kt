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
        DismissedSmsEntity::class
    ],
    version = 3,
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
                    .addMigrations(MIGRATION_2_3)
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

        val defaultStarterRules: List<FilterRuleEntity> = listOf(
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
