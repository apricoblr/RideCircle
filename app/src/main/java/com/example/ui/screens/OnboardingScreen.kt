package com.example.ui.screens

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Group
import com.example.data.GroupType
import com.example.hardware.CityGeoCatalog
import com.example.hardware.CityLocationHelper
import com.example.hardware.DetectedUserLocation
import com.example.ui.components.RidePhoto
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

object OnboardingCatalog {
    const val MACHINE_MOTORCYCLES = "Motorcycles"
    const val MACHINE_BICYCLES = "Bicycles"
    const val MACHINE_BOTH = "Both (Moto & Bicycle)"

    val machineTypes: List<String> = listOf(
        MACHINE_MOTORCYCLES,
        MACHINE_BICYCLES,
        MACHINE_BOTH
    )

    fun stylesForMachineType(machineType: String): List<String> = when (machineType) {
        MACHINE_MOTORCYCLES -> listOf(
            "ADV & Off-Road",
            "Highway Touring",
            "Cruiser & Weekend Runs",
            "Track & Sport Riding",
            "Cafe Racer & Urban"
        )
        MACHINE_BICYCLES -> listOf(
            "Gravel & Trail Cycling",
            "MTB & Singletrack",
            "Road Peloton & Brevets",
            "Bikepacking & Touring",
            "Urban Commute & Fitness"
        )
        else -> listOf(
            "ADV & Off-Road",
            "Highway Touring",
            "Gravel & MTB Cycling",
            "Road Peloton & Track",
            "Cruiser & Bikepacking"
        )
    }

    private fun matchesMachineType(group: Group, machineType: String): Boolean = when (machineType) {
        MACHINE_MOTORCYCLES -> group.type == GroupType.BIKE || group.type == GroupType.MIXED
        MACHINE_BICYCLES -> group.type == GroupType.BICYCLE || group.type == GroupType.MIXED
        else -> true
    }

    /**
     * - When [query] is non-blank: searches ALL circles across ALL cities irrespective of user location.
     * - When [query] is blank: filters by [machineType], placing circles in [userCity] first,
     *   followed by circles nearest to [userCity] / ([userLat], [userLon]).
     */
    fun filterGroups(
        groups: List<Group>,
        machineType: String,
        query: String = "",
        userCity: String? = null,
        userLat: Double? = null,
        userLon: Double? = null
    ): List<Group> {
        val trimmed = query.trim()
        if (trimmed.isNotEmpty()) {
            return groups
                .filter { g ->
                    g.name.contains(trimmed, ignoreCase = true) ||
                        g.city.contains(trimmed, ignoreCase = true) ||
                        g.type.label.contains(trimmed, ignoreCase = true)
                }
                .sortedWith(
                    compareBy<Group>(
                        { !it.name.startsWith(trimmed, ignoreCase = true) },
                        { !it.name.contains(trimmed, ignoreCase = true) },
                        { !matchesMachineType(it, machineType) },
                        { it.name.lowercase() }
                    )
                )
        }

        val byMachine = groups.filter { matchesMachineType(it, machineType) }
        val hasLocationContext = !userCity.isNullOrBlank() || (userLat != null && userLon != null)
        if (!hasLocationContext) return byMachine

        return byMachine.sortedWith(
            compareBy<Group>(
                { !CityGeoCatalog.isSameCity(it.city, userCity) },
                { CityGeoCatalog.distanceKmToGroupCity(it.city, userCity, userLat, userLon) ?: Double.MAX_VALUE },
                { -it.memberCount }
            )
        )
    }

    fun proximityLabel(
        groupCity: String,
        userCity: String?,
        userLat: Double? = null,
        userLon: Double? = null
    ): String? {
        if (userCity.isNullOrBlank() && (userLat == null || userLon == null)) return null
        if (CityGeoCatalog.isSameCity(groupCity, userCity)) {
            return if (!userCity.isNullOrBlank()) "In $userCity" else "In your city"
        }
        val km = CityGeoCatalog.distanceKmToGroupCity(groupCity, userCity, userLat, userLon) ?: return null
        val rounded = km.roundToInt()
        return if (rounded <= 25) "Near ${userCity ?: "you"}" else "~$rounded km away"
    }
}

@Composable
fun OnboardingScreen(
    groups: List<Group>,
    isSigningIn: Boolean = false,
    authError: String? = null,
    onFinish: (selectedStyle: String, selectedGroupIds: Set<String>, detectedCity: String?) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var step by remember { mutableIntStateOf(0) } // 0: Welcome, 1: How do you roll, 2: Suggested Circles
    var riderType by remember { mutableStateOf(OnboardingCatalog.MACHINE_BOTH) }
    val availableStyles = remember(riderType) { OnboardingCatalog.stylesForMachineType(riderType) }
    var riderStyle by remember { mutableStateOf(availableStyles.first()) }
    var searchQuery by remember { mutableStateOf("") }
    var detectedLocation by remember { mutableStateOf<DetectedUserLocation?>(null) }
    var isDetectingLocation by remember { mutableStateOf(false) }
    var hasPromptedLocation by remember { mutableStateOf(false) }
    var locationPermissionDenied by remember { mutableStateOf(false) }
    var userEditedGroupSelection by remember { mutableStateOf(false) }

    var selectedGroups by remember {
        mutableStateOf(
            groups.take(3).map { it.id }.toSet()
        )
    }

    fun refreshUserLocation() {
        if (isDetectingLocation) return
        scope.launch {
            isDetectingLocation = true
            val found = CityLocationHelper.detectUserCity(context)
            detectedLocation = found
            isDetectingLocation = false
            if (found != null && !userEditedGroupSelection) {
                val ranked = OnboardingCatalog.filterGroups(
                    groups = groups,
                    machineType = riderType,
                    userCity = found.city,
                    userLat = found.latitude,
                    userLon = found.longitude
                )
                if (ranked.isNotEmpty()) {
                    selectedGroups = ranked.take(3).map { it.id }.toSet()
                }
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            locationPermissionDenied = false
            refreshUserLocation()
        } else {
            locationPermissionDenied = true
            isDetectingLocation = false
        }
    }

    LaunchedEffect(step) {
        if (step == 2 && detectedLocation == null && !isDetectingLocation) {
            if (CityLocationHelper.hasLocationPermission(context)) {
                refreshUserLocation()
            } else if (!hasPromptedLocation) {
                hasPromptedLocation = true
                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }

    val filteredGroups = remember(groups, riderType, searchQuery, detectedLocation) {
        OnboardingCatalog.filterGroups(
            groups = groups,
            machineType = riderType,
            query = searchQuery,
            userCity = detectedLocation?.city,
            userLat = detectedLocation?.latitude,
            userLon = detectedLocation?.longitude
        )
    }

    fun selectMachineType(newType: String) {
        if (riderType == newType) return
        riderType = newType
        val nextStyles = OnboardingCatalog.stylesForMachineType(newType)
        if (riderStyle !in nextStyles) {
            riderStyle = nextStyles.first()
        }
        val matchingGroups = OnboardingCatalog.filterGroups(
            groups = groups,
            machineType = newType,
            userCity = detectedLocation?.city,
            userLat = detectedLocation?.latitude,
            userLon = detectedLocation?.longitude
        )
        val matchingIds = matchingGroups.map { it.id }.toSet()
        val kept = selectedGroups.intersect(matchingIds)
        selectedGroups = kept.ifEmpty { matchingGroups.take(3).map { it.id }.toSet() }
        searchQuery = ""
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(RideOrangeDim.copy(alpha = 0.45f), AsphaltBlack, AsphaltBlack)
                )
            )
            .safeDrawingPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Top bar with step dots + Skip (triggers Google Sign-In when unauthenticated)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (step == idx) 24.dp else 8.dp)
                                .clip(CircleShape)
                                .background(if (step == idx) RideOrange else SubtleBorder)
                        )
                    }
                }
                TextButton(
                    onClick = { onFinish(riderStyle, selectedGroups, detectedLocation?.city) },
                    enabled = !isSigningIn,
                    modifier = Modifier.testTag("onboarding_skip")
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            color = RideOrange,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Signing in…", color = RideOrangeBright)
                    } else {
                        Text("Skip", color = TextSecondary)
                    }
                }
            }

            if (!authError.isNullOrBlank()) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StatusRed.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.ErrorOutline,
                            contentDescription = null,
                            tint = StatusRed,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = authError,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            AnimatedContent(
                targetState = step,
                modifier = Modifier.weight(1f),
                label = "onboarding_step"
            ) { currentStep ->
                when (currentStep) {
                    0 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Spacer(Modifier.height(12.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(250.dp)
                            ) {
                                RidePhoto(
                                    url = "rc://hero/ridecircle_hero",
                                    contentDescription = "Indian highway riders",
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(24.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(Color.Transparent, AsphaltBlack.copy(alpha = 0.85f))
                                            )
                                        )
                                )
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(18.dp)
                                ) {
                                    StatusPill("INDIA'S TWO-WHEEL COMMUNITY", RideOrangeDim, RideOrangeBright)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = "RideCircle",
                                        style = MaterialTheme.typography.displaySmall,
                                        color = TextPrimary
                                    )
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "Every Dawn Run, Trail & Wrench Session in One Circle",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = "Join riding clubs across India, plan multi-waypoint routes, log your garage maintenance, and discover trusted mechanics.",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = TextSecondary
                                )
                            }

                            Button(
                                onClick = { step = 1 },
                                enabled = !isSigningIn,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("onboarding_get_started"),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Get Started", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.ArrowForward, contentDescription = null)
                            }
                        }
                    }

                    1 -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(14.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = "How do you roll?",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = TextPrimary
                                        )
                                        Text(
                                            text = "Pick your machine preference and primary style so we tailor your styles, circles, and rides.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = TextSecondary
                                        )
                                    }
                                }

                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Machine Type", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                                        OnboardingCatalog.machineTypes.forEachIndexed { idx, t ->
                                            val sel = riderType == t
                                            val typeIcon = when (t) {
                                                OnboardingCatalog.MACHINE_MOTORCYCLES -> Icons.Default.TwoWheeler
                                                OnboardingCatalog.MACHINE_BICYCLES -> Icons.Default.PedalBike
                                                else -> Icons.Default.Commute
                                            }
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { selectMachineType(t) }
                                                    .testTag("onboarding_machine_$idx"),
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (sel) RideOrangeDim else ElevatedCard,
                                                border = BorderStroke(1.dp, if (sel) RideOrange else SubtleBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(16.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.SpaceBetween
                                                ) {
                                                    Row(
                                                        modifier = Modifier.weight(1f),
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                                    ) {
                                                        Icon(typeIcon, contentDescription = null, tint = if (sel) RideOrange else TextSecondary)
                                                        Text(t, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                    if (sel) {
                                                        Spacer(Modifier.width(8.dp))
                                                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RideOrange)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text("Primary Style", style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                                        @OptIn(ExperimentalLayoutApi::class)
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            availableStyles.forEach { s ->
                                                val sel = riderStyle == s
                                                val styleIcon = when {
                                                    s.contains("ADV") || s.contains("MTB") -> Icons.Default.Terrain
                                                    s.contains("Highway") || s.contains("Touring") || s.contains("Bikepacking") -> Icons.Default.Route
                                                    s.contains("Track") || s.contains("Peloton") -> Icons.Default.SportsScore
                                                    s.contains("Gravel") || s.contains("Trail") -> Icons.Default.PedalBike
                                                    s.contains("Cruiser") || s.contains("Cafe") -> Icons.Default.TwoWheeler
                                                    else -> Icons.Default.Explore
                                                }
                                                FilterChip(
                                                    selected = sel,
                                                    onClick = { riderStyle = s },
                                                    leadingIcon = { Icon(styleIcon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                                    label = { Text(s) },
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = RideOrange,
                                                        selectedLabelColor = Color.White,
                                                        containerColor = ElevatedCard,
                                                        labelColor = TextSecondary
                                                    )
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { step = 0 },
                                    modifier = Modifier.weight(1f).height(50.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("Back", maxLines = 1) }
                                Button(
                                    onClick = { step = 2 },
                                    modifier = Modifier
                                        .weight(2f)
                                        .height(50.dp)
                                        .testTag("onboarding_next_groups"),
                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("Next: Pick Groups", maxLines = 1, overflow = TextOverflow.Ellipsis) }
                            }
                        }
                    }

                    else -> {
                        val isSearching = searchQuery.isNotBlank()
                        val cityLabel = detectedLocation?.city
                        val filterLabel = when (riderType) {
                            OnboardingCatalog.MACHINE_MOTORCYCLES -> "Motorcycle & mixed circles"
                            OnboardingCatalog.MACHINE_BICYCLES -> "Bicycle & mixed circles"
                            else -> "All motorcycle & bicycle circles"
                        }
                        val headerTitle = when {
                            isSearching -> "Search Circles"
                            !cityLabel.isNullOrBlank() -> "Suggested Circles near $cityLabel"
                            else -> "Suggested Circles"
                        }
                        val headerSubtitle = when {
                            isSearching -> "Showing all matching circles across every city"
                            !cityLabel.isNullOrBlank() -> "$filterLabel • $cityLabel & nearby cities first"
                            else -> "$filterLabel • Tap to join"
                        }

                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = headerTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = TextPrimary
                                )
                                Text(
                                    text = headerSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary
                                )
                                Spacer(Modifier.height(8.dp))

                                // Live location status / detect city chip
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(
                                        1.dp,
                                        if (!cityLabel.isNullOrBlank()) RideOrange.copy(alpha = 0.45f) else SubtleBorder
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(enabled = !isDetectingLocation) {
                                            if (CityLocationHelper.hasLocationPermission(context)) {
                                                refreshUserLocation()
                                            } else {
                                                locationPermissionLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                                            }
                                        }
                                        .testTag("onboarding_detect_location")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (isDetectingLocation) {
                                            CircularProgressIndicator(
                                                color = RideOrange,
                                                strokeWidth = 2.dp,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Detecting your city for nearby circles…",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                modifier = Modifier.weight(1f)
                                            )
                                        } else if (!cityLabel.isNullOrBlank()) {
                                            Icon(
                                                Icons.Default.MyLocation,
                                                contentDescription = "Detected location",
                                                tint = RideOrangeBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = "Your location: $cityLabel",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Refresh",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RideOrangeBright
                                            )
                                        } else {
                                            Icon(
                                                Icons.Default.LocationOn,
                                                contentDescription = "Enable location",
                                                tint = RideOrangeBright,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Text(
                                                text = if (locationPermissionDenied) {
                                                    "Location off • Tap to prioritize circles near your city"
                                                } else {
                                                    "Tap to detect your city & show nearby circles first"
                                                },
                                                style = MaterialTheme.typography.bodySmall,
                                                color = TextSecondary,
                                                modifier = Modifier.weight(1f),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "Locate",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = RideOrangeBright,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    placeholder = { Text("Search all circles by name or city…") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.Search,
                                            contentDescription = "Search groups",
                                            tint = RideOrangeBright
                                        )
                                    },
                                    trailingIcon = {
                                        if (searchQuery.isNotEmpty()) {
                                            IconButton(onClick = { searchQuery = "" }) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Clear search",
                                                    tint = TextSecondary
                                                )
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedBorderColor = RideOrange,
                                        unfocusedBorderColor = SubtleBorder,
                                        focusedContainerColor = ElevatedCard,
                                        unfocusedContainerColor = ElevatedCard,
                                        focusedTextColor = TextPrimary,
                                        unfocusedTextColor = TextPrimary
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("onboarding_group_search")
                                )
                                Spacer(Modifier.height(12.dp))
                                if (filteredGroups.isEmpty()) {
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = ElevatedCard,
                                        border = BorderStroke(1.dp, SubtleBorder),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(20.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(Icons.Default.SearchOff, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(32.dp))
                                            Text("No circles match \"$searchQuery\"", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            TextButton(onClick = { searchQuery = "" }) {
                                                Text("Clear Search", color = RideOrangeBright)
                                            }
                                        }
                                    }
                                } else {
                                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        items(filteredGroups, key = { it.id }) { g ->
                                            val isSel = g.id in selectedGroups
                                            val proximity = OnboardingCatalog.proximityLabel(
                                                groupCity = g.city,
                                                userCity = detectedLocation?.city,
                                                userLat = detectedLocation?.latitude,
                                                userLon = detectedLocation?.longitude
                                            )
                                            val isLocalCity = CityGeoCatalog.isSameCity(g.city, detectedLocation?.city)
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        userEditedGroupSelection = true
                                                        selectedGroups = if (isSel) selectedGroups - g.id else selectedGroups + g.id
                                                    },
                                                shape = RoundedCornerShape(16.dp),
                                                color = if (isSel) RideOrangeDim.copy(alpha = 0.6f) else ElevatedCard,
                                                border = BorderStroke(1.dp, if (isSel) RideOrange else SubtleBorder)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(12.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    RidePhoto(
                                                        url = g.coverImage,
                                                        contentDescription = g.name,
                                                        modifier = Modifier.size(58.dp),
                                                        shape = RoundedCornerShape(12.dp)
                                                    )
                                                    Spacer(Modifier.width(12.dp))
                                                    Column(
                                                        modifier = Modifier.weight(1f),
                                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                                    ) {
                                                        Text(
                                                            g.name,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            color = TextPrimary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            "${g.city} • ${g.type.label} • ${g.memberCount} members",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = TextSecondary,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        if (!proximity.isNullOrBlank()) {
                                                            Text(
                                                                text = proximity,
                                                                style = MaterialTheme.typography.labelSmall,
                                                                color = if (isLocalCity) StatusGreen else RideOrangeBright,
                                                                fontWeight = if (isLocalCity) FontWeight.Bold else FontWeight.Medium
                                                            )
                                                        }
                                                    }
                                                    Checkbox(
                                                        checked = isSel,
                                                        onCheckedChange = { checked ->
                                                            userEditedGroupSelection = true
                                                            selectedGroups = if (checked) selectedGroups + g.id else selectedGroups - g.id
                                                        },
                                                        colors = CheckboxDefaults.colors(checkedColor = RideOrange)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { step = 1 },
                                    enabled = !isSigningIn,
                                    modifier = Modifier.weight(0.9f).height(52.dp),
                                    shape = RoundedCornerShape(14.dp)
                                ) { Text("Back", maxLines = 1) }
                                Button(
                                    onClick = { onFinish(riderStyle, selectedGroups, detectedLocation?.city) },
                                    enabled = !isSigningIn,
                                    modifier = Modifier
                                        .weight(2.1f)
                                        .height(52.dp)
                                        .testTag("onboarding_enter_app"),
                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (isSigningIn) {
                                        CircularProgressIndicator(
                                            color = Color.White,
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text("Signing in…", fontWeight = FontWeight.Bold, maxLines = 1)
                                    } else {
                                        Text(
                                            "Enter RideCircle (${selectedGroups.size})",
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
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
