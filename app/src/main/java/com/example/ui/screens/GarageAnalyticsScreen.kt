package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.VehicleType
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*

private data class SpendSlice(
    val label: String,
    val amountInr: Int,
    val color: Color,
    val icon: ImageVector
)

@Composable
fun GarageAnalyticsScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onOpenVehicle: (String) -> Unit
) {
    val myVehicles = remember(state.vehicles, state.currentUserId) {
        state.vehicles.filter { it.ownerId == state.currentUserId }
    }
    val myGear = remember(state.gear, state.currentUserId) {
        state.gear.filter { it.ownerId == state.currentUserId }
    }

    val fuelSpend = remember(myVehicles) { myVehicles.flatMap { it.fuelLogs }.sumOf { it.costInr } }
    val serviceSpend = remember(myVehicles) { myVehicles.flatMap { it.serviceLogs }.sumOf { it.costInr } }
    val accessorySpend = remember(myVehicles) { myVehicles.flatMap { it.effectiveAccessories }.sumOf { it.priceInr } }
    val gearSpend = remember(myGear) { myGear.size * 8500 } // Estimated vault value when unit prices omitted
    val totalSpend = fuelSpend + serviceSpend + accessorySpend + gearSpend
    val totalOdoKm = remember(myVehicles) { myVehicles.sumOf { it.odometerKm }.coerceAtLeast(1) }
    val runningCostPerKm = ((fuelSpend + serviceSpend).toFloat() / totalOdoKm.toFloat())

    val slices = remember(fuelSpend, serviceSpend, accessorySpend, gearSpend) {
        listOf(
            SpendSlice("Accessories & Mods", accessorySpend, RideOrange, Icons.Default.Extension),
            SpendSlice("Service & Maintenance", serviceSpend, RideAmber, Icons.Default.Build),
            SpendSlice("Fuel & Energy", fuelSpend, StatusGreen, Icons.Default.LocalGasStation),
            SpendSlice("Riding Gear Vault", gearSpend, Color(0xFF42A5F5), Icons.Default.Shield)
        ).sortedByDescending { it.amountInr }
    }

    val streakWeeks = state.currentUser.currentStreakWeeks.coerceAtLeast(1)

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "Cost & Ride Analytics",
            subtitle = "Ownership spend, cost/km & riding streaks",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero KPI Row
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeaderWithIcon(Icons.Default.Insights, "Total Garage Investment", RideOrangeBright)
                        Text(
                            formatInrFull(totalSpend),
                            style = MaterialTheme.typography.headlineMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AnalyticsMiniCard(
                                label = "Fleet Distance",
                                value = "$totalOdoKm km",
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMiniCard(
                                label = "Running Cost",
                                value = "₹${String.format("%.2f", runningCostPerKm)}/km",
                                modifier = Modifier.weight(1f)
                            )
                            AnalyticsMiniCard(
                                label = "Ride Streak",
                                value = "${streakWeeks}w 🔥",
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Spend Breakdown Bars
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SectionHeaderWithIcon(Icons.Default.PieChart, "Category Spend Breakdown", RideOrangeBright)
                        slices.forEach { slice ->
                            val ratio = if (totalSpend > 0) slice.amountInr.toFloat() / totalSpend.toFloat() else 0f
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconTextRow(slice.icon, slice.label, slice.color, TextPrimary)
                                    Text(
                                        "${formatInrFull(slice.amountInr)} (${(ratio * 100).toInt()}%)",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                                AnimatedProgressBar(
                                    targetProgress = ratio,
                                    color = slice.color,
                                    trackColor = ElevatedCardHigh,
                                    height = 8.dp
                                )
                            }
                        }
                    }
                }
            }

            // Weekly Activity Rhythm
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderWithIcon(Icons.Default.CalendarMonth, "Last 8 Weeks Riding Rhythm", StatusGreen)
                        val weeklyKm = listOf(140, 210, 95, 320, 185, 260, 150, 290)
                        val maxKm = weeklyKm.max()
                        Row(
                            modifier = Modifier.fillMaxWidth().height(92.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.Bottom
                        ) {
                            weeklyKm.forEachIndexed { idx, km ->
                                val barFraction = (km.toFloat() / maxKm.toFloat()).coerceIn(0.15f, 1f)
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("${km}", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                    Spacer(Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .width(18.dp)
                                            .height((56 * barFraction).dp)
                                            .background(
                                                if (idx == weeklyKm.lastIndex) RideOrange else RideOrange.copy(alpha = 0.55f),
                                                RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                            )
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text("W${idx + 1}", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            // Per-Machine Cost Cards
            item {
                SectionHeaderWithIcon(Icons.Default.TwoWheeler, "Per-Machine Summary (${myVehicles.size})", TextPrimary)
            }
            items(myVehicles, key = { it.id }) { v ->
                val vService = v.serviceLogs.sumOf { it.costInr }
                val vFuel = v.fuelLogs.sumOf { it.costInr }
                val vMods = v.effectiveAccessories.sumOf { it.priceInr }
                val docsCount = state.documentsForVehicle(v.id).size
                val cycleLogs = state.bicycleLogsForVehicle(v.id).size
                Surface(
                    modifier = Modifier.animateItem().fillMaxWidth().pressScaleClickable { onOpenVehicle(v.id) },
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
                            IconTextRow(v.type.icon, v.name, RideOrangeBright, TextPrimary)
                            Text(formatInrFull(vService + vFuel + vMods), style = MaterialTheme.typography.titleSmall, color = RideOrangeBright, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            if (v.type == VehicleType.BICYCLE) {
                                "${v.odometerKm} km • Mods ${formatInrFull(vMods)} • Service ${formatInrFull(vService)} • $cycleLogs cycle care logs • $docsCount docs"
                            } else {
                                "${v.odometerKm} km • Fuel ${formatInrFull(vFuel)} • Service ${formatInrFull(vService)} • Mods ${formatInrFull(vMods)} • $docsCount docs"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnalyticsMiniCard(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = ElevatedCardHigh
    ) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
