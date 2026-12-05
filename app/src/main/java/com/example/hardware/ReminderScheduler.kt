package com.example.hardware

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.ReminderBannerItem
import org.json.JSONArray
import org.json.JSONObject

/**
 * Play-Policy compliant scheduled background reminder worker using AlarmManager.setInexactRepeating
 * (requires NO exact-alarm permissions) + SharedPreferences snapshot so insurance, PUC, service,
 * and helmet expiry reminders fire automatically even after the app is closed.
 */
object ReminderScheduler {
    private const val PREFS_NAME = "ridecircle_reminders_prefs"
    private const val KEY_SNAPSHOT = "reminders_json"
    private const val KEY_ENABLED = "reminders_enabled"
    private const val KEY_LAST_SCHEDULED_MS = "last_scheduled_ms"
    private const val REQUEST_CODE = 4201

    fun syncRemindersAndSchedule(
        context: Context,
        reminders: List<ReminderBannerItem>,
        enabled: Boolean
    ) {
        val appCtx = context.applicationContext
        val arr = JSONArray()
        reminders.take(15).forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("subtitle", r.subtitle)
                    put("severity", r.severity)
                }
            )
        }
        appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_SNAPSHOT, arr.toString())
            .putBoolean(KEY_ENABLED, enabled)
            .putLong(KEY_LAST_SCHEDULED_MS, System.currentTimeMillis())
            .apply()

        val alarmManager = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appCtx, ReminderBroadcastReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appCtx,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (!enabled || reminders.isEmpty()) {
            alarmManager.cancel(pendingIntent)
            return
        }

        // Inexact half-day repeating check — battery-friendly & Google Play compliant without exact alarm permission
        val triggerAtMs = System.currentTimeMillis() + AlarmManager.INTERVAL_HALF_DAY
        runCatching {
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAtMs,
                AlarmManager.INTERVAL_DAY,
                pendingIntent
            )
        }
    }

    fun triggerImmediateCheck(context: Context): Int {
        val appCtx = context.applicationContext
        val prefs = appCtx.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (!prefs.getBoolean(KEY_ENABLED, true)) return 0
        val raw = prefs.getString(KEY_SNAPSHOT, null) ?: return 0
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return 0
        var sent = 0
        for (i in 0 until arr.length().coerceAtMost(3)) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title").ifBlank { continue }
            val subtitle = obj.optString("subtitle")
            val ok = RideNotificationHelper.postNotification(
                context = appCtx,
                notificationId = 5100 + i,
                channelId = RideNotificationHelper.CHANNEL_REMINDERS,
                title = title,
                body = subtitle
            )
            if (ok) sent++
        }
        return sent
    }
}

class ReminderBroadcastReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        ReminderScheduler.triggerImmediateCheck(context)
    }
}
