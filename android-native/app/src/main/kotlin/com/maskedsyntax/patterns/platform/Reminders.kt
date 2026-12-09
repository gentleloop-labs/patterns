package com.maskedsyntax.patterns.platform

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.edit
import com.maskedsyntax.patterns.MainActivity
import com.maskedsyntax.patterns.PatternsApplication
import com.maskedsyntax.patterns.R
import com.maskedsyntax.patterns.data.l10n.StringTable
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

/**
 * Local notifications, a port of `lib/services/notification_service.dart` on AlarmManager.
 * Same notification IDs (1001 daily reminder, 1002 release note) and channel IDs
 * (`daily_reminder`, `app_updates`), so channels the user tuned under Flutter keep their
 * settings. Inexact, idle-allowed alarms as in Flutter: no exact-alarm permission.
 *
 * Flutter scheduled through flutter_local_notifications' receiver, which the native app
 * doesn't have. [cancelFlutterAlarms] removes those alarms on the first native launch.
 */
class Reminders(private val context: Context) {
    private val alarms = context.getSystemService(AlarmManager::class.java)
    private val state = context.getSharedPreferences(STATE_FILE, Context.MODE_PRIVATE)

    fun scheduleDaily(hour: Int, minute: Int, now: ZonedDateTime = ZonedDateTime.now()) {
        cancel(DAILY_ID)
        set(DAILY_ID, nextInstanceOf(hour, minute, now).toInstant().toEpochMilli())
    }

    fun cancelDaily() = cancel(DAILY_ID)

    /** Flutter skips a time that has already passed; so does this. */
    fun scheduleUpdateAnnouncement(at: LocalDateTime) {
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (millis <= System.currentTimeMillis()) return
        cancel(RELEASE_ID)
        set(RELEASE_ID, millis)
        state.edit { putLong(KEY_RELEASE_AT, millis) }
    }

    fun cancelUpdateAnnouncement() {
        cancel(RELEASE_ID)
        state.edit { remove(KEY_RELEASE_AT) }
    }

    /**
     * `schedulePracticeTimerCompletion`: one cue when a practice timer ends while the app is
     * away. Inexact, as in Flutter; the screen reconciles with the clock on return. The text
     * is localized now, as Flutter does. False if the end time has already passed.
     */
    fun schedulePracticeTimer(id: Int, endsAtMillis: Long, title: String, body: String): Boolean {
        if (endsAtMillis <= System.currentTimeMillis()) return false
        cancelPracticeTimer(id)
        val intent = Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE)
            .putExtra(EXTRA_ID, id).putExtra(EXTRA_TITLE, title).putExtra(EXTRA_BODY, body)
        val pending = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAtMillis, pending)
        return true
    }

    /** `cancelPracticeTimerCompletion`: the pending cue and one already shown. */
    fun cancelPracticeTimer(id: Int) {
        cancel(id)
        NotificationManagerCompat.from(context).cancel(id)
    }

    /** After a reboot, update or clock change: alarms don't survive those, the settings do. */
    fun rearm(enabled: Boolean, hour: Int, minute: Int) {
        if (enabled) scheduleDaily(hour, minute) else cancelDaily()
        val releaseAt = state.getLong(KEY_RELEASE_AT, 0L)
        if (releaseAt > System.currentTimeMillis()) set(RELEASE_ID, releaseAt) else state.edit { remove(KEY_RELEASE_AT) }
    }

    /** Cancels alarms flutter_local_notifications left for its own (now missing) receiver. */
    fun cancelFlutterAlarms() {
        for (id in listOf(DAILY_ID, RELEASE_ID, PAUSE_TIMER_ID, ERP_TIMER_ID)) {
            val intent = Intent().setClassName(context, FLUTTER_RECEIVER)
            val pending = PendingIntent.getBroadcast(context, id, intent, PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE)
                ?: continue
            alarms.cancel(pending)
            pending.cancel()
        }
    }

    internal fun hasPendingAlarm(id: Int): Boolean = pending(id, PendingIntent.FLAG_NO_CREATE) != null

    private fun set(id: Int, atMillis: Long) {
        val pending = pending(id, PendingIntent.FLAG_UPDATE_CURRENT) ?: return
        alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, atMillis, pending)
    }

    private fun cancel(id: Int) {
        val pending = pending(id, PendingIntent.FLAG_NO_CREATE) ?: return
        alarms.cancel(pending)
        pending.cancel()
    }

    private fun pending(id: Int, flags: Int): PendingIntent? = PendingIntent.getBroadcast(
        context, id,
        Intent(context, ReminderReceiver::class.java).setAction(ACTION_FIRE).putExtra(EXTRA_ID, id),
        flags or PendingIntent.FLAG_IMMUTABLE,
    )

    companion object {
        const val DAILY_ID = 1001
        const val RELEASE_ID = 1002
        const val PAUSE_TIMER_ID = 2001
        const val ERP_TIMER_ID = 2002
        const val DAILY_CHANNEL = "daily_reminder"
        const val UPDATES_CHANNEL = "app_updates"
        const val PRACTICE_TIMER_CHANNEL = "practice_timer"
        const val DEFAULT_HOUR = 20
        const val DEFAULT_MINUTE = 0
        internal const val ACTION_FIRE = "com.maskedsyntax.patterns.action.NOTIFY"
        internal const val EXTRA_ID = "id"
        internal const val EXTRA_TITLE = "title"
        internal const val EXTRA_BODY = "body"
        private const val STATE_FILE = "native_notifications"
        private const val KEY_RELEASE_AT = "releaseAnnouncementAt"
        private const val FLUTTER_RECEIVER = "com.dexterous.flutterlocalnotifications.ScheduledNotificationReceiver"

        /** Flutter's `_nextInstanceOf`: today at that time, or tomorrow if it isn't after now. */
        fun nextInstanceOf(hour: Int, minute: Int, now: ZonedDateTime): ZonedDateTime {
            val today = now.toLocalDate().atTime(hour, minute).atZone(now.zone)
            return if (today.isAfter(now)) today else now.toLocalDate().plusDays(1).atTime(hour, minute).atZone(now.zone)
        }

        fun ensureChannels(context: Context, strings: StringTable) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val manager = context.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannels(listOf(
                NotificationChannel(DAILY_CHANNEL, strings.string("dailyReminderChannelName"), NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = strings.string("dailyReminderChannelDescription") },
                NotificationChannel(UPDATES_CHANNEL, strings.string("appUpdatesChannelName"), NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = strings.string("appUpdatesChannelDescription") },
                NotificationChannel(PRACTICE_TIMER_CHANNEL, strings.string("practiceTimerChannelName"), NotificationManager.IMPORTANCE_HIGH)
                    .apply { description = strings.string("practiceTimerChannelDescription") },
            ))
        }
    }
}

/** Posts the reminder or the release note, and books the next day's reminder. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Reminders.ACTION_FIRE) return
        val container = (context.applicationContext as PatternsApplication).container
        val strings = container.strings()
        Reminders.ensureChannels(context, strings)
        val id = intent.getIntExtra(Reminders.EXTRA_ID, 0)
        val (channel, title, body, priority) = when (id) {
            Reminders.DAILY_ID -> {
                val reminder = container.preferences.reminder
                if (!reminder.enabled) return
                container.reminders.scheduleDaily(reminder.hour, reminder.minute)
                Quad(Reminders.DAILY_CHANNEL, strings.string("dailyReminderTitle"), strings.string("dailyReminderBody"), NotificationCompat.PRIORITY_HIGH)
            }
            Reminders.RELEASE_ID -> {
                container.reminders.cancelUpdateAnnouncement()
                Quad(Reminders.UPDATES_CHANNEL, strings.string("whatsNew20AndroidAnnouncementTitle"), strings.string("whatsNew20AndroidAnnouncementBody"), NotificationCompat.PRIORITY_DEFAULT)
            }
            Reminders.PAUSE_TIMER_ID, Reminders.ERP_TIMER_ID -> Quad(
                Reminders.PRACTICE_TIMER_CHANNEL,
                intent.getStringExtra(Reminders.EXTRA_TITLE) ?: return,
                intent.getStringExtra(Reminders.EXTRA_BODY).orEmpty(),
                NotificationCompat.PRIORITY_HIGH,
            )
            else -> return
        }
        val open = PendingIntent.getActivity(
            context, id,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(priority)
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        val manager = NotificationManagerCompat.from(context)
        if (manager.areNotificationsEnabled()) {
            try {
                manager.notify(id, notification)
            } catch (_: SecurityException) {
                // Permission withdrawn between the check and the post.
            }
        }
    }

    private data class Quad(val channel: String, val title: String, val body: String, val priority: Int)
}

/** Re-arms after reboot, app update and clock or time-zone changes. */
class RearmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action !in ACTIONS) return
        val container = (context.applicationContext as PatternsApplication).container
        if (intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) container.reminders.cancelFlutterAlarms()
        val reminder = container.preferences.reminder
        container.reminders.rearm(reminder.enabled, reminder.hour, reminder.minute)
    }

    private companion object {
        val ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED, Intent.ACTION_MY_PACKAGE_REPLACED, Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED, "android.intent.action.QUICKBOOT_POWERON",
        )
    }
}
