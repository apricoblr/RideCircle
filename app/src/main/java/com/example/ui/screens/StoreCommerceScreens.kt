package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlin.math.abs

@Composable
fun BookingsAndCartScreen(
    state: RideCircleUiState,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onUpdateCartQty: (cartItemId: String, delta: Int) -> Unit,
    onCheckoutCart: (deliveryCity: String, paymentRef: String) -> Unit,
    onUpdateBookingStatus: (bookingId: String, status: BookingStatus) -> Unit,
    onOpenGarage: (String) -> Unit
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab.coerceIn(0, 2)) }
    var deliveryCity by remember { mutableStateOf(state.currentUser.city) }
    var showCartUpiDialog by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Bookings, Cart & Orders",
            subtitle = "${state.cartItemCount} in cart • ${state.serviceBookings.size} bookings • ${state.storeOrders.size} orders",
            onBack = onBack
        )

        TabRow(selectedTabIndex = selectedTab, containerColor = CharcoalSurface, contentColor = RideOrange) {
            listOf(
                "Cart (${state.cartItemCount})" to Icons.Default.ShoppingCart,
                "Bookings (${state.serviceBookings.size})" to Icons.Default.EventAvailable,
                "Orders (${state.storeOrders.size})" to Icons.Default.LocalShipping
            ).forEachIndexed { idx, (label, icon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp), tint = if (selectedTab == idx) RideOrange else TextSecondary) },
                    text = { Text(label, color = if (selectedTab == idx) RideOrange else TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                )
            }
        }

        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = RideMotion.innerTabContentTransform(),
            modifier = Modifier.weight(1f),
            label = "commerce_tabs"
        ) { tab ->
            when (tab) {
                0 -> {
                    if (state.cartItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.ShoppingCart,
                                title = "Your Cart is empty",
                                subtitle = "Add riding gear, bike spares, bicycle parts, or club merch from any Store."
                            )
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyColumn(
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(state.cartItems, key = { it.id }) { item ->
                                    Surface(
                                        modifier = Modifier.animateItem().fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp),
                                        color = ElevatedCard,
                                        border = BorderStroke(1.dp, SubtleBorder)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(item.itemTitle, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                                Text("${item.storeName} • ${item.variant}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                                Text(formatInrFull(item.priceInr * item.quantity), style = MaterialTheme.typography.titleSmall, color = RideOrangeBright)
                                            }
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                IconButton(onClick = { onUpdateCartQty(item.id, -1) }) {
                                                    Icon(Icons.Default.RemoveCircleOutline, contentDescription = "Decrease quantity", tint = TextSecondary)
                                                }
                                                Text("${item.quantity}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                                IconButton(onClick = { onUpdateCartQty(item.id, 1) }) {
                                                    Icon(Icons.Default.AddCircleOutline, contentDescription = "Increase quantity", tint = RideOrange)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    GooglePlacesAutocompleteField(
                                        value = deliveryCity,
                                        onValueChange = { deliveryCity = it },
                                        label = "Delivery Address / City / Store Pickup",
                                        placeholder = "Search delivery location via Google Places...",
                                        bias = com.example.network.PlaceSearchBias.ADDRESS_OR_LANDMARK,
                                        testTag = "cart_delivery_location_input",
                                        onPlaceSelected = { details ->
                                            deliveryCity = details.formattedAddress.ifBlank { details.name }
                                        }
                                    )
                                }
                            }
                            Surface(color = CharcoalSurface) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text("Order Total", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                        Text(formatInrFull(state.cartTotalInr), style = MaterialTheme.typography.titleLarge, color = RideOrangeBright, fontWeight = FontWeight.Bold)
                                    }
                                    Button(
                                        onClick = {
                                            if (state.cartTotalInr > 0) {
                                                showCartUpiDialog = true
                                            } else {
                                                onCheckoutCart(deliveryCity, "")
                                                selectedTab = 2
                                            }
                                        },
                                        modifier = Modifier.height(50.dp).testTag("cart_checkout_btn"),
                                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Icon(Icons.Default.ShoppingBag, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Pay & Order", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (state.serviceBookings.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateView(
                                icon = Icons.Default.EventAvailable,
                                title = "No service or test-ride bookings yet",
                                subtitle = "Open any Showroom or Service Centre in the Store tab to book a slot."
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.serviceBookings, key = { it.id }) { bk ->
                                val statusColor = when (bk.status) {
                                    BookingStatus.CONFIRMED -> StatusGreen
                                    BookingStatus.COMPLETED -> RideOrangeBright
                                    BookingStatus.CANCELLED -> StatusRed
                                    BookingStatus.REQUESTED -> RideAmber
                                }
                                Surface(
                                    modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenGarage(bk.garageId) },
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            StatusPill(bk.bookingType.label, RideOrangeDim, RideOrangeBright, Icons.Default.Build)
                                            StatusPill(bk.status.label, statusColor.copy(alpha = 0.16f), statusColor)
                                        }
                                        Text(bk.garageName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.Bold)
                                        Text("${bk.packageOrModel} • ${bk.vehicleName}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        IconTextRow(Icons.Default.CalendarToday, "${bk.dateLabel} at ${bk.timeSlot} • ${bk.city}")
                                        if (bk.estimatedInr > 0) {
                                            IconTextRow(Icons.Default.Payments, "Estimate: ${formatInrFull(bk.estimatedInr)}", StatusGreen, StatusGreen)
                                        }
                                        if (bk.status == BookingStatus.REQUESTED || bk.status == BookingStatus.CONFIRMED) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (bk.status == BookingStatus.REQUESTED) {
                                                    FilledTonalButton(
                                                        onClick = { onUpdateBookingStatus(bk.id, BookingStatus.CONFIRMED) },
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text("Mark Confirmed") }
                                                } else {
                                                    FilledTonalButton(
                                                        onClick = { onUpdateBookingStatus(bk.id, BookingStatus.COMPLETED) },
                                                        modifier = Modifier.weight(1f)
                                                    ) { Text("Mark Completed") }
                                                }
                                                OutlinedButton(
                                                    onClick = { onUpdateBookingStatus(bk.id, BookingStatus.CANCELLED) }
                                                ) { Text("Cancel", color = StatusRed) }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (state.storeOrders.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                            EmptyStateView(Icons.Default.LocalShipping, "No store orders yet", "Completed cart checkouts appear here with live order status.")
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(state.storeOrders, key = { it.id }) { ord ->
                                val progress = when (ord.status) {
                                    OrderStatus.PLACED -> 0.25f
                                    OrderStatus.PACKED -> 0.55f
                                    OrderStatus.DISPATCHED -> 0.8f
                                    OrderStatus.DELIVERED -> 1f
                                }
                                Surface(
                                    modifier = Modifier.animateItem().fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = ElevatedCard,
                                    border = BorderStroke(1.dp, SubtleBorder)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("Order #${ord.id.takeLast(4).uppercase()}", style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                            StatusPill(ord.status.label, StatusGreenDim, StatusGreen, Icons.Default.LocalShipping)
                                        }
                                        AnimatedProgressBar(targetProgress = progress, color = StatusGreen, trackColor = ElevatedCardHigh, height = 6.dp)
                                        ord.items.forEach { ci ->
                                            Text("• ${ci.quantity}x ${ci.itemTitle} (${ci.storeName})", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                        }
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text("${ord.deliveryCity} • ${ord.placedAt}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            Text(formatInrFull(ord.totalInr), style = MaterialTheme.typography.titleSmall, color = RideOrangeBright, fontWeight = FontWeight.Bold)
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

    if (showCartUpiDialog) {
        val primaryStoreName = state.cartItems.firstOrNull()?.storeName ?: "RideCircle Store"
        UpiPaymentDialog(
            title = "Pay for Store Order",
            subtitle = "RideCircle order (${state.cartItemCount} items) • $deliveryCity",
            payeeName = primaryStoreName,
            amountInr = state.cartTotalInr,
            onDismiss = { showCartUpiDialog = false },
            onPaymentConfirmed = { paymentRef ->
                showCartUpiDialog = false
                onCheckoutCart(deliveryCity, paymentRef)
                selectedTab = 2
            }
        )
    }
}

@Composable
fun ServiceOrTestRideBookingDialog(
    garage: GaragePlace,
    myVehicles: List<Vehicle>,
    onDismiss: () -> Unit,
    onConfirm: (
        bookingType: BookingType,
        vehicleId: String?,
        vehicleName: String,
        packageOrModel: String,
        dateLabel: String,
        timeSlot: String,
        estimatedInr: Int,
        notes: String
    ) -> Unit
) {
    val defaultType = if (garage.type == GarageType.SHOWROOM) BookingType.TEST_RIDE else BookingType.SERVICE
    var bookingType by remember { mutableStateOf(defaultType) }
    var selectedVehicle by remember { mutableStateOf(myVehicles.firstOrNull()) }
    var packageOrModel by remember {
        mutableStateOf(
            if (defaultType == BookingType.TEST_RIDE) {
                garage.showroomUnits.firstOrNull()?.let { "${it.make} ${it.model}" } ?: "Showroom Test Ride"
            } else {
                garage.serviceMenu.firstOrNull()?.title ?: garage.services.firstOrNull() ?: "Periodic Service"
            }
        )
    }
    var dateLabel by remember { mutableStateOf(com.example.hardware.DateUtils.todayIso()) }
    var timeSlot by remember { mutableStateOf("10:00 AM") }
    var notes by remember { mutableStateOf("") }
    val slots = listOf("09:30 AM", "11:00 AM", "02:30 PM", "04:30 PM")
    val estimate = remember(bookingType, packageOrModel, garage) {
        if (bookingType == BookingType.TEST_RIDE) 0
        else garage.serviceMenu.find { it.title == packageOrModel }?.priceFromInr ?: 1499
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = { Text("Book at ${garage.name}", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    BookingType.entries.forEach { bt ->
                        FilterChip(
                            selected = bookingType == bt,
                            onClick = { bookingType = bt },
                            label = { Text(bt.label) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White)
                        )
                    }
                }
                if (bookingType == BookingType.SERVICE && myVehicles.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(myVehicles) { v ->
                            FilterChip(
                                selected = selectedVehicle?.id == v.id,
                                onClick = { selectedVehicle = v },
                                label = { Text(v.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = packageOrModel,
                    onValueChange = { packageOrModel = it },
                    label = { Text(if (bookingType == BookingType.TEST_RIDE) "Model for Test Ride" else "Service Package") },
                    singleLine = true
                )
                OutlinedTextField(value = dateLabel, onValueChange = { dateLabel = it }, label = { Text("Preferred Date") }, singleLine = true)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(slots) { slot ->
                        FilterChip(selected = timeSlot == slot, onClick = { timeSlot = slot }, label = { Text(slot) })
                    }
                }
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Special Instructions") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onConfirm(
                        bookingType,
                        selectedVehicle?.id,
                        selectedVehicle?.name ?: "Walk-in Rider",
                        packageOrModel,
                        dateLabel,
                        timeSlot,
                        estimate,
                        notes
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
            ) { Text("Confirm Slot") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun InteractiveStoresMapPanel(
    garages: List<GaragePlace>,
    onSelectGarage: (GaragePlace) -> Unit,
    modifier: Modifier = Modifier
) {
    var scale by remember { mutableFloatStateOf(1f) }
    var pan by remember { mutableStateOf(Offset.Zero) }
    var highlighted by remember(garages) { mutableStateOf(garages.firstOrNull()) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f))
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                SectionHeaderWithIcon(Icons.Default.Map, "Interactive Store Map (${garages.size} pins)", RideOrangeBright)
                Text("Pinch/Drag", style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(AsphaltBlack)
                    .pointerInput(Unit) {
                        detectTransformGestures { _, panChange, zoom, _ ->
                            scale = (scale * zoom).coerceIn(1f, 2.4f)
                            pan = Offset(
                                (pan.x + panChange.x).coerceIn(-160f, 160f),
                                (pan.y + panChange.y).coerceIn(-120f, 120f)
                            )
                        }
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val gridStep = 36.dp.toPx() * scale
                    var x = pan.x % gridStep
                    while (x < size.width) {
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(x, 0f), Offset(x, size.height), 1f)
                        x += gridStep
                    }
                    var y = pan.y % gridStep
                    while (y < size.height) {
                        drawLine(Color.White.copy(alpha = 0.06f), Offset(0f, y), Offset(size.width, y), 1f)
                        y += gridStep
                    }
                    garages.take(18).forEachIndexed { idx, g ->
                        val hash = abs(g.id.hashCode())
                        val nx = 0.12f + ((hash % 76) / 100f)
                        val ny = 0.15f + (((hash / 13 + idx * 17) % 70) / 100f)
                        val cx = (size.width * nx - size.width / 2f) * scale + size.width / 2f + pan.x
                        val cy = (size.height * ny - size.height / 2f) * scale + size.height / 2f + pan.y
                        val isSelected = highlighted?.id == g.id
                        val pinColor = when (g.type) {
                            GarageType.SHOWROOM -> RideAmber
                            GarageType.SERVICE_CENTER -> StatusGreen
                            else -> RideOrange
                        }
                        if (isSelected) {
                            drawCircle(pinColor.copy(alpha = 0.25f), radius = 18.dp.toPx(), center = Offset(cx, cy))
                        }
                        drawCircle(pinColor, radius = if (isSelected) 9.dp.toPx() else 6.dp.toPx(), center = Offset(cx, cy))
                        drawCircle(Color.White, radius = 2.5.dp.toPx(), center = Offset(cx, cy))
                    }
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(garages.take(12), key = { it.id }) { g ->
                    val isSel = highlighted?.id == g.id
                    FilterChip(
                        selected = isSel,
                        onClick = { highlighted = g },
                        label = { Text("${g.name.take(18)} • ${g.distanceKm} km", maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = RideOrange, selectedLabelColor = Color.White, containerColor = ElevatedCardHigh)
                    )
                }
            }

            highlighted?.let { g ->
                Surface(
                    modifier = Modifier.fillMaxWidth().pressScaleClickable { onSelectGarage(g) },
                    shape = RoundedCornerShape(12.dp),
                    color = ElevatedCardHigh
                ) {
                    Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(g.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                            Text("${g.type.label} • ${g.city} • ★ ${g.rating}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        }
                        Text("Open", style = MaterialTheme.typography.labelLarge, color = RideOrangeBright, fontWeight = FontWeight.Bold)
                        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = RideOrangeBright)
                    }
                }
            }
        }
    }
}
