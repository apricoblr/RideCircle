package com.example.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.hardware.NativeIntents
import com.example.ui.theme.StatusGreen
import java.util.UUID

/**
 * Real UPI Intent Payment Sheet (upi://pay) for Event Tickets, Club Merch, and Partner Store Orders.
 * Launches installed UPI apps (GPay, PhonePe, Paytm, BHIM) and lets the user record their
 * UTR / Transaction reference (or gracefully handles emulators where no UPI app is installed).
 */
@Composable
fun UpiPaymentDialog(
    title: String,
    subtitle: String,
    payeeName: String,
    payeeVpa: String = "ridecircle.payments@upi",
    amountInr: Int,
    onDismiss: () -> Unit,
    onPaymentConfirmed: (paymentRef: String) -> Unit
) {
    val context = LocalContext.current
    val txnRef = remember { "RC${UUID.randomUUID().toString().replace("-", "").take(10).uppercase()}" }
    var upiLaunchAttempted by remember { mutableStateOf(false) }
    var noUpiAppNotice by remember { mutableStateOf(false) }
    var utrInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                Icons.Default.AccountBalanceWallet,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(title, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("Payable Amount", style = MaterialTheme.typography.labelMedium)
                            Text(
                                "₹$amountInr",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            "Payee: $payeeName ($payeeVpa)",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Order Ref: $txnRef",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Button(
                    onClick = {
                        upiLaunchAttempted = true
                        val launched = NativeIntents.launchUpiPayment(
                            context = context,
                            payeeVpa = payeeVpa,
                            payeeName = payeeName,
                            amountInr = amountInr,
                            note = title,
                            txnRef = txnRef
                        )
                        noUpiAppNotice = !launched
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("upi_launch_app_button")
                ) {
                    Icon(Icons.Default.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Pay ₹$amountInr via UPI App")
                }

                if (noUpiAppNotice) {
                    Text(
                        "No UPI app found on this device/emulator. You can pay manually to $payeeVpa and enter your UTR below, or confirm with Pay-at-Venue / COD.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                } else if (upiLaunchAttempted) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusGreen, modifier = Modifier.size(16.dp))
                        Text(
                            "UPI app opened — return here & confirm once paid.",
                            style = MaterialTheme.typography.labelSmall,
                            color = StatusGreen
                        )
                    }
                }

                OutlinedTextField(
                    value = utrInput,
                    onValueChange = { if (it.length <= 32) utrInput = it },
                    label = { Text("UPI UTR / Reference (optional)") },
                    placeholder = { Text("e.g., 432819204512") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("upi_utr_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val ref = utrInput.trim().ifBlank { "UPI-$txnRef" }
                    onPaymentConfirmed(ref)
                },
                modifier = Modifier.testTag("upi_confirm_payment_button")
            ) {
                Text(if (upiLaunchAttempted) "Confirm Payment" else "Confirm & Place")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
