package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalCafe
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.ui.theme.*
import java.util.Locale
import kotlinx.coroutines.launch

/**
 * Single source of truth for all "Support the Developer" text, amounts, and UPI payment details.
 * Edit the values below to update card copy, bottom sheet copy, or your UPI details.
 */
object SupportDeveloperConfig {
    // Card copy
    const val CARD_TITLE = "Support the Developer"
    const val CARD_BODY =
        "This app is built and maintained by one rider. It's free for everyone. If it makes your rides better, you can chip in to cover hosting costs and new features."
    const val CARD_BUTTON = "Support the app ☕"
    const val CARD_FOOTER = "Optional. Nothing is locked behind a donation."

    // Bottom sheet copy
    const val SHEET_TITLE = "Thank you for riding with us \uD83C\uDFCD\uFE0F"
    const val SHEET_MESSAGE = "Any amount helps keep the app running and growing."
    val PRESET_AMOUNTS_INR = listOf(50, 100, 250, 500)
    const val CUSTOM_CHIP_LABEL = "Custom"
    const val CUSTOM_INPUT_LABEL = "Enter custom amount (₹)"
    const val CUSTOM_INPUT_HINT = "e.g. 150"
    const val DONATE_BUTTON = "Donate"
    const val MAYBE_LATER_LINK = "Maybe later"

    // UPI Payment details (replace YOUR_UPI_ID_HERE and YOUR_NAME_HERE before publishing)
    const val UPI_ID = "YOUR_UPI_ID_HERE"
    const val PAYEE_NAME = "YOUR_NAME_HERE"
    const val CURRENCY = "INR"
    const val TRANSACTION_NOTE = "Bike Club App Support"

    // Fallback & return messages
    const val NO_UPI_APP_MESSAGE =
        "No UPI app was found on your device. Copy the UPI ID below and pay using any UPI app."
    const val COPY_UPI_BUTTON = "Copy UPI ID"
    const val COPIED_UPI_MESSAGE = "UPI ID copied: $UPI_ID"
    const val RETURN_THANK_YOU_MESSAGE = "Thank you! \uD83D\uDE4F"

    fun buildUpiUriString(amountString: String): String {
        fun encode(value: String): String =
            java.net.URLEncoder.encode(value, "UTF-8").replace("+", "%20")
        return "upi://pay?pa=${encode(UPI_ID)}&pn=${encode(PAYEE_NAME)}&am=${encode(amountString)}&cu=${encode(CURRENCY)}&tn=${encode(TRANSACTION_NOTE)}"
    }

    fun buildUpiUri(amountString: String): Uri = Uri.parse(buildUpiUriString(amountString))

    fun formatAmountForUpi(presetAmount: Int?, isCustomSelected: Boolean, customInput: String): String? {
        if (!isCustomSelected) {
            return presetAmount?.takeIf { it > 0 }?.toString()
        }
        val cleaned = customInput.trim()
        val parsed = cleaned.toDoubleOrNull() ?: return null
        if (parsed <= 0.0) return null
        return if (parsed % 1.0 == 0.0) {
            parsed.toInt().toString()
        } else {
            String.format(Locale.US, "%.2f", parsed)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SupportDeveloperCard(
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val coroutineScope = rememberCoroutineScope()

    var showSheet by remember { mutableStateOf(false) }
    var selectedPresetAmount by remember { mutableStateOf<Int?>(null) }
    var isCustomSelected by remember { mutableStateOf(false) }
    var customAmountText by remember { mutableStateOf("") }
    var noUpiAppFound by remember { mutableStateOf(false) }
    var awaitingUpiReturn by remember { mutableStateOf(false) }
    var hasReturnedFromUpi by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME && awaitingUpiReturn) {
                awaitingUpiReturn = false
                hasReturnedFromUpi = true
                showSheet = false
                onShowMessage(SupportDeveloperConfig.RETURN_THANK_YOU_MESSAGE)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val closeSheet: () -> Unit = {
        coroutineScope.launch {
            sheetState.hide()
        }.invokeOnCompletion {
            showSheet = false
        }
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("support_developer_card"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.LocalCafe,
                    contentDescription = null,
                    tint = RideOrangeBright,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = SupportDeveloperConfig.CARD_TITLE,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Text(
                text = SupportDeveloperConfig.CARD_BODY,
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )

            OutlinedButton(
                onClick = {
                    noUpiAppFound = false
                    showSheet = true
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("support_developer_btn"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.65f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = RideOrangeBright)
            ) {
                Text(
                    text = SupportDeveloperConfig.CARD_BUTTON,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = SupportDeveloperConfig.CARD_FOOTER,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    modifier = Modifier.weight(1f)
                )
                if (hasReturnedFromUpi) {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = SupportDeveloperConfig.RETURN_THANK_YOU_MESSAGE,
                        style = MaterialTheme.typography.labelSmall,
                        color = RideOrangeBright,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.testTag("support_return_thank_you")
                    )
                }
            }
        }
    }

    if (showSheet) {
        val resolvedAmount = SupportDeveloperConfig.formatAmountForUpi(
            presetAmount = selectedPresetAmount,
            isCustomSelected = isCustomSelected,
            customInput = customAmountText
        )

        ModalBottomSheet(
            onDismissRequest = { showSheet = false },
            sheetState = sheetState,
            containerColor = CharcoalSurface,
            contentColor = TextPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = SupportDeveloperConfig.SHEET_TITLE,
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = SupportDeveloperConfig.SHEET_MESSAGE,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SupportDeveloperConfig.PRESET_AMOUNTS_INR.forEach { amount ->
                        val selected = !isCustomSelected && selectedPresetAmount == amount
                        FilterChip(
                            selected = selected,
                            onClick = {
                                isCustomSelected = false
                                selectedPresetAmount = amount
                                noUpiAppFound = false
                            },
                            label = {
                                Text(
                                    text = "₹$amount",
                                    fontWeight = FontWeight.SemiBold
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RideOrange,
                                selectedLabelColor = Color.White,
                                containerColor = ElevatedCard,
                                labelColor = TextPrimary
                            ),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("donate_chip_$amount")
                        )
                    }

                    FilterChip(
                        selected = isCustomSelected,
                        onClick = {
                            isCustomSelected = true
                            selectedPresetAmount = null
                            noUpiAppFound = false
                        },
                        label = {
                            Text(
                                text = SupportDeveloperConfig.CUSTOM_CHIP_LABEL,
                                fontWeight = FontWeight.SemiBold
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedCard,
                            labelColor = TextPrimary
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("donate_chip_custom")
                    )
                }

                AnimatedVisibility(
                    visible = isCustomSelected,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    OutlinedTextField(
                        value = customAmountText,
                        onValueChange = { raw ->
                            val filtered = buildString {
                                var hasDot = false
                                for (ch in raw) {
                                    if (ch.isDigit()) {
                                        append(ch)
                                    } else if (ch == '.' && !hasDot) {
                                        hasDot = true
                                        append(ch)
                                    }
                                }
                            }
                            customAmountText = filtered
                            noUpiAppFound = false
                        },
                        label = { Text(SupportDeveloperConfig.CUSTOM_INPUT_LABEL) },
                        placeholder = { Text(SupportDeveloperConfig.CUSTOM_INPUT_HINT) },
                        prefix = { Text("₹ ", color = RideOrangeBright, fontWeight = FontWeight.SemiBold) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("donate_custom_amount_input")
                    )
                }

                AnimatedVisibility(
                    visible = noUpiAppFound,
                    enter = fadeIn() + expandVertically(),
                    exit = fadeOut() + shrinkVertically()
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ElevatedCardHigh,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = RideOrangeBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = SupportDeveloperConfig.NO_UPI_APP_MESSAGE,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextSecondary
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    clipboardManager.setText(AnnotatedString(SupportDeveloperConfig.UPI_ID))
                                    onShowMessage(SupportDeveloperConfig.COPIED_UPI_MESSAGE)
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .testTag("copy_upi_id_btn"),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.6f))
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ContentCopy,
                                    contentDescription = null,
                                    tint = RideOrangeBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "${SupportDeveloperConfig.COPY_UPI_BUTTON} (${SupportDeveloperConfig.UPI_ID})",
                                    color = RideOrangeBright,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val amount = resolvedAmount ?: return@Button
                        noUpiAppFound = false
                        val upiUri = SupportDeveloperConfig.buildUpiUri(amount)
                        val intent = Intent(Intent.ACTION_VIEW, upiUri)
                        try {
                            awaitingUpiReturn = true
                            context.startActivity(intent)
                        } catch (_: ActivityNotFoundException) {
                            awaitingUpiReturn = false
                            noUpiAppFound = true
                        } catch (_: Exception) {
                            awaitingUpiReturn = false
                            noUpiAppFound = true
                        }
                    },
                    enabled = resolvedAmount != null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("donate_confirm_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RideOrange,
                        contentColor = Color.White,
                        disabledContainerColor = ElevatedCardHigh,
                        disabledContentColor = TextMuted
                    )
                ) {
                    Text(
                        text = SupportDeveloperConfig.DONATE_BUTTON,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(
                        onClick = closeSheet,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("donate_maybe_later_btn")
                    ) {
                        Text(
                            text = SupportDeveloperConfig.MAYBE_LATER_LINK,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary
                        )
                    }
                }
            }
        }
    }
}
