package com.example.ai

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.RideDifficulty
import com.example.data.VehicleType
import com.example.data.Waypoint
import com.example.data.WaypointType
import com.example.network.ApiKeyVaultManager
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "RideAiViewModel"

data class AiRoutePlan(
    val title: String,
    val routeSummary: String,
    val meetingPoint: String,
    val distanceKm: Int,
    val estimatedCostInr: Int,
    val ridingStyle: String,
    val bestStartTime: String,
    val roadAndWeatherNote: String,
    val waypoints: List<Waypoint>,
    val packingTips: List<String>
)

sealed interface AiRouteUiState {
    data object Idle : AiRouteUiState
    data object Loading : AiRouteUiState
    data class Success(val plan: AiRoutePlan) : AiRouteUiState
    data class Error(val message: String) : AiRouteUiState
}

sealed interface AiAdvisorUiState {
    data object Idle : AiAdvisorUiState
    data object Loading : AiAdvisorUiState
    data class Streaming(val text: String) : AiAdvisorUiState
    data class Success(val text: String) : AiAdvisorUiState
    data class Error(val message: String) : AiAdvisorUiState
}

class RideAiViewModel : ViewModel() {

    private val routeSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short exciting title for the ride"),
            "routeSummary" to Schema.string(description = "Arrow-separated route path like City -> Stop -> Destination"),
            "meetingPoint" to Schema.string(description = "Recommended start/flag-off landmark"),
            "distanceKm" to Schema.integer(description = "Total round-trip distance in kilometres"),
            "estimatedCostInr" to Schema.integer(description = "Estimated fuel/food/hydration cost in INR"),
            "ridingStyle" to Schema.string(description = "Recommended pace and riding/cycling cadence"),
            "bestStartTime" to Schema.string(description = "Ideal roll-out time like 05:45 AM"),
            "roadAndWeatherNote" to Schema.string(description = "Practical road surface, traffic, and weather tip"),
            "waypoints" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "name" to Schema.string(description = "Stop or landmark name"),
                        "type" to Schema.enumeration(
                            values = listOf("FUEL", "FOOD", "REST", "CHECKPOINT"),
                            description = "Waypoint category"
                        ),
                        "distanceKm" to Schema.integer(description = "Cumulative distance in km from start"),
                        "etaLabel" to Schema.string(description = "Approximate ETA like 07:15 AM")
                    )
                ),
                description = "3 to 5 sequential stops along the route"
            ),
            "packingTips" to Schema.array(
                items = Schema.string(),
                description = "3 to 5 concise gear, hydration, or tool tips"
            )
        )
    )

    private val routePlannerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = routeSchema
            }
        )
    }

    private val advisorModel by lazy {
        Firebase.ai.generativeModel("gemini-3.8-flash")
    }

    private val _routeState = MutableStateFlow<AiRouteUiState>(AiRouteUiState.Idle)
    val routeState: StateFlow<AiRouteUiState> = _routeState.asStateFlow()

    private val _advisorState = MutableStateFlow<AiAdvisorUiState>(AiAdvisorUiState.Idle)
    val advisorState: StateFlow<AiAdvisorUiState> = _advisorState.asStateFlow()

    fun generateRoutePlan(
        city: String,
        vehicleType: VehicleType,
        targetDistanceKm: Int,
        difficulty: RideDifficulty,
        vibe: String
    ) {
        viewModelScope.launch {
            _routeState.value = AiRouteUiState.Loading
            if (ApiKeyVaultManager.isKeyDisabledByAdmin(ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC)) {
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:route_plan",
                    status = "QUOTA_BLOCKED",
                    httpStatus = 403
                )
                _routeState.value = AiRouteUiState.Error("AI Route Planner is temporarily paused by RideCircle Admin.")
                return@launch
            }
            val startedAt = System.currentTimeMillis()
            try {
                val prompt = buildString {
                    appendLine("You are an expert Indian motorcycle & bicycle tour planner for RideCircle.")
                    appendLine("Plan a realistic, safe, scenic weekend ${vehicleType.label.lowercase()} route starting from $city.")
                    appendLine("Target round-trip distance: ~$targetDistanceKm km.")
                    appendLine("Difficulty: ${difficulty.label}.")
                    appendLine("Rider preference: $vibe.")
                    if (vehicleType == VehicleType.BICYCLE) {
                        appendLine("Focus on cycling-safe roads, elevation/climbs, hydration/bakery stops, and bike-friendly landmarks. Use REST or FOOD or CHECKPOINT waypoint types.")
                    } else {
                        appendLine("Include realistic highway/ghat stretches, fuel stops, and breakfast dhabas/cafes.")
                    }
                    appendLine("Keep all stops real to the $city region and return clean JSON matching the schema.")
                }

                val response = withTimeout(60_000L) {
                    routePlannerModel.generateContent(prompt)
                }
                val jsonText = response.text ?: throw IllegalStateException("AI returned an empty route response.")
                val obj = JSONObject(jsonText)
                val wpArray = obj.optJSONArray("waypoints")
                val waypoints = buildList {
                    if (wpArray != null) {
                        for (i in 0 until wpArray.length()) {
                            val w = wpArray.getJSONObject(i)
                            val type = runCatching {
                                WaypointType.valueOf(w.optString("type", "CHECKPOINT").uppercase())
                            }.getOrDefault(WaypointType.CHECKPOINT)
                            add(
                                Waypoint(
                                    id = "ai_wp_${i + 1}",
                                    name = w.optString("name", "Stop ${i + 1}"),
                                    type = type,
                                    distanceKm = w.optInt("distanceKm", i * 25),
                                    etaLabel = w.optString("etaLabel", "07:00 AM")
                                )
                            )
                        }
                    }
                }
                val tipsArray = obj.optJSONArray("packingTips")
                val tips = buildList {
                    if (tipsArray != null) {
                        for (i in 0 until tipsArray.length()) {
                            add(tipsArray.getString(i))
                        }
                    }
                }
                val plan = AiRoutePlan(
                    title = obj.optString("title", "$city Weekend Ride"),
                    routeSummary = obj.optString("routeSummary", "$city Loop"),
                    meetingPoint = obj.optString("meetingPoint", "$city Main Highway"),
                    distanceKm = obj.optInt("distanceKm", targetDistanceKm).coerceAtLeast(10),
                    estimatedCostInr = obj.optInt("estimatedCostInr", if (vehicleType == VehicleType.BICYCLE) 450 else 1200),
                    ridingStyle = obj.optString("ridingStyle", "Steady group pace"),
                    bestStartTime = obj.optString("bestStartTime", "05:45 AM"),
                    roadAndWeatherNote = obj.optString("roadAndWeatherNote", "Start early to avoid highway traffic and midday heat."),
                    waypoints = waypoints,
                    packingTips = tips
                )
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:route_plan",
                    status = "SUCCESS",
                    httpStatus = 200,
                    latencyMs = (System.currentTimeMillis() - startedAt).toInt(),
                    estimatedCostMicros = ApiKeyVaultManager.COST_GEMINI_FLASH_CALL_MICROS
                )
                _routeState.value = AiRouteUiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI route planner timed out", e)
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:route_plan",
                    status = "ERROR",
                    httpStatus = 408,
                    latencyMs = (System.currentTimeMillis() - startedAt).toInt()
                )
                _routeState.value = AiRouteUiState.Error("Route planner timed out after 60 seconds. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI route planner failed", e)
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:route_plan",
                    status = "ERROR",
                    httpStatus = 500,
                    latencyMs = (System.currentTimeMillis() - startedAt).toInt()
                )
                _routeState.value = AiRouteUiState.Error(e.localizedMessage ?: "Failed to generate route plan.")
            }
        }
    }

    fun askMaintenanceOrGearAdvisor(
        mode: String,
        machineSummary: String,
        odometerKm: Int,
        budgetInr: String,
        question: String
    ) {
        viewModelScope.launch {
            _advisorState.value = AiAdvisorUiState.Loading
            if (ApiKeyVaultManager.isKeyDisabledByAdmin(ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC)) {
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:advisor_stream",
                    status = "QUOTA_BLOCKED",
                    httpStatus = 403
                )
                _advisorState.value = AiAdvisorUiState.Error("AI Maintenance Advisor is temporarily paused by RideCircle Admin.")
                return@launch
            }
            val startedAt = System.currentTimeMillis()
            val accumulated = StringBuilder()
            try {
                val prompt = buildString {
                    appendLine("You are RideCircle's senior motorcycle & bicycle chief mechanic and riding gear specialist in India.")
                    appendLine("Advisor Mode: $mode")
                    appendLine("Machine: $machineSummary (Odometer: $odometerKm km)")
                    if (budgetInr.isNotBlank()) appendLine("Target Budget: INR $budgetInr")
                    appendLine("Rider Query: $question")
                    appendLine("Respond in clean, scannable bullet points with practical Indian market brands, realistic INR cost ranges, torque/PSI/interval numbers where applicable, and safety priorities. Keep it concise (under 280 words).")
                }

                withTimeout(60_000L) {
                    advisorModel.generateContentStream(prompt).collect { chunk ->
                        val part = chunk.text.orEmpty()
                        if (part.isNotEmpty()) {
                            accumulated.append(part)
                            _advisorState.value = AiAdvisorUiState.Streaming(accumulated.toString())
                        }
                    }
                }
                if (accumulated.isNotBlank()) {
                    ApiKeyVaultManager.recordUsage(
                        keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                        provider = "GEMINI_AI_LOGIC",
                        endpoint = "gemini:advisor_stream",
                        status = "SUCCESS",
                        httpStatus = 200,
                        latencyMs = (System.currentTimeMillis() - startedAt).toInt(),
                        estimatedCostMicros = ApiKeyVaultManager.COST_GEMINI_FLASH_CALL_MICROS
                    )
                    _advisorState.value = AiAdvisorUiState.Success(accumulated.toString())
                } else {
                    ApiKeyVaultManager.recordUsage(
                        keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                        provider = "GEMINI_AI_LOGIC",
                        endpoint = "gemini:advisor_stream",
                        status = "ERROR",
                        httpStatus = 204,
                        latencyMs = (System.currentTimeMillis() - startedAt).toInt()
                    )
                    _advisorState.value = AiAdvisorUiState.Error("Advisor returned an empty response.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI advisor timed out", e)
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:advisor_stream",
                    status = "ERROR",
                    httpStatus = 408,
                    latencyMs = (System.currentTimeMillis() - startedAt).toInt()
                )
                _advisorState.value = AiAdvisorUiState.Error("Advisor request timed out. Please try again.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI advisor failed", e)
                ApiKeyVaultManager.recordUsage(
                    keyId = ApiKeyVaultManager.KEY_GEMINI_AI_LOGIC,
                    provider = "GEMINI_AI_LOGIC",
                    endpoint = "gemini:advisor_stream",
                    status = "ERROR",
                    httpStatus = 500,
                    latencyMs = (System.currentTimeMillis() - startedAt).toInt()
                )
                _advisorState.value = AiAdvisorUiState.Error(e.localizedMessage ?: "Failed to reach AI advisor.")
            }
        }
    }
}
