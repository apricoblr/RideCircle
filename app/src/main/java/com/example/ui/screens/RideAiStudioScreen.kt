package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ai.AiAdvisorUiState
import com.example.ai.AiRoutePlan
import com.example.ai.AiRouteUiState
import com.example.ai.RideAiViewModel
import com.example.data.*
import com.example.hardware.GpxCodec
import com.example.hardware.NativeIntents
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RideAiStudioScreen(
    state: RideCircleUiState,
    initialTab: Int = 0,
    initialVehicleId: String? = null,
    onBack: () -> Unit,
    onCreateRideFromPlan: (AiRoutePlan, RideDifficulty) -> Unit,
    onShowToast: (String) -> Unit,
    aiViewModel: RideAiViewModel = viewModel()
) {
    val context = LocalContext.current
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val routeState by aiViewModel.routeState.collectAsStateWithLifecycle()
    val advisorState by aiViewModel.advisorState.collectAsStateWithLifecycle()

    // Route Planner inputs
    var city by remember { mutableStateOf(state.currentUser.city.ifBlank { "Bengaluru" }) }
    var vehicleType by remember { mutableStateOf(VehicleType.BIKE) }
    var targetDistance by remember { mutableStateOf("180") }
    var difficulty by remember { mutableStateOf(RideDifficulty.MODERATE) }
    var vibe by remember { mutableStateOf("Scenic twisties, sunrise viewpoint & great breakfast stop") }

    // Advisor inputs
    val myVehicles = remember(state.vehicles, state.currentUserId) {
        state.vehicles.filter { it.ownerId == state.currentUserId }
    }
    var selectedVehicle by remember(myVehicles, initialVehicleId) {
        mutableStateOf(
            myVehicles.find { it.id == initialVehicleId } ?: myVehicles.firstOrNull()
        )
    }
    var customMachine by remember { mutableStateOf(selectedVehicle?.let { "${it.year} ${it.make} ${it.model}" } ?: "Royal Enfield Himalayan 450") }
    var advisorMode by remember { mutableStateOf("Service Checklist") }
    var budgetInr by remember { mutableStateOf("15000") }
    var advisorQuestion by remember { mutableStateOf("What should I inspect before a 400 km ghat weekend ride?") }

    var pendingGpxPlan by remember { mutableStateOf<AiRoutePlan?>(null) }
    val exportGpxLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/gpx+xml")
    ) { uri ->
        val plan = pendingGpxPlan
        if (uri != null && plan != null) {
            runCatching {
                val xml = GpxCodec.buildGpxXml(plan.title, plan.routeSummary, plan.waypoints, emptyList())
                context.contentResolver.openOutputStream(uri)?.use { it.write(xml.toByteArray()) }
                onShowToast("GPX file exported!")
            }.onFailure {
                onShowToast("Could not write GPX file")
            }
        }
        pendingGpxPlan = null
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "RideCircle AI Co-Pilot",
            subtitle = "Route Planner, Maintenance & Gear Advisor",
            onBack = onBack
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = RideOrange
        ) {
            listOf(
                "AI Route Planner" to Icons.Default.AutoAwesome,
                "Maintenance & Gear" to Icons.Default.BuildCircle
            ).forEachIndexed { idx, (label, icon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selectedTab == idx) RideOrange else TextSecondary) },
                    text = {
                        Text(
                            label,
                            color = if (selectedTab == idx) RideOrange else TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = RideMotion.innerTabContentTransform(),
            modifier = Modifier.weight(1f),
            label = "ai_studio_tabs"
        ) { tab ->
            if (tab == 0) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeaderWithIcon(Icons.Default.Route, "Build a Weekend Route", RideOrangeBright)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    VehicleType.entries.forEach { vt ->
                                        FilterChip(
                                            selected = vehicleType == vt,
                                            onClick = {
                                                vehicleType = vt
                                                targetDistance = if (vt == VehicleType.BICYCLE) "65" else "180"
                                            },
                                            leadingIcon = { Icon(vt.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                            label = { Text(vt.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RideOrange,
                                                selectedLabelColor = Color.White,
                                                containerColor = ElevatedCardHigh
                                            )
                                        )
                                    }
                                }
                                GooglePlacesAutocompleteField(
                                    value = city,
                                    onValueChange = { city = it },
                                    label = "Start City",
                                    placeholder = "Search start city via Google Places...",
                                    bias = com.example.network.PlaceSearchBias.CITY_OR_AREA,
                                    testTag = "ai_route_start_city_input",
                                    onPlaceSelected = { details ->
                                        city = details.city.ifBlank { details.name }
                                    }
                                )
                                OutlinedTextField(
                                    value = targetDistance,
                                    onValueChange = { targetDistance = it.filter(Char::isDigit) },
                                    label = { Text("Distance (km)") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(RideDifficulty.entries) { d ->
                                        FilterChip(
                                            selected = difficulty == d,
                                            onClick = { difficulty = d },
                                            label = { Text(d.label) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RideOrange,
                                                selectedLabelColor = Color.White,
                                                containerColor = ElevatedCardHigh
                                            )
                                        )
                                    }
                                }
                                OutlinedTextField(
                                    value = vibe,
                                    onValueChange = { vibe = it },
                                    label = { Text("Route Vibe / Stops") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Button(
                                    onClick = {
                                        aiViewModel.generateRoutePlan(
                                            city = city.ifBlank { "Bengaluru" },
                                            vehicleType = vehicleType,
                                            targetDistanceKm = targetDistance.toIntOrNull() ?: 120,
                                            difficulty = difficulty,
                                            vibe = vibe
                                        )
                                    },
                                    enabled = routeState !is AiRouteUiState.Loading,
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_generate_route_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (routeState is AiRouteUiState.Loading) "Planning Route..." else "Generate AI Route Plan",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    when (val rs = routeState) {
                        is AiRouteUiState.Idle -> {
                            item {
                                EmptyStateView(
                                    icon = Icons.Default.Explore,
                                    title = "Ready to plan your next ride",
                                    subtitle = "Pick Motorcycle or Bicycle, set your distance & city, and get real waypoints, café stops, packing tips, and one-tap Ride creation."
                                )
                            }
                        }
                        is AiRouteUiState.Loading -> {
                            item {
                                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(20.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        CircularProgressIndicator(color = RideOrange, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                                        Column {
                                            Text("Mapping scenic stops & waypoints...", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            Text("Tailoring route for ${vehicleType.label.lowercase()} around $city", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                    }
                                }
                            }
                        }
                        is AiRouteUiState.Error -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = StatusRedDim,
                                    border = BorderStroke(1.dp, StatusRed),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconTextRow(Icons.Default.ErrorOutline, "AI Route Planner Error", StatusRed, StatusRed)
                                        Text(rs.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }
                        }
                        is AiRouteUiState.Success -> {
                            val plan = rs.plan
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.55f))
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill("${plan.distanceKm} km", RideOrangeDim, RideOrangeBright, Icons.Default.Route)
                                            StatusPill(plan.bestStartTime, ElevatedCardHigh, TextPrimary, Icons.Default.Schedule)
                                            StatusPill(formatInrFull(plan.estimatedCostInr), StatusGreenDim, StatusGreen, Icons.Default.Payments)
                                        }
                                        Text(plan.title, style = MaterialTheme.typography.titleLarge, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text(plan.routeSummary, style = MaterialTheme.typography.bodyMedium, color = RideOrangeBright)
                                        IconTextRow(Icons.Default.Place, "Meetup: ${plan.meetingPoint}")
                                        IconTextRow(Icons.Default.Speed, "Pace: ${plan.ridingStyle}")
                                        Surface(color = RideAmberDim, shape = RoundedCornerShape(12.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Icon(Icons.Default.WbSunny, contentDescription = null, tint = RideAmber, modifier = Modifier.size(18.dp))
                                                Text(plan.roadAndWeatherNote, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                            }
                                        }

                                        if (plan.waypoints.isNotEmpty()) {
                                            SectionHeaderWithIcon(Icons.Default.PinDrop, "Waypoints (${plan.waypoints.size})", RideOrangeBright)
                                            plan.waypoints.forEach { wp ->
                                                Surface(color = ElevatedCardHigh, shape = RoundedCornerShape(10.dp)) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                        horizontalArrangement = Arrangement.SpaceBetween,
                                                        verticalAlignment = Alignment.CenterVertically
                                                    ) {
                                                        Column(modifier = Modifier.weight(1f)) {
                                                            Text(wp.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                                            Text("${wp.type.label} • ${wp.distanceKm} km", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                        }
                                                        Text(wp.etaLabel, style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                                    }
                                                }
                                            }
                                        }

                                        if (plan.packingTips.isNotEmpty()) {
                                            SectionHeaderWithIcon(Icons.Default.Checklist, "Packing & Prep Tips", StatusGreen)
                                            plan.packingTips.forEach { tip ->
                                                IconTextRow(Icons.Default.CheckCircle, tip, StatusGreen, TextPrimary)
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = { onCreateRideFromPlan(plan, difficulty) },
                                                modifier = Modifier.weight(1.3f).height(48.dp).testTag("ai_create_ride_from_plan_btn"),
                                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Default.AddRoad, contentDescription = null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Create Ride", fontWeight = FontWeight.Bold, maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    pendingGpxPlan = plan
                                                    exportGpxLauncher.launch("${plan.title.lowercase().replace(Regex("[^a-z0-9]+"), "_")}.gpx")
                                                },
                                                modifier = Modifier.weight(1f).height(48.dp),
                                                shape = RoundedCornerShape(12.dp)
                                            ) {
                                                Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Export GPX", maxLines = 1)
                                            }
                                        }
                                        OutlinedButton(
                                            onClick = { NativeIntents.openMapsDirections(context, plan.meetingPoint) },
                                            modifier = Modifier.fillMaxWidth().height(48.dp),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(18.dp), tint = RideOrangeBright)
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open Meetup in Google Maps", color = RideOrangeBright)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeaderWithIcon(Icons.Default.BuildCircle, "Maintenance & Gear Advisor", RideOrangeBright)

                                val modes = listOf("Service Checklist", "Symptom Diagnosis", "Gear & Mod Fitment")
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(modes) { m ->
                                        FilterChip(
                                            selected = advisorMode == m,
                                            onClick = {
                                                advisorMode = m
                                                advisorQuestion = when (m) {
                                                    "Service Checklist" -> "Give me a complete pre-tour maintenance checklist & intervals for this machine."
                                                    "Symptom Diagnosis" -> "Chain noise and slight front brake squeal after riding in rain — what should I check?"
                                                    else -> "Suggest the best riding gear & essential mods within my budget."
                                                }
                                            },
                                            label = { Text(m) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RideOrange,
                                                selectedLabelColor = Color.White,
                                                containerColor = ElevatedCardHigh
                                            )
                                        )
                                    }
                                }

                                if (myVehicles.isNotEmpty()) {
                                    Text("Select from Your Garage", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(myVehicles, key = { it.id }) { v ->
                                            FilterChip(
                                                selected = selectedVehicle?.id == v.id,
                                                onClick = {
                                                    selectedVehicle = v
                                                    customMachine = "${v.year} ${v.make} ${v.model} (${v.type.label})"
                                                },
                                                leadingIcon = { Icon(v.type.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                label = { Text(v.name) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = RideAmber,
                                                    selectedLabelColor = AsphaltBlack,
                                                    containerColor = ElevatedCardHigh
                                                )
                                            )
                                        }
                                    }
                                }

                                OutlinedTextField(
                                    value = customMachine,
                                    onValueChange = { customMachine = it },
                                    label = { Text("Motorcycle / Bicycle Model") },
                                    modifier = Modifier.fillMaxWidth(),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp)
                                )

                                if (advisorMode == "Gear & Mod Fitment") {
                                    OutlinedTextField(
                                        value = budgetInr,
                                        onValueChange = { budgetInr = it.filter(Char::isDigit) },
                                        label = { Text("Budget (INR)") },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }

                                OutlinedTextField(
                                    value = advisorQuestion,
                                    onValueChange = { advisorQuestion = it },
                                    label = { Text("Ask Mechanic / Gear Specialist") },
                                    modifier = Modifier.fillMaxWidth(),
                                    minLines = 2,
                                    shape = RoundedCornerShape(12.dp)
                                )

                                Button(
                                    onClick = {
                                        aiViewModel.askMaintenanceOrGearAdvisor(
                                            mode = advisorMode,
                                            machineSummary = customMachine.ifBlank { "Motorcycle" },
                                            odometerKm = selectedVehicle?.odometerKm ?: 5000,
                                            budgetInr = if (advisorMode == "Gear & Mod Fitment") budgetInr else "",
                                            question = advisorQuestion
                                        )
                                    },
                                    enabled = advisorState !is AiAdvisorUiState.Loading && advisorState !is AiAdvisorUiState.Streaming,
                                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("ai_ask_advisor_btn"),
                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (advisorState is AiAdvisorUiState.Loading || advisorState is AiAdvisorUiState.Streaming) "Analyzing..." else "Ask AI Advisor",
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    when (val adv = advisorState) {
                        is AiAdvisorUiState.Idle -> {
                            item {
                                EmptyStateView(
                                    icon = Icons.Default.BuildCircle,
                                    title = "Garage Mechanic & Gear Co-Pilot",
                                    subtitle = "Get tailored service intervals, symptom troubleshooting, torque/PSI guidance, and gear/accessory recommendations."
                                )
                            }
                        }
                        is AiAdvisorUiState.Loading -> {
                            item {
                                Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, modifier = Modifier.fillMaxWidth()) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        CircularProgressIndicator(color = RideOrange, modifier = Modifier.size(24.dp), strokeWidth = 3.dp)
                                        Text("Consulting workshop specs & gear catalog...", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                }
                            }
                        }
                        is AiAdvisorUiState.Streaming -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.5f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            CircularProgressIndicator(color = RideOrange, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                                            Text("Live AI Response", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                        }
                                        Text(adv.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                }
                            }
                        }
                        is AiAdvisorUiState.Success -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.6f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill("$advisorMode Ready", StatusGreenDim, StatusGreen, Icons.Default.Verified)
                                            TextButton(
                                                onClick = { NativeIntents.shareText(context, "RideCircle AI $advisorMode", adv.text) }
                                            ) {
                                                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp), tint = RideOrangeBright)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Share", color = RideOrangeBright)
                                            }
                                        }
                                        Text(adv.text, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                    }
                                }
                            }
                        }
                        is AiAdvisorUiState.Error -> {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = StatusRedDim,
                                    border = BorderStroke(1.dp, StatusRed),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        IconTextRow(Icons.Default.ErrorOutline, "AI Advisor Error", StatusRed, StatusRed)
                                        Text(adv.message, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
