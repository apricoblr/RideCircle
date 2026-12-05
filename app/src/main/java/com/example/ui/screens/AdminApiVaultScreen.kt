package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AccessoryCategorySpec
import com.example.data.AccessoryProductOption
import com.example.data.AccessoryStorePreset
import com.example.data.GearCategoryFormSpec
import com.example.data.GearProductDetail
import com.example.data.GearStorePreset
import com.example.data.GearTaxonomyField
import com.example.data.VehicleType
import com.example.firebase.AdminBackendContract
import com.example.firebase.ApiKeyConfig
import com.example.firebase.ApiUsageLog
import com.example.network.ApiKeyVaultManager
import com.example.network.KeyUsageSnapshot
import com.example.store.RideCircleUiState
import com.example.ui.components.RideCircleTopBar
import com.example.ui.components.SectionHeaderWithIcon
import com.example.ui.components.StatusPill
import com.example.ui.theme.*
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val PROVIDER_OPTIONS = listOf(
    "GOOGLE_PLACES",
    "GEMINI_AI_LOGIC",
    "GOOGLE_MAPS",
    "WEATHER",
    "MAPS_ROUTING",
    "CUSTOM"
)

private val SCOPE_OPTIONS = listOf("CLIENT_APP", "ADMIN_ONLY")

@Composable
fun AdminApiVaultScreen(
    state: RideCircleUiState,
    onBack: () -> Unit,
    onSaveApiKey: (ApiKeyConfig, Boolean) -> Unit,
    onDeleteApiKey: (String, String) -> Unit,
    onPruneUsageLogs: (List<String>) -> Unit,
    onPublishVerifiedShowrooms: () -> Unit = {},
    onPublishVerifiedRynoxStores: () -> Unit = {},
    onPublishGearTaxonomy: () -> Unit = {},
    onUpsertGearCategory: (GearCategoryFormSpec, Boolean) -> Unit = { _, _ -> },
    onDeleteGearCategory: (String) -> Unit = {},
    onAddGearOption: (String, GearTaxonomyField, String, String, String) -> Unit = { _, _, _, _, _ -> },
    onRemoveGearOption: (String, GearTaxonomyField, String, String) -> Unit = { _, _, _, _ -> },
    onAddGearStorePreset: (GearStorePreset) -> Unit = {},
    onRemoveGearStorePreset: (String) -> Unit = {},
    onUpsertGearProductDetail: (String, GearProductDetail, String?) -> Unit = { _, _, _ -> },
    onPublishAccessoryTaxonomy: () -> Unit = {},
    onUpsertAccessoryCategory: (AccessoryCategorySpec, Boolean) -> Unit = { _, _ -> },
    onDeleteAccessoryCategory: (String) -> Unit = {},
    onUpsertAccessorySubCategory: (String, String, Set<VehicleType>) -> Unit = { _, _, _ -> },
    onRemoveAccessorySubCategory: (String, String) -> Unit = { _, _ -> },
    onAddAccessoryBrand: (String, String, String) -> Unit = { _, _, _ -> },
    onRemoveAccessoryBrand: (String, String, String) -> Unit = { _, _, _ -> },
    onUpsertAccessoryProduct: (String, String, AccessoryProductOption) -> Unit = { _, _, _ -> },
    onRemoveAccessoryProduct: (String, String, String, String) -> Unit = { _, _, _, _ -> },
    onAddAccessoryPhotoPreset: (String, String, String) -> Unit = { _, _, _ -> },
    onRemoveAccessoryPhotoPreset: (String, String) -> Unit = { _, _ -> },
    onAddAccessoryStorePreset: (AccessoryStorePreset) -> Unit = {},
    onRemoveAccessoryStorePreset: (String) -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingKey by remember { mutableStateOf<Pair<ApiKeyConfig, Boolean>?>(null) }
    var deleteCandidate by remember { mutableStateOf<ApiKeyConfig?>(null) }
    var showPruneDialog by remember { mutableStateOf(false) }
    var usageTimeframe by remember { mutableIntStateOf(1) } // 0 = Today, 1 = This Month, 2 = All Recent

    val mergedUsageLogs = remember(state.adminApiUsageLogs, selectedTab, usageTimeframe) {
        val localSession = ApiKeyVaultManager.recentSessionLogs()
        (state.adminApiUsageLogs + localSession)
            .distinctBy { it.id }
            .sortedByDescending { it.createdAtMs }
    }
    val todayKey = remember { ApiKeyVaultManager.currentUtcDateKey() }
    val monthKey = remember(todayKey) { todayKey.take(7) }
    val allTimeSummary = remember(mergedUsageLogs, todayKey) {
        ApiKeyVaultManager.computeUsageSummary(mergedUsageLogs, todayKey = todayKey, monthKey = monthKey)
    }
    val filteredLogs = remember(mergedUsageLogs, usageTimeframe, todayKey, monthKey) {
        when (usageTimeframe) {
            0 -> mergedUsageLogs.filter { it.dateKey == todayKey }
            1 -> mergedUsageLogs.filter { it.monthKey == monthKey }
            else -> mergedUsageLogs
        }
    }
    val filteredSummary = remember(filteredLogs, todayKey, monthKey) {
        ApiKeyVaultManager.computeUsageSummary(filteredLogs, todayKey = todayKey, monthKey = monthKey)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AsphaltBlack)
    ) {
        RideCircleTopBar(
            title = "RideCircle Admin Vault",
            subtitle = "API Keys, Gear & Mods Taxonomy",
            onBack = onBack
        )

        if (!state.isSuperAdmin) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.45f))
                ) {
                    Column(
                        modifier = Modifier.padding(22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            Icons.Default.AdminPanelSettings,
                            contentDescription = "Admin access required",
                            tint = StatusRed,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(
                            "Super Admin Access Required",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Only the verified RideCircle Super Admin (${AdminBackendContract.SUPER_ADMIN_EMAIL}) can manage centralized API keys, Gear Taxonomy, and fleet-wide usage telemetry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
            return
        }

        // Top tab bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AdminVaultTabChip(
                label = "Keys (${state.adminApiKeys.size})",
                icon = Icons.Default.Key,
                selected = selectedTab == 0,
                modifier = Modifier.testTag("admin_tab_keys"),
                onClick = { selectedTab = 0 }
            )
            AdminVaultTabChip(
                label = "Gear (${state.gearTaxonomy.categories.size})",
                icon = Icons.Default.Category,
                selected = selectedTab == 2,
                modifier = Modifier.testTag("admin_tab_gear_taxonomy"),
                onClick = { selectedTab = 2 }
            )
            AdminVaultTabChip(
                label = "Mods (${state.accessoryTaxonomy.categories.size})",
                icon = Icons.Default.Extension,
                selected = selectedTab == 3,
                modifier = Modifier.testTag("admin_tab_accessory_taxonomy"),
                onClick = { selectedTab = 3 }
            )
            AdminVaultTabChip(
                label = "Usage (${mergedUsageLogs.size})",
                icon = Icons.Default.QueryStats,
                selected = selectedTab == 1,
                modifier = Modifier.testTag("admin_tab_usage"),
                onClick = { selectedTab = 1 }
            )
        }

        when (selectedTab) {
            0 -> ApiKeysVaultTab(
                keys = state.adminApiKeys,
                usageByKey = allTimeSummary.byKey,
                onAddKey = { preset -> editingKey = preset to true },
                onEditKey = { cfg -> editingKey = cfg to false },
                onToggleEnabled = { cfg, enabled ->
                    onSaveApiKey(cfg.copy(enabled = enabled), false)
                },
                onDeleteKey = { cfg -> deleteCandidate = cfg },
                onCopyKey = { cfg ->
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(ClipData.newPlainText(cfg.serviceName, cfg.apiKey))
                    onShowToast("Copied ${cfg.serviceName} key to clipboard")
                },
                onPublishVerifiedShowrooms = onPublishVerifiedShowrooms,
                onPublishVerifiedRynoxStores = onPublishVerifiedRynoxStores
            )
            2 -> AdminGearTaxonomyTab(
                taxonomy = state.gearTaxonomy,
                isSyncedFromCloud = state.isGearTaxonomySynced,
                isSaving = state.isSavingGearTaxonomy,
                onPublishAllToFirestore = onPublishGearTaxonomy,
                onUpsertCategory = onUpsertGearCategory,
                onDeleteCategory = onDeleteGearCategory,
                onAddOption = onAddGearOption,
                onRemoveOption = onRemoveGearOption,
                onAddStorePreset = onAddGearStorePreset,
                onRemoveStorePreset = onRemoveGearStorePreset,
                onUpsertProductDetail = onUpsertGearProductDetail
            )
            3 -> AdminAccessoryTaxonomyTab(
                taxonomy = state.accessoryTaxonomy,
                isSyncedFromCloud = state.isAccessoryTaxonomySynced,
                isSaving = state.isSavingAccessoryTaxonomy,
                onPublishAllToFirestore = onPublishAccessoryTaxonomy,
                onUpsertCategory = onUpsertAccessoryCategory,
                onDeleteCategory = onDeleteAccessoryCategory,
                onUpsertSubCategory = onUpsertAccessorySubCategory,
                onRemoveSubCategory = onRemoveAccessorySubCategory,
                onAddBrand = onAddAccessoryBrand,
                onRemoveBrand = onRemoveAccessoryBrand,
                onUpsertProduct = onUpsertAccessoryProduct,
                onRemoveProduct = onRemoveAccessoryProduct,
                onAddPhotoPreset = onAddAccessoryPhotoPreset,
                onRemovePhotoPreset = onRemoveAccessoryPhotoPreset,
                onAddStorePreset = onAddAccessoryStorePreset,
                onRemoveStorePreset = onRemoveAccessoryStorePreset
            )
            else -> ApiUsageAnalyticsTab(
                timeframe = usageTimeframe,
                onSelectTimeframe = { usageTimeframe = it },
                summary = filteredSummary,
                logs = filteredLogs,
                onRequestPrune = { showPruneDialog = true }
            )
        }
    }

    // Add / Edit API Key Modal
    editingKey?.let { (initialCfg, isNew) ->
        ApiKeyEditorDialog(
            initialConfig = initialCfg,
            isNew = isNew,
            onDismiss = { editingKey = null },
            onSave = { updated ->
                onSaveApiKey(updated, isNew)
                editingKey = null
            }
        )
    }

    // Delete Confirmation Dialog
    deleteCandidate?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            containerColor = ElevatedCard,
            title = {
                Text("Delete API Key?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Remove '${target.serviceName}' (${target.id}) from the central RideCircle Admin vault? Rider apps will immediately stop using this key and fall back gracefully.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteApiKey(target.id, target.serviceName)
                        deleteCandidate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text("Delete Key")
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }

    // Prune Logs Confirmation Dialog
    if (showPruneDialog) {
        val toPrune = filteredLogs.take(100).map { it.id }
        AlertDialog(
            onDismissRequest = { showPruneDialog = false },
            containerColor = ElevatedCard,
            title = {
                Text("Prune API Usage Logs?", color = TextPrimary, fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Delete up to ${toPrune.size} tracked telemetry log records from /apiUsageLogs? This action is recorded in /adminAuditLogs.",
                    color = TextSecondary,
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onPruneUsageLogs(toPrune)
                        showPruneDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = StatusRed)
                ) {
                    Text("Prune (${toPrune.size})")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPruneDialog = false }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun AdminVaultTabChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RideOrange else ElevatedCard,
        border = BorderStroke(1.dp, if (selected) RideOrange else SubtleBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Color.White else TextSecondary,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color.White else TextPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ApiKeysVaultTab(
    keys: List<ApiKeyConfig>,
    usageByKey: Map<String, KeyUsageSnapshot>,
    onAddKey: (ApiKeyConfig) -> Unit,
    onEditKey: (ApiKeyConfig) -> Unit,
    onToggleEnabled: (ApiKeyConfig, Boolean) -> Unit,
    onDeleteKey: (ApiKeyConfig) -> Unit,
    onCopyKey: (ApiKeyConfig) -> Unit,
    onPublishVerifiedShowrooms: () -> Unit = {},
    onPublishVerifiedRynoxStores: () -> Unit = {}
) {
    val existingIds = remember(keys) { keys.map { it.id }.toSet() }
    val missingPresets = remember(existingIds) {
        ApiKeyVaultManager.defaultServiceTemplates.filterNot { it.id in existingIds }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Shared backend banner
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.4f))
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SectionHeaderWithIcon(
                            Icons.Default.VerifiedUser,
                            "Shared Central Vault",
                            RideOrangeBright,
                            modifier = Modifier.weight(1f)
                        )
                        StatusPill("Live Sync", StatusGreenDim, StatusGreen, Icons.Default.CloudDone)
                    }
                    Text(
                        "Keys stored here live in Firestore (/apiKeys) and sync instantaneously across the RideCircle Rider App & RideCircle Admin App. Zero API keys are embedded in app builds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    Text(
                        "Firebase Project: ${AdminBackendContract.FIREBASE_PROJECT_ID}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                    Button(
                        onClick = {
                            onAddKey(
                                ApiKeyConfig(
                                    id = "",
                                    serviceName = "",
                                    provider = "CUSTOM",
                                    scope = "CLIENT_APP",
                                    enabled = true,
                                    dailyQuotaLimit = 1000,
                                    monthlyQuotaLimit = 15000
                                )
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_add_api_key_btn"),
                        colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add New API Key", fontWeight = FontWeight.SemiBold)
                    }
                    OutlinedButton(
                        onClick = onPublishVerifiedRynoxStores,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_publish_rynox_blr_stores_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.65f))
                    ) {
                        Icon(Icons.Default.Storefront, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Publish 4 Verified Rynox Bengaluru Stores",
                            color = RideOrangeBright,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    OutlinedButton(
                        onClick = onPublishVerifiedShowrooms,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("admin_publish_re_showrooms_btn"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, StatusBlue.copy(alpha = 0.6f))
                    ) {
                        Icon(Icons.Default.CloudUpload, contentDescription = null, tint = StatusBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "Publish 41 Verified Stores & Clear Local/Mock Data",
                            color = StatusBlue,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        "Publishes all 37 verified Bengaluru & Hyderabad Royal Enfield showrooms + 4 verified Bengaluru Rynox Exclusive Stores (HSR, Jayanagar, HRBR, Rajajinagar) to Firestore (/partners) with zero duplicates.",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted
                    )
                }
            }
        }

        // Quick-add preset templates
        if (missingPresets.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "1-TAP SERVICE TEMPLATES",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        missingPresets.forEach { preset ->
                            SuggestionChip(
                                onClick = { onAddKey(preset) },
                                label = {
                                    Text(
                                        "+ ${preset.serviceName}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary
                                    )
                                },
                                icon = {
                                    Icon(
                                        Icons.Default.Bolt,
                                        contentDescription = null,
                                        tint = RideOrangeBright,
                                        modifier = Modifier.size(16.dp)
                                    )
                                },
                                colors = SuggestionChipDefaults.suggestionChipColors(
                                    containerColor = ElevatedCardHigh
                                ),
                                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.35f)),
                                modifier = Modifier.testTag("admin_preset_${preset.id}")
                            )
                        }
                    }
                }
            }
        }

        if (keys.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Default.VpnKey,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            "No API keys configured yet",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tap 'Google Places API (New)' above to store your key centrally. Until added, RideCircle uses OpenStreetMap Nominatim as a free keyless fallback.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }
        } else {
            items(keys, key = { it.id }) { cfg ->
                ApiKeyVaultCard(
                    config = cfg,
                    usage = usageByKey[cfg.id],
                    onToggleEnabled = { enabled -> onToggleEnabled(cfg, enabled) },
                    onEdit = { onEditKey(cfg) },
                    onDelete = { onDeleteKey(cfg) },
                    onCopy = { onCopyKey(cfg) }
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun ApiKeyVaultCard(
    config: ApiKeyConfig,
    usage: KeyUsageSnapshot?,
    onToggleEnabled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCopy: () -> Unit
) {
    var revealed by remember(config.id) { mutableStateOf(false) }
    val todayCalls = usage?.todayCalls ?: 0
    val monthCalls = usage?.monthCalls ?: 0
    val estMonthCost = usage?.estimatedMonthCostMicros ?: 0L

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(
            1.dp,
            if (config.enabled) SubtleBorder else StatusRed.copy(alpha = 0.45f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_key_card_${config.id}")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        config.serviceName.ifBlank { config.id },
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "ID: ${config.id} • ${config.provider}",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        fontFamily = FontFamily.Monospace
                    )
                }
                Switch(
                    checked = config.enabled,
                    onCheckedChange = onToggleEnabled,
                    modifier = Modifier.testTag("admin_key_switch_${config.id}"),
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = StatusGreen,
                        uncheckedThumbColor = Color.White,
                        uncheckedTrackColor = StatusRed.copy(alpha = 0.65f)
                    )
                )
            }

            // Status & Scope Pills
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatusPill(
                    if (config.enabled) "Active" else "Kill-Switched Off",
                    if (config.enabled) StatusGreenDim else StatusRedDim,
                    if (config.enabled) StatusGreen else StatusRed,
                    if (config.enabled) Icons.Default.CheckCircle else Icons.Default.Block
                )
                StatusPill(
                    if (config.scope == "ADMIN_ONLY") "Admin Only" else "Client App",
                    if (config.scope == "ADMIN_ONLY") RideAmberDim else StatusBlueDim,
                    if (config.scope == "ADMIN_ONLY") RideAmber else StatusBlue,
                    if (config.scope == "ADMIN_ONLY") Icons.Default.Lock else Icons.Default.PhoneAndroid
                )
            }

            // Masked API Key Display + Reveal / Copy
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ElevatedCardHigh,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (revealed && config.apiKey.isNotBlank()) config.apiKey
                        else ApiKeyVaultManager.maskApiKey(config.apiKey),
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (config.apiKey.isNotBlank()) {
                        IconButton(
                            onClick = { revealed = !revealed },
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (revealed) "Hide key" else "Reveal key",
                                tint = TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(40.dp)
                        ) {
                            Icon(
                                Icons.Default.ContentCopy,
                                contentDescription = "Copy API key",
                                tint = RideOrangeBright,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Quota & Usage Progress
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val dailyQuotaLabel = if (config.dailyQuotaLimit > 0) "$todayCalls / ${config.dailyQuotaLimit} today"
                else "$todayCalls today (Unlimited)"
                val monthlyQuotaLabel = if (config.monthlyQuotaLimit > 0) "$monthCalls / ${config.monthlyQuotaLimit} mo"
                else "$monthCalls mo"

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(dailyQuotaLabel, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                    Text(
                        "$monthlyQuotaLabel • ${ApiKeyVaultManager.formatMicrosToUsd(estMonthCost)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = RideOrangeBright,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (config.dailyQuotaLimit > 0) {
                    val ratio = (todayCalls.toFloat() / config.dailyQuotaLimit.toFloat()).coerceIn(0f, 1f)
                    LinearProgressIndicator(
                        progress = { ratio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = when {
                            ratio >= 0.9f -> StatusRed
                            ratio >= 0.7f -> RideAmber
                            else -> StatusGreen
                        },
                        trackColor = ElevatedCardHigh
                    )
                }
            }

            if (config.notes.isNotBlank()) {
                Text(
                    config.notes,
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }

            // Action row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("admin_edit_key_${config.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp), tint = TextPrimary)
                    Spacer(Modifier.width(6.dp))
                    Text("Edit / Rotate", color = TextPrimary)
                }
                OutlinedButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("admin_delete_key_${config.id}"),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, StatusRed.copy(alpha = 0.55f))
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete key", modifier = Modifier.size(18.dp), tint = StatusRed)
                }
            }
        }
    }
}

@Composable
private fun ApiUsageAnalyticsTab(
    timeframe: Int,
    onSelectTimeframe: (Int) -> Unit,
    summary: com.example.network.ApiUsageDashboardSummary,
    logs: List<ApiUsageLog>,
    onRequestPrune: () -> Unit
) {
    val timeFmt = remember { SimpleDateFormat("dd MMM HH:mm", Locale.US) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Timeframe Filter Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Today", "This Month", "All Recent").forEachIndexed { idx, label ->
                    FilterChip(
                        selected = timeframe == idx,
                        onClick = { onSelectTimeframe(idx) },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RideOrange,
                            selectedLabelColor = Color.White,
                            containerColor = ElevatedCard,
                            labelColor = TextSecondary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = timeframe == idx,
                            borderColor = SubtleBorder,
                            selectedBorderColor = RideOrange
                        ),
                        modifier = Modifier.testTag("admin_usage_filter_$idx")
                    )
                }
            }
        }

        // 2x2 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UsageKpiCard(
                        title = "Total Calls",
                        value = "${summary.totalCalls}",
                        subtitle = "${summary.avgLatencyMs} ms avg",
                        accent = StatusBlue,
                        icon = Icons.Default.Api,
                        modifier = Modifier.weight(1f)
                    )
                    UsageKpiCard(
                        title = "Success Rate",
                        value = "${summary.successRatePct}%",
                        subtitle = "${summary.successCalls} ok • ${summary.errorCalls} err",
                        accent = StatusGreen,
                        icon = Icons.Default.CheckCircle,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    UsageKpiCard(
                        title = "Fallbacks / Blocked",
                        value = "${summary.fallbackCalls + summary.quotaBlockedCalls}",
                        subtitle = "${summary.fallbackCalls} OSM • ${summary.quotaBlockedCalls} capped",
                        accent = RideAmber,
                        icon = Icons.Default.Shield,
                        modifier = Modifier.weight(1f)
                    )
                    UsageKpiCard(
                        title = "Estimated Cost",
                        value = ApiKeyVaultManager.formatMicrosToUsd(summary.totalEstimatedCostMicros),
                        subtitle = "USD metered estimate",
                        accent = RideOrangeBright,
                        icon = Icons.Default.AttachMoney,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Usage by Provider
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
                    SectionHeaderWithIcon(Icons.Default.BarChart, "Usage by Provider", RideOrangeBright)
                    if (summary.byProvider.isEmpty()) {
                        Text(
                            "No API calls recorded in this timeframe yet. Search a location, service centre, or run AI Route Planner to see live telemetry.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    } else {
                        val maxCalls = summary.byProvider.maxOf { it.totalCalls }.coerceAtLeast(1)
                        summary.byProvider.forEach { stat ->
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        stat.provider,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = TextPrimary,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${stat.totalCalls} calls • ${stat.avgLatencyMs}ms • ${ApiKeyVaultManager.formatMicrosToUsd(stat.estimatedCostMicros)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextSecondary
                                    )
                                }
                                LinearProgressIndicator(
                                    progress = { (stat.totalCalls.toFloat() / maxCalls.toFloat()).coerceIn(0.04f, 1f) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = when (stat.provider) {
                                        "GOOGLE_PLACES" -> StatusBlue
                                        "GEMINI_AI_LOGIC" -> RideOrange
                                        "OPENSTREETMAP" -> StatusGreen
                                        else -> RideAmber
                                    },
                                    trackColor = ElevatedCardHigh
                                )
                            }
                        }
                    }
                }
            }
        }

        // 7-Day Daily Trend
        if (summary.dailyTrend.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeaderWithIcon(Icons.Default.Timeline, "Daily Call Trend (Last 7 Days)", StatusBlue)
                        val maxDay = summary.dailyTrend.maxOf { it.calls }.coerceAtLeast(1)
                        summary.dailyTrend.forEach { pt ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    pt.dateKey.takeLast(5),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted,
                                    fontFamily = FontFamily.Monospace,
                                    modifier = Modifier.width(44.dp)
                                )
                                LinearProgressIndicator(
                                    progress = { (pt.calls.toFloat() / maxDay.toFloat()).coerceIn(0.05f, 1f) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(8.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                    color = RideOrangeBright,
                                    trackColor = ElevatedCardHigh
                                )
                                Text(
                                    "${pt.calls}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.width(34.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Riders / Callers
        if (summary.topCallers.isNotEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ElevatedCard,
                    border = BorderStroke(1.dp, SubtleBorder)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SectionHeaderWithIcon(Icons.Default.Group, "Top API Callers", StatusGreen)
                        summary.topCallers.forEach { caller ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    caller.userEmail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${caller.totalCalls} calls • ${ApiKeyVaultManager.formatMicrosToUsd(caller.estimatedCostMicros)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Recent Call Feed Header + Prune Action
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "RECENT CALL LOGS (${logs.size})",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted,
                    fontWeight = FontWeight.Bold
                )
                if (logs.isNotEmpty()) {
                    TextButton(
                        onClick = onRequestPrune,
                        modifier = Modifier.testTag("admin_prune_usage_logs_btn")
                    ) {
                        Icon(Icons.Default.CleaningServices, contentDescription = null, tint = StatusRed, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Prune Logs", color = StatusRed, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        items(logs.take(50), key = { it.id }) { log ->
            val (pillBg, pillFg) = when (log.status) {
                "SUCCESS" -> StatusGreenDim to StatusGreen
                "FALLBACK" -> RideAmberDim to RideAmber
                "QUOTA_BLOCKED" -> RideOrangeDim to RideOrangeBright
                else -> StatusRedDim to StatusRed
            }
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ElevatedCard,
                border = BorderStroke(1.dp, SubtleBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(pillFg)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${log.provider} • ${log.endpoint}",
                            style = MaterialTheme.typography.labelMedium,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val whenLabel = if (log.createdAtMs > 0L) timeFmt.format(Date(log.createdAtMs)) else log.dateKey
                        Text(
                            "HTTP ${log.httpStatus} • ${log.latencyMs}ms • $whenLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = TextSecondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = pillBg
                    ) {
                        Text(
                            log.status,
                            style = MaterialTheme.typography.labelSmall,
                            color = pillFg,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun UsageKpiCard(
    title: String,
    value: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                Text(title, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ApiKeyEditorDialog(
    initialConfig: ApiKeyConfig,
    isNew: Boolean,
    onDismiss: () -> Unit,
    onSave: (ApiKeyConfig) -> Unit
) {
    var keyId by remember { mutableStateOf(initialConfig.id) }
    var serviceName by remember { mutableStateOf(initialConfig.serviceName) }
    var provider by remember { mutableStateOf(initialConfig.provider) }
    var scope by remember { mutableStateOf(initialConfig.scope) }
    var apiKey by remember { mutableStateOf(initialConfig.apiKey) }
    var showSecret by remember { mutableStateOf(false) }
    var dailyQuota by remember { mutableStateOf(initialConfig.dailyQuotaLimit.toString()) }
    var monthlyQuota by remember { mutableStateOf(initialConfig.monthlyQuotaLimit.toString()) }
    var notes by remember { mutableStateOf(initialConfig.notes) }
    var enabled by remember { mutableStateOf(initialConfig.enabled) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ElevatedCard,
        title = {
            Text(
                if (isNew) "Add API Key to Vault" else "Edit / Rotate API Key",
                color = TextPrimary,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = serviceName,
                    onValueChange = {
                        serviceName = it
                        if (isNew && keyId.isBlank()) {
                            keyId = it.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
                        }
                    },
                    label = { Text("Service Name *") },
                    placeholder = { Text("e.g. Google Places API (New)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_key_service_name_input")
                )

                OutlinedTextField(
                    value = keyId,
                    onValueChange = { if (isNew) keyId = it },
                    enabled = isNew,
                    label = { Text("Vault Key ID *") },
                    placeholder = { Text("e.g. google_places") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_key_id_input")
                )

                Text("Provider", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PROVIDER_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = provider == opt,
                            onClick = { provider = opt },
                            label = { Text(opt, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }

                Text("Access Scope", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SCOPE_OPTIONS.forEach { opt ->
                        FilterChip(
                            selected = scope == opt,
                            onClick = { scope = opt },
                            label = {
                                Text(
                                    if (opt == "ADMIN_ONLY") "Admin Only" else "Client App",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }

                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key Value (leave blank for App Check services)") },
                    singleLine = true,
                    visualTransformation = if (showSecret) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showSecret = !showSecret }) {
                            Icon(
                                if (showSecret) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                contentDescription = if (showSecret) "Hide key" else "Show key"
                            )
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_key_secret_input")
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = dailyQuota,
                        onValueChange = { dailyQuota = it.filter(Char::isDigit) },
                        label = { Text("Daily Cap (0=∞)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = monthlyQuota,
                        onValueChange = { monthlyQuota = it.filter(Char::isDigit) },
                        label = { Text("Monthly Cap") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Admin Notes") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Enabled (Active)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val resolvedId = keyId.trim().ifBlank {
                        serviceName.trim().lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_')
                    }
                    onSave(
                        initialConfig.copy(
                            id = resolvedId,
                            serviceName = serviceName.trim(),
                            provider = provider,
                            scope = scope,
                            apiKey = apiKey.trim(),
                            enabled = enabled,
                            dailyQuotaLimit = dailyQuota.toIntOrNull() ?: 0,
                            monthlyQuotaLimit = monthlyQuota.toIntOrNull() ?: 0,
                            notes = notes.trim()
                        )
                    )
                },
                enabled = serviceName.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("admin_key_save_btn")
            ) {
                Text("Save to Vault")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
