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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.IceContact
import com.example.hardware.NativeIntents
import com.example.hardware.RideNotificationHelper
import com.example.store.RideCircleUiState
import com.example.ui.components.*
import com.example.ui.theme.*
import kotlinx.coroutines.delay

@Composable
fun SafetyIceScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onUpdateIceProfile: (bloodGroup: String, allergies: String, medicalNotes: String, crashDetectionEnabled: Boolean) -> Unit,
    onAddIceContact: (name: String, relation: String, phone: String, isPrimary: Boolean) -> Unit,
    onRemoveIceContact: (String) -> Unit
) {
    val context = LocalContext.current
    val ice = state.iceProfile
    var bloodGroup by remember(ice.bloodGroup) { mutableStateOf(ice.bloodGroup) }
    var allergies by remember(ice.allergies) { mutableStateOf(ice.allergies) }
    var medicalNotes by remember(ice.medicalNotes) { mutableStateOf(ice.medicalNotes) }
    var crashEnabled by remember(ice.crashDetectionEnabled) { mutableStateOf(ice.crashDetectionEnabled) }
    var showAddContact by remember { mutableStateOf(false) }
    var showCrashTestCountdown by remember { mutableStateOf(false) }

    val primaryContact = ice.contacts.firstOrNull { it.isPrimary } ?: ice.contacts.firstOrNull()
    val sosMessage = remember(state.currentUser, ice) {
        "EMERGENCY SOS from ${state.currentUser.name} (${state.currentUser.vehicleSummary}). " +
            "Blood Group: ${ice.bloodGroup}. Allergies: ${ice.allergies}. " +
            "Last known city: ${state.currentUser.city}. Sent via RideCircle ICE."
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = "ICE Safety & SOS",
            subtitle = "Emergency card, contacts & crash detection",
            onBack = onBack
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = navBarBottomPadding(24.dp)),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Quick Emergency SOS Dispatch Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = StatusRedDim,
                    border = BorderStroke(1.5.dp, StatusRed)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            SectionHeaderWithIcon(Icons.Default.Sos, "Quick SOS Dispatch", StatusRed)
                            StatusPill("Blood: $bloodGroup", StatusRed, Color.White, Icons.Default.Bloodtype)
                        }
                        Text(
                            "One-tap call or SMS your primary emergency contact using Android's native dialer & messaging apps.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val phone = primaryContact?.phone ?: "112"
                                    NativeIntents.dialPhone(context, phone)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ice_call_sos_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = StatusRed),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Call ICE", fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    val phone = primaryContact?.phone ?: "112"
                                    NativeIntents.composeSosSms(context, phone, sosMessage)
                                },
                                modifier = Modifier.weight(1f).height(48.dp).testTag("ice_sms_sos_btn"),
                                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Default.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("SOS SMS", fontWeight = FontWeight.Bold)
                            }
                        }
                        OutlinedButton(
                            onClick = { NativeIntents.shareText(context, "RideCircle Emergency SOS", sosMessage) },
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            border = BorderStroke(1.dp, StatusRed),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.ShareLocation, contentDescription = null, tint = StatusRed)
                            Spacer(Modifier.width(6.dp))
                            Text("Share Emergency Card & Location", color = StatusRed, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // Crash Detection Card
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                SectionHeaderWithIcon(Icons.Default.Sensors, "Impact / Fall Detection", RideOrangeBright)
                                Text(
                                    "Monitors device accelerometer (>3.2G spike) during Live Rides and opens a 15-second cancelable SOS countdown.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = crashEnabled,
                                onCheckedChange = {
                                    crashEnabled = it
                                    onUpdateIceProfile(bloodGroup, allergies, medicalNotes, it)
                                }
                            )
                        }
                        OutlinedButton(
                            onClick = { showCrashTestCountdown = true },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ice_test_crash_btn"),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.WarningAmber, contentDescription = null, tint = RideAmber)
                            Spacer(Modifier.width(6.dp))
                            Text("Test 15s Impact Countdown Safely", color = RideAmber)
                        }
                    }
                }
            }

            // Medical ICE Details
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        SectionHeaderWithIcon(Icons.Default.MedicalInformation, "Medical ICE Card", RideOrangeBright)
                        OutlinedTextField(
                            value = bloodGroup,
                            onValueChange = { bloodGroup = it },
                            label = { Text("Blood Group") },
                            leadingIcon = { Icon(Icons.Default.Bloodtype, contentDescription = null, tint = StatusRed) },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = allergies,
                            onValueChange = { allergies = it },
                            label = { Text("Allergies / Conditions") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp)
                        )
                        OutlinedTextField(
                            value = medicalNotes,
                            onValueChange = { medicalNotes = it },
                            label = { Text("First-Responder Notes") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
                            shape = RoundedCornerShape(12.dp)
                        )
                        Button(
                            onClick = { onUpdateIceProfile(bloodGroup, allergies, medicalNotes, crashEnabled) },
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("ice_save_profile_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Save Medical ICE Card", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Emergency Contacts
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionHeaderWithIcon(Icons.Default.Contacts, "Emergency Contacts (${ice.contacts.size})", TextPrimary)
                    TextButton(onClick = { showAddContact = true }, modifier = Modifier.testTag("ice_add_contact_btn")) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = RideOrange)
                        Spacer(Modifier.width(4.dp))
                        Text("Add Contact", color = RideOrange)
                    }
                }
            }

            items(ice.contacts, key = { it.id }) { contact: IceContact ->
                Surface(
                    modifier = Modifier.animateItem().fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, if (contact.isPrimary) RideOrange.copy(alpha = 0.6f) else SubtleBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(contact.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary, fontWeight = FontWeight.Bold)
                                if (contact.isPrimary) StatusPill("Primary", RideOrangeDim, RideOrangeBright)
                            }
                            Text("${contact.relation} • ${contact.phone}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        IconButton(onClick = { NativeIntents.dialPhone(context, contact.phone) }) {
                            Icon(Icons.Default.Call, contentDescription = "Call ${contact.name}", tint = StatusGreen)
                        }
                        IconButton(onClick = { onRemoveIceContact(contact.id) }) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Remove ${contact.name}", tint = StatusRed)
                        }
                    }
                }
            }
        }
    }

    if (showAddContact) {
        var name by remember { mutableStateOf("") }
        var relation by remember { mutableStateOf("Family / Ride Buddy") }
        var phone by remember { mutableStateOf("+91 ") }
        var primary by remember { mutableStateOf(ice.contacts.isEmpty()) }
        AlertDialog(
            onDismissRequest = { showAddContact = false },
            containerColor = CharcoalSurface,
            title = { Text("Add Emergency Contact", color = TextPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name *") }, singleLine = true)
                    OutlinedTextField(value = relation, onValueChange = { relation = it }, label = { Text("Relation") }, singleLine = true)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number *") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = primary, onCheckedChange = { primary = it })
                        Text("Set as Primary ICE Contact", color = TextPrimary, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onAddIceContact(name, relation, phone, primary)
                        showAddContact = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RideOrange)
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddContact = false }) { Text("Cancel") } }
        )
    }

    if (showCrashTestCountdown) {
        CrashCountdownDialog(
            onCancel = { showCrashTestCountdown = false },
            onDispatchSos = {
                showCrashTestCountdown = false
                RideNotificationHelper.postNotification(
                    context = context,
                    notificationId = 911,
                    channelId = RideNotificationHelper.CHANNEL_SAFETY,
                    title = "SOS Alert Prepared",
                    body = "Opening SMS to ${primaryContact?.name ?: "Emergency Contact"} with your ICE card."
                )
                NativeIntents.composeSosSms(context, primaryContact?.phone ?: "112", sosMessage)
            }
        )
    }
}

@Composable
fun CrashCountdownDialog(
    onCancel: () -> Unit,
    onDispatchSos: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(15) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft -= 1
        }
        onDispatchSos()
    }

    AlertDialog(
        onDismissRequest = onCancel,
        containerColor = CharcoalSurface,
        icon = { Icon(Icons.Default.WarningAmber, contentDescription = null, tint = StatusRed, modifier = Modifier.size(36.dp)) },
        title = { Text("High-G Impact Detected!", color = StatusRed, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "Are you okay? SOS dispatch will launch in $secondsLeft seconds unless canceled.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
                AnimatedProgressBar(
                    targetProgress = secondsLeft / 15f,
                    color = StatusRed,
                    trackColor = ElevatedCardHigh,
                    height = 8.dp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDispatchSos,
                colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
            ) { Text("Send SOS Now") }
        },
        dismissButton = {
            OutlinedButton(onClick = onCancel) { Text("I'm Okay — Cancel") }
        }
    )
}
