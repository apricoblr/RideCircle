package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.*
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun VehicleAccessoryCard(
    accessory: VehicleAccessory,
    canRemove: Boolean,
    onClick: (() -> Unit)? = null,
    onRemove: (() -> Unit)? = null,
    vehicleLabel: String? = null,
    onEdit: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val gallery = accessory.galleryPhotos
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.pressScaleClickable { onClick() } else Modifier)
            .testTag("accessory_card_${accessory.id}"),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            RidePhoto(
                url = gallery.firstOrNull().orEmpty(),
                contentDescription = accessory.displayTitle,
                modifier = Modifier.size(68.dp),
                shape = RoundedCornerShape(12.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StatusPill(
                        text = accessory.effectiveCategoryLabel,
                        containerColor = RideOrangeDim,
                        contentColor = RideOrangeBright,
                        icon = accessory.category.icon
                    )
                    if (!vehicleLabel.isNullOrBlank()) {
                        StatusPill(
                            text = vehicleLabel,
                            containerColor = ElevatedCardHigh,
                            contentColor = TextPrimary,
                            icon = Icons.Default.TwoWheeler
                        )
                    }
                    if (gallery.size > 1) {
                        StatusPill(
                            text = "${gallery.size} pics",
                            containerColor = ElevatedCardHigh,
                            contentColor = TextSecondary,
                            icon = Icons.Default.PhotoLibrary
                        )
                    }
                }
                Text(
                    text = accessory.displayTitle,
                    style = MaterialTheme.typography.titleSmall,
                    color = TextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = accessory.subCategory,
                    style = MaterialTheme.typography.labelSmall,
                    color = RideOrangeBright,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (accessory.notes.isNotBlank()) {
                    Text(
                        text = accessory.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (accessory.priceInr > 0) {
                        StatusPill(
                            text = formatInrFull(accessory.priceInr),
                            containerColor = ElevatedCardHigh,
                            contentColor = TextPrimary,
                            icon = Icons.Default.LocalOffer
                        )
                    }
                    if (accessory.installedDate.isNotBlank()) {
                        Text(
                            text = "Installed ${accessory.installedDate}",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextMuted,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }
                }
                if (accessory.storeName.isNotBlank()) {
                    IconTextRow(
                        icon = if (accessory.isOnlinePurchase) Icons.Default.Language else Icons.Default.Storefront,
                        text = accessory.storeName,
                        iconTint = TextSecondary,
                        textColor = TextSecondary
                    )
                }
            }
            if (canRemove && onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("remove_accessory_${accessory.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = "Remove ${accessory.displayTitle}",
                        tint = StatusRed
                    )
                }
            } else if (onEdit != null) {
                IconButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("edit_accessory_${accessory.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Edit,
                        contentDescription = "Edit ${accessory.displayTitle}",
                        tint = RideOrangeBright,
                        modifier = Modifier.size(18.dp)
                    )
                }
            } else if (onClick != null) {
                IconButton(
                    onClick = onClick,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("accessory_details_btn_${accessory.id}")
                ) {
                    Icon(
                        imageVector = Icons.Default.Info,
                        contentDescription = "Details for ${accessory.displayTitle}",
                        tint = RideOrangeBright,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun AccessoryDetailScreen(
    vehicle: Vehicle,
    accessory: VehicleAccessory,
    isOwner: Boolean,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    taxonomy: AccessoryTaxonomyCatalog = AccessoryCatalog.defaultTaxonomy()
) {
    val gallery = remember(accessory.photos, accessory.effectiveCategoryId) { accessory.galleryPhotos }
    var previewPhotoUrl by remember { mutableStateOf<String?>(null) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val resolvedCategorySpec = remember(taxonomy, accessory.effectiveCategoryId) {
        taxonomy.specForId(accessory.effectiveCategoryId)
    }
    val categoryIcon = remember(resolvedCategorySpec.iconKey, accessory.category) {
        accessoryCategoryIconForKey(resolvedCategorySpec.iconKey, accessory.category)
    }
    val catalogSpecHint = remember(accessory, taxonomy) {
        taxonomy.productsFor(
            categoryId = accessory.effectiveCategoryId,
            subCategoryName = accessory.subCategory,
            brand = accessory.brand,
            vehicleType = null
        ).find { it.name.equals(accessory.productName, ignoreCase = true) }?.specsHint.orEmpty()
    }

    Column(modifier = Modifier.fillMaxSize().background(AsphaltBlack)) {
        RideCircleTopBar(
            title = accessory.displayTitle,
            subtitle = "${accessory.brand.ifBlank { accessory.effectiveCategoryLabel }} • ${vehicle.name}",
            onBack = onBack,
            actions = {
                if (isOwner) {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(48.dp).testTag("accessory_detail_top_edit_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Accessory", tint = RideOrange)
                    }
                    IconButton(
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier.size(48.dp).testTag("accessory_detail_top_delete_btn")
                    ) {
                        Icon(Icons.Default.DeleteOutline, contentDescription = "Delete Accessory", tint = StatusRed)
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
                if (gallery.size <= 1) {
                    val onlyUri = gallery.firstOrNull().orEmpty()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { if (onlyUri.isNotBlank()) previewPhotoUrl = onlyUri }
                            .testTag("accessory_detail_photo_0")
                    ) {
                        RidePhoto(
                            url = onlyUri,
                            contentDescription = accessory.displayTitle,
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
                                    .testTag("accessory_detail_photo_$index")
                            ) {
                                RidePhoto(
                                    url = uri,
                                    contentDescription = "${accessory.displayTitle} photo ${index + 1}",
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

            // 2. Title, Category & Vehicle Fitment Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        @OptIn(ExperimentalLayoutApi::class)
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(accessory.effectiveCategoryLabel, RideOrangeDim, RideOrangeBright, categoryIcon)
                            StatusPill(accessory.subCategory, ElevatedCardHigh, TextPrimary, Icons.Default.SubdirectoryArrowRight)
                            if (accessory.priceInr > 0) {
                                StatusPill(formatInrFull(accessory.priceInr), StatusGreenDim, StatusGreen, Icons.Default.LocalOffer)
                            }
                        }
                        Text(
                            text = accessory.displayTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        IconTextRow(
                            icon = vehicle.type.icon,
                            text = "Fitted on ${vehicle.name} (${vehicle.year} ${vehicle.make} ${vehicle.model})",
                            iconTint = RideOrangeBright,
                            textColor = TextPrimary
                        )
                    }
                }
            }

            // 3. Complete Accessory Details Card
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SectionHeaderWithIcon(
                            categoryIcon,
                            "Complete Accessory Details",
                            RideOrangeBright
                        )
                        AccessorySpecDetailRow(Icons.Default.Category, "Category", accessory.effectiveCategoryLabel)
                        AccessorySpecDetailRow(Icons.Default.SubdirectoryArrowRight, "Subcategory", accessory.subCategory)
                        AccessorySpecDetailRow(Icons.Default.Verified, "Brand", accessory.brand.ifBlank { "Custom / Unbranded" })
                        AccessorySpecDetailRow(Icons.Default.Inventory2, "Product", accessory.productName)
                        AccessorySpecDetailRow(
                            Icons.Default.LocalOffer,
                            "Price",
                            if (accessory.priceInr > 0) formatInrFull(accessory.priceInr) else "Not specified"
                        )
                        AccessorySpecDetailRow(
                            Icons.Default.CalendarToday,
                            "Installed On",
                            accessory.installedDate.ifBlank { com.example.hardware.DateUtils.todayIso() }
                        )
                        AccessorySpecDetailRow(Icons.Default.ConfirmationNumber, "Vehicle Reg", vehicle.registrationNo)
                        AccessorySpecDetailRow(Icons.Default.PhotoLibrary, "Photos", "${gallery.size} attached")
                    }
                }
            }

            // 4. Notes & Catalog Specs
            if (accessory.notes.isNotBlank() || catalogSpecHint.isNotBlank()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = ElevatedCard,
                        border = BorderStroke(1.dp, SubtleBorder)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            SectionHeaderWithIcon(Icons.Default.Tune, "Fitment Notes & Specs", RideOrangeBright)
                            if (accessory.notes.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = RideOrange, modifier = Modifier.size(16.dp))
                                    Text(accessory.notes, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                                }
                            }
                            if (catalogSpecHint.isNotBlank()) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Default.Info, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(16.dp))
                                    Text(catalogSpecHint, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                        }
                    }
                }
            }

            if (accessory.storeName.isNotBlank() || accessory.storeWebsite.isNotBlank()) {
                item {
                    PurchaseSourceDetailCard(
                        storeName = accessory.storeName,
                        storeWebsite = accessory.storeWebsite,
                        isOnlinePurchase = accessory.isOnlinePurchase
                    )
                }
            }
        }

        if (isOwner) {
            Surface(color = CharcoalSurface, tonalElevation = 0.dp) {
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
                                .testTag("accessory_detail_delete_btn"),
                            border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.8f)),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = StatusRed)
                            Spacer(Modifier.width(6.dp))
                            Text("Delete", color = StatusRed, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = onEdit,
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("accessory_detail_edit_btn"),
                            colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(Icons.Default.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Edit Accessory & Photos", fontWeight = FontWeight.Bold)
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
            title = { Text(accessory.displayTitle, color = TextPrimary) },
            text = {
                RidePhoto(
                    url = previewPhotoUrl.orEmpty(),
                    contentDescription = accessory.displayTitle,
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
            title = { Text("Delete Accessory?", color = TextPrimary) },
            text = {
                Text(
                    "Remove '${accessory.displayTitle}' from ${vehicle.name}?",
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
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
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
private fun AccessorySpecDetailRow(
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
