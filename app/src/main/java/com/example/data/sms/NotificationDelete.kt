package com.example.data.sms

import android.content.Context
import android.provider.Telephony.Sms
import androidx.room.withTransaction
import androidx.work.await
import com.example.data.local.PendingSmsDeletion
import com.example.data.local.QuietBoxDatabase
import com.example.util.LocalNotificationHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.UUID

/** Only the immutable notification snapshot is eligible, never the entire thread. */
internal suspend fun stageNotificationDeletes(context: Context, snapshot: List<ReadTarget>): Int =
    withContext(Dispatchers.IO) {
        check(DeviceSms.isDefault(context))
        require(snapshot.size in 1..25)
        val db = QuietBoxDatabase.getInstance(context)
        val dao = db.quietBoxDao()
        val batch = PendingSmsDeletes.NOTIFICATION_BATCH_PREFIX + UUID.randomUUID()
        val deadline = System.currentTimeMillis() + PendingSmsDeletes.WINDOW_MILLIS
        val rows = snapshot.distinctBy(ReadTarget::id).filter { row ->
            context.contentResolver.query(DeviceSms.uri(row.id), arrayOf(Sms._ID),
                "${Sms.ADDRESS} = ? AND ${Sms.DATE} = ? AND ${Sms.TYPE} = ?",
                arrayOf(row.address, row.date.toString(), Sms.MESSAGE_TYPE_INBOX.toString()), null)
                ?.use { it.moveToFirst() } == true
        }.map { PendingSmsDeletion(it.id, batch, it.address, it.date, deadline) }
        if (rows.isEmpty()) return@withContext 0
        val inserted = db.withTransaction {
            val result = dao.insertPendingSms(rows)
            val added = rows.zip(result).filter { (_, id) -> id != -1L }.map { (row, _) -> row.externalSmsId }.toSet()
            if (added.isNotEmpty()) PendingSmsDeletes.schedule(context, batch, deadline).await()
            added
        }
        LocalNotificationHelper(context).cancelIncomingSms(inserted)
        inserted.size
    }
