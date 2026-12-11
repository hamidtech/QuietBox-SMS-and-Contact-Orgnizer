package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.data.sms.DeviceSms

class QuickMessageWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { render(context, manager, it) }
    }
    override fun onDeleted(context: Context, ids: IntArray) {
        val edit = prefs(context).edit()
        ids.forEach { edit.remove("$it.number").remove("$it.name") }
        edit.apply()
    }

    companion object {
        private fun prefs(context: Context) =
            context.getSharedPreferences("quick_message_widgets", Context.MODE_PRIVATE)

        internal fun save(context: Context, id: Int, number: String, name: String) {
            require(DeviceSms.canSendTo(number))
            val manager = AppWidgetManager.getInstance(context)
            require(manager.getAppWidgetInfo(id)?.provider == ComponentName(context, QuickMessageWidget::class.java))
            check(prefs(context).edit().putString("$id.number", number).putString("$id.name", name).commit())
            render(context, manager, id)
        }

        internal fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val store = prefs(context)
            val number = store.getString("$id.number", "").orEmpty()
            val name = store.getString("$id.name", "").orEmpty()
            val configured = DeviceSms.canSendTo(number)
            val intent = if (configured) Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_SENDTO).setData(Uri.fromParts("smsto", number, null))
                .putExtra("quietbox_quick_widget", true)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            else Intent(context, QuickMessageWidgetSetup::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            val views = RemoteViews(context.packageName, R.layout.quick_message_widget)
            views.setTextViewText(R.id.widget_name, if (configured) name.ifBlank { "Quick Message" } else "Choose recipient")
            views.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(context, id, intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            manager.updateAppWidget(id, views)
        }
    }
}
