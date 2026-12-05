package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GaragesDirectoryScreen(
    state: RideCircleUiState,
    onBack: (() -> Unit)? = null,
    isMainTab: Boolean = false,
    onOpenGarageProfile: (String) -> Unit,
    onOpenAddGarage: () -> Unit,
    onOpenBusinessHub: () -> Unit = {},
    onOpenBookingsCart: () -> Unit = {},
    onRefreshPartners: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var showInteractiveMap by remember { mutableStateOf(false) }
    // Top segment: 0 = All, 1 = Stores, 2 = Showrooms, 3 = Service Centres, 4 = Breakdown
    var selectedSegment by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedSubCategory by remember { mutableStateOf("All") }
    var selectedBrand by remember { mutableStateOf("All") }
    var selectedState by remember { mutableStateOf("All") }
    var selectedCity by remember { mutableStateOf("All") }
    var minRating by remember { mutableFloatStateOf(0f) } // 0f = All, 4.5f, 4.7f, 4.9f
    var reviewFilterMode by remember { mutableIntStateOf(0) } // 0 = All, 1 = Has Reviews, 2 = Verified Reviews, 3 = Sort Most Reviewed
    var onlyOpenNow by remember { mutableStateOf(false) }
    var fitsMyGarage by remember { mutableStateOf(false) }
    var filtersExpanded by remember { mutableStateOf(true) }
    var showBreakdownSheet by remember { mutableStateOf(false) }

    val myGarageMakes = remember(state.vehicles, state.currentUserId) {
        state.vehicles.filter { it.ownerId == state.currentUserId }.map { it.make.trim().lowercase() }.distinct()
    }

    // Businesses matching selected top chip (used to build relevant categories/states/cities)
    val segmentMatched = remember(state.garages, selectedSegment) {
        state.garages.filter { g ->
            when (selectedSegment) {
                1 -> PartnerRole.STORE in g.effectiveRoles
                2 -> PartnerRole.SHOWROOM in g.effectiveRoles
                3 -> PartnerRole.MECHANIC in g.effectiveRoles || PartnerRole.TOWING in g.effectiveRoles
                4 -> PartnerRole.TOWING in g.effectiveRoles
                else -> true
            }
        }
    }

    val categoryOptions = remember(segmentMatched) {
        listOf("All") + segmentMatched.flatMap { it.allCategories }.distinct().sorted()
    }
    LaunchedEffect(categoryOptions) {
        if (selectedCategory != "All" && selectedCategory !in categoryOptions) {
            selectedCategory = "All"
            selectedSubCategory = "All"
        }
    }

    val subCategoryOptions = remember(segmentMatched, selectedCategory) {
        val subs = segmentMatched.flatMap { it.subCategoriesFor(selectedCategory) }.distinct().sorted()
        listOf("All") + subs
    }
    LaunchedEffect(subCategoryOptions) {
        if (selectedSubCategory != "All" && selectedSubCategory !in subCategoryOptions) {
            selectedSubCategory = "All"
        }
    }

    val stateOptions = remember(state.garages) {
        listOf("All") + state.garages.map { it.effectiveState }.filter { it.isNotBlank() }.distinct().sorted()
    }

    val cityOptions = remember(state.garages, selectedState) {
        val cities = state.garages
            .filter { selectedState == "All" || it.effectiveState.equals(selectedState, ignoreCase = true) }
            .map { it.city }
            .filter { it.isNotBlank() }
            .distinct()
            .sorted()
        listOf("All") + cities
    }
    LaunchedEffect(cityOptions) {
        if (selectedCity != "All" && selectedCity !in cityOptions) {
            selectedCity = "All"
        }
    }

    val brandOptions = remember(segmentMatched) {
        val brands = segmentMatched
            .flatMap { it.brands }
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("All Vehicles", ignoreCase = true) }
            .distinct()
            .sorted()
        listOf("All") + brands
    }
    LaunchedEffect(brandOptions) {
        if (selectedBrand != "All" && selectedBrand !in brandOptions) {
            selectedBrand = "All"
        }
    }

    val activeFilterCount = listOf(
        selectedCategory != "All",
        selectedSubCategory != "All",
        selectedBrand != "All",
        selectedState != "All",
        selectedCity != "All",
        minRating > 0f,
        reviewFilterMode != 0,
        onlyOpenNow,
        fitsMyGarage
    ).count { it }

    fun resetFilters() {
        searchQuery = ""
        selectedSegment = 0
        selectedCategory = "All"
        selectedSubCategory = "All"
        selectedBrand = "All"
        selectedState = "All"
        selectedCity = "All"
        minRating = 0f
        reviewFilterMode = 0
        onlyOpenNow = false
        fitsMyGarage = false
    }

    val filtered = remember(
        segmentMatched, searchQuery, selectedCategory, selectedSubCategory, selectedBrand,
        selectedState, selectedCity, minRating, reviewFilterMode, onlyOpenNow, fitsMyGarage, myGarageMakes
    ) {
        val q = searchQuery.trim()
        val list = segmentMatched.filter { g ->
            val qOk = q.isEmpty() ||
                g.name.contains(q, ignoreCase = true) ||
                g.city.contains(q, ignoreCase = true) ||
                g.effectiveState.contains(q, ignoreCase = true) ||
                g.address.contains(q, ignoreCase = true) ||
                g.tagline.contains(q, ignoreCase = true) ||
                g.brands.any { it.contains(q, ignoreCase = true) } ||
                g.services.any { it.contains(q, ignoreCase = true) } ||
                g.allCategories.any { it.contains(q, ignoreCase = true) } ||
                g.subCategoriesFor(null).any { it.contains(q, ignoreCase = true) } ||
                g.products.any { it.displayTitle.contains(q, ignoreCase = true) || it.categoryName.contains(q, ignoreCase = true) } ||
                g.showroomUnits.any { it.displayName.contains(q, ignoreCase = true) } ||
                g.serviceMenu.any { it.title.contains(q, ignoreCase = true) }
            val catOk = g.matchesCategoryAndSubCategory(selectedCategory, selectedSubCategory)
            val brandOk = selectedBrand == "All" ||
                g.brands.any { it.equals(selectedBrand, ignoreCase = true) } ||
                g.showroomUnits.any { it.make.equals(selectedBrand, ignoreCase = true) }
            val stateOk = selectedState == "All" || g.effectiveState.equals(selectedState, ignoreCase = true)
            val cityOk = selectedCity == "All" || g.city.equals(selectedCity, ignoreCase = true)
            val ratingOk = g.rating >= minRating
            val reviewsOk = when (reviewFilterMode) {
                1 -> g.reviewCount > 0 || g.reviews.isNotEmpty()
                2 -> g.verifiedReviewsCount > 0
                else -> true
            }
            val openOk = !onlyOpenNow || g.isOpenNow
            val garageOk = !fitsMyGarage || myGarageMakes.isEmpty() ||
                g.brands.any { b -> myGarageMakes.any { mk -> b.contains(mk, ignoreCase = true) } } ||
                g.products.any { p -> p.compatibleMakes.any { cm -> myGarageMakes.any { mk -> cm.contains(mk, ignoreCase = true) } } } ||
                g.showroomUnits.any { u -> myGarageMakes.any { mk -> u.make.contains(mk, ignoreCase = true) } }
            qOk && catOk && brandOk && stateOk && cityOk && ratingOk && reviewsOk && openOk && garageOk
        }
        when {
            reviewFilterMode == 3 -> list.sortedByDescending { maxOf(it.reviewCount, it.reviews.size) }
            minRating > 0f -> list.sortedByDescending { it.rating }
            else -> list
        }
    }

    val listBottomPadding = if (isMainTab) navBarBottomPadding(80.dp) else navBarBottomPadding(16.dp)

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (isMainTab) localizedString(R.string.nav_store) else localizedString(R.string.store_title),
            subtitle = "${filtered.size}/${state.garages.size} listings",
            onBack = onBack,
            actions = {
                IconButton(onClick = onOpenBookingsCart, modifier = Modifier.testTag("directory_cart_btn")) {
                    BadgedBox(
                        badge = {
                            if (state.cartItemCount > 0) {
                                Badge(containerColor = RideOrange) { Text("${state.cartItemCount}") }
                            }
                        }
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Cart & Bookings", tint = RideOrangeBright)
                    }
                }
                IconButton(onClick = { showInteractiveMap = !showInteractiveMap }, modifier = Modifier.testTag("directory_map_toggle_btn")) {
                    Icon(
                        if (showInteractiveMap) Icons.Default.ViewList else Icons.Default.Map,
                        contentDescription = if (showInteractiveMap) "List View" else "Map View",
                        tint = if (showInteractiveMap) StatusGreen else TextPrimary
                    )
                }
                TextButton(
                    onClick = onOpenBusinessHub,
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    modifier = Modifier.testTag("directory_business_hub_btn")
                ) {
                    Text("Hub", color = RideOrange, fontWeight = FontWeight.SemiBold, maxLines = 1)
                }
                IconButton(
                    onClick = onRefreshPartners,
                    enabled = !state.isRefreshingPartners,
                    modifier = Modifier.testTag("directory_refresh_partners_btn")
                ) {
                    if (state.isRefreshingPartners) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = RideOrangeBright
                        )
                    } else {
                        Icon(Icons.Default.Sync, contentDescription = "Sync Stores from Firestore", tint = StatusBlue)
                    }
                }
                IconButton(onClick = { showBreakdownSheet = true }, modifier = Modifier.testTag("breakdown_help_btn")) {
                    Icon(Icons.Default.Sos, contentDescription = "Breakdown SOS", tint = StatusRed)
                }
            }
        )

        // Top Chips for Stores, Showrooms & Service Centres
        val storeCount = remember(state.garages) { state.garages.count { PartnerRole.STORE in it.effectiveRoles } }
        val showroomCount = remember(state.garages) { state.garages.count { PartnerRole.SHOWROOM in it.effectiveRoles } }
        val serviceCount = remember(state.garages) {
            state.garages.count { PartnerRole.MECHANIC in it.effectiveRoles || PartnerRole.TOWING in it.effectiveRoles }
        }
        val towingCount = remember(state.garages) { state.garages.count { PartnerRole.TOWING in it.effectiveRoles } }

        val topSegments = listOf(
            Triple(0, "All (${state.garages.size})", Icons.Default.GridView),
            Triple(1, "Stores ($storeCount)", Icons.Default.Storefront),
            Triple(2, "Showrooms ($showroomCount)", Icons.Default.TwoWheeler),
            Triple(3, "Service Centres ($serviceCount)", Icons.Default.Build),
            Triple(4, "Breakdown ($towingCount)", Icons.Default.LocalShipping)
        )
        LazyRow(
            modifier = Modifier.fillMaxWidth().background(CharcoalSurface).padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(topSegments, key = { it.first }) { (segId, label, icon) ->
                val selected = selectedSegment == segId
                FilterChip(
                    selected = selected,
                    onClick = { selectedSegment = segId },
                    leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text(label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = RideOrange,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White
                    ),
                    modifier = Modifier.testTag("store_segment_chip_$segId")
                )
            }
        }

        // Quick 1-tap showroom shortcuts when Firestore-synced Royal Enfield showrooms are available
        val reCount = remember(segmentMatched) {
            segmentMatched.count { it.brands.any { b -> b.equals("Royal Enfield", ignoreCase = true) } }
        }
        AnimatedVisibility(visible = selectedSegment == 2 && reCount > 0) {
            val blrReCount = remember(segmentMatched) {
                segmentMatched.count {
                    it.city.equals("Bengaluru", ignoreCase = true) &&
                        it.brands.any { b -> b.equals("Royal Enfield", ignoreCase = true) }
                }
            }
            val hydReCount = remember(segmentMatched) {
                segmentMatched.count {
                    it.city.equals("Hyderabad", ignoreCase = true) &&
                        it.brands.any { b -> b.equals("Royal Enfield", ignoreCase = true) }
                }
            }
            LazyRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(ElevatedCard)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    FilterChip(
                        selected = selectedBrand == "Royal Enfield" && selectedCity == "All",
                        onClick = {
                            selectedBrand = if (selectedBrand == "Royal Enfield" && selectedCity == "All") "All" else "Royal Enfield"
                            selectedState = "All"
                            selectedCity = "All"
                        },
                        leadingIcon = { Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("Royal Enfield ($reCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("showroom_quick_re_all")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedBrand == "Royal Enfield" && selectedCity == "Bengaluru",
                        onClick = {
                            selectedBrand = "Royal Enfield"
                            selectedState = "Karnataka"
                            selectedCity = "Bengaluru"
                        },
                        leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("RE Bengaluru ($blrReCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusBlue,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("showroom_quick_re_blr")
                    )
                }
                item {
                    FilterChip(
                        selected = selectedBrand == "Royal Enfield" && selectedCity == "Hyderabad",
                        onClick = {
                            selectedBrand = "Royal Enfield"
                            selectedState = "Telangana"
                            selectedCity = "Hyderabad"
                        },
                        leadingIcon = { Icon(Icons.Default.LocationCity, contentDescription = null, modifier = Modifier.size(15.dp)) },
                        label = { Text("RE Hyderabad ($hydReCount)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = StatusGreen,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.testTag("showroom_quick_re_hyd")
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = listBottomPadding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Search box with live Google Places suggestions
            item {
                var pickedMapPlace by remember { mutableStateOf<com.example.network.PlaceDetails?>(null) }
                val dirContext = LocalContext.current
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    GooglePlacesAutocompleteField(
                        value = searchQuery,
                        onValueChange = {
                            searchQuery = it
                            if (it.isBlank()) pickedMapPlace = null
                        },
                        label = "Search stores, service centres or Google Places",
                        placeholder = "Type workshop, store, brand, city or address...",
                        bias = com.example.network.PlaceSearchBias.ANY,
                        testTag = "directory_search_input",
                        onPlaceSelected = { details ->
                            searchQuery = details.city.ifBlank { details.name }
                            pickedMapPlace = details
                        }
                    )
                    pickedMapPlace?.let { place ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = place.name.ifBlank { place.city },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (place.formattedAddress.isNotBlank()) {
                                        Text(
                                            text = place.formattedAddress,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        com.example.hardware.NativeIntents.openMapsDirections(
                                            dirContext,
                                            place.formattedAddress.ifBlank { place.name },
                                            place.latitude,
                                            place.longitude
                                        )
                                    }
                                ) {
                                    Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp), tint = RideOrangeBright)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Maps", color = RideOrangeBright)
                                }
                            }
                        }
                    }
                }
            }

            // Expandable Multi-Axis Filter Card: Category, Sub-Category, State, City, Rating, Reviews
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, if (activeFilterCount > 0) RideOrange.copy(alpha = 0.45f) else SubtleBorder),
                    modifier = Modifier.animateContentSize()
                ) {
                    val chevronRotation by animateFloatAsState(
                        targetValue = if (filtersExpanded) 180f else 0f,
                        animationSpec = tween(220, easing = FastOutSlowInEasing),
                        label = "filters_chevron"
                    )
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { filtersExpanded = !filtersExpanded }
                                    .testTag("store_filters_toggle"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Default.FilterList, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                                Text(
                                    if (activeFilterCount > 0) "Filters ($activeFilterCount active)" else "Filters",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Default.ExpandMore,
                                    contentDescription = if (filtersExpanded) "Collapse Filters" else "Expand Filters",
                                    tint = TextSecondary,
                                    modifier = Modifier
                                        .size(18.dp)
                                        .graphicsLayer { rotationZ = chevronRotation }
                                )
                            }
                            if (activeFilterCount > 0 || searchQuery.isNotEmpty() || selectedSegment != 0) {
                                Spacer(Modifier.width(8.dp))
                                TextButton(
                                    onClick = { resetFilters() },
                                    modifier = Modifier.testTag("store_reset_filters_btn")
                                ) {
                                    Text("Reset All", color = RideOrangeBright, maxLines = 1)
                                }
                            }
                        }

                        // Quick Toggles row always handy
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            item {
                                FilterChip(
                                    selected = onlyOpenNow,
                                    onClick = { onlyOpenNow = !onlyOpenNow },
                                    leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text("Open Now") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StatusGreen,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    )
                                )
                            }
                            item {
                                FilterChip(
                                    selected = fitsMyGarage,
                                    onClick = { fitsMyGarage = !fitsMyGarage },
                                    leadingIcon = { Icon(Icons.Default.DirectionsBike, contentDescription = null, modifier = Modifier.size(15.dp)) },
                                    label = { Text("Fits My Garage") },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RideOrange,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    )
                                )
                            }
                        }

                        AnimatedVisibility(visible = filtersExpanded) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                // 1. Category Filter
                                Text("Category", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(categoryOptions) { cat ->
                                        FilterChip(
                                            selected = selectedCategory == cat,
                                            onClick = {
                                                selectedCategory = cat
                                                selectedSubCategory = "All"
                                            },
                                            label = { Text(cat) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RideOrange,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("filter_cat_${cat.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }

                                // 2. Sub-Category Filter
                                if (subCategoryOptions.size > 1) {
                                    Text(
                                        if (selectedCategory == "All") "Sub-Category" else "Sub-Category ($selectedCategory)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = RideOrangeBright
                                    )
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(subCategoryOptions) { sub ->
                                            FilterChip(
                                                selected = selectedSubCategory == sub,
                                                onClick = { selectedSubCategory = sub },
                                                label = { Text(sub) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = RideOrange,
                                                    selectedLabelColor = Color.White
                                                ),
                                                modifier = Modifier.testTag("filter_subcat_${sub.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                }

                                // 2b. Brand Filter
                                if (brandOptions.size > 1) {
                                    Text("Brand", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        items(brandOptions) { brand ->
                                            FilterChip(
                                                selected = selectedBrand == brand,
                                                onClick = { selectedBrand = brand },
                                                label = { Text(if (brand == "All") "All Brands" else brand) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = RideOrange,
                                                    selectedLabelColor = Color.White
                                                ),
                                                modifier = Modifier.testTag("filter_brand_${brand.lowercase().replace(" ", "_")}")
                                            )
                                        }
                                    }
                                }

                                // 3. State Filter
                                Text("State", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(stateOptions) { st ->
                                        FilterChip(
                                            selected = selectedState == st,
                                            onClick = { selectedState = st },
                                            label = { Text(if (st == "All") "All States" else st) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RideOrange,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("filter_state_${st.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }

                                // 4. City Filter
                                Text(
                                    if (selectedState == "All") "City" else "City ($selectedState)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = RideOrangeBright
                                )
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    items(cityOptions) { ct ->
                                        FilterChip(
                                            selected = selectedCity == ct,
                                            onClick = { selectedCity = ct },
                                            label = { Text(if (ct == "All") "All Cities" else ct) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = RideOrange,
                                                selectedLabelColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("filter_city_${ct.lowercase().replace(" ", "_")}")
                                        )
                                    }
                                }

                                // 5. Rating Filter
                                Text("Rating", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val ratingOptions = listOf(0f to "All Ratings", 4.5f to "4.5★ & Up", 4.7f to "4.7★ & Up", 4.9f to "4.9★ & Up")
                                    items(ratingOptions) { (threshold, lbl) ->
                                        FilterChip(
                                            selected = minRating == threshold,
                                            onClick = { minRating = threshold },
                                            leadingIcon = if (threshold > 0f) {
                                                { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(lbl) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (threshold > 0f) RideAmber else RideOrange,
                                                selectedLabelColor = if (threshold > 0f) AsphaltBlack else Color.White,
                                                selectedLeadingIconColor = AsphaltBlack
                                            ),
                                            modifier = Modifier.testTag("filter_rating_${threshold}")
                                        )
                                    }
                                }

                                // 6. Reviews Filter
                                Text("Reviews", style = MaterialTheme.typography.labelMedium, color = RideOrangeBright)
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val revOptions = listOf(
                                        0 to "All Reviews",
                                        1 to "Has Reviews",
                                        2 to "Verified Reviews",
                                        3 to "Most Reviewed"
                                    )
                                    items(revOptions) { (mode, lbl) ->
                                        FilterChip(
                                            selected = reviewFilterMode == mode,
                                            onClick = { reviewFilterMode = mode },
                                            leadingIcon = if (mode == 2) {
                                                { Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(15.dp)) }
                                            } else null,
                                            label = { Text(lbl) },
                                            colors = FilterChipDefaults.filterChipColors(
                                                selectedContainerColor = if (mode == 2) StatusGreen else RideOrange,
                                                selectedLabelColor = Color.White,
                                                selectedLeadingIconColor = Color.White
                                            ),
                                            modifier = Modifier.testTag("filter_reviews_$mode")
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Interactive Store Map or Radar Summary
            if (showInteractiveMap) {
                item {
                    InteractiveStoresMapPanel(
                        garages = filtered,
                        onSelectGarage = { g -> onOpenGarageProfile(g.id) }
                    )
                }
            } else {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0E131B),
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth().height(104.dp).clickable { showInteractiveMap = true }
                ) {
                    val radarTransition = rememberInfiniteTransition(label = "store_radar_pulse")
                    val radarPulse by radarTransition.animateFloat(
                        initialValue = 0.25f,
                        targetValue = 1.0f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(2200, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "radar_wave"
                    )
                    Box(modifier = Modifier.fillMaxSize()) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val w = size.width
                            val h = size.height
                            for (i in 1..4) {
                                drawCircle(
                                    color = SubtleBorder.copy(alpha = 0.45f),
                                    radius = (h * 0.25f) * i,
                                    center = Offset(w * 0.5f, h * 0.5f),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f)
                                )
                            }
                            drawCircle(
                                color = RideOrange.copy(alpha = (1f - radarPulse) * 0.45f),
                                radius = h * 0.95f * radarPulse,
                                center = Offset(w * 0.5f, h * 0.5f),
                                style = androidx.compose.ui.graphics.drawscope.Stroke(2.dp.toPx())
                            )
                            filtered.take(8).forEachIndexed { idx, g ->
                                val px = w * (0.14f + ((idx * 17) % 72) / 100f)
                                val py = h * (0.20f + ((idx * 27) % 60) / 100f)
                                val pinColor = when {
                                    g.type == GarageType.TOWING -> StatusRed
                                    PartnerRole.SHOWROOM in g.effectiveRoles -> RideAmber
                                    PartnerRole.STORE in g.effectiveRoles -> StatusGreen
                                    else -> RideOrange
                                }
                                drawCircle(color = pinColor, radius = 7.dp.toPx(), center = Offset(px, py))
                                drawCircle(color = Color.White, radius = 2.5.dp.toPx(), center = Offset(px, py))
                            }
                        }
                        Surface(
                            modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                            color = AsphaltBlack.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            val scopeText = buildString {
                                append("Showing ${filtered.size} ")
                                append(
                                    when (selectedSegment) {
                                        1 -> "stores"
                                        2 -> "showrooms"
                                        3 -> "service centres"
                                        4 -> "breakdown partners"
                                        else -> "stores, showrooms & service centres"
                                    }
                                )
                                if (selectedCity != "All") append(" in $selectedCity")
                                else if (selectedState != "All") append(" in $selectedState")
                                append(" • Tap for Map")
                            }
                            Text(
                                scopeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = TextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            }

            if (state.partnersSyncError != null) {
                item {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = StatusRedDim,
                        border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth().testTag("partners_sync_error_banner")
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.CloudOff, contentDescription = null, tint = StatusRed, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Store Cloud Sync Error",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    state.partnersSyncError,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                            TextButton(onClick = onRefreshPartners) {
                                Text("Retry", color = RideOrangeBright, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    if (state.garages.isEmpty()) {
                        val dbId = remember { context.getString(R.string.firestore_database_id) }
                        EmptyStateView(
                            icon = Icons.Default.CloudSync,
                            title = "No approved stores synced yet",
                            subtitle = "Tap Sync to load approved & published partners from Firestore /partners (DB: $dbId).",
                            actionLabel = if (state.isRefreshingPartners) "Syncing..." else "Sync from Firestore",
                            onAction = onRefreshPartners
                        )
                    } else {
                        EmptyStateView(
                            icon = Icons.Default.Storefront,
                            title = "No stores, showrooms or service centres match",
                            subtitle = "Adjust your category, state, city, rating, or review filters.",
                            actionLabel = "Reset Filters",
                            onAction = { resetFilters() }
                        )
                    }
                }
            } else {
                items(filtered, key = { it.id }) { g ->
                    val newUnitsCount = g.showroomUnits.count { !it.isUsed }
                    val usedUnitsCount = g.showroomUnits.count { it.isUsed }
                    val minProdPrice = g.products.minOfOrNull { it.priceInr }
                    val minUnitPrice = g.showroomUnits.minOfOrNull { it.priceInr }
                    val minSvcPrice = g.serviceMenu.minOfOrNull { it.priceFromInr }
                    val latestReview = g.reviews.firstOrNull()
                    val latestAuthor = latestReview?.let { state.riderById(it.userId)?.name }

                    Surface(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .pressScaleClickable { onOpenGarageProfile(g.id) }
                            .testTag("partner_card_${g.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            // Header: Photo + Badges + Name + Tagline
                            Row(verticalAlignment = Alignment.Top) {
                                RidePhoto(g.photoUrl, g.name, Modifier.size(76.dp), RoundedCornerShape(12.dp))
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        g.effectiveRoles.forEach { role ->
                                            StatusPill(role.label, RideOrangeDim, RideOrangeBright, icon = role.icon)
                                        }
                                        StatusPill(
                                            if (g.isOpenNow) "Open" else "Closed",
                                            if (g.isOpenNow) StatusGreenDim else StatusRedDim,
                                            if (g.isOpenNow) StatusGreen else StatusRed
                                        )
                                        if (g.isOnlineStore) {
                                            StatusPill("Online", StatusGreenDim, StatusGreen)
                                        }
                                        if (g.testRidesAvailable) {
                                            StatusPill("Test Rides", RideAmberDim, RideAmber)
                                        }
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(g.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f, fill = false))
                                        if (g.isVerifiedPartner) {
                                            Icon(Icons.Default.Verified, contentDescription = "Verified Partner", tint = StatusGreen, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                    if (g.tagline.isNotBlank()) {
                                        Text(g.tagline, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }

                            // Location, State, Hours & Website details
                            val locationDisplay = buildString {
                                append(g.city)
                                if (g.effectiveState.isNotBlank()) append(", ${g.effectiveState}")
                                append(" • ${g.distanceKm} km")
                            }
                            IconTextRow(Icons.Default.LocationOn, "$locationDisplay — ${g.address}", iconTint = RideOrangeBright, textColor = TextPrimary)
                            IconTextRow(Icons.Default.AccessTime, "Hours: ${g.hours} • Phone: ${g.phone}")
                            if (g.websiteUrl.isNotBlank()) {
                                IconTextRow(Icons.Default.Language, g.websiteUrl, iconTint = StatusBlue, textColor = StatusBlue)
                            }

                            // Brands & Specialties
                            if (g.brands.isNotEmpty()) {
                                IconTextRow(Icons.Default.Verified, "Brands: ${g.brands.joinToString(", ")}", iconTint = RideOrangeBright, textColor = RideOrangeBright)
                            }
                            if (g.services.isNotEmpty()) {
                                IconTextRow(Icons.Default.Build, "Specialties: ${g.services.joinToString(" • ")}", iconTint = TextSecondary, textColor = TextSecondary)
                            }

                            // Categories & Catalog/Fleet/Service Menu Highlights
                            val displayCategories = g.allCategories.take(4)
                            if (displayCategories.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    displayCategories.forEach { cat ->
                                        StatusPill(cat, ElevatedCardHigh, TextPrimary)
                                    }
                                }
                            }

                            if (g.products.isNotEmpty() || g.showroomUnits.isNotEmpty() || g.serviceMenu.isNotEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = CharcoalSurface,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        if (g.products.isNotEmpty()) {
                                            val previewNames = g.products.take(2).joinToString(" • ") { "${it.displayTitle} (${formatInrFull(it.priceInr)})" }
                                            Text(
                                                "Store (${g.products.size} items${minProdPrice?.let { ", from ${formatInrFull(it)}" } ?: ""}): $previewNames",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (g.showroomUnits.isNotEmpty()) {
                                            val fleetText = buildString {
                                                append("Showroom (${g.showroomUnits.size} units: ")
                                                val parts = listOfNotNull(
                                                    if (newUnitsCount > 0) "$newUnitsCount New" else null,
                                                    if (usedUnitsCount > 0) "$usedUnitsCount Pre-Owned" else null
                                                )
                                                append(parts.joinToString(", "))
                                                if (minUnitPrice != null) append(", from ${formatInrFull(minUnitPrice)}")
                                                append(")")
                                            }
                                            Text(fleetText, style = MaterialTheme.typography.labelSmall, color = RideAmber, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        }
                                        if (g.serviceMenu.isNotEmpty()) {
                                            val svcPreview = g.serviceMenu.take(2).joinToString(" • ") { it.title }
                                            Text(
                                                "Services (${g.serviceMenu.size} packages${minSvcPrice?.let { ", from ${formatInrFull(it)}" } ?: ""}): $svcPreview",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusGreen,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }

                            // Ratings & Reviews Preview Block
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ElevatedCardHigh,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            StatusPill(
                                                if (g.rating > 0f) "★ ${g.rating}" else "New",
                                                RideAmberDim,
                                                RideAmber,
                                                icon = Icons.Default.Star
                                            )
                                            Text(
                                                "${maxOf(g.reviewCount, g.reviews.size)} review(s)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = TextPrimary,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (g.verifiedReviewsCount > 0) {
                                            StatusPill(
                                                "${g.verifiedReviewsCount} verified",
                                                StatusGreenDim,
                                                StatusGreen,
                                                icon = Icons.Default.Verified
                                            )
                                        }
                                    }
                                    if (latestReview != null) {
                                        Text(
                                            "\"${latestReview.comment}\" — ${latestAuthor ?: "Rider"} (${latestReview.date})",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    } else {
                                        Text(
                                            "Be the first verified rider to rate ${g.name}.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted
                                        )
                                    }
                                }
                            }

                            val cardSocials = remember(g.socialLinks, g.websiteUrl) {
                                SocialLinkUtils.mergeWithWebsite(g.socialLinks, g.websiteUrl)
                            }
                            if (cardSocials.isNotEmpty()) {
                                SocialLinksButtonRow(
                                    socialLinks = cardSocials,
                                    compact = true
                                )
                            }

                            // Card Actions Row
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}"))) }
                                        onShowToast("Calling ${g.phone}")
                                    },
                                    modifier = Modifier.height(48.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = "Call", tint = StatusGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Call", maxLines = 1)
                                }
                                if (g.websiteUrl.isNotBlank()) {
                                    OutlinedButton(
                                        onClick = {
                                            val safeUrl = if (g.websiteUrl.startsWith("http", ignoreCase = true)) {
                                                g.websiteUrl
                                            } else "https://${g.websiteUrl}"
                                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(safeUrl))) }
                                                .onFailure { onShowToast("Website: $safeUrl") }
                                        },
                                        modifier = Modifier.height(48.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Icon(Icons.Default.Language, contentDescription = "Website", tint = StatusBlue, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Web", maxLines = 1)
                                    }
                                }
                                Button(
                                    onClick = { onOpenGarageProfile(g.id) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                    contentPadding = PaddingValues(horizontal = 10.dp),
                                    shape = RoundedCornerShape(10.dp)
                                ) {
                                    Text("Full Details", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.width(4.dp))
                                    Icon(Icons.Default.ChevronRight, contentDescription = null, modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showBreakdownSheet) {
        val towingGarages = state.garages.filter { it.type == GarageType.TOWING || it.isOpenNow }
        AlertDialog(
            onDismissRequest = { showBreakdownSheet = false },
            containerColor = CharcoalSurface,
            title = { Text("24x7 Breakdown & Towing Help", color = StatusRed) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Tap to call emergency highway recovery or dispatch flatbed:", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                    towingGarages.take(4).forEach { g ->
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${g.phone}"))
                                runCatching { context.startActivity(dialIntent) }
                                onShowToast("Dialling ${g.name} (${g.phone})")
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.4f))
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Call, contentDescription = "Call", tint = StatusGreen)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    Text("${g.phone} • ${g.city}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showBreakdownSheet = false }) { Text("Close") }
            }
        )
    }
}

private enum class PartnerProfileTab(val label: String) {
    OVERVIEW("Overview"),
    PRODUCTS("Products"),
    FLEET("Fleet"),
    SERVICES("Services"),
    REVIEWS("Reviews")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarageProfileScreen(
    garage: GaragePlace,
    state: RideCircleUiState,
    onBack: () -> Unit,
    onAddReview: (rating: Int, comment: String) -> Unit = { _, _ -> },
    onSubmitPartnerReview: (
        overallRating: Int,
        subRatings: Map<RatingDimension, Int>,
        purchasedOrServicedTag: String,
        comment: String,
        photos: List<String>
    ) -> Unit = { r, _, _, c, _ -> onAddReview(r, c) },
    onToggleHelpfulReview: (reviewId: String) -> Unit = {},
    onReplyToReview: (reviewId: String, replyText: String) -> Unit = { _, _ -> },
    onClaimBusiness: () -> Unit = {},
    onManageCatalog: () -> Unit = {},
    onSubmitInquiry: (vehicleId: String?, inquiryType: String, selectedItems: List<String>, preferredDate: String, notes: String) -> Unit = { _, _, _, _, _ -> },
    onToggleSaveStore: () -> Unit = {},
    onCreateBooking: (BookingType, String?, String, String, String, String, Int, String) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onAddToCart: (itemTitle: String, variant: String, priceInr: Int, photoUrl: String) -> Unit = { _, _, _, _ -> },
    onOpenBookingsCart: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val isOwner = garage.ownerUserId == state.currentUserId
    val isSaved = garage.id in state.savedStoreIds
    val isVerifiedBuyer = remember(state.vehicles, state.gear, garage, state.currentUserId) {
        state.isVerifiedCustomerOf(state.currentUserId, garage)
    }
    val userVehicles = remember(state.vehicles, state.currentUserId) {
        state.vehicles.filter { it.ownerId == state.currentUserId }
    }
    val userMakes = remember(userVehicles) { userVehicles.map { it.make.trim() }.distinct() }

    val availableTabs = remember(garage) {
        buildList {
            add(PartnerProfileTab.OVERVIEW)
            if (PartnerRole.STORE in garage.effectiveRoles || garage.products.isNotEmpty()) add(PartnerProfileTab.PRODUCTS)
            if (PartnerRole.SHOWROOM in garage.effectiveRoles || garage.showroomUnits.isNotEmpty()) add(PartnerProfileTab.FLEET)
            if (PartnerRole.MECHANIC in garage.effectiveRoles || PartnerRole.TOWING in garage.effectiveRoles || garage.serviceMenu.isNotEmpty()) {
                add(PartnerProfileTab.SERVICES)
            }
            add(PartnerProfileTab.REVIEWS)
        }
    }
    var selectedTab by remember(garage.id) { mutableStateOf(PartnerProfileTab.OVERVIEW) }
    var selectedProdCategory by remember(garage.id) { mutableStateOf("All") }
    var fleetFilter by remember(garage.id) { mutableIntStateOf(0) } // 0 All, 1 New, 2 Pre-Owned
    var verifiedReviewsOnly by remember { mutableStateOf(false) }
    var reviewSortMode by remember { mutableIntStateOf(0) } // 0 Recent, 1 Helpful, 2 Highest
    var selectedServiceIds by remember { mutableStateOf(setOf<String>()) }

    var showReviewDialog by remember { mutableStateOf(false) }
    var showInquiryDialog by remember { mutableStateOf(false) }
    var showBookingDialog by remember { mutableStateOf(false) }
    var inquiryTypePrefill by remember { mutableStateOf("") }
    var inquiryItemsPrefill by remember { mutableStateOf<List<String>>(emptyList()) }
    var replyingToReview by remember { mutableStateOf<GarageReview?>(null) }
    val navBottomPad = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = garage.name,
            subtitle = garage.effectiveRoles.joinToString(" • ") { it.label },
            onBack = onBack,
            actions = {
                IconButton(onClick = onToggleSaveStore, modifier = Modifier.testTag("store_bookmark_btn")) {
                    Icon(
                        if (isSaved) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                        contentDescription = "Save Store",
                        tint = if (isSaved) RideAmber else TextPrimary
                    )
                }
                IconButton(onClick = onOpenBookingsCart) {
                    BadgedBox(
                        badge = {
                            if (state.cartItemCount > 0) {
                                Badge(containerColor = RideOrange) { Text("${state.cartItemCount}") }
                            }
                        }
                    ) {
                        Icon(Icons.Default.ShoppingCart, contentDescription = "Cart", tint = RideOrangeBright)
                    }
                }
                if (isOwner) {
                    TextButton(onClick = onManageCatalog, modifier = Modifier.testTag("storefront_manage_btn")) {
                        Text("Manage", color = RideOrange, fontWeight = FontWeight.Bold)
                    }
                }
            }
        )

        ScrollableTabRow(
            selectedTabIndex = availableTabs.indexOf(selectedTab).coerceAtLeast(0),
            containerColor = CharcoalSurface,
            contentColor = RideOrange,
            edgePadding = 12.dp
        ) {
            availableTabs.forEach { tab ->
                val countSuffix = when (tab) {
                    PartnerProfileTab.PRODUCTS -> " (${garage.products.size})"
                    PartnerProfileTab.FLEET -> " (${garage.showroomUnits.size})"
                    PartnerProfileTab.SERVICES -> " (${garage.serviceMenu.size})"
                    PartnerProfileTab.REVIEWS -> " (${garage.reviews.size})"
                    else -> ""
                }
                val isSelected = selectedTab == tab
                Tab(
                    selected = isSelected,
                    onClick = { selectedTab = tab },
                    text = {
                        Text(
                            "${tab.label}$countSuffix",
                            color = if (isSelected) RideOrange else TextSecondary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    },
                    modifier = Modifier.testTag("partner_tab_${tab.name.lowercase()}")
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = RideMotion.innerTabContentTransform(),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = "partner_profile_tab_content"
        ) { activeTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 16.dp + navBottomPad),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                    PartnerProfileTab.OVERVIEW -> {
                    item {
                        RidePhoto(garage.photoUrl, garage.name, Modifier.fillMaxWidth().height(176.dp), RoundedCornerShape(16.dp))
                    }

                    if (isOwner || garage.ownerUserId == null) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCardHigh,
                                border = BorderStroke(1.dp, if (isOwner) RideOrange.copy(alpha = 0.45f) else StatusGreen.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            if (isOwner) "You manage this storefront" else "Own or manage ${garage.name}?",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary
                                        )
                                        Text(
                                            if (isOwner) "Add products by category, update stock & reply to reviews"
                                            else "Claim ownership to manage catalog, showroom stock & replies",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Button(
                                        onClick = if (isOwner) onManageCatalog else onClaimBusiness,
                                        colors = ButtonDefaults.buttonColors(containerColor = if (isOwner) RideOrange else StatusGreen),
                                        modifier = Modifier.height(44.dp).testTag(if (isOwner) "overview_manage_btn" else "claim_this_business_btn")
                                    ) {
                                        Text(if (isOwner) "Manage" else "Claim")
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Surface(shape = RoundedCornerShape(16.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    item { StatusPill("${garage.rating} (${garage.reviewCount})", RideAmberDim, RideAmber, icon = Icons.Default.Star) }
                                    item {
                                        StatusPill(
                                            if (garage.isOpenNow) "Open Now" else "Closed",
                                            if (garage.isOpenNow) StatusGreenDim else StatusRedDim,
                                            if (garage.isOpenNow) StatusGreen else StatusRed
                                        )
                                    }
                                    if (garage.isOnlineStore) item { StatusPill("Online Store", StatusGreenDim, StatusGreen) }
                                    if (garage.testRidesAvailable) item { StatusPill("Test Rides", RideOrangeDim, RideOrangeBright) }
                                    if (garage.financeAvailable) item { StatusPill("Finance Desk", ElevatedCardHigh, TextPrimary) }
                                }
                                if (garage.tagline.isNotBlank()) {
                                    Text(garage.tagline, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
                                }
                                IconTextRow(Icons.Default.LocationOn, garage.address, iconTint = RideOrangeBright, textColor = TextPrimary)
                                IconTextRow(Icons.Default.AccessTime, "Hours: ${garage.hours}")
                                IconTextRow(Icons.Default.Verified, "Brands: ${garage.brands.joinToString(", ")}", iconTint = RideOrangeBright, textColor = RideOrangeBright)
                                IconTextRow(Icons.Default.Build, "Specialties: ${garage.services.joinToString(" • ")}")
                                val partnerSocials = remember(garage.socialLinks, garage.websiteUrl) {
                                    SocialLinkUtils.mergeWithWebsite(garage.socialLinks, garage.websiteUrl)
                                }
                                if (partnerSocials.isNotEmpty()) {
                                    Spacer(Modifier.height(4.dp))
                                    HorizontalDivider(color = SubtleBorder)
                                    Spacer(Modifier.height(4.dp))
                                    SocialLinksButtonRow(
                                        socialLinks = partnerSocials,
                                        title = "Connect & Follow",
                                        verifiedBadge = garage.isVerifiedPartner
                                    )
                                }
                            }
                        }
                    }

                    if (garage.subRatingAverages.isNotEmpty()) {
                        item {
                            SubRatingSummaryCard(garage = garage)
                        }
                    }

                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val query = Uri.encode("${garage.name}, ${garage.address}")
                                    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=$query"))) }
                                        .onFailure { onShowToast("Opening directions to ${garage.name}") }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Directions, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Directions", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${garage.phone}"))) }
                                    onShowToast("Calling ${garage.phone}")
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Call", maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = {
                                    inquiryTypePrefill = ""
                                    inquiryItemsPrefill = emptyList()
                                    showInquiryDialog = true
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("request_quote_btn"),
                                contentPadding = PaddingValues(horizontal = 6.dp),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.RequestQuote, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quote", maxLines = 1)
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = { showBookingDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("book_appointment_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.EventAvailable, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (garage.type == GarageType.SHOWROOM) "Book Test Ride / Appointment" else "Book Service / Workshop Slot",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                PartnerProfileTab.PRODUCTS -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedProdCategory == "All",
                                    onClick = { selectedProdCategory = "All" },
                                    label = { Text("All (${garage.products.size})") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                )
                            }
                            items(garage.productCategories) { cat ->
                                val count = garage.products.count { it.categoryName == cat }
                                FilterChip(
                                    selected = selectedProdCategory == cat,
                                    onClick = { selectedProdCategory = cat },
                                    label = { Text("$cat ($count)") },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                )
                            }
                        }
                    }
                    val visibleProducts = garage.products.filter {
                        selectedProdCategory == "All" || it.categoryName == selectedProdCategory
                    }
                    if (visibleProducts.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.Inventory2,
                                title = "No products added yet",
                                subtitle = if (isOwner) "Use Manage to add products by category." else "Catalog items will appear here soon."
                            )
                        }
                    } else {
                        items(visibleProducts, key = { it.id }) { prod ->
                            val matchingMake = userMakes.firstOrNull { mk ->
                                prod.compatibleMakes.any { cm -> cm.contains(mk, ignoreCase = true) }
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        RidePhoto(prod.galleryPhotos.firstOrNull().orEmpty(), prod.displayTitle, Modifier.size(72.dp), RoundedCornerShape(12.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            FlowRow(
                                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                StatusPill(prod.categoryName, RideOrangeDim, RideOrangeBright)
                                                StatusPill(
                                                    prod.stockStatus.label,
                                                    if (prod.stockStatus == StockStatus.OUT_OF_STOCK) StatusRedDim else StatusGreenDim,
                                                    if (prod.stockStatus == StockStatus.OUT_OF_STOCK) StatusRed else StatusGreen
                                                )
                                            }
                                            Text(prod.displayTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                            if (prod.specsSummary.isNotBlank()) {
                                                Text(prod.specsSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text(formatInrFull(prod.priceInr), style = MaterialTheme.typography.titleSmall, color = StatusGreen, fontWeight = FontWeight.Bold)
                                                if (prod.mrpInr > prod.priceInr) {
                                                    Text(formatInrFull(prod.mrpInr), style = MaterialTheme.typography.labelSmall, color = TextMuted, textDecoration = TextDecoration.LineThrough)
                                                }
                                            }
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(modifier = Modifier.weight(1f)) {
                                            if (matchingMake != null) {
                                                StatusPill("Fits your $matchingMake", StatusGreenDim, StatusGreen, icon = Icons.Default.CheckCircle)
                                            } else if (prod.isOnlineAvailable) {
                                                Text("Ships Pan-India & In-Store", style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        TextButton(onClick = {
                                            inquiryTypePrefill = "Parts / Gear Quote"
                                            inquiryItemsPrefill = listOf(prod.displayTitle)
                                            showInquiryDialog = true
                                        }) {
                                            Text("Quote", color = RideOrangeBright, maxLines = 1)
                                        }
                                        Button(
                                            onClick = {
                                                onAddToCart(
                                                    prod.displayTitle,
                                                    prod.categoryName,
                                                    prod.priceInr,
                                                    prod.galleryPhotos.firstOrNull().orEmpty()
                                                )
                                            },
                                            enabled = prod.stockStatus != StockStatus.OUT_OF_STOCK,
                                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                            contentPadding = PaddingValues(horizontal = 10.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.height(40.dp)
                                        ) {
                                            Icon(Icons.Default.AddShoppingCart, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Cart", maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                PartnerProfileTab.FLEET -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("All Vehicles", "Brand New", "Pre-Owned").forEachIndexed { idx, lbl ->
                                item {
                                    FilterChip(
                                        selected = fleetFilter == idx,
                                        onClick = { fleetFilter = idx },
                                        label = { Text(lbl) },
                                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                    )
                                }
                            }
                        }
                    }
                    val visibleUnits = garage.showroomUnits.filter {
                        when (fleetFilter) {
                            1 -> !it.isUsed
                            2 -> it.isUsed
                            else -> true
                        }
                    }
                    if (visibleUnits.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.TwoWheeler, "No showroom units listed", "Check back or ask the showroom desk for incoming stock.")
                        }
                    } else {
                        items(visibleUnits, key = { it.id }) { unit ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    RidePhoto(unit.galleryPhotos.firstOrNull().orEmpty(), unit.displayName, Modifier.fillMaxWidth().height(150.dp), RoundedCornerShape(12.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusPill(if (unit.isUsed) "Pre-Owned" else "Brand New", if (unit.isUsed) RideAmberDim else StatusGreenDim, if (unit.isUsed) RideAmber else StatusGreen)
                                        StatusPill(unit.availabilityLabel, ElevatedCardHigh, TextPrimary)
                                        if (unit.testRideAvailable) StatusPill("Test Ride", RideOrangeDim, RideOrangeBright)
                                    }
                                    Text("${unit.year} ${unit.displayName}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                    Text(formatInrFull(unit.priceInr), style = MaterialTheme.typography.titleSmall, color = StatusGreen, fontWeight = FontWeight.Bold)
                                    if (unit.isUsed) {
                                        Text("${unit.odometerKm} km • ${unit.previousOwnersCount} Owner(s)", style = MaterialTheme.typography.labelSmall, color = RideAmber)
                                    }
                                    if (unit.specsSummary.isNotBlank()) {
                                        Text(unit.specsSummary, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    if (unit.highlights.isNotBlank()) {
                                        Text(unit.highlights, style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                    }
                                    Button(
                                        onClick = {
                                            inquiryTypePrefill = "Test Ride Request"
                                            inquiryItemsPrefill = listOf("${unit.year} ${unit.displayName}")
                                            showInquiryDialog = true
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            if (unit.testRideAvailable) "Book Test Ride / Request Quote" else "Request Showroom Quote",
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PartnerProfileTab.SERVICES -> {
                    if (garage.serviceMenu.isNotEmpty()) {
                        item {
                            Text(
                                "Tap \"+ Estimate\" on one or more services to request a combined workshop quote.",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                        }
                    }
                    if (garage.serviceMenu.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.Build, "No structured rate card yet", "Call or request a custom quote for ${garage.services.joinToString(", ")}.")
                        }
                    } else {
                        items(garage.serviceMenu, key = { it.id }) { svc ->
                            val isSelected = svc.id in selectedServiceIds
                            val priceText = if (svc.priceToInr > svc.priceFromInr) {
                                "${formatInrFull(svc.priceFromInr)} – ${formatInrFull(svc.priceToInr)}"
                            } else "From ${formatInrFull(svc.priceFromInr)}"
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, if (isSelected) RideOrange else SubtleBorder)
                            ) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        StatusPill(svc.category.label, RideOrangeDim, RideOrangeBright, icon = svc.category.icon)
                                        Text(svc.estimatedDuration, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                    Text(svc.title, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                    if (svc.description.isNotBlank()) {
                                        Text(svc.description, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(priceText, style = MaterialTheme.typography.titleSmall, color = StatusGreen, fontWeight = FontWeight.Bold)
                                            if (svc.warrantyNote.isNotBlank()) {
                                                Text(svc.warrantyNote, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                selectedServiceIds = if (isSelected) selectedServiceIds - svc.id else selectedServiceIds + svc.id
                                            },
                                            label = { Text(if (isSelected) "Added" else "+ Estimate", maxLines = 1) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                PartnerProfileTab.REVIEWS -> {
                    item {
                        if (garage.subRatingAverages.isNotEmpty()) {
                            SubRatingSummaryCard(garage = garage)
                        }
                    }
                    item {
                        val hasExistingReview = garage.reviews.any { it.userId == state.currentUserId }
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilterChip(
                                    selected = verifiedReviewsOnly,
                                    onClick = { verifiedReviewsOnly = !verifiedReviewsOnly },
                                    leadingIcon = { Icon(Icons.Default.Verified, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                    label = { Text("Verified (${garage.verifiedReviewsCount})", maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = StatusGreen,
                                        selectedLabelColor = Color.White,
                                        selectedLeadingIconColor = Color.White
                                    ),
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                                Spacer(Modifier.width(8.dp))
                                Button(
                                    onClick = { showReviewDialog = true },
                                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                    contentPadding = PaddingValues(horizontal = 12.dp),
                                    modifier = Modifier.height(48.dp).testTag("write_review_btn")
                                ) {
                                    Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        when {
                                            hasExistingReview -> "Update Review"
                                            isVerifiedBuyer -> "Rate (Verified)"
                                            else -> "Rate & Review"
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("Most Recent", "Most Helpful", "Highest").forEachIndexed { idx, label ->
                                    item {
                                        FilterChip(
                                            selected = reviewSortMode == idx,
                                            onClick = { reviewSortMode = idx },
                                            label = { Text(label) },
                                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    val visibleReviews = garage.reviews
                        .filter { !verifiedReviewsOnly || it.isVerifiedCustomer }
                        .let { list ->
                            when (reviewSortMode) {
                                1 -> list.sortedByDescending { it.helpfulVoterIds.size }
                                2 -> list.sortedByDescending { it.rating }
                                else -> list
                            }
                        }
                    if (visibleReviews.isEmpty()) {
                        item {
                            EmptyStateView(
                                icon = Icons.Default.RateReview,
                                title = "No matching reviews yet",
                                subtitle = "Be the first rider to share verified feedback for ${garage.name}.",
                                actionLabel = "Write Review",
                                onAction = { showReviewDialog = true }
                            )
                        }
                    } else {
                        items(visibleReviews, key = { it.id }) { rev ->
                            val author = state.riderById(rev.userId)
                            val isHelpfulByMe = state.currentUserId in rev.helpfulVoterIds
                            Surface(shape = RoundedCornerShape(14.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
                                Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(author?.name ?: "Rider", style = MaterialTheme.typography.titleSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            if (rev.isVerifiedCustomer) {
                                                StatusPill("Verified", StatusGreenDim, StatusGreen, icon = Icons.Default.Verified)
                                            }
                                        }
                                        Spacer(Modifier.width(8.dp))
                                        Text("★".repeat(rev.rating), style = MaterialTheme.typography.labelMedium, color = RideAmber, maxLines = 1)
                                    }
                                    if (rev.purchasedOrServicedTag.isNotBlank()) {
                                        Text(rev.purchasedOrServicedTag, style = MaterialTheme.typography.labelSmall, color = RideOrangeBright)
                                    }
                                    if (rev.subRatings.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            items(rev.subRatings.entries.toList()) { (dim, score) ->
                                                StatusPill("${dim.roleLabel(garage.effectiveRoles)}: $score★", ElevatedCardHigh, TextSecondary)
                                            }
                                        }
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    if (rev.photos.isNotEmpty()) {
                                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            items(rev.photos) { photo ->
                                                RidePhoto(photo, "Customer review photo", Modifier.size(72.dp), RoundedCornerShape(10.dp))
                                            }
                                        }
                                    }
                                    if (rev.ownerReply != null) {
                                        Surface(shape = RoundedCornerShape(10.dp), color = ElevatedCardHigh) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                                Text("Owner Response • ${rev.ownerReply.repliedAt}", style = MaterialTheme.typography.labelSmall, color = StatusGreen, fontWeight = FontWeight.Bold)
                                                Text(rev.ownerReply.text, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                            }
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        Text(rev.date, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            TextButton(
                                                onClick = { onToggleHelpfulReview(rev.id) },
                                                modifier = Modifier.testTag("helpful_review_btn_${rev.id}")
                                            ) {
                                                Icon(
                                                    Icons.Default.ThumbUp,
                                                    contentDescription = "Helpful",
                                                    tint = if (isHelpfulByMe) RideOrange else TextMuted,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    "Helpful (${rev.helpfulVoterIds.size})",
                                                    color = if (isHelpfulByMe) RideOrange else TextSecondary
                                                )
                                            }
                                            if (isOwner && rev.ownerReply == null) {
                                                TextButton(onClick = { replyingToReview = rev }) {
                                                    Text("Reply", color = RideOrangeBright)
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
            }
        }

        AnimatedVisibility(
            visible = selectedTab == PartnerProfileTab.SERVICES && selectedServiceIds.isNotEmpty(),
            enter = RideMotion.bottomBarEnter,
            exit = RideMotion.bottomBarExit
        ) {
            val checkedTitles = garage.serviceMenu.filter { it.id in selectedServiceIds }.map { it.title }
            Surface(
                color = CharcoalSurface,
                border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${selectedServiceIds.size} service(s) selected",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
                        )
                        Text(
                            "Tap to send service estimate inquiry",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Button(
                        onClick = {
                            inquiryTypePrefill = "Service Estimate"
                            inquiryItemsPrefill = checkedTitles
                            showInquiryDialog = true
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StatusGreen),
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.RequestQuote, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Get Estimate", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showReviewDialog) {
        val myExisting = garage.reviews.find { it.userId == state.currentUserId }
        PartnerReviewComposerDialog(
            partner = garage,
            existingReview = myExisting,
            isVerifiedCustomer = isVerifiedBuyer,
            onDismiss = { showReviewDialog = false },
            onSubmit = { overall, subRatings, tag, comment, photos ->
                onSubmitPartnerReview(overall, subRatings, tag, comment, photos)
                showReviewDialog = false
            }
        )
    }

    if (showInquiryDialog) {
        PartnerInquiryDialog(
            partner = garage,
            userVehicles = userVehicles,
            preselectedType = inquiryTypePrefill,
            preselectedItems = inquiryItemsPrefill,
            onDismiss = { showInquiryDialog = false },
            onSubmit = { vehicleId, type, items, date, notes ->
                onSubmitInquiry(vehicleId, type, items, date, notes)
                showInquiryDialog = false
            }
        )
    }

    if (showBookingDialog) {
        ServiceOrTestRideBookingDialog(
            garage = garage,
            myVehicles = userVehicles,
            onDismiss = { showBookingDialog = false },
            onConfirm = { bookingType, vehicleId, vehicleName, packageOrModel, dateLabel, timeSlot, estimatedInr, notes ->
                onCreateBooking(bookingType, vehicleId, vehicleName, packageOrModel, dateLabel, timeSlot, estimatedInr, notes)
                showBookingDialog = false
            }
        )
    }

    replyingToReview?.let { targetRev ->
        var replyText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { replyingToReview = null },
            containerColor = CharcoalSurface,
            title = { Text("Reply to Customer Review", color = TextPrimary) },
            text = {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it },
                    label = { Text("Owner Reply") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReplyToReview(targetRev.id, replyText)
                            replyingToReview = null
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Post Reply") }
            },
            dismissButton = { TextButton(onClick = { replyingToReview = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SubRatingSummaryCard(garage: GaragePlace) {
    val averages = garage.subRatingAverages
    Surface(shape = RoundedCornerShape(14.dp), color = ElevatedCard, border = BorderStroke(1.dp, SubtleBorder)) {
        Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Ratings Breakdown", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                Text("${garage.rating} ★ (${garage.verifiedReviewsCount} verified)", style = MaterialTheme.typography.labelMedium, color = RideAmber)
            }
            averages.forEach { (dim, score) ->
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(dim.roleLabel(garage.effectiveRoles), style = MaterialTheme.typography.bodySmall, color = TextSecondary, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.width(8.dp))
                        Text("$score / 5", style = MaterialTheme.typography.labelSmall, color = TextPrimary, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                    AnimatedProgressBar(
                        targetProgress = (score / 5f).coerceIn(0f, 1f),
                        color = RideAmber,
                        trackColor = ElevatedCardHigh,
                        height = 6.dp
                    )
                }
            }
        }
    }
}

@Composable
fun AddGarageScreen(
    onBack: () -> Unit,
    onSave: (name: String, type: GarageType, city: String, address: String, phone: String, brands: String, services: String, hours: String, socialLinks: Map<String, String>) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(GarageType.SERVICE_CENTER) }
    var city by remember { mutableStateOf("Bengaluru") }
    var address by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("+91 ") }
    var brands by remember { mutableStateOf("Royal Enfield, KTM") }
    var services by remember { mutableStateOf("Periodic Service, Tyre Repair") }
    var hours by remember { mutableStateOf("9:00 AM – 7:30 PM") }
    var socialLinks by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar("Add a Garage", onBack = onBack)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(GarageType.entries) { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = { type = t },
                            leadingIcon = { Icon(t.icon, contentDescription = null, modifier = Modifier.size(16.dp)) },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
            }
            item {
                GooglePlacesAutocompleteField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = "Workshop / Centre Name *",
                    placeholder = "Start typing workshop name (Google Places)...",
                    bias = com.example.network.PlaceSearchBias.SERVICE_CENTER,
                    testTag = "add_garage_name_input",
                    helperHint = "Selecting a Google Place auto-fills city, address, phone, hours & Maps link",
                    onPlaceSelected = { details ->
                        if (details.name.isNotBlank()) name = details.name
                        if (details.city.isNotBlank()) city = details.city
                        if (details.formattedAddress.isNotBlank()) address = details.formattedAddress
                        if (details.phoneNumber.isNotBlank()) phone = details.phoneNumber
                        if (details.openingHoursSummary.isNotBlank()) hours = details.openingHoursSummary
                        if (details.googleMapsUri.isNotBlank()) {
                            socialLinks = socialLinks + ("maps" to details.googleMapsUri)
                        }
                        errorMsg = null
                    }
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = city,
                    onValueChange = { city = it },
                    label = "City",
                    placeholder = "Search city via Google Places...",
                    bias = com.example.network.PlaceSearchBias.CITY_OR_AREA,
                    onPlaceSelected = { details ->
                        city = details.city.ifBlank { details.name }
                    }
                )
            }
            item {
                GooglePlacesAutocompleteField(
                    value = address,
                    onValueChange = { address = it; errorMsg = null },
                    label = "Address *",
                    placeholder = "Search street / landmark via Google Places...",
                    bias = com.example.network.PlaceSearchBias.ADDRESS_OR_LANDMARK,
                    singleLine = false,
                    onPlaceSelected = { details ->
                        val addr = details.formattedAddress.ifBlank { details.name }
                        if (addr.isNotBlank()) address = addr
                        if (details.city.isNotBlank()) city = details.city
                        if (details.googleMapsUri.isNotBlank()) {
                            socialLinks = socialLinks + ("maps" to details.googleMapsUri)
                        }
                    }
                )
            }
            item { OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp)) }
            item { OutlinedTextField(value = brands, onValueChange = { brands = it }, label = { Text("Supported Brands") }, leadingIcon = { Icon(Icons.Default.Verified, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) }
            item { OutlinedTextField(value = services, onValueChange = { services = it }, label = { Text("Services") }, leadingIcon = { Icon(Icons.Default.Build, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) }
            item { OutlinedTextField(value = hours, onValueChange = { hours = it }, label = { Text("Opening Hours") }, leadingIcon = { Icon(Icons.Default.Schedule, contentDescription = null) }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp)) }
            item {
                SocialLinksEditorSection(
                    platforms = SocialPlatform.partnerPlatforms,
                    links = socialLinks,
                    onLinksChanged = { socialLinks = it },
                    title = "Social Profiles & Website",
                    subtitle = "Optional — connect Instagram, WhatsApp, YouTube, Maps or Portal"
                )
            }
            if (errorMsg != null) {
                item { Text(errorMsg!!, style = MaterialTheme.typography.bodySmall, color = StatusRed) }
            }
            item {
                Button(
                    onClick = {
                        if (name.isBlank() || address.isBlank()) {
                            errorMsg = "Please enter workshop name and address."
                        } else {
                            onSave(name, type, city, address, phone, brands, services, hours, socialLinks)
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.AddBusiness, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Add to Directory", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
