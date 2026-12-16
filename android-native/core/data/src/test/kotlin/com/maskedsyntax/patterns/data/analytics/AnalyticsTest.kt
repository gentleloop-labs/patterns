package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.MeaningfulAction
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import com.maskedsyntax.patterns.data.testing.InMemorySharedPreferences
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.CoroutineScope
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

class AnalyticsTest {
    private val raw = InMemorySharedPreferences()
    private val prefs = FlutterPreferences(raw)
    private var clock = LocalDateTime.of(2026, 12, 4, 23, 59, 1, 118_909_000)
    private val zone = ZoneId.of("Asia/Kolkata")
    private val telemetry = Telemetry(prefs, { clock }, { zone })

    @Test fun telemetryWritesFlutterLines() {
        telemetry.recordSessionStart()
        // The same line Flutter 1.10.4 wrote on the emulator (fixture flutter-1.10.4-android17.xml).
        assertEquals("""{"t":"2026-12-04T23:59:01.118909","e":"session.start","p":{"day":0}}""", prefs.getStringList("tel_log")!!.single())
        // Dart: local midnight in ms since the epoch ~/ a day. Kolkata is ahead of UTC, so the 3rd.
        assertEquals(20790L, prefs.getLong("tel_install_day"))
        assertEquals(1L, prefs.getLong("tel_count_session.start"))
        assertEquals(1L, prefs.getLong("tel_count_session.start.day:0"))

        clock = LocalDateTime.of(2026, 12, 5, 0, 0, 1, 558_742_000)
        telemetry.recordSessionStart()
        telemetry.recordSessionStart()
        assertEquals(listOf("1"), prefs.getStringList("tel_returned_days"))
        assertEquals(1L, prefs.getLong("tel_count_retention.day"))
        assertEquals("""{"t":"2026-12-05T00:00:01.558742","e":"retention.day","p":{"n":1}}""", prefs.getStringList("tel_log")!![2])
    }

    @Test fun telemetryCountsOnlyCategoricalValuesAndKeepsTheLast250() {
        telemetry.log("x", mapOf("short" to "abc", "long" to "a".repeat(25), "n" to 61, "b" to true))
        assertEquals(setOf("tel_count_x", "tel_count_x.short:abc", "tel_count_x.b:true"),
            prefs.keys().filter { it.startsWith("tel_count_") }.toSet())
        repeat(300) { telemetry.log("e$it") }
        val log = prefs.getStringList("tel_log")!!
        assertEquals(250, log.size)
        assertTrue(log.last().contains("\"e299\""))
        assertTrue(telemetry.logOnce("first_open"))
        assertFalse(telemetry.logOnce("first_open"))
        assertEquals(true, prefs.getBoolean("tel_once_first_open"))
    }

    @Test fun funnelReadoutAndReset() {
        telemetry.recordSessionStart()
        telemetry.log("onboarding.path_chosen", mapOf("path" to "urge"))
        assertTrue(telemetry.logOnce("first_open"))
        prefs.edit { putStringList("tel_log", prefs.getStringList("tel_log")!! + "not json") }

        assertEquals(
            listOf("first_open", "onboarding.path_chosen", "onboarding.path_chosen.path:urge", "session.start", "session.start.day:0"),
            telemetry.counters().keys.toList(),
        )
        val events = telemetry.recentEvents()
        assertEquals(Telemetry.RecentEvent("not json", null), events[0])
        assertEquals(Telemetry.RecentEvent("first_open", null), events[1])
        assertEquals(Telemetry.RecentEvent("onboarding.path_chosen", """{"path":"urge"}"""), events[2])

        telemetry.reset()
        assertTrue(telemetry.counters().isEmpty())
        assertTrue(telemetry.recentEvents().isEmpty())
        assertNull(prefs.getLong("tel_install_day"))
        // Once-only markers survive a reset, as in Dart.
        assertFalse(telemetry.logOnce("first_open"))
    }

    @Test fun slugMatchesDart() {
        assertEquals("compulsion_delay", Telemetry.slug("Compulsion Delay!"))
        assertEquals("unknown", Telemetry.slug("—"))
        assertEquals("a".repeat(24), Telemetry.slug("a".repeat(30)))
    }

    @Test fun queuedEventsUseFlutterEncodingAndRejectWhatFlutterRejects() {
        val e = QueuedEvent(UsageEvent.ActivationCompleted, 2, 1796408941170, UsageContext.GuidedErp)
        assertEquals("""{"name":"activation_completed","version":2,"timestamp":1796408941170,"context":"guided_erp"}""", e.encode())
        assertEquals(e, QueuedEvent.decode(e.encode()))
        assertEquals(QueuedEvent(UsageEvent.AppOpened, 1, 5, null), QueuedEvent.decode("""{"name":"app_opened","version":1,"timestamp":5,"context":null}"""))
        for (bad in listOf(
            """{"name":"app_opened","version":3,"timestamp":5}""",
            """{"name":"app_opened","version":1,"timestamp":5.0}""",
            """{"name":"app_opened","version":1,"timestamp":"5"}""",
            """{"name":"nope","version":1,"timestamp":5}""",
            """{"name":"app_opened","version":1,"timestamp":5,"context":"nope"}""",
            """{"name":"app_opened","version":1,"timestamp":5,"extra":1}""",
            "not json",
        )) assertNull(bad, QueuedEvent.decode(bad))
    }

    @Test fun usageAnalyticsQueuesOnlyWithConsentAndUploadsBatches() = runBlocking {
        var consent = false
        val sent = mutableListOf<AnalyticsBatch>()
        var accept = true
        val usage = UsageAnalytics(prefs, { sent += it; accept }, "2.0.0+100", { consent }, CoroutineScope(Dispatchers.Unconfined), now = { 42 })

        usage.track(UsageEvent.AppOpened)
        assertEquals(0, usage.pendingEventCount())
        consent = true
        repeat(9) { usage.track(UsageEvent.JournalOpened) }
        assertEquals(9, usage.pendingEventCount())
        assertTrue(sent.isEmpty())
        usage.track(UsageEvent.InsightsOpened) // the 10th starts an upload
        assertEquals(1, sent.size)
        assertEquals(0, usage.pendingEventCount())
        val batch = sent.single()
        assertEquals("android", batch.platform)
        assertTrue(batch.encode().startsWith("""{"installId":"${batch.installId}","platform":"android","appVersion":"2.0.0+100","events":[{"name":"journal_opened","version":1,"timestamp":42}"""))
        assertTrue(Regex("[0-9a-f]{8}-[0-9a-f]{4}-4[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}").matches(batch.installId))

        accept = false
        repeat(3) { usage.track(UsageEvent.ErpOpened) }
        usage.flush()
        assertEquals(3, usage.pendingEventCount()) // a failed upload keeps the queue

        usage.setCollectionEnabled(false)
        assertNull(prefs.getStringList(PreferenceKey.USAGE_ANALYTICS_QUEUE))
        assertNull(prefs.getString(PreferenceKey.USAGE_ANALYTICS_INSTALL_ID))
    }

    @Test fun appEventsLogLikeFlutter() = runBlocking {
        val sent = mutableListOf<AnalyticsBatch>()
        val usage = UsageAnalytics(prefs, { sent += it; true }, "v", { true }, CoroutineScope(Dispatchers.Unconfined), now = { 1 })
        val events = AppEvents(telemetry, usage)
        events.logFirstOpen()
        events.logFirstOpen()
        events.logAnalyticsConsentGranted(MeaningfulAction.SelfCheck)
        events.logFirstCompulsionDelayCompleted(ranToCompletion = true)
        assertEquals(1L, prefs.getLong("tel_count_first_open"))
        assertEquals(1L, prefs.getLong("tel_count_first_meaningful_action.kind:compulsion_delay"))
        assertEquals(1L, prefs.getLong("tel_count_first_compulsion_delay_completed.completed:true"))
        usage.flush()
        assertEquals(
            listOf("app_opened", "app_opened", "analytics_consent_granted", "activation_completed", "compulsion_delay_completed"),
            sent.single().events.map { it.event.wireName },
        )
        assertEquals(UsageContext.SelfCheck, sent.single().events[3].context)
    }

    @Test fun reviewSessionsCountDistinctDaysAndMigrateTheLegacyPromptTime() {
        val now = Instant.parse("2026-12-05T10:00:00Z")
        var day = LocalDate.of(2026, 12, 5)
        prefs.edit { putLong(PreferenceKey.RATING_LAST_PROMPT_TS, now.minusSeconds(86_400).toEpochMilli()) }
        val sessions = ReviewSessions(prefs, { now }, { day })
        sessions.recordSessionStart()
        sessions.recordSessionStart()
        assertEquals(1L, prefs.getLong(PreferenceKey.RATING_DISTINCT_DAYS))
        assertEquals("2026-12-05", prefs.getString(PreferenceKey.RATING_LAST_DAY_KEY))
        assertEquals(now.toEpochMilli(), prefs.getLong(PreferenceKey.RATING_FIRST_SEEN))
        assertEquals(listOf(now.minusSeconds(86_400).toEpochMilli().toString()), prefs.getStringList(PreferenceKey.RATING_ATTEMPT_HISTORY))
        day = day.plusDays(1)
        sessions.recordSessionStart()
        assertEquals(2L, prefs.getLong(PreferenceKey.RATING_DISTINCT_DAYS))
    }
}
