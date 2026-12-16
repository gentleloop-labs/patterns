package com.maskedsyntax.patterns.data.analytics

import com.maskedsyntax.patterns.data.codec.DartJson
import com.maskedsyntax.patterns.data.prefs.FlutterPreferences
import com.maskedsyntax.patterns.data.prefs.PreferenceKey
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.net.HttpURLConnection
import java.net.URL
import java.security.SecureRandom

/** Wire names from `lib/services/usage_analytics.dart`; the server only accepts these. */
enum class UsageEvent(val wireName: String) {
    AppOpened("app_opened"), OnboardingStarted("onboarding_started"), OnboardingCompleted("onboarding_completed"),
    JournalOpened("journal_opened"), JournalEntryCreated("journal_entry_created"), ErpOpened("erp_opened"),
    ErpSessionStarted("erp_session_started"), ErpSessionCompleted("erp_session_completed"),
    CompulsionDelayStarted("compulsion_delay_started"), CompulsionDelayCompleted("compulsion_delay_completed"),
    InsightsOpened("insights_opened"), PaywallViewed("paywall_viewed"), PurchaseStarted("purchase_started"),
    PurchaseCompleted("purchase_completed"), AnalyticsConsentGranted("analytics_consent_granted"),
    ActivationCompleted("activation_completed"), ProFeatureTapped("pro_feature_tapped"),
    ProductLoadResult("product_load_result"), PurchaseCanceled("purchase_canceled"), PurchaseFailed("purchase_failed"),
    RestoreStarted("restore_started"), RestoreCompleted("restore_completed"), RestoreNotFound("restore_not_found"),
    RestoreFailed("restore_failed"),
    // Conversational onboarding. Step events carry only the logical step number; nothing
    // anyone answered is ever sent, and no event name depends on an answer.
    OnboardingStepViewed("onboarding_step_viewed"), OnboardingStepCompleted("onboarding_step_completed"),
    OnboardingSkipped("onboarding_skipped"), OnboardingImmediateAccess("onboarding_immediate_access"),
    OnboardingResumed("onboarding_resumed"), FirstToolLaunched("first_tool_launched"),
}

enum class UsageContext(val wireName: String) {
    Journal("journal"), CompulsionDelay("compulsion_delay"), GuidedErp("guided_erp"), SelfCheck("self_check"),
    Success("success"), Unavailable("unavailable"), Error("error"), Settings("settings"),
    TodayNextStep("today_next_step"), RecoveryMetrics("recovery_metrics"), ExposureHierarchy("exposure_hierarchy"),
    ExposureMaterials("exposure_materials"), StructuredPrograms("structured_programs"), ActionPlanner("action_planner"),
    ImplementationIntentions("implementation_intentions"), UrgeSurfing("urge_surfing"),
    ResponsePrevention("response_prevention"), UncertaintyTraining("uncertainty_training"),
    BehavioralExperiments("behavioral_experiments"), ReflectionJournal("reflection_journal"),
    Onboarding("onboarding"),
    Step1("step_1"), Step2("step_2"), Step3("step_3"), Step4("step_4"), Step5("step_5"), Step6("step_6"),
    Step7("step_7"), Step8("step_8"), Step9("step_9"), Step10("step_10"), Step11("step_11"),
    ;

    companion object {
        /** The context for logical onboarding step [step] (1 to 11). */
        fun step(step: Int): UsageContext = entries.first { it.wireName == "step_$step" }
    }
}

/** One queued event, stored in `usageAnalyticsQueueV1` exactly as Flutter stores it. */
data class QueuedEvent(val event: UsageEvent, val version: Int, val timestamp: Long, val context: UsageContext?) {
    fun toJson() = JsonObject(buildMap {
        put("name", JsonPrimitive(event.wireName))
        put("version", JsonPrimitive(version))
        put("timestamp", JsonPrimitive(timestamp))
        if (context != null) put("context", JsonPrimitive(context.wireName))
    })

    fun encode(): String = DartJson.encode(toJson())

    companion object {
        private val KEYS = setOf("name", "version", "timestamp", "context")

        /** Dart `QueuedAnalyticsEvent.decode`: anything unexpected is dropped (null). */
        fun decode(value: String): QueuedEvent? = runCatching {
            val json = DartJson.parse(value).jsonObject
            if (json.keys.any { it !in KEYS }) return null
            val version = json["version"]?.jsonPrimitive?.takeIf { !it.isString && isDartInt(it.content) }?.longOrNull
            if (version != 1L && version != 2L) return null
            val timestamp = json["timestamp"]?.jsonPrimitive?.takeIf { !it.isString && isDartInt(it.content) }?.longOrNull ?: return null
            val name = json["name"]?.jsonPrimitive?.takeIf { it.isString }?.content ?: return null
            val contextJson = json["context"]
            val context = when {
                contextJson == null || contextJson is JsonNull -> null
                contextJson is JsonPrimitive && contextJson.isString ->
                    UsageContext.entries.firstOrNull { it.wireName == contextJson.contentOrNull } ?: return null
                else -> return null
            }
            QueuedEvent(UsageEvent.entries.firstOrNull { it.wireName == name } ?: return null, version.toInt(), timestamp, context)
        }.getOrNull()

        private fun isDartInt(text: String) = text.none { it == '.' || it == 'e' || it == 'E' }
    }
}

data class AnalyticsBatch(val installId: String, val platform: String, val appVersion: String, val events: List<QueuedEvent>) {
    fun encode(): String = DartJson.encode(JsonObject(mapOf(
        "installId" to JsonPrimitive(installId),
        "platform" to JsonPrimitive(platform),
        "appVersion" to JsonPrimitive(appVersion),
        "events" to JsonArray(events.map { it.toJson() }),
    )))
}

fun interface AnalyticsTransport {
    /** True only for a 2xx answer. */
    fun send(batch: AnalyticsBatch): Boolean
}

/** POSTs to `<endpoint>/v1/events/batch`, 8 second timeout, as Flutter's transport does. */
class HttpAnalyticsTransport(private val endpoint: String) : AnalyticsTransport {
    override fun send(batch: AnalyticsBatch): Boolean {
        val connection = URL(URL(endpoint), "/v1/events/batch").openConnection() as HttpURLConnection
        return try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 8_000
            connection.readTimeout = 8_000
            connection.doOutput = true
            connection.setRequestProperty("content-type", "application/json")
            connection.outputStream.use { it.write(batch.encode().toByteArray()) }
            connection.responseCode in 200..299
        } finally {
            connection.disconnect()
        }
    }
}

/**
 * Anonymous, consent-gated usage counts, a port of `CloudflareAnalyticsService`. Same queue
 * and install ID keys, payload, batch size and limits, and `platform: "android"`. Nothing is
 * queued or sent unless `usageAnalyticsEnabled` is on; turning it off deletes the queue and
 * the install ID. Network work runs on [scope] (an IO scope in the app).
 */
class UsageAnalytics(
    private val prefs: FlutterPreferences,
    private val transport: AnalyticsTransport,
    private val appVersion: String,
    private val hasConsent: () -> Boolean,
    private val scope: CoroutineScope,
    private val now: () -> Long = System::currentTimeMillis,
    private val random: SecureRandom = SecureRandom(),
) {
    private val mutex = Mutex()
    @Volatile private var flushing = false

    fun track(event: UsageEvent, context: UsageContext? = null) {
        if (!hasConsent()) return
        scope.launch {
            val count = mutex.withLock {
                if (!hasConsent()) return@withLock 0
                val queued = (load() + QueuedEvent(event, if (context == null) 1 else 2, now(), context)).takeLast(MAX_QUEUE_SIZE)
                save(queued)
                queued.size
            }
            if (count == FLUSH_THRESHOLD) flush()
        }
    }

    suspend fun flush() {
        if (!hasConsent() || flushing) return
        flushing = true
        try {
            val snapshot = mutex.withLock { if (hasConsent()) load().take(UPLOAD_BATCH_SIZE) else emptyList() }
            if (snapshot.isEmpty() || !hasConsent()) return
            val installId = installationId()
            if (!hasConsent()) return
            val sent = runCatching { transport.send(AnalyticsBatch(installId, PLATFORM, appVersion, snapshot)) }.getOrDefault(false)
            if (!sent || !hasConsent()) return
            mutex.withLock {
                val current = load()
                val uploaded = snapshot.map { it.encode() }
                if (current.size >= uploaded.size && uploaded.indices.all { current[it].encode() == uploaded[it] }) {
                    save(current.drop(uploaded.size))
                }
            }
        } catch (_: Exception) {
            // Best effort, as in Flutter: the queue stays for the next try.
        } finally {
            flushing = false
        }
    }

    suspend fun setCollectionEnabled(enabled: Boolean) {
        if (enabled) return
        mutex.withLock {
            prefs.edit {
                remove(PreferenceKey.USAGE_ANALYTICS_QUEUE)
                remove(PreferenceKey.USAGE_ANALYTICS_INSTALL_ID)
            }
        }
    }

    suspend fun pendingEventCount(): Int = mutex.withLock { load().size }

    private fun load(): List<QueuedEvent> =
        (prefs.getStringList(PreferenceKey.USAGE_ANALYTICS_QUEUE) ?: emptyList()).mapNotNull(QueuedEvent::decode)

    private fun save(events: List<QueuedEvent>) =
        prefs.edit { putStringList(PreferenceKey.USAGE_ANALYTICS_QUEUE, events.map { it.encode() }) }

    private suspend fun installationId(): String = mutex.withLock {
        prefs.getString(PreferenceKey.USAGE_ANALYTICS_INSTALL_ID) ?: uuidV4().also { id ->
            prefs.edit { putString(PreferenceKey.USAGE_ANALYTICS_INSTALL_ID, id) }
        }
    }

    private fun uuidV4(): String {
        val bytes = ByteArray(16).also(random::nextBytes)
        bytes[6] = ((bytes[6].toInt() and 0x0f) or 0x40).toByte()
        bytes[8] = ((bytes[8].toInt() and 0x3f) or 0x80).toByte()
        val hex = bytes.joinToString("") { "%02x".format(it.toInt() and 0xff) }
        return "${hex.substring(0, 8)}-${hex.substring(8, 12)}-${hex.substring(12, 16)}-${hex.substring(16, 20)}-${hex.substring(20)}"
    }

    companion object {
        const val PLATFORM = "android"
        const val MAX_QUEUE_SIZE = 500
        const val UPLOAD_BATCH_SIZE = 50
        const val FLUSH_THRESHOLD = 10
        const val FLUSH_INTERVAL_MILLIS = 5 * 60 * 1000L
        const val PRODUCTION_ENDPOINT = "https://patterns-analytics.maskedsyntax.workers.dev"
    }
}
