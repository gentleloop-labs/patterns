package com.maskedsyntax.patterns

import android.app.NotificationManager
import android.content.Intent
import android.os.Build
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.maskedsyntax.patterns.data.prefs.ReminderSettings
import com.maskedsyntax.patterns.platform.ReminderReceiver
import com.maskedsyntax.patterns.platform.Reminders
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/** The daily reminder posts with Flutter's ID, channel and text, and books the next day. */
@RunWith(AndroidJUnit4::class)
class RemindersOnDeviceTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val container = (context.applicationContext as PatternsApplication).container
    private val notifications = context.getSystemService(NotificationManager::class.java)
    private lateinit var saved: ReminderSettings

    @Before fun setUp() {
        saved = container.preferences.reminder
        if (Build.VERSION.SDK_INT >= 33) {
            InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, android.Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    @After fun tearDown() {
        notifications.cancel(Reminders.DAILY_ID)
        container.preferences.reminder = saved
        container.reminders.rearm(saved.enabled, saved.hour, saved.minute)
    }

    /**
     * notify() is asynchronous: on older Android (seen on API 24 in CI) the notification
     * isn't in activeNotifications straight away, so wait for it, up to [timeoutMs].
     */
    private fun postedNotification(id: Int, timeoutMs: Long = 3_000): android.service.notification.StatusBarNotification? {
        val deadline = android.os.SystemClock.uptimeMillis() + timeoutMs
        while (true) {
            notifications.activeNotifications.firstOrNull { it.id == id }?.let { return it }
            if (android.os.SystemClock.uptimeMillis() >= deadline) return null
            Thread.sleep(50)
        }
    }

    private fun fire(id: Int) = ReminderReceiver().onReceive(
        context, Intent("com.maskedsyntax.patterns.action.NOTIFY").putExtra("id", id),
    )

    @Test fun dailyReminderPostsAndReschedules() {
        container.preferences.reminder = ReminderSettings(enabled = true, hour = 7, minute = 45)
        container.reminders.cancelDaily()
        fire(Reminders.DAILY_ID)

        val posted = postedNotification(Reminders.DAILY_ID)
        assertNotNull("reminder posted", posted)
        val strings = container.strings()
        assertEquals(strings.string("dailyReminderTitle"), posted!!.notification.extras.getString("android.title"))
        if (Build.VERSION.SDK_INT >= 26) {
            assertEquals(Reminders.DAILY_CHANNEL, posted.notification.channelId)
            assertEquals(NotificationManager.IMPORTANCE_HIGH, notifications.getNotificationChannel(Reminders.DAILY_CHANNEL).importance)
        }
        assertTrue("next day's reminder booked", container.reminders.hasPendingAlarm(Reminders.DAILY_ID))
    }

    @Test fun aDisabledReminderPostsNothing() {
        container.preferences.reminder = ReminderSettings(enabled = false, hour = 7, minute = 45)
        container.reminders.cancelDaily()
        fire(Reminders.DAILY_ID)
        // Waits the full timeout, so a late post would still be caught.
        assertTrue(postedNotification(Reminders.DAILY_ID, timeoutMs = 1_000) == null)
        assertFalse(container.reminders.hasPendingAlarm(Reminders.DAILY_ID))
    }
}
