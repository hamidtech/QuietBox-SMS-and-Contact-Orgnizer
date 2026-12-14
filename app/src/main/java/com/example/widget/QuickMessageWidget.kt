package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.os.Bundle
import android.content.pm.PackageManager
import android.Manifest
import com.example.ui.components.requiresQuietBoxAuthentication
import com.example.MainActivity
import com.example.R
import com.example.data.sms.DeviceSms

class QuickMessageWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
    }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        render(context, manager, id)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        val edit = prefs(context).edit()
        ids.forEach { edit.remove("$it.number").remove("$it.name").remove("$it.contact").remove("$it.private") }
        edit.apply()
    }

    companion object {
        private fun prefs(context: Context) =
            context.getSharedPreferences("quick_message_widgets", Context.MODE_PRIVATE)

        const val OPEN_CONFIGURED = "com.example.quietbox.widget.OPEN_CONFIGURED"

        private fun favoriteLookup(context: Context, number: String, contactId: Long? = null, lookup: String? = null): String? {
            if (context.checkSelfPermission(Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) return null
            val key = DeviceSms.numberKey(number)
            val filter = Uri.withAppendedPath(Phone.CONTENT_FILTER_URI, Uri.encode(number))
            val selection = if (lookup != null) "${Phone.LOOKUP_KEY} = ?" else "${Phone.CONTACT_ID} = ?"
            val argument = lookup ?: contactId?.toString() ?: return null
            val matches = runCatching {
                context.contentResolver.query(filter, arrayOf(Phone.NUMBER, Phone.LOOKUP_KEY, Phone.STARRED),
                    selection, arrayOf(argument), null)?.use { cursor ->
                    buildSet {
                        while (cursor.moveToNext()) {
                            if (cursor.getInt(2) != 0 && DeviceSms.numberKey(cursor.getString(0).orEmpty()) == key) {
                                cursor.getString(1)?.takeIf(String::isNotBlank)?.let(::add)
                            }
                        }
                    }
                }
            }.getOrNull()
            return matches?.singleOrNull()
        }

        internal fun openIntent(context: Context, id: Int): Intent? {
            val store = prefs(context)
            val number = store.getString("$id.number", "").orEmpty()
            if (!DeviceSms.canSendTo(number) || com.example.data.privacy.MovedConversations(context).contains(number)) return null
            val lookup = store.getString("$id.contact", null)
            if (lookup != null && favoriteLookup(context, number, lookup = lookup) != lookup) return null
            return Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_SENDTO).setData(Uri.fromParts("smsto", number, null))
                .putExtra("quietbox_quick_widget", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }

        internal fun save(context: Context, id: Int, number: String, name: String, contactId: Long? = null,
            privateLabel: Boolean = false) {
            require(DeviceSms.canSendTo(number) && !com.example.data.privacy.MovedConversations(context).contains(number))
            val manager = AppWidgetManager.getInstance(context)
            require(manager.getAppWidgetInfo(id)?.provider == ComponentName(context, QuickMessageWidget::class.java))
            val lookup = contactId?.let {
                checkNotNull(favoriteLookup(context, number, contactId = it)) { "This favorite changed. Choose it again." }
            }
            check(prefs(context).edit().putString("$id.number", number).putString("$id.name", name)
                .putString("$id.contact", lookup).putBoolean("$id.private", privateLabel).commit())
            render(context, manager, id)
        }

        internal fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val store = prefs(context)
            val number = store.getString("$id.number", "").orEmpty()
            val name = store.getString("$id.name", "").orEmpty()
            val configured = DeviceSms.canSendTo(number) && !com.example.data.privacy.MovedConversations(context).contains(number)
            val privateLabel = store.getBoolean("$id.private", false) || requiresQuietBoxAuthentication(context)
            val intent = Intent(context, QuickMessageWidgetSetup::class.java)
                .setAction(OPEN_CONFIGURED.takeIf { configured } ?: AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val views = RemoteViews(context.packageName, R.layout.quick_message_widget)
            views.setTextViewText(R.id.widget_name, when {
                !configured -> context.getString(R.string.qb_widget_choose_recipient)
                privateLabel || name.isBlank() -> context.getString(R.string.qb_widget_label)
                else -> name
            })
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            manager.updateAppWidget(id, views)
        }
    }
}
