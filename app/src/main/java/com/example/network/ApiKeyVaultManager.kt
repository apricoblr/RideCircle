package com.example.network

import com.example.BuildConfig
import com.example.firebase.ApiKeyConfig
import com.example.firebase.ApiUsageLog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList
import java.util.concurrent.atomic.AtomicInteger

data class ProviderUsageStats(
    val provider: String,
    val totalCalls: Int,
    val successCalls: Int,
    val errorCalls: Int,
    val fallbackCalls: Int,
    val quotaBlockedCalls: Int,
    val avgLatencyMs: Int,
    val estimatedCostMicros: Long
)

data class KeyUsageSnapshot(
    val keyId: String,
    val todayCalls: Int,
    val monthCalls: Int,
    val estimatedMonthCostMicros: Long
)

data class CallerUsageStats(
    val userId: String,
    val userEmail: String,
    val totalCalls: Int,
    val estimatedCostMicros: Long
)

data class DailyUsagePoint(
    val dateKey: String,
    val calls: Int,
    val estimatedCostMicros: Long
)

data class ApiUsageDashboardSummary(
    val totalCalls: Int,
    val successCalls: Int,
    val errorCalls: Int,
    val fallbackCalls: Int,
    val quotaBlockedCalls: Int,
    val successRatePct: Int,
    val avgLatencyMs: Int,
    val totalEstimatedCostMicros: Long,
    val byProvider: List<ProviderUsageStats>,
    val byKey: Map<String, KeyUsageSnapshot>,
    val dailyTrend: List<DailyUsagePoint>,
    val topCallers: List<CallerUsageStats>
)

/**
 * Runtime API Key Vault & Usage Tracker synced live from the RideCircle Admin Firestore vault (`/apiKeys`)
 * and reporting telemetry events to `/apiUsageLogs`.
 *
 * Security invariants:
 * - Never prints or logs API key values.
 * - Enforces admin kill-switch (`enabled == false`) and daily quota limits client-side before outbound calls.
 * - Falls back gracefully when offline or signed out without crashing.
 */
object ApiKeyVaultManager {

    const val KEY_GOOGLE_PLACES = "google_places"
    const val KEY_GOOGLE_MAPS = "google_maps"
    const val KEY_GEMINI_AI_LOGIC = "gemini_ai_logic"
    const val KEY_WEATHER = "weather_api"
    const val KEY_OPENSTREETMAP = "openstreetmap_fallback"

    // Approximate per-request USD micros for Admin cost visibility ($1.00 = 1,000,000 micros)
    const val COST_PLACES_AUTOCOMPLETE_MICROS = 2_830   // ~$2.83 / 1,000 requests
    const val COST_PLACES_DETAILS_MICROS = 17_000       // ~$17.00 / 1,000 requests
    const val COST_GEMINI_FLASH_CALL_MICROS = 500       // ~$0.0005 / request estimate

    private val activeKeys = ConcurrentHashMap<String, ApiKeyConfig>()
    private val localDailyCounters = ConcurrentHashMap<String, AtomicInteger>()
    private val sessionLogs = CopyOnWriteArrayList<ApiUsageLog>()

    @Volatile
    private var usageReporter: ((ApiUsageLog) -> Unit)? = null

    fun registerUsageReporter(reporter: ((ApiUsageLog) -> Unit)?) {
        usageReporter = reporter
    }

    fun updateSyncedClientKeys(configs: List<ApiKeyConfig>) {
        activeKeys.clear()
        configs.forEach { cfg ->
            if (cfg.id.isNotBlank()) {
                activeKeys[cfg.id] = cfg
            }
        }
    }

    fun clearSession() {
        activeKeys.clear()
        localDailyCounters.clear()
        usageReporter = null
    }

    fun getConfig(keyId: String): ApiKeyConfig? = activeKeys[keyId]

    fun hasSyncedKey(keyId: String): Boolean = activeKeys.containsKey(keyId)

    /**
     * Resolves an active API key from the centrally managed Admin Vault (`/apiKeys`).
     * Returns empty string if the key is missing, disabled via Admin kill-switch, or exceeded daily quota.
     */
    fun resolveActiveKey(keyId: String): String {
        val cfg = activeKeys[keyId] ?: return ""
        if (!cfg.enabled) return ""
        val key = cfg.apiKey.trim()
        if (key.isEmpty()) return ""
        if (cfg.dailyQuotaLimit > 0) {
            val todayCount = getLocalDailyCount(keyId)
            if (todayCount >= cfg.dailyQuotaLimit) {
                return ""
            }
        }
        return key
    }

    fun isQuotaBlocked(keyId: String): Boolean {
        val cfg = activeKeys[keyId] ?: return false
        if (!cfg.enabled || cfg.dailyQuotaLimit <= 0) return false
        return getLocalDailyCount(keyId) >= cfg.dailyQuotaLimit
    }

    fun isKeyDisabledByAdmin(keyId: String): Boolean {
        val cfg = activeKeys[keyId] ?: return false
        return !cfg.enabled
    }

    fun getLocalDailyCount(keyId: String, dateKey: String = currentUtcDateKey()): Int {
        return localDailyCounters["$keyId|$dateKey"]?.get() ?: 0
    }

    fun recordUsage(
        keyId: String,
        provider: String,
        endpoint: String,
        status: String,
        httpStatus: Int = 200,
        latencyMs: Int = 0,
        estimatedCostMicros: Int = 0
    ) {
        val dateKey = currentUtcDateKey()
        val monthKey = dateKey.take(7)
        if (status == "SUCCESS" || status == "ERROR") {
            localDailyCounters
                .computeIfAbsent("$keyId|$dateKey") { AtomicInteger(0) }
                .incrementAndGet()
        }
        val appVer = runCatching { BuildConfig.VERSION_NAME }.getOrDefault("2.4.2")
        val log = ApiUsageLog(
            id = "u_${System.currentTimeMillis()}_${UUID.randomUUID().toString().replace("-", "").take(8)}",
            keyId = keyId,
            provider = provider,
            endpoint = endpoint,
            dateKey = dateKey,
            monthKey = monthKey,
            status = status,
            httpStatus = httpStatus.coerceIn(0, 999),
            latencyMs = latencyMs.coerceIn(0, 120_000),
            estimatedCostMicros = estimatedCostMicros.coerceAtLeast(0),
            appVersion = appVer,
            createdAtMs = System.currentTimeMillis()
        )
        sessionLogs.add(0, log)
        while (sessionLogs.size > 100) {
            sessionLogs.removeAt(sessionLogs.lastIndex)
        }
        runCatching { usageReporter?.invoke(log) }
    }

    fun recentSessionLogs(): List<ApiUsageLog> = sessionLogs.toList()

    fun maskApiKey(rawKey: String): String {
        val trimmed = rawKey.trim()
        if (trimmed.isEmpty()) return "Not required (App Check / Managed)"
        if (trimmed.length <= 8) return "••••••••"
        return "${trimmed.take(4)}••••••••${trimmed.takeLast(4)}"
    }

    fun formatMicrosToUsd(micros: Long): String {
        val usd = micros / 1_000_000.0
        return String.format(Locale.US, "$%.4f", usd)
    }

    fun currentUtcDateKey(nowMs: Long = System.currentTimeMillis()): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(nowMs))
    }

    fun computeUsageSummary(
        logs: List<ApiUsageLog>,
        todayKey: String = currentUtcDateKey(),
        monthKey: String = todayKey.take(7)
    ): ApiUsageDashboardSummary {
        val total = logs.size
        val success = logs.count { it.status == "SUCCESS" }
        val errors = logs.count { it.status == "ERROR" }
        val fallbacks = logs.count { it.status == "FALLBACK" }
        val blocked = logs.count { it.status == "QUOTA_BLOCKED" }
        val ratePct = if (total == 0) 100 else ((success * 100.0) / total).toInt().coerceIn(0, 100)
        val avgLat = if (total == 0) 0 else (logs.sumOf { it.latencyMs.toLong() } / total).toInt()
        val totalCost = logs.sumOf { it.estimatedCostMicros.toLong() }

        val byProvider = logs
            .groupBy { it.provider }
            .map { (prov, list) ->
                ProviderUsageStats(
                    provider = prov,
                    totalCalls = list.size,
                    successCalls = list.count { it.status == "SUCCESS" },
                    errorCalls = list.count { it.status == "ERROR" },
                    fallbackCalls = list.count { it.status == "FALLBACK" },
                    quotaBlockedCalls = list.count { it.status == "QUOTA_BLOCKED" },
                    avgLatencyMs = if (list.isEmpty()) 0 else (list.sumOf { it.latencyMs.toLong() } / list.size).toInt(),
                    estimatedCostMicros = list.sumOf { it.estimatedCostMicros.toLong() }
                )
            }
            .sortedByDescending { it.totalCalls }

        val byKey = logs
            .groupBy { it.keyId }
            .mapValues { (kId, list) ->
                val todayList = list.filter { it.dateKey == todayKey }
                val monthList = list.filter { it.monthKey == monthKey }
                KeyUsageSnapshot(
                    keyId = kId,
                    todayCalls = todayList.size,
                    monthCalls = monthList.size,
                    estimatedMonthCostMicros = monthList.sumOf { it.estimatedCostMicros.toLong() }
                )
            }

        val dailyTrend = logs
            .groupBy { it.dateKey }
            .map { (date, list) ->
                DailyUsagePoint(
                    dateKey = date,
                    calls = list.size,
                    estimatedCostMicros = list.sumOf { it.estimatedCostMicros.toLong() }
                )
            }
            .sortedBy { it.dateKey }
            .takeLast(7)

        val topCallers = logs
            .filter { it.userId.isNotBlank() }
            .groupBy { it.userId }
            .map { (uid, list) ->
                CallerUsageStats(
                    userId = uid,
                    userEmail = list.firstOrNull { it.userEmail.isNotBlank() }?.userEmail ?: uid.take(10),
                    totalCalls = list.size,
                    estimatedCostMicros = list.sumOf { it.estimatedCostMicros.toLong() }
                )
            }
            .sortedByDescending { it.totalCalls }
            .take(5)

        return ApiUsageDashboardSummary(
            totalCalls = total,
            successCalls = success,
            errorCalls = errors,
            fallbackCalls = fallbacks,
            quotaBlockedCalls = blocked,
            successRatePct = ratePct,
            avgLatencyMs = avgLat,
            totalEstimatedCostMicros = totalCost,
            byProvider = byProvider,
            byKey = byKey,
            dailyTrend = dailyTrend,
            topCallers = topCallers
        )
    }

    /** Preset service templates to help Super Admins set up keys in 1 tap. */
    val defaultServiceTemplates: List<ApiKeyConfig> = listOf(
        ApiKeyConfig(
            id = KEY_GOOGLE_PLACES,
            serviceName = "Google Places API (New)",
            provider = "GOOGLE_PLACES",
            scope = "CLIENT_APP",
            apiKey = "",
            enabled = true,
            dailyQuotaLimit = 2000,
            monthlyQuotaLimit = 30000,
            notes = "Powers service centre & location autocomplete + Place Details auto-fill across RideCircle."
        ),
        ApiKeyConfig(
            id = KEY_GEMINI_AI_LOGIC,
            serviceName = "Firebase AI Logic (Gemini)",
            provider = "GEMINI_AI_LOGIC",
            scope = "CLIENT_APP",
            apiKey = "",
            enabled = true,
            dailyQuotaLimit = 1000,
            monthlyQuotaLimit = 20000,
            notes = "Secured by Firebase App Check (no static API key needed). Used for AI Route Planner & Maintenance Advisor."
        ),
        ApiKeyConfig(
            id = KEY_GOOGLE_MAPS,
            serviceName = "Google Maps Platform",
            provider = "GOOGLE_MAPS",
            scope = "CLIENT_APP",
            apiKey = "",
            enabled = false,
            dailyQuotaLimit = 2000,
            monthlyQuotaLimit = 25000,
            notes = "Optional Android-restricted Maps/Routes key for static maps & route previews."
        ),
        ApiKeyConfig(
            id = KEY_WEATHER,
            serviceName = "Ride Weather Forecast API",
            provider = "WEATHER",
            scope = "CLIENT_APP",
            apiKey = "",
            enabled = false,
            dailyQuotaLimit = 1500,
            monthlyQuotaLimit = 20000,
            notes = "Optional custom weather provider key (Open-Meteo works keyless by default)."
        )
    )
}
