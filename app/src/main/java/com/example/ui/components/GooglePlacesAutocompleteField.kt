package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.GaragePlace
import com.example.network.GooglePlacesService
import com.example.network.PlaceDetails
import com.example.network.PlacePrediction
import com.example.network.PlaceSearchBias
import com.example.network.PlaceSource
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Reusable Material 3 Google Places autocomplete text field.
 * Works safely inside LazyColumn, verticalScroll Columns, and AlertDialogs.
 * Debounces user typing (350ms), displays live place suggestions, fetches full Place Details
 * on selection, and invokes [onPlaceSelected] so forms can auto-fill all relevant fields.
 */
@Composable
fun GooglePlacesAutocompleteField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    bias: PlaceSearchBias = PlaceSearchBias.ANY,
    localGarages: List<GaragePlace> = emptyList(),
    singleLine: Boolean = true,
    minLines: Int = 1,
    testTag: String? = null,
    helperHint: String? = null,
    onPlaceSelected: (PlaceDetails) -> Unit
) {
    val scope = rememberCoroutineScope()
    var predictions by remember { mutableStateOf<List<PlacePrediction>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var isFetchingDetails by remember { mutableStateOf(false) }
    var suppressQuery by remember { mutableStateOf<String?>(value.takeIf { it.isNotBlank() }) }
    var showDropdown by remember { mutableStateOf(false) }
    var filledNotice by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(value) {
        val trimmed = value.trim()
        if (trimmed.length < 2 || trimmed == suppressQuery) {
            predictions = emptyList()
            showDropdown = false
            isSearching = false
            return@LaunchedEffect
        }
        delay(350)
        isSearching = true
        val results = GooglePlacesService.autocomplete(
            query = trimmed,
            bias = bias,
            localGarages = localGarages
        )
        predictions = results
        showDropdown = results.isNotEmpty()
        isSearching = false
    }

    Column(modifier = modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = value,
            onValueChange = { next ->
                suppressQuery = null
                filledNotice = null
                onValueChange(next)
            },
            label = { Text(label) },
            placeholder = placeholder?.let { p -> { Text(p, maxLines = 1, overflow = TextOverflow.Ellipsis) } },
            leadingIcon = {
                Icon(
                    imageVector = if (bias == PlaceSearchBias.SERVICE_CENTER) Icons.Filled.Build else Icons.Filled.LocationOn,
                    contentDescription = "Google Places search",
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            trailingIcon = {
                when {
                    isSearching || isFetchingDetails -> {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp
                        )
                    }
                    value.isNotEmpty() -> {
                        IconButton(
                            onClick = {
                                suppressQuery = null
                                filledNotice = null
                                predictions = emptyList()
                                showDropdown = false
                                onValueChange("")
                            }
                        ) {
                            Icon(Icons.Filled.Close, contentDescription = "Clear location")
                        }
                    }
                    else -> {
                        Icon(
                            Icons.Filled.Search,
                            contentDescription = "Search places",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            singleLine = singleLine,
            minLines = minLines,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (testTag != null) Modifier.testTag(testTag) else Modifier),
            supportingText = when {
                filledNotice != null -> {
                    {
                        Text(
                            filledNotice!!,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                helperHint != null -> {
                    {
                        Text(
                            helperHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> null
            }
        )

        AnimatedVisibility(visible = showDropdown && predictions.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 4.dp,
                shadowElevation = 3.dp,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (GooglePlacesService.isGooglePlacesConfigured()) {
                                "Google Places suggestions"
                            } else {
                                "Live location suggestions"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Tap to auto-fill",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
                    predictions.forEachIndexed { idx, pred ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp)
                                .clickable {
                                    showDropdown = false
                                    predictions = emptyList()
                                    isFetchingDetails = true
                                    scope.launch {
                                        val details = GooglePlacesService.fetchPlaceDetails(pred)
                                        suppressQuery = details.name.ifBlank { pred.primaryText }
                                        isFetchingDetails = false
                                        filledNotice = "Auto-filled via ${details.source.badgeLabel}"
                                        onPlaceSelected(details)
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (pred.source == PlaceSource.LOCAL_DIRECTORY) {
                                    Icons.Filled.Build
                                } else {
                                    Icons.Filled.Place
                                },
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = pred.primaryText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (pred.secondaryText.isNotBlank()) {
                                    Text(
                                        text = pred.secondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = when (pred.source) {
                                    PlaceSource.GOOGLE_PLACES -> MaterialTheme.colorScheme.primaryContainer
                                    PlaceSource.LOCAL_DIRECTORY -> MaterialTheme.colorScheme.tertiaryContainer
                                    PlaceSource.OPENSTREETMAP -> MaterialTheme.colorScheme.secondaryContainer
                                }
                            ) {
                                Text(
                                    text = pred.source.badgeLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                                    color = when (pred.source) {
                                        PlaceSource.GOOGLE_PLACES -> MaterialTheme.colorScheme.onPrimaryContainer
                                        PlaceSource.LOCAL_DIRECTORY -> MaterialTheme.colorScheme.onTertiaryContainer
                                        PlaceSource.OPENSTREETMAP -> MaterialTheme.colorScheme.onSecondaryContainer
                                    }
                                )
                            }
                        }
                        if (idx < predictions.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                }
            }
        }
    }
}
