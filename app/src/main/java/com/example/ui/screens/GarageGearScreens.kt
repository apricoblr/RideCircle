package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import android.net.Uri
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.*
import com.example.hardware.NativeIntents
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.i18n.localizedString
import com.example.ui.theme.*

@Composable
fun GarageScreen(
    state: RideCircleUiState,
    onOpenVehicleDetail: (String) -> Unit,
    onOpenAddVehicle: () -> Unit,
    onOpenGear: () -> Unit,
    onOpenAccessories: () -> Unit = {},
    onOpenAnalytics: () -> Unit = {},
    onCopyQr: (String) -> Unit,
    onPreviewQr: (String) -> Unit
) {
    var qrVehicle by remember { mutableStateOf<Vehicle?>(null) }
    val myVehicles = remember(state.vehicles, state.currentUserId) {
        state.vehicles.filter { it.ownerId == state.currentUserId }
    }
    val myGearCount = remember(state.gear, state.currentUserId) {
        state.gear.count { it.ownerId == state.currentUserId }
    }
    val myAccessories = remember(myVehicles) {
        myVehicles.flatMap { it.effectiveAccessories }
    }
    val myAccessoriesCount = myAccessories.size
    val myAccessoriesSpend = remember(myAccessories) {
        myAccessories.sumOf { it.priceInr }
    }
    val upgradedMachinesCount = remember(myVehicles) {
        myVehicles.count { it.effectiveAccessories.isNotEmpty() }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "My Garage",
            subtitle = "${myVehicles.size} machines • $myGearCount gear • $myAccessoriesCount mods",
            actions = {
                IconButton(onClick = onOpenAnalytics, modifier = Modifier.testTag("garage_analytics_btn")) {
                    Icon(Icons.Default.Analytics, contentDescription = "Ownership Analytics", tint = RideOrangeBright)
                }
                TextButton(onClick = onOpenAddVehicle, modifier = Modifier.testTag("garage_add_vehicle_btn")) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Vehicle", color = RideOrange)
                }
            }
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = navBarBottomPadding(80.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Reminder banners for garage & gear
            if (state.reminderBanners.isNotEmpty()) {
                items(state.reminderBanners, key = { it.id }) { rem ->
                    ReminderBanner(
                        item = rem,
                        onClick = {
                            if (rem.targetTab == "gear") onOpenGear()
                            else myVehicles.firstOrNull()?.let { onOpenVehicleDetail(it.id) }
                        }
                    )
                }
            }

            // Gear & Accessories Vault Cards
            item {
                GarageVaultShortcutCards(
                    gearCount = myGearCount,
                    accessories = myAccessories,
                    upgradedMachinesCount = upgradedMachinesCount,
                    onOpenGear = onOpenGear,
                    onOpenAccessories = onOpenAccessories
                )
            }

            item {
                SectionHeaderWithIcon(Icons.Default.TwoWheeler, "Vehicles (${myVehicles.size})")
            }

            if (myVehicles.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.TwoWheeler,
                        title = "Your Garage is empty",
                        subtitle = "Add your motorcycle or bicycle to track service logs, maintenance, and reminders.",
                        actionLabel = "Add Vehicle",
                        onAction = onOpenAddVehicle
                    )
                }
            } else {
                items(myVehicles, key = { it.id }) { v ->
                    GarageVehicleCard(
                        vehicle = v,
                        onClick = { onOpenVehicleDetail(v.id) },
                        onOpenQr = { qrVehicle = v },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    qrVehicle?.let { v ->
        EntityQrDialog(
            title = v.name,
            subtitle = "${v.year} ${v.make} ${v.model} • ${v.registrationNo}",
            badgeLabel = "VEHICLE GARAGE QR",
            qrPayload = "ridecircle://vehicle/${v.id}",
            onCopyCode = onCopyQr,
            onScanPreview = onPreviewQr,
            onDismiss = { qrVehicle = null }
        )
    }
}

@Composable
fun GarageVaultShortcutCards(
    gearCount: Int,
    accessories: List<VehicleAccessory>,
    upgradedMachinesCount: Int,
    onOpenGear: () -> Unit,
    onOpenAccessories: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accessoriesCount = accessories.size
    val accessoriesSpend = remember(accessories) { accessories.sumOf { it.priceInr } }
    val accessoriesSubtitle = if (accessoriesSpend > 0) {
        "$accessoriesCount mods across $upgradedMachinesCount machines • ${formatInrFull(accessoriesSpend)} invested"
    } else {
        "$accessoriesCount mods tracked • Exhausts, armor, lights & custom builds"
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth().pressScaleClickable(onClick = onOpenGear).testTag("open_gear_vault_btn"),
            shape = RoundedCornerShape(16.dp),
            color = ElevatedCardHigh,
            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Shield, contentDescription = null, tint = RideOrange, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Riding Gear Vault", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        "$gearCount items tracked • Helmet expiry & condition alerts",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RideOrange)
            }
        }

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pressScaleClickable(onClick = onOpenAccessories)
                .testTag("open_accessories_vault_btn"),
            shape = RoundedCornerShape(16.dp),
            color = ElevatedCardHigh,
            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
        ) {
            Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Extension, contentDescription = null, tint = RideOrange, modifier = Modifier.size(32.dp))
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Accessories & Mods Vault", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Text(
                        accessoriesSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RideOrange)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GarageVehicleCard(
    vehicle: Vehicle,
    onClick: () -> Unit,
    onOpenQr: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth().pressScaleClickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(150.dp)) {
                RidePhoto(
                    url = vehicle.photos.firstOrNull().orEmpty(),
                    contentDescription = vehicle.name,
                    modifier = Modifier.fillMaxSize(),
                    shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp)
                )
                FlowRow(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        text = "${vehicle.year} • ${vehicle.type.label}",
                        containerColor = AsphaltBlack.copy(alpha = 0.85f),
                        contentColor = RideOrangeBright,
                        icon = vehicle.type.icon
                    )
                    if (vehicle.isUsedVehicle) {
                        val usedLabel = if (vehicle.previousOwnersCount > 0) {
                            "Pre-Owned • ${vehicle.previousOwnersCount} Owner${if (vehicle.previousOwnersCount > 1) "s" else ""}"
                        } else {
                            "Pre-Owned"
                        }
                        StatusPill(
                            text = usedLabel,
                            containerColor = AsphaltBlack.copy(alpha = 0.88f),
                            contentColor = RideAmber,
                            icon = Icons.Default.History
                        )
                    }
                }
            }
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = vehicle.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        IconTextRow(
                            icon = Icons.Default.ConfirmationNumber,
                            text = "${vehicle.registrationNo} • ${vehicle.make} ${vehicle.model} • ${vehicle.odometerKm} km"
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    IconButton(
                        onClick = onOpenQr,
                        modifier = Modifier.size(48.dp).testTag("vehicle_qr_btn_${vehicle.id}")
                    ) {
                        Icon(Icons.Default.QrCode2, contentDescription = "Vehicle QR", tint = RideOrangeBright)
                    }
                }
                if (vehicle.specs.isNotBlank()) {
                    IconTextRow(icon = Icons.Default.Tune, text = vehicle.specs, iconTint = TextMuted, textColor = TextMuted)
                }
                if (vehicle.showroomName.isNotBlank()) {
                    val showroomSummary = buildString {
                        append(vehicle.showroomName)
                        if (vehicle.showroomCity.isNotBlank()) append(" • ${vehicle.showroomCity}")
                        if (vehicle.purchaseDate.isNotBlank()) append(" • Bought ${vehicle.purchaseDate}")
                    }
                    IconTextRow(
                        icon = Icons.Default.Store,
                        text = showroomSummary,
                        iconTint = RideOrangeBright,
                        textColor = TextSecondary
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    StatusPill(
                        "${vehicle.effectiveAccessories.size} accessories",
                        RideOrangeDim,
                        RideOrangeBright,
                        Icons.Default.Extension
                    )
                    StatusPill("Service: ${vehicle.nextServiceDueDate}", ElevatedCardHigh, TextSecondary, Icons.Default.Build)
                    StatusPill("Ins: ${vehicle.insuranceExpiry}", ElevatedCardHigh, TextSecondary, Icons.Default.VerifiedUser)
                    if (vehicle.pucExpiry.isNotBlank()) {
                        StatusPill("PUC: ${vehicle.pucExpiry}", ElevatedCardHigh, TextSecondary, Icons.Default.FactCheck)
                    }
                    if (vehicle.serviceLogs.isNotEmpty()) {
                        StatusPill(
                            "${vehicle.serviceLogs.size} service log${if (vehicle.serviceLogs.size > 1) "s" else ""}",
                            StatusGreenDim,
                            StatusGreen,
                            Icons.Default.ReceiptLong
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun VehicleDetailScreen(
    vehicle: Vehicle,
    isOwner: Boolean = true,
    garages: List<GaragePlace> = MockData.garages,
    onBack: () -> Unit,
    onEditVehicle: () -> Unit,
    onOpenAddAccessory: () -> Unit = {},
    onOpenAccessoryDetail: (String) -> Unit = {},
    onRemoveAccessory: (String) -> Unit = {},
    onAddServiceLog: (
        title: String,
        workshop: String,
        odo: Int,
        costInr: Int,
        notes: String,
        city: String,
        phone: String,
        address: String,
        serviceType: String,
        contactPersonName: String,
        contactPersonPhone: String,
        serviceBillUri: String,
        serviceBillLabel: String
    ) -> Unit,
    onAddFuelLog: (odo: Int, litres: Float, costInr: Int) -> Unit,
    onListForSale: () -> Unit,
    onCopyQr: (String) -> Unit,
    onPreviewQr: (String) -> Unit,
    documents: List<VehicleDocument> = emptyList(),
    bicycleLogs: List<BicycleCareLog> = emptyList(),
    onAddDocument: (type: DocumentType, title: String, refNo: String, expiryDate: String, attachmentUri: String, notes: String) -> Unit = { _, _, _, _, _, _ -> },
    onRemoveDocument: (String) -> Unit = {},
    onAddBicycleCareLog: (component: BicycleComponent, odometerKm: Int, frontPsi: Int, rearPsi: Int, elevationGainM: Int, avgCadenceRpm: Int, notes: String) -> Unit = { _, _, _, _, _, _, _ -> },
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) },
    onOpenAiAdvisor: () -> Unit = {}
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) } // 0: Overview, 1: Service Log, 2: Fuel & Mileage / Bicycle Care
    var showServiceDialog by remember { mutableStateOf(false) }
    var showFuelDialog by remember { mutableStateOf(false) }
    var showVehicleQrDialog by remember { mutableStateOf(false) }
    var showAddDocDialog by remember { mutableStateOf(false) }
    var showBicycleLogDialog by remember { mutableStateOf(false) }
    var previewBillEntry by remember { mutableStateOf<ServiceLogEntry?>(null) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = vehicle.name,
            subtitle = "${vehicle.registrationNo} • ${vehicle.odometerKm} km",
            onBack = onBack,
            actions = {
                IconButton(
                    onClick = onOpenAiAdvisor,
                    modifier = Modifier.testTag("vehicle_ai_advisor_btn")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = "AI Maintenance Advisor", tint = RideOrangeBright)
                }
                IconButton(
                    onClick = { showVehicleQrDialog = true },
                    modifier = Modifier.testTag("vehicle_detail_qr_btn")
                ) {
                    Icon(Icons.Default.QrCode2, contentDescription = "Vehicle QR Code", tint = RideOrangeBright)
                }
                IconButton(onClick = onEditVehicle) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Vehicle", tint = TextPrimary)
                }
            }
        )

        TabRow(
            selectedTabIndex = selectedTab,
            containerColor = CharcoalSurface,
            contentColor = RideOrange
        ) {
            listOf(
                "Overview" to Icons.Default.Info,
                "Service Log" to Icons.Default.Build,
                (if (vehicle.type == VehicleType.BICYCLE) "Ride & Energy" else "Fuel & Mileage") to
                    (if (vehicle.type == VehicleType.BICYCLE) Icons.Default.PedalBike else Icons.Default.LocalGasStation)
            ).forEachIndexed { idx, (label, tabIcon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    icon = { Icon(tabIcon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selectedTab == idx) RideOrange else TextSecondary) },
                    text = {
                        Text(
                            text = label,
                            color = if (selectedTab == idx) RideOrange else TextSecondary,
                            maxLines = 1,
                            softWrap = false,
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
            label = "vehicle_detail_tab"
        ) { activeTab ->
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                when (activeTab) {
                0 -> {
                    item {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(vehicle.photos) { photo ->
                                RidePhoto(photo, vehicle.name, Modifier.width(280.dp).height(175.dp), RoundedCornerShape(16.dp))
                            }
                        }
                    }
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                SectionHeaderWithIcon(Icons.Default.Tune, "Specifications")
                                Text(vehicle.specs, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                HorizontalDivider(color = SubtleBorder)
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    IconTextRow(Icons.Default.Build, "Next Service", modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(8.dp))
                                    Text("${vehicle.nextServiceDueDate} (${vehicle.nextServiceKm} km)", style = MaterialTheme.typography.labelMedium, color = TextPrimary, textAlign = TextAlign.End)
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    IconTextRow(Icons.Default.VerifiedUser, if (vehicle.type == VehicleType.BICYCLE) "Cycle / Theft Cover" else "Insurance Expiry", modifier = Modifier.weight(1f))
                                    Spacer(Modifier.width(8.dp))
                                    Text(vehicle.insuranceExpiry, style = MaterialTheme.typography.labelMedium, color = TextPrimary, textAlign = TextAlign.End)
                                }
                                if (vehicle.pucExpiry.isNotBlank()) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                        IconTextRow(Icons.Default.Eco, if (vehicle.type == VehicleType.BICYCLE) "Warranty / Service Pass" else "PUC Valid Till", modifier = Modifier.weight(1f))
                                        Spacer(Modifier.width(8.dp))
                                        Text(vehicle.pucExpiry, style = MaterialTheme.typography.labelMedium, color = TextPrimary, textAlign = TextAlign.End)
                                    }
                                }
                            }
                        }
                    }
                    item {
                        ShowroomAndOwnershipDetailCard(
                            vehicle = vehicle,
                            isOwner = isOwner,
                            onEditVehicle = onEditVehicle
                        )
                    }
                    // Digital Vehicle Document Vault
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = ElevatedCard,
                            border = BorderStroke(1.dp, SubtleBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SectionHeaderWithIcon(Icons.Default.FolderShared, "Document Vault (${documents.size})", RideOrangeBright, modifier = Modifier.weight(1f))
                                    if (isOwner) {
                                        TextButton(onClick = { showAddDocDialog = true }, modifier = Modifier.testTag("vehicle_add_doc_btn")) {
                                            Icon(Icons.Default.UploadFile, contentDescription = null, tint = RideOrange, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Add Doc", color = RideOrange)
                                        }
                                    }
                                }
                                if (documents.isEmpty()) {
                                    Text(
                                        "Store RC, Insurance, PUC, Driving License, Service Invoices, or Warranty receipts safely.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                } else {
                                    documents.forEach { doc ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = CharcoalSurface,
                                            border = BorderStroke(1.dp, SubtleBorder)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Description, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    Text("${doc.type.label} • ${doc.title}", style = MaterialTheme.typography.labelLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    Text(
                                                        buildString {
                                                            append("Ref: ${doc.referenceNo}")
                                                            if (doc.expiryDate.isNotBlank()) append(" • Exp: ${doc.expiryDate}")
                                                            if (doc.attachmentUri.isNotBlank()) append(" • File attached")
                                                        },
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (doc.notes.isNotBlank()) {
                                                        Text(doc.notes, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                    }
                                                }
                                                if (isOwner) {
                                                    IconButton(onClick = { onRemoveDocument(doc.id) }, modifier = Modifier.size(36.dp)) {
                                                        Icon(Icons.Default.DeleteOutline, contentDescription = "Remove document", tint = StatusRed, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item {
                        val accessories = vehicle.effectiveAccessories
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SectionHeaderWithIcon(
                                    icon = Icons.Default.Extension,
                                    title = "Accessories & Mods (${accessories.size})",
                                    tint = RideOrangeBright,
                                    modifier = Modifier.weight(1f)
                                )
                                if (isOwner) {
                                    Spacer(Modifier.width(8.dp))
                                    FilledTonalButton(
                                        onClick = onOpenAddAccessory,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("vehicle_add_accessory_btn"),
                                        colors = ButtonDefaults.filledTonalButtonColors(
                                            containerColor = RideOrangeDim,
                                            contentColor = RideOrangeBright
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Accessory", fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                            if (accessories.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, SubtleBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Default.Extension, contentDescription = null, tint = TextMuted, modifier = Modifier.size(28.dp))
                                        Text("No accessories logged yet", style = MaterialTheme.typography.titleSmall, color = TextPrimary, textAlign = TextAlign.Center)
                                        Text(
                                            "Add crash guards, aux lights, exhausts, tyres, racks, or bicycle & trail upgrades by category & brand.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            } else {
                                accessories.forEach { acc ->
                                    VehicleAccessoryCard(
                                        accessory = acc,
                                        canRemove = false,
                                        onClick = { onOpenAccessoryDetail(acc.id) }
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = onListForSale,
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("list_for_sale_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Storefront, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("List for Sale on Marketplace", fontWeight = FontWeight.Bold)
                        }
                    }
                }
                1 -> {
                    item {
                        Button(
                            onClick = { showServiceDialog = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Service Entry")
                        }
                    }
                    if (vehicle.serviceLogs.isEmpty()) {
                        item {
                            EmptyStateView(Icons.Default.BuildCircle, "No service records yet", "Record periodic maintenance, oil changes, and bills.")
                        }
                    } else {
                        items(vehicle.serviceLogs, key = { it.id }) { s ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder),
                                modifier = Modifier.testTag("service_log_card_${s.id}")
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = s.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(formatInrFull(s.costInr), style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                                    }
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusPill(
                                            text = s.serviceType.ifBlank { "Authorized Service" },
                                            containerColor = RideOrangeDim,
                                            contentColor = RideOrangeBright,
                                            icon = Icons.Default.HomeRepairService
                                        )
                                        Text(
                                            text = "${s.date} • ${s.odometerKm} km",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary,
                                            modifier = Modifier.align(Alignment.CenterVertically)
                                        )
                                    }
                                    val centerLoc = if (s.serviceCenterCity.isNotBlank()) " (${s.serviceCenterCity})" else ""
                                    IconTextRow(Icons.Default.HomeRepairService, "${s.workshop}$centerLoc", RideOrangeBright, TextPrimary)
                                    if (s.serviceCenterAddress.isNotBlank()) {
                                        IconTextRow(Icons.Default.Place, s.serviceCenterAddress, TextSecondary, TextSecondary)
                                    }
                                    if (s.serviceCenterPhone.isNotBlank()) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { NativeIntents.dialPhone(context, s.serviceCenterPhone) }
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Default.Phone, contentDescription = "Call service centre", tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                                            Text(s.serviceCenterPhone, style = MaterialTheme.typography.bodySmall, color = RideOrangeBright)
                                        }
                                    }
                                    if (s.contactPersonName.isNotBlank() || s.contactPersonPhone.isNotBlank()) {
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ElevatedCardHigh,
                                            border = BorderStroke(1.dp, SubtleBorder),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = "Attended By",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                    Text(
                                                        text = listOf(s.contactPersonName, s.contactPersonPhone)
                                                            .filter { it.isNotBlank() }
                                                            .joinToString(" • "),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Medium
                                                    )
                                                }
                                                if (s.contactPersonPhone.isNotBlank()) {
                                                    IconButton(
                                                        onClick = { NativeIntents.dialPhone(context, s.contactPersonPhone) },
                                                        modifier = Modifier.testTag("call_service_contact_${s.id}")
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Call,
                                                            contentDescription = "Call service advisor",
                                                            tint = StatusGreen
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    if (s.serviceBillUri.isNotBlank()) {
                                        val isPdf = s.serviceBillLabel.endsWith(".pdf", ignoreCase = true) ||
                                            s.serviceBillUri.contains("pdf", ignoreCase = true)
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = ElevatedCardHigh,
                                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    if (isPdf) {
                                                        runCatching {
                                                            val openIntent = Intent(Intent.ACTION_VIEW).apply {
                                                                setDataAndType(Uri.parse(s.serviceBillUri), "application/pdf")
                                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                            }
                                                            context.startActivity(openIntent)
                                                        }.onFailure {
                                                            NativeIntents.openExternalUrl(context, s.serviceBillUri)
                                                        }
                                                    } else {
                                                        previewBillEntry = s
                                                    }
                                                }
                                                .testTag("view_service_bill_${s.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                if (!isPdf) {
                                                    AsyncImage(
                                                        model = s.serviceBillUri,
                                                        contentDescription = "Service bill thumbnail",
                                                        contentScale = ContentScale.Crop,
                                                        modifier = Modifier.size(44.dp).clip(RoundedCornerShape(8.dp))
                                                    )
                                                } else {
                                                    Icon(
                                                        Icons.Default.PictureAsPdf,
                                                        contentDescription = "Service bill PDF",
                                                        tint = RideOrangeBright,
                                                        modifier = Modifier.size(30.dp)
                                                    )
                                                }
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = s.serviceBillLabel.ifBlank { "Service Bill / Invoice" },
                                                        style = MaterialTheme.typography.labelMedium,
                                                        color = TextPrimary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = if (isPdf) "Tap to open PDF bill" else "Tap to view uploaded bill",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = RideOrangeBright
                                                    )
                                                }
                                                Icon(
                                                    Icons.Default.OpenInNew,
                                                    contentDescription = "Open service bill",
                                                    tint = RideOrangeBright,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                    if (s.notes.isNotBlank()) {
                                        Text(s.notes, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (vehicle.type == VehicleType.BICYCLE) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, StatusGreen.copy(alpha = 0.45f))
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SectionHeaderWithIcon(Icons.Default.PedalBike, "Bicycle Care & Telemetry", StatusGreen)
                                    val latest = bicycleLogs.firstOrNull()
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        StatusPill("Front ${latest?.frontPsi ?: 40} PSI", ElevatedCardHigh, RideOrangeBright, modifier = Modifier.weight(1f))
                                        StatusPill("Rear ${latest?.rearPsi ?: 45} PSI", ElevatedCardHigh, RideOrangeBright, modifier = Modifier.weight(1f))
                                        StatusPill("${latest?.avgCadenceRpm ?: 82} RPM", StatusGreenDim, StatusGreen, modifier = Modifier.weight(1f))
                                    }
                                    val totalElev = bicycleLogs.sumOf { it.elevationGainM }
                                    Text(
                                        "Total Logged Elevation: ${totalElev} m • ${bicycleLogs.size} component maintenance logs tracked",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                }
                            }
                        }
                        item {
                            Button(
                                onClick = { showBicycleLogDialog = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("bicycle_add_care_log_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.BuildCircle, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Log Chain / Sealant / PSI / Ride Telemetry")
                            }
                        }
                        if (bicycleLogs.isEmpty()) {
                            item {
                                EmptyStateView(
                                    icon = Icons.Default.PedalBike,
                                    title = "No bicycle care logs yet",
                                    subtitle = "Track chain wax intervals, tubeless sealant top-ups, disc pads, tyre PSI, and climb elevation."
                                )
                            }
                        } else {
                            items(bicycleLogs, key = { it.id }) { log ->
                                val remainingKm = (log.nextDueKm - vehicle.odometerKm).coerceAtLeast(0)
                                val wearFrac = (1f - (remainingKm.toFloat() / log.component.defaultIntervalKm.coerceAtLeast(1))).coerceIn(0.05f, 1f)
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                            Text(log.component.label, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                            StatusPill(
                                                if (remainingKm <= 200) "Due Soon" else "${remainingKm} km left",
                                                if (remainingKm <= 200) StatusRedDim else StatusGreenDim,
                                                if (remainingKm <= 200) StatusRed else StatusGreen
                                            )
                                        }
                                        AnimatedProgressBar(
                                            targetProgress = wearFrac,
                                            color = if (remainingKm <= 200) StatusRed else RideOrange,
                                            trackColor = CharcoalSurface,
                                            height = 6.dp
                                        )
                                        Text(
                                            "${log.date} • Odo ${log.odometerKm} km • F ${log.frontPsi} / R ${log.rearPsi} PSI • +${log.elevationGainM}m • ${log.avgCadenceRpm} rpm",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextSecondary
                                        )
                                        if (log.notes.isNotBlank()) {
                                            Text(log.notes, style = MaterialTheme.typography.bodySmall, color = TextMuted)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        item {
                            MileageLineChart(fuelLogs = vehicle.fuelLogs)
                        }
                        item {
                            Button(
                                onClick = { showFuelDialog = true },
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.LocalGasStation, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Log Tank Fill-Up")
                            }
                        }
                        items(vehicle.fuelLogs.reversed(), key = { it.id }) { f ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ElevatedCard,
                                border = BorderStroke(1.dp, SubtleBorder)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text("${f.litres} L • ${formatInrFull(f.costInr)}", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                        Text("${f.date} • Odo ${f.odometerKm} km", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    StatusPill("${f.mileageKmpl} km/L", StatusGreenDim, StatusGreen)
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }

    if (showServiceDialog) {
        AddServiceRecordDialog(
            currentOdometerKm = vehicle.odometerKm,
            garages = garages,
            onUploadBillPhoto = { uri, onUploaded ->
                onUploadPhoto(uri, "service_bills", vehicle.id, onUploaded)
            },
            onDismiss = { showServiceDialog = false },
            onSave = { title, workshop, odo, costInr, notes, city, phone, address, serviceType, contactName, contactPhone, billUri, billLabel ->
                onAddServiceLog(
                    title,
                    workshop,
                    odo,
                    costInr,
                    notes,
                    city,
                    phone,
                    address,
                    serviceType,
                    contactName,
                    contactPhone,
                    billUri,
                    billLabel
                )
                showServiceDialog = false
            }
        )
    }

    previewBillEntry?.let { billLog ->
        AlertDialog(
            onDismissRequest = { previewBillEntry = null },
            containerColor = CharcoalSurface,
            title = {
                Text(
                    text = billLog.serviceBillLabel.ifBlank { "${billLog.title} — Service Bill" },
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AsyncImage(
                        model = billLog.serviceBillUri,
                        contentDescription = "Full service bill preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 220.dp, max = 420.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    Text(
                        text = "${billLog.workshop} • ${billLog.date} • ${formatInrFull(billLog.costInr)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { previewBillEntry = null }) {
                    Text("Close", color = RideOrangeBright)
                }
            }
        )
    }

    if (showFuelDialog) {
        var odo by remember { mutableStateOf((vehicle.odometerKm + 320).toString()) }
        var litres by remember { mutableStateOf("11.5") }
        var cost by remember { mutableStateOf("1180") }
        AlertDialog(
            onDismissRequest = { showFuelDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Log Fuel Fill-Up", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = odo, onValueChange = { odo = it.filter(Char::isDigit) }, label = { Text("Current Odometer (km)") }, singleLine = true)
                    OutlinedTextField(value = litres, onValueChange = { litres = it }, label = { Text("Fuel Filled (Litres)") }, singleLine = true)
                    OutlinedTextField(value = cost, onValueChange = { cost = it.filter(Char::isDigit) }, label = { Text("Total Cost (INR)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddFuelLog(
                            odo.toIntOrNull() ?: (vehicle.odometerKm + 250),
                            litres.toFloatOrNull() ?: 10f,
                            cost.toIntOrNull() ?: 1000
                        )
                        showFuelDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showFuelDialog = false }) { Text("Cancel") } }
        )
    }

    if (showVehicleQrDialog) {
        EntityQrDialog(
            title = vehicle.name,
            subtitle = "${vehicle.year} ${vehicle.make} ${vehicle.model} • ${vehicle.registrationNo}",
            badgeLabel = "VEHICLE GARAGE QR",
            qrPayload = "ridecircle://vehicle/${vehicle.id}",
            onCopyCode = onCopyQr,
            onScanPreview = onPreviewQr,
            onDismiss = { showVehicleQrDialog = false }
        )
    }

    if (showAddDocDialog) {
        var docType by remember { mutableStateOf(DocumentType.INSURANCE) }
        var docTitle by remember { mutableStateOf("") }
        var refNo by remember { mutableStateOf("") }
        var expiry by remember { mutableStateOf("2027-06-30") }
        var notes by remember { mutableStateOf("") }
        var attachedUri by remember { mutableStateOf("") }
        val context = LocalContext.current
        val docPicker = rememberLauncherForActivityResult(
            contract = ActivityResultContracts.OpenDocument()
        ) { uri ->
            if (uri != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                attachedUri = uri.toString()
            }
        }

        AlertDialog(
            onDismissRequest = { showAddDocDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Add Vehicle Document", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(DocumentType.entries) { dt ->
                            FilterChip(
                                selected = docType == dt,
                                onClick = { docType = dt },
                                label = { Text(dt.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                            )
                        }
                    }
                    OutlinedTextField(value = docTitle, onValueChange = { docTitle = it }, label = { Text("Document Title *") }, singleLine = true)
                    OutlinedTextField(value = refNo, onValueChange = { refNo = it }, label = { Text("Policy / Reg / Invoice No *") }, singleLine = true)
                    OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes") }, singleLine = true)
                    OutlinedButton(
                        onClick = { docPicker.launch(arrayOf("application/pdf", "image/*")) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.AttachFile, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (attachedUri.isBlank()) "Attach PDF / Photo" else "File Attached ✓")
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (docTitle.isNotBlank() && refNo.isNotBlank()) {
                            onAddDocument(docType, docTitle.trim(), refNo.trim(), expiry.trim(), attachedUri, notes.trim())
                            showAddDocDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDocDialog = false }) { Text("Cancel") } }
        )
    }

    if (showBicycleLogDialog) {
        var component by remember { mutableStateOf(BicycleComponent.CHAIN) }
        var odoText by remember { mutableStateOf(vehicle.odometerKm.toString()) }
        var frontPsiText by remember { mutableStateOf("40") }
        var rearPsiText by remember { mutableStateOf("45") }
        var elevText by remember { mutableStateOf("650") }
        var cadenceText by remember { mutableStateOf("84") }
        var notes by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showBicycleLogDialog = false },
            containerColor = CharcoalSurface,
            title = { Text("Log Bicycle Care & Telemetry", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(BicycleComponent.entries) { c ->
                            FilterChip(
                                selected = component == c,
                                onClick = { component = c },
                                label = { Text(c.label) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                            )
                        }
                    }
                    OutlinedTextField(value = odoText, onValueChange = { odoText = it.filter(Char::isDigit) }, label = { Text("Odometer (km)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = frontPsiText, onValueChange = { frontPsiText = it.filter(Char::isDigit) }, label = { Text("Front PSI") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = rearPsiText, onValueChange = { rearPsiText = it.filter(Char::isDigit) }, label = { Text("Rear PSI") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = elevText, onValueChange = { elevText = it.filter(Char::isDigit) }, label = { Text("Elevation (m)") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = cadenceText, onValueChange = { cadenceText = it.filter(Char::isDigit) }, label = { Text("Cadence (rpm)") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Service / Ride Notes") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddBicycleCareLog(
                            component,
                            odoText.toIntOrNull() ?: vehicle.odometerKm,
                            frontPsiText.toIntOrNull() ?: 40,
                            rearPsiText.toIntOrNull() ?: 45,
                            elevText.toIntOrNull() ?: 0,
                            cadenceText.toIntOrNull() ?: 80,
                            notes.trim()
                        )
                        showBicycleLogDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Save Log") }
            },
            dismissButton = { TextButton(onClick = { showBicycleLogDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleFormScreen(
    editingVehicle: Vehicle?,
    onBack: () -> Unit,
    onSave: (
        name: String, make: String, model: String, year: Int, type: VehicleType,
        regNo: String, odometerKm: Int, specs: String, modsText: String,
        serviceDueDate: String, nextServiceKm: Int, insuranceExpiry: String, pucExpiry: String,
        accessories: List<VehicleAccessory>,
        isUsedVehicle: Boolean,
        showroomName: String,
        showroomCity: String,
        showroomPhone: String,
        showroomAddress: String,
        purchaseDate: String,
        purchasePriceInr: Int,
        previousOwnersCount: Int,
        previousOwnerName: String,
        purchaseOdometerKm: Int,
        acquisitionNotes: String,
        photos: List<String>
    ) -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) },
    accessoryTaxonomy: AccessoryTaxonomyCatalog = AccessoryCatalog.defaultTaxonomy()
) {
    var type by remember { mutableStateOf(editingVehicle?.type ?: VehicleType.BIKE) }
    val initialMakes = remember(type) { VehicleCatalog.makesFor(type) }
    val initialMake = remember {
        editingVehicle?.make?.takeIf { it.isNotBlank() } ?: initialMakes.first()
    }
    val initialIsCustomMake = remember(editingVehicle) {
        editingVehicle != null && editingVehicle.make !in VehicleCatalog.makesFor(editingVehicle.type)
    }

    var selectedMake by remember { mutableStateOf(if (initialIsCustomMake) "Custom" else initialMake) }
    var customMake by remember { mutableStateOf(if (initialIsCustomMake) editingVehicle?.make.orEmpty() else "") }

    val initialYear = editingVehicle?.year ?: 2024
    var selectedYear by remember { mutableIntStateOf(initialYear) }

    val initialModels = remember(type, selectedMake, selectedYear) {
        if (selectedMake == "Custom") emptyList()
        else VehicleCatalog.modelsFor(type, selectedMake, selectedYear)
    }
    val initialIsCustomModel = remember(editingVehicle) {
        editingVehicle != null && VehicleCatalog.findModel(editingVehicle.type, editingVehicle.make, editingVehicle.model) == null
    }
    var selectedModel by remember {
        mutableStateOf(
            if (initialIsCustomMake || initialIsCustomModel) "Custom"
            else editingVehicle?.model ?: initialModels.firstOrNull()?.model.orEmpty()
        )
    }
    var customModel by remember { mutableStateOf(if (initialIsCustomModel) editingVehicle?.model.orEmpty() else "") }

    var name by remember { mutableStateOf(editingVehicle?.name ?: "") }
    var regNo by remember { mutableStateOf(editingVehicle?.registrationNo ?: "KA-01-") }
    var odoText by remember { mutableStateOf((editingVehicle?.odometerKm ?: 1200).toString()) }
    var specs by remember {
        mutableStateOf(
            editingVehicle?.specs ?: VehicleCatalog.findModel(type, selectedMake, selectedModel)?.defaultSpecs.orEmpty()
        )
    }
    var lastAutoSpecs by remember {
        mutableStateOf(
            if (editingVehicle == null) VehicleCatalog.findModel(type, selectedMake, selectedModel)?.defaultSpecs.orEmpty()
            else ""
        )
    }
    var selectedAccessories by remember {
        mutableStateOf(editingVehicle?.effectiveAccessories.orEmpty())
    }
    var showAccessoryPickerDialog by remember { mutableStateOf(false) }
    var quickCustomModText by remember { mutableStateOf("") }
    var serviceDate by remember { mutableStateOf(editingVehicle?.nextServiceDueDate ?: "2027-01-15") }
    var serviceKmText by remember { mutableStateOf((editingVehicle?.nextServiceKm ?: 5000).toString()) }
    var insuranceExpiry by remember { mutableStateOf(editingVehicle?.insuranceExpiry ?: "2027-06-15") }
    var pucExpiry by remember { mutableStateOf(editingVehicle?.pucExpiry ?: "2027-03-15") }
    var isUsedVehicle by remember { mutableStateOf(editingVehicle?.isUsedVehicle ?: false) }
    var showroomName by remember { mutableStateOf(editingVehicle?.showroomName.orEmpty()) }
    var showroomCity by remember { mutableStateOf(editingVehicle?.showroomCity.orEmpty()) }
    var showroomPhone by remember { mutableStateOf(editingVehicle?.showroomPhone.orEmpty()) }
    var showroomAddress by remember { mutableStateOf(editingVehicle?.showroomAddress.orEmpty()) }
    var purchaseDate by remember { mutableStateOf(editingVehicle?.purchaseDate.orEmpty()) }
    var purchasePriceText by remember {
        mutableStateOf(editingVehicle?.purchasePriceInr?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var previousOwnersText by remember {
        mutableStateOf(
            editingVehicle?.previousOwnersCount?.takeIf { it > 0 }?.toString()
                ?: if (editingVehicle?.isUsedVehicle == true) "1" else ""
        )
    }
    var previousOwnerName by remember { mutableStateOf(editingVehicle?.previousOwnerName.orEmpty()) }
    var purchaseOdometerText by remember {
        mutableStateOf(editingVehicle?.purchaseOdometerKm?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var acquisitionNotes by remember { mutableStateOf(editingVehicle?.acquisitionNotes.orEmpty()) }
    var vehiclePhotos by remember { mutableStateOf(editingVehicle?.photos.orEmpty()) }
    var isUploadingVehiclePhoto by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val vehiclePhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            isUploadingVehiclePhoto = true
            var remaining = uris.size
            uris.forEach { uri ->
                onUploadPhoto(uri, "vehicle", editingVehicle?.id.orEmpty()) { savedUrl ->
                    vehiclePhotos = (vehiclePhotos + savedUrl).distinct()
                    remaining -= 1
                    if (remaining <= 0) isUploadingVehiclePhoto = false
                }
            }
        }
    }

    var makeExpanded by remember { mutableStateOf(false) }
    var modelExpanded by remember { mutableStateOf(false) }
    var yearExpanded by remember { mutableStateOf(false) }

    val makesForType = remember(type) { VehicleCatalog.makesFor(type) }
    val modelsForSelection = remember(type, selectedMake, selectedYear) {
        if (selectedMake == "Custom") emptyList()
        else VehicleCatalog.modelsFor(type, selectedMake, selectedYear)
    }
    val allModelsForMake = remember(type, selectedMake) {
        if (selectedMake == "Custom") emptyList()
        else VehicleCatalog.modelsFor(type, selectedMake, year = null)
    }
    val yearsForSelection = remember(type, selectedMake, selectedModel) {
        if (selectedMake == "Custom" || selectedModel == "Custom") {
            (VehicleCatalog.MAX_YEAR downTo VehicleCatalog.MIN_YEAR).toList()
        } else {
            VehicleCatalog.yearsFor(type, selectedMake, selectedModel)
        }
    }

    fun applyModelDefaults(newType: VehicleType, newMake: String, newModel: String, preserveSpecs: Boolean = false) {
        val entry = VehicleCatalog.findModel(newType, newMake, newModel)
        if (entry != null) {
            if (selectedYear !in entry.yearFrom..entry.yearTo) {
                selectedYear = entry.yearTo
            }
            if (!preserveSpecs && (specs.isBlank() || specs == lastAutoSpecs)) {
                specs = entry.defaultSpecs
                lastAutoSpecs = entry.defaultSpecs
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (editingVehicle == null) "Add Vehicle" else "Edit Vehicle",
            subtitle = "Select Motorcycle or Bicycle • Make, Model & Year",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                SectionHeaderWithIcon(Icons.Default.Category, "Vehicle Type", TextPrimary)
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    VehicleType.entries.forEach { t ->
                        FilterChip(
                            selected = type == t,
                            onClick = {
                                if (type != t) {
                                    type = t
                                    val newMakes = VehicleCatalog.makesFor(t)
                                    val firstMake = newMakes.first()
                                    selectedMake = firstMake
                                    customMake = ""
                                    val firstModel = VehicleCatalog.modelsFor(t, firstMake, selectedYear).firstOrNull()
                                        ?: VehicleCatalog.modelsFor(t, firstMake, null).firstOrNull()
                                    selectedModel = firstModel?.model ?: "Custom"
                                    customModel = ""
                                    if (firstModel != null) {
                                        applyModelDefaults(t, firstMake, firstModel.model)
                                    }
                                    errorMsg = null
                                }
                            },
                            leadingIcon = {
                                Icon(
                                    t.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (type == t) Color.White else RideOrangeBright
                                )
                            },
                            label = { Text(t.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard),
                            modifier = Modifier.testTag("vehicle_type_chip_${t.name.lowercase()}")
                        )
                    }
                }
            }

            // Year Dropdown (select year first or after make/model)
            item {
                ExposedDropdownMenuBox(
                    expanded = yearExpanded,
                    onExpandedChange = { yearExpanded = !yearExpanded }
                ) {
                    OutlinedTextField(
                        value = selectedYear.toString(),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Year *") },
                        leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = RideOrangeBright) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("vehicle_year_dropdown"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = yearExpanded,
                        onDismissRequest = { yearExpanded = false },
                        modifier = Modifier.background(CharcoalSurface)
                    ) {
                        yearsForSelection.forEach { yr ->
                            DropdownMenuItem(
                                text = { Text(yr.toString(), color = TextPrimary) },
                                leadingIcon = { Icon(Icons.Default.Event, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    selectedYear = yr
                                    yearExpanded = false
                                    if (selectedMake != "Custom" && selectedModel != "Custom") {
                                        val compatModels = VehicleCatalog.modelsFor(type, selectedMake, yr)
                                        if (compatModels.none { it.model == selectedModel } && compatModels.isNotEmpty()) {
                                            selectedModel = compatModels.first().model
                                            applyModelDefaults(type, selectedMake, selectedModel)
                                        }
                                    }
                                }
                            )
                        }
                    }
                }
            }

            // Make Dropdown (filtered by Motorcycle vs Bicycle)
            item {
                ExposedDropdownMenuBox(
                    expanded = makeExpanded,
                    onExpandedChange = { makeExpanded = !makeExpanded }
                ) {
                    OutlinedTextField(
                        value = if (selectedMake == "Custom") "Other / Custom Make" else selectedMake,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Make (${type.label}) *") },
                        leadingIcon = { Icon(Icons.Default.Factory, contentDescription = null, tint = RideOrangeBright) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = makeExpanded) },
                        modifier = Modifier
                            .menuAnchor()
                            .fillMaxWidth()
                            .testTag("vehicle_make_dropdown"),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = makeExpanded,
                        onDismissRequest = { makeExpanded = false },
                        modifier = Modifier.background(CharcoalSurface)
                    ) {
                        makesForType.forEach { mk ->
                            val count = VehicleCatalog.modelsFor(type, mk, null).size
                            DropdownMenuItem(
                                text = { Text("$mk ($count models)", color = TextPrimary) },
                                leadingIcon = { Icon(type.icon, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    selectedMake = mk
                                    makeExpanded = false
                                    val matching = VehicleCatalog.modelsFor(type, mk, selectedYear)
                                    val pick = matching.firstOrNull() ?: VehicleCatalog.modelsFor(type, mk, null).firstOrNull()
                                    if (pick != null) {
                                        selectedModel = pick.model
                                        applyModelDefaults(type, mk, pick.model)
                                    } else {
                                        selectedModel = "Custom"
                                    }
                                    errorMsg = null
                                }
                            )
                        }
                        HorizontalDivider(color = SubtleBorder)
                        DropdownMenuItem(
                            text = { Text("Other / Custom Make", color = RideAmber) },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = RideAmber, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                selectedMake = "Custom"
                                selectedModel = "Custom"
                                makeExpanded = false
                            }
                        )
                    }
                }
            }

            if (selectedMake == "Custom") {
                item {
                    OutlinedTextField(
                        value = customMake,
                        onValueChange = { customMake = it; errorMsg = null },
                        label = { Text("Enter Custom Make *") },
                        leadingIcon = { Icon(Icons.Default.Factory, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // Model Dropdown (filtered by Make & Year)
            if (selectedMake != "Custom") {
                item {
                    ExposedDropdownMenuBox(
                        expanded = modelExpanded,
                        onExpandedChange = { modelExpanded = !modelExpanded }
                    ) {
                        OutlinedTextField(
                            value = if (selectedModel == "Custom") "Other / Custom Model" else selectedModel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Model ($selectedMake) *") },
                            supportingText = {
                                Text(
                                    "Showing ${modelsForSelection.size} ${selectedMake} models for $selectedYear",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            },
                            leadingIcon = { Icon(type.icon, contentDescription = null, tint = RideOrangeBright) },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = modelExpanded) },
                            modifier = Modifier
                                .menuAnchor()
                                .fillMaxWidth()
                                .testTag("vehicle_model_dropdown"),
                            shape = RoundedCornerShape(14.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = modelExpanded,
                            onDismissRequest = { modelExpanded = false },
                            modifier = Modifier.background(CharcoalSurface)
                        ) {
                            modelsForSelection.forEach { entry ->
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(entry.model, color = TextPrimary)
                                            Text("${entry.yearFrom}–${entry.yearTo}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        }
                                    },
                                    leadingIcon = { Icon(type.icon, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp)) },
                                    onClick = {
                                        selectedModel = entry.model
                                        modelExpanded = false
                                        applyModelDefaults(type, selectedMake, entry.model)
                                        errorMsg = null
                                    }
                                )
                            }
                            if (modelsForSelection.size < allModelsForMake.size) {
                                HorizontalDivider(color = SubtleBorder)
                                allModelsForMake.filter { it !in modelsForSelection }.forEach { entry ->
                                    DropdownMenuItem(
                                        text = {
                                            Column {
                                                Text(entry.model, color = TextSecondary)
                                                Text("Years ${entry.yearFrom}–${entry.yearTo}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                        },
                                        leadingIcon = { Icon(Icons.Default.History, contentDescription = null, tint = TextMuted, modifier = Modifier.size(18.dp)) },
                                        onClick = {
                                            selectedModel = entry.model
                                            selectedYear = entry.yearTo
                                            modelExpanded = false
                                            applyModelDefaults(type, selectedMake, entry.model)
                                            errorMsg = null
                                        }
                                    )
                                }
                            }
                            HorizontalDivider(color = SubtleBorder)
                            DropdownMenuItem(
                                text = { Text("Other / Custom Model", color = RideAmber) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null, tint = RideAmber, modifier = Modifier.size(18.dp)) },
                                onClick = {
                                    selectedModel = "Custom"
                                    modelExpanded = false
                                }
                            )
                        }
                    }
                }
            }

            if (selectedModel == "Custom" || selectedMake == "Custom") {
                item {
                    OutlinedTextField(
                        value = customModel,
                        onValueChange = { customModel = it; errorMsg = null },
                        label = { Text("Enter Custom Model *") },
                        leadingIcon = { Icon(type.icon, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            item {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text("Garage Nickname *") },
                    placeholder = { Text("e.g., Sherpa, Trailblazer, Carbon Aero") },
                    leadingIcon = { Icon(Icons.Default.Badge, contentDescription = null, tint = RideOrangeBright) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = regNo,
                        onValueChange = { regNo = it },
                        label = { Text(if (type == VehicleType.BICYCLE) "Frame Serial / Tag" else "Registration No") },
                        leadingIcon = { Icon(Icons.Default.ConfirmationNumber, contentDescription = null) },
                        modifier = Modifier.weight(1.2f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = odoText,
                        onValueChange = { odoText = it.filter(Char::isDigit) },
                        label = { Text("Odo (km)") },
                        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            item {
                OutlinedTextField(
                    value = specs,
                    onValueChange = { specs = it },
                    label = { Text(if (type == VehicleType.BICYCLE) "Frame, Groupset & Key Specs" else "Engine & Key Specs") },
                    leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(
                                icon = Icons.Default.Extension,
                                title = "Accessories & Mods (${selectedAccessories.size})",
                                tint = RideOrangeBright,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            TextButton(
                                onClick = { showAccessoryPickerDialog = true },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("vehicle_form_add_accessory_btn")
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Catalog", color = RideOrange, fontWeight = FontWeight.SemiBold, maxLines = 1)
                            }
                        }

                        if (selectedAccessories.isEmpty()) {
                            Text(
                                "Pick accessories by category, subcategory, brand & product, or add a quick custom mod below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        } else {
                            selectedAccessories.forEach { acc ->
                                VehicleAccessoryCard(
                                    accessory = acc,
                                    canRemove = true,
                                    onRemove = {
                                        selectedAccessories = selectedAccessories.filterNot { it.id == acc.id }
                                    }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = quickCustomModText,
                                onValueChange = { quickCustomModText = it },
                                label = { Text("Quick Custom Accessory / Mod") },
                                leadingIcon = { Icon(Icons.Default.Build, contentDescription = null) },
                                modifier = Modifier.weight(1f).testTag("vehicle_quick_custom_mod_input"),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp)
                            )
                            FilledTonalButton(
                                onClick = {
                                    val trimmed = quickCustomModText.trim()
                                    if (trimmed.isNotEmpty()) {
                                        val customAcc = VehicleAccessory(
                                            id = "acc_${System.currentTimeMillis()}_${trimmed.hashCode()}",
                                            category = AccessoryCategory.PROTECTION_ARMOR,
                                            subCategory = "Custom Accessory",
                                            brand = "",
                                            productName = trimmed,
                                            installedDate = com.example.hardware.DateUtils.todayIso()
                                        )
                                        selectedAccessories = selectedAccessories + customAcc
                                        quickCustomModText = ""
                                    }
                                },
                                modifier = Modifier.height(52.dp).testTag("vehicle_quick_custom_mod_add_btn"),
                                colors = ButtonDefaults.filledTonalButtonColors(
                                    containerColor = RideOrangeDim,
                                    contentColor = RideOrangeBright
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Add")
                            }
                        }
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = serviceDate,
                        onValueChange = { serviceDate = it },
                        label = { Text("Next Service") },
                        leadingIcon = { Icon(Icons.Default.Event, contentDescription = null) },
                        modifier = Modifier.weight(1.2f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = serviceKmText,
                        onValueChange = { serviceKmText = it.filter(Char::isDigit) },
                        label = { Text("Service Km") },
                        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = insuranceExpiry,
                        onValueChange = { insuranceExpiry = it },
                        label = { Text(if (type == VehicleType.BICYCLE) "Theft / Cover Expiry" else "Insurance Expiry") },
                        leadingIcon = { Icon(Icons.Default.VerifiedUser, contentDescription = null) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                    OutlinedTextField(
                        value = pucExpiry,
                        onValueChange = { pucExpiry = it },
                        label = { Text(if (type == VehicleType.BICYCLE) "Warranty / Pass" else "PUC Expiry") },
                        leadingIcon = { Icon(Icons.Default.Eco, contentDescription = null) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }
            item {
                ShowroomAndOwnershipFormCard(
                    makeHint = if (selectedMake == "Custom") customMake else selectedMake,
                    isUsedVehicle = isUsedVehicle,
                    onUsedChange = { isUsedVehicle = it },
                    showroomName = showroomName,
                    onShowroomNameChange = { showroomName = it },
                    showroomCity = showroomCity,
                    onShowroomCityChange = { showroomCity = it },
                    showroomPhone = showroomPhone,
                    onShowroomPhoneChange = { showroomPhone = it },
                    showroomAddress = showroomAddress,
                    onShowroomAddressChange = { showroomAddress = it },
                    purchaseDate = purchaseDate,
                    onPurchaseDateChange = { purchaseDate = it },
                    purchasePriceText = purchasePriceText,
                    onPurchasePriceChange = { purchasePriceText = it },
                    previousOwnersText = previousOwnersText,
                    onPreviousOwnersChange = { previousOwnersText = it },
                    previousOwnerName = previousOwnerName,
                    onPreviousOwnerNameChange = { previousOwnerName = it },
                    purchaseOdometerText = purchaseOdometerText,
                    onPurchaseOdometerChange = { purchaseOdometerText = it },
                    acquisitionNotes = acquisitionNotes,
                    onAcquisitionNotesChange = { acquisitionNotes = it }
                )
            }
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        SectionHeaderWithIcon(Icons.Default.PhotoLibrary, "Vehicle Photos (Cloud Backed Up)", RideOrangeBright)
                        if (vehiclePhotos.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(vehiclePhotos, key = { it }) { photoUrl ->
                                    Box(modifier = Modifier.size(92.dp)) {
                                        RidePhoto(
                                            url = photoUrl,
                                            contentDescription = "Vehicle photo",
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        IconButton(
                                            onClick = { vehiclePhotos = vehiclePhotos - photoUrl },
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.65f))
                                        ) {
                                            Icon(
                                                Icons.Default.Close,
                                                contentDescription = "Remove photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                vehiclePhotoPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            enabled = !isUploadingVehiclePhoto,
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("vehicle_upload_photo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.6f))
                        ) {
                            if (isUploadingVehiclePhoto) {
                                CircularProgressIndicator(color = RideOrange, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(localizedString(R.string.photo_uploading), color = RideOrangeBright)
                            } else {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(localizedString(R.string.upload_photo_gallery), color = RideOrangeBright, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
            if (errorMsg != null) {
                item {
                    IconTextRow(Icons.Default.ErrorOutline, errorMsg!!, StatusRed, StatusRed)
                }
            }
            item {
                val resolvedMake = if (selectedMake == "Custom") customMake else selectedMake
                val resolvedModel = if (selectedModel == "Custom" || selectedMake == "Custom") customModel else selectedModel
                val resolvedModsText = selectedAccessories.joinToString(", ") { it.displayTitle }
                Button(
                    onClick = {
                        if (name.isBlank() || resolvedMake.isBlank() || resolvedModel.isBlank()) {
                            errorMsg = "Please fill in Garage Nickname, Make, and Model."
                        } else {
                            onSave(
                                name, resolvedMake, resolvedModel,
                                selectedYear,
                                type, regNo,
                                odoText.toIntOrNull() ?: 0,
                                specs, resolvedModsText, serviceDate,
                                serviceKmText.toIntOrNull() ?: 5000,
                                insuranceExpiry, pucExpiry,
                                selectedAccessories,
                                isUsedVehicle,
                                showroomName,
                                showroomCity,
                                showroomPhone,
                                showroomAddress,
                                purchaseDate,
                                purchasePriceText.toIntOrNull() ?: 0,
                                previousOwnersText.toIntOrNull() ?: 0,
                                previousOwnerName,
                                purchaseOdometerText.toIntOrNull() ?: 0,
                                acquisitionNotes,
                                vehiclePhotos
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("save_vehicle_btn"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (editingVehicle == null) "Save Vehicle" else "Update Vehicle", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showAccessoryPickerDialog) {
        InlineAccessoryPickerDialog(
            vehicleType = type,
            taxonomy = accessoryTaxonomy,
            onDismiss = { showAccessoryPickerDialog = false },
            onPick = { picked ->
                selectedAccessories = selectedAccessories + picked
                showAccessoryPickerDialog = false
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onAddGear: () -> Unit,
    onEditGear: (String) -> Unit,
    onDeleteGear: (String) -> Unit = {},
    onOpenGearDetail: (String) -> Unit = onEditGear
) {
    val activeCategories = remember(state.gearTaxonomy) { state.gearTaxonomy.activeCategories }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var gearToDelete by remember { mutableStateOf<GearItem?>(null) }
    val myGear = remember(state.gear, state.currentUserId, selectedCategoryId) {
        state.gear.filter {
            it.ownerId == state.currentUserId &&
                (selectedCategoryId == null || it.effectiveCategoryId.equals(selectedCategoryId, ignoreCase = true))
        }
    }
    val helmetAlerts = state.reminderBanners.filter { it.targetTab == "gear" }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Riding Gear",
            subtitle = "${state.gear.count { it.ownerId == state.currentUserId }} items in vault",
            onBack = onBack,
            actions = {
                TextButton(onClick = onAddGear, modifier = Modifier.testTag("gear_add_button")) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                    Spacer(Modifier.width(4.dp))
                    Text("Add Gear", color = RideOrange)
                }
            }
        )

        LazyRow(
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item {
                FilterChip(
                    selected = selectedCategoryId == null,
                    onClick = { selectedCategoryId = null },
                    leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("All") },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                )
            }
            items(activeCategories, key = { it.id }) { catSpec ->
                val isCatSelected = selectedCategoryId.equals(catSpec.id, ignoreCase = true)
                val catIcon = gearCategoryIconForKey(catSpec.iconKey, catSpec.category)
                FilterChip(
                    selected = isCatSelected,
                    onClick = { selectedCategoryId = if (isCatSelected) null else catSpec.id },
                    leadingIcon = {
                        Icon(
                            catIcon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isCatSelected) Color.White else RideOrangeBright
                        )
                    },
                    label = { Text(catSpec.label) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCard)
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (helmetAlerts.isNotEmpty()) {
                items(helmetAlerts, key = { it.id }) { rem ->
                    ReminderBanner(item = rem, onClick = {})
                }
            }
            if (myGear.isEmpty()) {
                item {
                    EmptyStateView(
                        icon = Icons.Default.Shield,
                        title = "No gear in this category",
                        subtitle = "Track helmets, jackets, intercoms, and safety expiry dates.",
                        actionLabel = "Add Gear",
                        onAction = onAddGear
                    )
                }
            } else {
                items(myGear, key = { it.id }) { item ->
                    val gallery = item.galleryPhotos
                    val itemSpec = state.gearTaxonomy.specForId(item.effectiveCategoryId)
                    val itemCatIcon = gearCategoryIconForKey(itemSpec.iconKey, item.category)
                    Surface(
                        modifier = Modifier
                            .animateItem()
                            .fillMaxWidth()
                            .pressScaleClickable { onOpenGearDetail(item.id) }
                            .testTag("gear_vault_card_${item.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                RidePhoto(
                                    url = gallery.firstOrNull().orEmpty(),
                                    contentDescription = item.name,
                                    modifier = Modifier.size(68.dp),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        StatusPill(item.effectiveCategoryLabel, RideOrangeDim, RideOrangeBright, itemCatIcon)
                                        if (gallery.size > 1) {
                                            StatusPill("${gallery.size} pics", ElevatedCardHigh, TextSecondary, Icons.Default.PhotoLibrary)
                                        }
                                        if (item.expiryDate != null) {
                                            StatusPill("Exp: ${item.expiryDate}", RideAmberDim, RideAmber, Icons.Default.EventBusy)
                                        }
                                    }
                                    Text(
                                        text = item.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    IconTextRow(Icons.Default.Verified, "${item.brand} • ${item.size} • ${item.condition}")
                                    if (item.specsSummary.isNotBlank()) {
                                        IconTextRow(itemCatIcon, item.specsSummary, RideOrangeBright, TextSecondary)
                                    }
                                    IconTextRow(Icons.Default.CalendarToday, "Purchased ${item.purchaseDate}", TextMuted, TextMuted)
                                    if (item.storeName.isNotBlank()) {
                                        IconTextRow(
                                            icon = if (item.isOnlinePurchase) Icons.Default.Language else Icons.Default.Storefront,
                                            text = item.storeName,
                                            iconTint = TextSecondary,
                                            textColor = TextSecondary
                                        )
                                    }
                                }
                            }
                            HorizontalDivider(color = SubtleBorder.copy(alpha = 0.65f))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalButton(
                                    onClick = { onEditGear(item.id) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gear_vault_edit_${item.id}"),
                                    colors = ButtonDefaults.filledTonalButtonColors(
                                        containerColor = RideOrangeDim,
                                        contentColor = RideOrangeBright
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit ${item.name}", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit", fontWeight = FontWeight.SemiBold)
                                }
                                OutlinedButton(
                                    onClick = { gearToDelete = item },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("gear_vault_delete_${item.id}"),
                                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.55f)),
                                    colors = ButtonDefaults.outlinedButtonColors(
                                        containerColor = StatusRedDim.copy(alpha = 0.25f),
                                        contentColor = StatusRed
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Icon(Icons.Default.DeleteOutline, contentDescription = "Delete ${item.name}", modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Delete", fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    gearToDelete?.let { targetGear ->
        AlertDialog(
            onDismissRequest = { gearToDelete = null },
            containerColor = CharcoalSurface,
            title = { Text("Delete ${targetGear.name}?", color = TextPrimary, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    "This removes ${targetGear.brand} ${targetGear.name} from your Riding Gear Vault and Firestore.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteGear(targetGear.id)
                        gearToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("gear_vault_delete_confirm_btn")
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { gearToDelete = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GearDetailScreen(
    item: GearItem,
    isOwner: Boolean,
    gearTaxonomy: GearTaxonomyCatalog = GearCatalog.defaultTaxonomy(),
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit = {}
) {
    val formSpec = remember(item.effectiveCategoryId, gearTaxonomy) { gearTaxonomy.specForId(item.effectiveCategoryId) }
    val gallery = remember(item.photos, item.photoUrl) { item.galleryPhotos }
    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = item.name,
            subtitle = "${item.brand} • ${item.effectiveCategoryLabel}",
            onBack = onBack,
            actions = {
                if (isOwner) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp).testTag("gear_detail_top_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Gear", tint = RideOrange)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.size(48.dp).testTag("gear_detail_top_delete_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Gear", tint = StatusRed)
                    }
                }
            }
        )

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 16.dp,
                bottom = if (isOwner) 16.dp else navBarBottomPadding(16.dp)
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Photo Gallery
            item {
                if (gallery.isEmpty()) {
                    RidePhoto(
                        url = "",
                        contentDescription = item.name,
                        modifier = Modifier.fillMaxWidth().height(210.dp),
                        shape = RoundedCornerShape(18.dp)
                    )
                } else if (gallery.size == 1) {
                    Box(modifier = Modifier.fillMaxWidth().clickable { previewPhotoUrl = gallery.first() }) {
                        RidePhoto(
                            url = gallery.first(),
                            contentDescription = item.name,
                            modifier = Modifier.fillMaxWidth().height(220.dp),
                            shape = RoundedCornerShape(18.dp)
                        )
                        Surface(
                            color = Color.Black.copy(alpha = 0.6f),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                                Text("1 / 1", style = MaterialTheme.typography.labelSmall, color = Color.White)
                            }
                        }
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        itemsIndexed(gallery) { index, uri ->
                            Box(
                                modifier = Modifier
                                    .width(276.dp)
                                    .height(205.dp)
                                    .clickable { previewPhotoUrl = uri }
                                    .testTag("gear_detail_photo_$index")
                            ) {
                                RidePhoto(
                                    url = uri,
                                    contentDescription = "${item.name} photo ${index + 1}",
                                    modifier = Modifier.fillMaxSize(),
                                    shape = RoundedCornerShape(18.dp)
                                )
                                Surface(
                                    color = Color.Black.copy(alpha = 0.62f),
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp)
                                ) {
                                    Text(
                                        text = "${index + 1} / ${gallery.size}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 2. Title & Status Pills
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(item.category.label, RideOrangeDim, RideOrangeBright, item.category.icon)
                            StatusPill(item.condition, StatusGreenDim, StatusGreen, Icons.Default.Verified)
                        }
                        Text(item.name, style = MaterialTheme.typography.headlineSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                        IconTextRow(Icons.Default.Store, "Brand: ${item.brand}", RideOrangeBright, TextPrimary)
                    }
                }
            }

            // 3. Expiry / Safety Banner if set
            if (!item.expiryDate.isNullOrBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RideAmberDim,
                        border = BorderStroke(1.dp, RideAmber.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = if (item.category == GearCategory.HELMET) Icons.Default.HealthAndSafety else Icons.Default.EventBusy,
                                contentDescription = null,
                                tint = RideAmber,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (item.category == GearCategory.HELMET) "Helmet EPS Safety Lifecycle" else "Warranty / Care Expiry",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Tracked replacement / expiry date: ${item.expiryDate}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }

            // 4. Complete Gear Details Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeaderWithIcon(item.category.icon, "Complete ${item.category.label} Details", RideOrangeBright)
                        GearSpecDetailRow(Icons.Default.Verified, "Brand", item.brand)
                        GearSpecDetailRow(Icons.Default.Category, "Category", item.category.label)
                        GearSpecDetailRow(Icons.Default.Straighten, formSpec.sizeLabel, item.size)
                        GearSpecDetailRow(Icons.Default.Grade, "Condition", item.condition)
                        GearSpecDetailRow(Icons.Default.CalendarToday, "Purchased On", item.purchaseDate)
                        if (!item.expiryDate.isNullOrBlank()) {
                            GearSpecDetailRow(
                                icon = Icons.Default.EventBusy,
                                label = formSpec.expiryLabel?.substringBefore(" (") ?: "Expiry Date",
                                value = item.expiryDate
                            )
                        }
                    }
                }
            }

            // 5. Category-Specific Specs Breakdown
            if (item.specsSummary.isNotBlank()) {
                val specTokens = item.specsSummary.split("•").map { it.trim() }.filter { it.isNotEmpty() }
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderWithIcon(Icons.Default.Tune, "Technical Specs & Setup", RideOrangeBright)
                            specTokens.forEach { token ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RideOrange, modifier = Modifier.size(16.dp))
                                    Text(token, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                        }
                    }
                }
            }

            if (item.storeName.isNotBlank() || item.storeWebsite.isNotBlank()) {
                item {
                    PurchaseSourceDetailCard(
                        storeName = item.storeName,
                        storeWebsite = item.storeWebsite,
                        isOnlinePurchase = item.isOnlinePurchase
                    )
                }
            }
        }

        if (isOwner) {
            Surface(
                color = CharcoalSurface,
                tonalElevation = 0.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    HorizontalDivider(color = SubtleBorder.copy(alpha = 0.6f), thickness = 0.5.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showDeleteConfirm = true },
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("gear_detail_delete_btn"),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusRed)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = StatusRed, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onEdit,
                            modifier = Modifier.weight(1f).height(52.dp).testTag("gear_detail_edit_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Edit Gear & Photos", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }

    if (previewPhotoUrl != null) {
        AlertDialog(
            onDismissRequest = { previewPhotoUrl = null },
            containerColor = CharcoalSurface,
            title = { Text(item.name, color = TextPrimary) },
            text = {
                RidePhoto(
                    url = previewPhotoUrl.orEmpty(),
                    contentDescription = item.name,
                    modifier = Modifier.fillMaxWidth().height(260.dp),
                    shape = RoundedCornerShape(14.dp)
                )
            },
            confirmButton = {
                TextButton(onClick = { previewPhotoUrl = null }) {
                    Text("Close", color = RideOrangeBright)
                }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CharcoalSurface,
            title = { Text("Delete Gear Item?", color = TextPrimary) },
            text = {
                Text(
                    "Remove '${item.name}' from your Riding Gear Vault?",
                    color = TextSecondary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                    modifier = Modifier.testTag("gear_detail_confirm_delete_btn")
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun GearSpecDetailRow(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(icon, contentDescription = null, tint = TextSecondary, modifier = Modifier.size(18.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = TextPrimary,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.End,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun GearFormScreen(
    editingItem: GearItem?,
    gearTaxonomy: GearTaxonomyCatalog = GearCatalog.defaultTaxonomy(),
    onBack: () -> Unit,
    onSave: (
        category: GearCategory,
        categoryId: String,
        categoryLabel: String,
        name: String,
        brand: String,
        size: String,
        purchaseDate: String,
        expiryDate: String?,
        condition: String,
        specsSummary: String,
        photos: List<String>,
        storeName: String,
        storeWebsite: String,
        isOnlinePurchase: Boolean
    ) -> Unit,
    onUploadPhoto: (Uri, String, String, (String) -> Unit) -> Unit = { uri, _, _, cb -> cb(uri.toString()) }
) {
    val activeCategories = remember(gearTaxonomy) { gearTaxonomy.activeCategories }
    var selectedCategoryId by remember {
        mutableStateOf(editingItem?.effectiveCategoryId ?: activeCategories.first().id)
    }
    val formSpec = remember(selectedCategoryId, gearTaxonomy) {
        gearTaxonomy.specForId(selectedCategoryId)
    }
    val category = formSpec.category
    val categoryIcon = remember(formSpec.iconKey, formSpec.category) {
        gearCategoryIconForKey(formSpec.iconKey, formSpec.category)
    }
    val isHelmetCategory = formSpec.id.equals(GearCategory.HELMET.name, ignoreCase = true)

    val initialIsCustomBrand = remember(editingItem, formSpec) {
        editingItem != null && editingItem.brand !in gearTaxonomy.brandsFor(editingItem.effectiveCategoryId)
    }
    var selectedBrand by remember {
        mutableStateOf(
            when {
                editingItem == null -> formSpec.brands.firstOrNull() ?: "Other / Custom"
                initialIsCustomBrand -> "Other / Custom"
                else -> editingItem.brand
            }
        )
    }
    var customBrand by remember {
        mutableStateOf(if (initialIsCustomBrand) editingItem?.brand.orEmpty() else "")
    }

    var name by remember { mutableStateOf(editingItem?.name ?: "") }

    val initialSizeIsCustom = remember(editingItem, gearTaxonomy) {
        editingItem != null && editingItem.size !in gearTaxonomy.specForId(editingItem.effectiveCategoryId).sizeOptions
    }
    var selectedSize by remember {
        mutableStateOf(
            when {
                editingItem == null -> formSpec.sizeOptions.firstOrNull() ?: "Other / Custom"
                initialSizeIsCustom -> "Other / Custom"
                else -> editingItem.size
            }
        )
    }
    var customSize by remember {
        mutableStateOf(if (initialSizeIsCustom) editingItem?.size.orEmpty() else "")
    }

    var spec1Value by remember { mutableStateOf(formSpec.spec1Options.firstOrNull().orEmpty()) }
    var spec2Value by remember { mutableStateOf(formSpec.spec2Options.firstOrNull().orEmpty()) }
    var condition by remember {
        mutableStateOf(editingItem?.condition ?: formSpec.conditions.firstOrNull() ?: "Good")
    }
    var selectedFeatures by remember {
        mutableStateOf(
            if (editingItem != null && editingItem.specsSummary.isNotBlank()) {
                formSpec.featureTags.filter { it in editingItem.specsSummary }.toSet()
            } else emptySet()
        )
    }

    var purchaseDate by remember { mutableStateOf(editingItem?.purchaseDate ?: "2026-11-01") }
    var expiryDate by remember { mutableStateOf(editingItem?.expiryDate ?: "") }
    var storeName by remember { mutableStateOf(editingItem?.storeName.orEmpty()) }
    var storeWebsite by remember { mutableStateOf(editingItem?.storeWebsite.orEmpty()) }
    var isOnlinePurchase by remember { mutableStateOf(editingItem?.isOnlinePurchase ?: false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    val storePresetOptions = remember(gearTaxonomy.storePresets) {
        gearTaxonomy.storePresets.map { StorePresetOption(it.name, it.website, it.isOnline) }
            .ifEmpty { StorePresets.gearPresets }
    }

    val context = LocalContext.current
    var photos by remember {
        mutableStateOf(
            editingItem?.galleryPhotos?.takeIf { it.isNotEmpty() }
                ?: listOfNotNull(formSpec.dummyPhotoPresets.firstOrNull()?.uri)
        )
    }
    var hasUserEditedPhotos by remember { mutableStateOf(editingItem != null) }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        if (uris.isNotEmpty()) {
            hasUserEditedPhotos = true
            uris.forEach { uri ->
                onUploadPhoto(uri, "gear", editingItem?.id.orEmpty()) { savedUrl ->
                    photos = (photos + savedUrl).distinct()
                }
            }
        }
    }

    fun selectCategory(nextSpec: GearCategoryFormSpec) {
        if (selectedCategoryId.equals(nextSpec.id, ignoreCase = true)) return
        selectedCategoryId = nextSpec.id
        val matchesEdited = editingItem?.effectiveCategoryId.equals(nextSpec.id, ignoreCase = true)
        val editedBrandCustom = matchesEdited && editingItem!!.brand !in nextSpec.brands
        selectedBrand = when {
            matchesEdited && !editedBrandCustom -> editingItem!!.brand
            matchesEdited -> "Other / Custom"
            else -> nextSpec.brands.firstOrNull() ?: "Other / Custom"
        }
        customBrand = if (editedBrandCustom) editingItem!!.brand else ""
        val editedSizeCustom = matchesEdited && editingItem!!.size !in nextSpec.sizeOptions
        selectedSize = when {
            matchesEdited && !editedSizeCustom -> editingItem!!.size
            matchesEdited -> "Other / Custom"
            else -> nextSpec.sizeOptions.firstOrNull() ?: "Other / Custom"
        }
        customSize = if (editedSizeCustom) editingItem!!.size else ""
        spec1Value = nextSpec.spec1Options.firstOrNull().orEmpty()
        spec2Value = nextSpec.spec2Options.firstOrNull().orEmpty()
        condition = if (matchesEdited) editingItem!!.condition else nextSpec.conditions.firstOrNull() ?: "Good"
        selectedFeatures = emptySet()
        if (nextSpec.expiryLabel == null) {
            expiryDate = ""
        } else if (matchesEdited) {
            expiryDate = editingItem?.expiryDate.orEmpty()
        }
        if (!hasUserEditedPhotos) {
            photos = listOfNotNull(nextSpec.dummyPhotoPresets.firstOrNull()?.uri)
        }
        errorMsg = null
    }

    val effectiveBrand = if (selectedBrand == "Other / Custom") customBrand.trim() else selectedBrand
    val effectiveSize = if (selectedSize == "Other / Custom") customSize.trim() else selectedSize
    val modelSuggestions = remember(selectedCategoryId, effectiveBrand, gearTaxonomy) {
        gearTaxonomy.modelSuggestionsFor(selectedCategoryId, effectiveBrand)
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = if (editingItem == null) "Add Riding Gear" else "Edit Riding Gear",
            subtitle = "${formSpec.label} • ${if (gearTaxonomy.isSyncedFromCloud) "Live Firestore Catalog" else "Category-Specific Specs"}",
            onBack = onBack
        )
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = navBarBottomPadding(16.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Visual Category Selector Grid with Prominent Icons (Synced from Firestore)
            item {
                SectionHeaderWithIcon(Icons.Default.Category, "Select Gear Category", TextPrimary)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    activeCategories.forEach { catSpec ->
                        val isSelected = selectedCategoryId.equals(catSpec.id, ignoreCase = true)
                        val iconVec = gearCategoryIconForKey(catSpec.iconKey, catSpec.category)
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable { selectCategory(catSpec) }
                                .testTag("gear_cat_card_${catSpec.id.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected) RideOrangeDim else ElevatedCard,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) RideOrange else SubtleBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) RideOrange else ElevatedCardHigh),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = iconVec,
                                        contentDescription = catSpec.label,
                                        tint = if (isSelected) Color.White else RideOrangeBright,
                                        modifier = Modifier.size(17.dp)
                                    )
                                }
                                Text(
                                    text = catSpec.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (isSelected) RideOrangeBright else TextPrimary,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // 2. Category Context Banner (visually switches form identity per category)
            item {
                AnimatedContent(targetState = formSpec, label = "gear_category_banner") { spec ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(RideOrangeDim),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = gearCategoryIconForKey(spec.iconKey, spec.category),
                                    contentDescription = null,
                                    tint = RideOrangeBright,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(spec.bannerTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                                Text(spec.bannerSubtitle, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                        }
                    }
                }
            }

            // 2.5 Gear Photos (Device Gallery Picker + Dummy Gear Pics)
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(
                                icon = Icons.Default.PhotoLibrary,
                                title = "Gear Photos (${photos.size})",
                                tint = RideOrangeBright,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Tap photo to set Cover",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }

                        if (photos.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                itemsIndexed(photos) { idx, uri ->
                                    Box(
                                        modifier = Modifier
                                            .size(width = 124.dp, height = 96.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (idx > 0) {
                                                    photos = listOf(uri) + photos.filterIndexed { i, _ -> i != idx }
                                                    hasUserEditedPhotos = true
                                                }
                                            }
                                            .testTag("gear_selected_photo_$idx")
                                    ) {
                                        RidePhoto(
                                            url = uri,
                                            contentDescription = "Selected gear photo ${idx + 1}",
                                            modifier = Modifier.fillMaxSize(),
                                            shape = RoundedCornerShape(12.dp)
                                        )
                                        if (idx == 0) {
                                            Surface(
                                                color = RideOrange,
                                                shape = RoundedCornerShape(50),
                                                modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                            ) {
                                                Text(
                                                    text = "Cover",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                        if (photos.size > 1) {
                                            Surface(
                                                color = Color.Black.copy(alpha = 0.68f),
                                                shape = CircleShape,
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(4.dp)
                                                    .size(26.dp)
                                                    .clickable {
                                                        photos = photos.filterIndexed { i, _ -> i != idx }
                                                        hasUserEditedPhotos = true
                                                    }
                                                    .testTag("gear_remove_photo_$idx")
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Remove photo",
                                                        tint = Color.White,
                                                        modifier = Modifier.size(15.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("gear_add_gallery_photo_btn"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.7f))
                        ) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = RideOrangeBright)
                            Spacer(Modifier.width(8.dp))
                            Text("Add Photo from Gallery", color = RideOrangeBright, fontWeight = FontWeight.SemiBold)
                        }

                        if (formSpec.dummyPhotoPresets.isNotEmpty()) {
                            Text(
                                text = "Or add Dummy ${formSpec.label} Pics",
                                style = MaterialTheme.typography.labelMedium,
                                color = TextSecondary
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(formSpec.dummyPhotoPresets, key = { it.uri }) { preset ->
                                    val isAdded = preset.uri in photos
                                    Surface(
                                        modifier = Modifier
                                            .width(134.dp)
                                            .clickable {
                                                photos = if (isAdded && photos.size > 1) {
                                                    photos - preset.uri
                                                } else {
                                                    (photos + preset.uri).distinct()
                                                }
                                                hasUserEditedPhotos = true
                                            }
                                            .testTag("gear_dummy_pic_${preset.uri.removePrefix("rc://")}"),
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isAdded) RideOrangeDim else ElevatedCardHigh,
                                        border = BorderStroke(1.dp, if (isAdded) RideOrange else SubtleBorder)
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(6.dp),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Box(modifier = Modifier.fillMaxWidth().height(64.dp)) {
                                                RidePhoto(
                                                    url = preset.uri,
                                                    contentDescription = preset.label,
                                                    modifier = Modifier.fillMaxSize(),
                                                    shape = RoundedCornerShape(8.dp)
                                                )
                                                Surface(
                                                    color = if (isAdded) RideOrange else Color.Black.copy(alpha = 0.6f),
                                                    shape = CircleShape,
                                                    modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(22.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(
                                                            imageVector = if (isAdded) Icons.Default.Check else Icons.Default.Add,
                                                            contentDescription = null,
                                                            tint = Color.White,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            Text(
                                                text = preset.label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isAdded) RideOrangeBright else TextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Category-Filtered Brand Dropdown
            item {
                GearDropdownField(
                    label = "${formSpec.label} Brand *",
                    value = selectedBrand,
                    options = formSpec.brands + "Other / Custom",
                    leadingIcon = categoryIcon,
                    itemIcon = Icons.Default.Verified,
                    testTag = "gear_brand_dropdown",
                    onSelect = { chosen ->
                        selectedBrand = chosen
                        if (chosen != "Other / Custom") customBrand = ""
                        errorMsg = null
                    }
                )
            }

            if (selectedBrand == "Other / Custom") {
                item {
                    OutlinedTextField(
                        value = customBrand,
                        onValueChange = { customBrand = it; errorMsg = null },
                        label = { Text("Custom Brand Name *") },
                        leadingIcon = { Icon(Icons.Default.Store, contentDescription = null, tint = RideOrangeBright) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // 4. Category-Specific Model Name + Popular Model Quick Picks + Auto-Filled Product Details
            item {
                val matchedProductDetail = remember(gearTaxonomy, selectedCategoryId, selectedBrand, name) {
                    gearTaxonomy.productDetailFor(selectedCategoryId, selectedBrand, name)
                }
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; errorMsg = null },
                    label = { Text(formSpec.nameLabel) },
                    placeholder = { Text(formSpec.namePlaceholder) },
                    leadingIcon = { Icon(categoryIcon, contentDescription = null, tint = RideOrangeBright) },
                    modifier = Modifier.fillMaxWidth().testTag("gear_name_input"),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
                if (modelSuggestions.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(modelSuggestions) { suggestion ->
                            val prod = gearTaxonomy.productDetailFor(selectedCategoryId, selectedBrand, suggestion)
                            val isSelected = name.equals(suggestion, ignoreCase = true)
                            SuggestionChip(
                                onClick = {
                                    name = suggestion
                                    errorMsg = null
                                    if (prod != null) {
                                        if (prod.spec1.isNotBlank()) spec1Value = prod.spec1
                                        if (prod.spec2.isNotBlank()) spec2Value = prod.spec2
                                        if (prod.featureTags.isNotEmpty()) {
                                            selectedFeatures = prod.featureTags.filter { it in formSpec.featureTags }.toSet()
                                        }
                                    }
                                },
                                icon = {
                                    Icon(
                                        if (isSelected) Icons.Default.Check else Icons.Default.AutoAwesome,
                                        contentDescription = null,
                                        modifier = Modifier.size(14.dp),
                                        tint = if (isSelected) Color.White else RideOrangeBright
                                    )
                                },
                                label = {
                                    val priceSuffix = if (prod != null && prod.priceInr > 0) " • ₹%,d".format(prod.priceInr) else ""
                                    Text("$suggestion$priceSuffix")
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = if (isSelected) RideOrange else ElevatedCardHigh,
                                    labelColor = if (isSelected) Color.White else TextPrimary
                                )
                            )
                        }
                    }
                }
                if (matchedProductDetail != null && matchedProductDetail.highlights.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${matchedProductDetail.brand} ${matchedProductDetail.model}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = RideOrangeBright,
                                    fontWeight = FontWeight.Bold
                                )
                                if (matchedProductDetail.priceInr > 0) {
                                    Text(
                                        text = "Est. MRP ₹%,d".format(matchedProductDetail.priceInr),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StatusGreen,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Text(
                                text = matchedProductDetail.highlights,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }

            // 5. Category-Specific Primary Spec Dropdown
            item {
                GearDropdownField(
                    label = formSpec.spec1Label,
                    value = spec1Value,
                    options = formSpec.spec1Options,
                    leadingIcon = when (formSpec.iconKey.uppercase()) {
                        "HELMET" -> Icons.Default.Security
                        "JACKET" -> Icons.Default.Shield
                        "GLOVES" -> Icons.Default.BackHand
                        "BOOTS" -> Icons.Default.Hiking
                        "LUGGAGE" -> Icons.Default.Luggage
                        "INTERCOM" -> Icons.Default.Bluetooth
                        "CAMERA" -> Icons.Default.Videocam
                        else -> Icons.Default.Shield
                    },
                    itemIcon = Icons.Default.CheckCircleOutline,
                    testTag = "gear_spec1_dropdown",
                    onSelect = { spec1Value = it }
                )
            }

            // 6. Category-Specific Secondary Spec Dropdown
            item {
                GearDropdownField(
                    label = formSpec.spec2Label,
                    value = spec2Value,
                    options = formSpec.spec2Options,
                    leadingIcon = when (formSpec.iconKey.uppercase()) {
                        "HELMET" -> Icons.Default.SportsMotorsports
                        "JACKET" -> Icons.Default.WbSunny
                        "GLOVES" -> Icons.Default.VerifiedUser
                        "BOOTS" -> Icons.Default.Settings
                        "LUGGAGE" -> Icons.Default.Anchor
                        "INTERCOM" -> Icons.Default.CellTower
                        "CAMERA" -> Icons.Default.CameraEnhance
                        else -> Icons.Default.Tune
                    },
                    itemIcon = Icons.Default.Tune,
                    testTag = "gear_spec2_dropdown",
                    onSelect = { spec2Value = it }
                )
            }

            // 7. Category-Specific Size / Capacity / Audio Kit / Storage Kit Dropdown
            item {
                GearDropdownField(
                    label = formSpec.sizeLabel,
                    value = selectedSize,
                    options = formSpec.sizeOptions + "Other / Custom",
                    leadingIcon = when (formSpec.iconKey.uppercase()) {
                        "LUGGAGE" -> Icons.Default.Inventory2
                        "INTERCOM" -> Icons.Default.Headphones
                        "CAMERA" -> Icons.Default.SdStorage
                        else -> Icons.Default.Straighten
                    },
                    itemIcon = Icons.Default.Adjust,
                    testTag = "gear_size_dropdown",
                    onSelect = {
                        selectedSize = it
                        if (it != "Other / Custom") customSize = ""
                    }
                )
            }

            if (selectedSize == "Other / Custom") {
                item {
                    OutlinedTextField(
                        value = customSize,
                        onValueChange = { customSize = it },
                        label = { Text("Custom ${formSpec.sizeLabel}") },
                        leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }
            }

            // 8. Category-Specific Condition Dropdown
            item {
                GearDropdownField(
                    label = "Condition",
                    value = condition,
                    options = formSpec.conditions,
                    leadingIcon = Icons.Default.Verified,
                    itemIcon = Icons.Default.Grade,
                    testTag = "gear_condition_dropdown",
                    onSelect = { condition = it }
                )
            }

            // 9. Category-Specific Feature Toggles
            if (formSpec.featureTags.isNotEmpty()) {
                item {
                    SectionHeaderWithIcon(Icons.Default.Checklist, "${formSpec.label} Features & Setup", TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        formSpec.featureTags.forEach { tag ->
                            val active = tag in selectedFeatures
                            FilterChip(
                                selected = active,
                                onClick = {
                                    selectedFeatures = if (active) selectedFeatures - tag else selectedFeatures + tag
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (active) Icons.Default.Check else Icons.Default.Add,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                },
                                label = { Text(tag) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RideOrange,
                                    selectedLabelColor = Color.White,
                                    containerColor = ElevatedCard
                                )
                            )
                        }
                    }
                }
            }

            // 10. Purchase Date + Category-Conditional Safety / Warranty Expiry
            item {
                OutlinedTextField(
                    value = purchaseDate,
                    onValueChange = { purchaseDate = it },
                    label = { Text("Purchase Date (YYYY-MM-DD)") },
                    leadingIcon = { Icon(Icons.Default.CalendarToday, contentDescription = null, tint = RideOrangeBright) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp)
                )
            }

            if (formSpec.expiryLabel != null) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = expiryDate,
                            onValueChange = { expiryDate = it },
                            label = { Text(formSpec.expiryLabel!!) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (isHelmetCategory) Icons.Default.HealthAndSafety else Icons.Default.EventBusy,
                                    contentDescription = null,
                                    tint = if (isHelmetCategory) RideAmber else TextSecondary
                                )
                            },
                            trailingIcon = if (isHelmetCategory) {
                                {
                                    TextButton(onClick = {
                                        val yr = purchaseDate.take(4).toIntOrNull()
                                        if (yr != null && purchaseDate.length >= 10) {
                                            expiryDate = "${yr + 5}${purchaseDate.drop(4)}"
                                        } else {
                                            expiryDate = "2031-11-01"
                                        }
                                    }) {
                                        Text("+5 Yrs", color = RideOrangeBright, fontWeight = FontWeight.Bold)
                                    }
                                }
                            } else null,
                            modifier = Modifier.fillMaxWidth().testTag("gear_expiry_input"),
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp)
                        )
                        if (isHelmetCategory) {
                            IconTextRow(
                                icon = Icons.Default.Info,
                                text = "Helmets trigger an automatic replacement alert near their 5-year EPS liner expiry.",
                                iconTint = RideAmber,
                                textColor = TextSecondary
                            )
                        }
                    }
                }
            }

            item {
                PurchaseSourceFormSection(
                    title = "Where Purchased (Store / Website)",
                    isOnline = isOnlinePurchase,
                    storeName = storeName,
                    storeWebsite = storeWebsite,
                    presets = storePresetOptions,
                    testTagPrefix = "gear",
                    onOnlineChange = { isOnlinePurchase = it },
                    onStoreNameChange = { storeName = it },
                    onStoreWebsiteChange = { storeWebsite = it }
                )
            }

            if (errorMsg != null) {
                item { IconTextRow(Icons.Default.ErrorOutline, errorMsg!!, StatusRed, StatusRed) }
            }

            item {
                Button(
                    onClick = {
                        val finalBrand = effectiveBrand
                        val finalSize = effectiveSize.ifBlank { formSpec.sizeOptions.firstOrNull() ?: "Standard" }
                        if (name.isBlank() || finalBrand.isBlank()) {
                            errorMsg = "Please enter ${formSpec.label.lowercase()} model and select a brand."
                        } else {
                            val builtSpecs = buildString {
                                if (spec1Value.isNotBlank()) append(spec1Value)
                                if (spec2Value.isNotBlank()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(spec2Value)
                                }
                                if (selectedFeatures.isNotEmpty()) {
                                    if (isNotEmpty()) append(" • ")
                                    append(selectedFeatures.joinToString(", "))
                                }
                            }
                            onSave(
                                category,
                                formSpec.id,
                                formSpec.label,
                                name,
                                finalBrand,
                                finalSize,
                                purchaseDate,
                                if (formSpec.expiryLabel != null) expiryDate.ifBlank { null } else null,
                                condition,
                                builtSpecs,
                                photos,
                                storeName,
                                storeWebsite,
                                isOnlinePurchase
                            )
                            onBack()
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(52.dp).testTag("gear_save_button"),
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.Save, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Save ${formSpec.label}", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GearDropdownField(
    label: String,
    value: String,
    options: List<String>,
    leadingIcon: ImageVector,
    itemIcon: ImageVector,
    testTag: String,
    onSelect: (String) -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded }
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            leadingIcon = { Icon(leadingIcon, contentDescription = null, tint = RideOrangeBright) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag(testTag),
            shape = RoundedCornerShape(14.dp)
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier.background(CharcoalSurface)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = {
                        Text(
                            text = opt,
                            color = if (opt == value) RideOrangeBright else TextPrimary,
                            fontWeight = if (opt == value) FontWeight.Bold else FontWeight.Normal
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = itemIcon,
                            contentDescription = null,
                            tint = if (opt == value) RideOrange else TextSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
