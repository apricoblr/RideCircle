package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.SocialLinkUtils
import com.example.data.SocialPlatform
import com.example.hardware.NativeIntents
import com.example.ui.theme.*

fun socialPlatformIcon(platform: SocialPlatform): ImageVector = when (platform) {
    SocialPlatform.INSTAGRAM -> Icons.Default.PhotoCamera
    SocialPlatform.WHATSAPP -> Icons.Default.Chat
    SocialPlatform.YOUTUBE -> Icons.Default.PlayCircle
    SocialPlatform.STRAVA -> Icons.Default.DirectionsBike
    SocialPlatform.FACEBOOK -> Icons.Default.Public
    SocialPlatform.X -> Icons.Default.AlternateEmail
    SocialPlatform.TELEGRAM -> Icons.Default.Forum
    SocialPlatform.MAPS -> Icons.Default.LocationOn
    SocialPlatform.WEBSITE -> Icons.Default.Language
}

@Composable
fun socialPlatformColor(platform: SocialPlatform): Color = when (platform) {
    SocialPlatform.INSTAGRAM -> Color(0xFFE1306C)
    SocialPlatform.WHATSAPP -> Color(0xFF25D366)
    SocialPlatform.YOUTUBE -> Color(0xFFFF0000)
    SocialPlatform.STRAVA -> Color(0xFFFC4C02)
    SocialPlatform.FACEBOOK -> Color(0xFF1877F2)
    SocialPlatform.X -> TextPrimary
    SocialPlatform.TELEGRAM -> Color(0xFF229ED9)
    SocialPlatform.MAPS -> Color(0xFF34A853)
    SocialPlatform.WEBSITE -> RideOrangeBright
}

/**
 * Displays interactive one-tap social profile / portal buttons.
 * Supports full-sized buttons (Profile, Partner Storefront, Group, Event, Marketplace Seller)
 * and compact indicator pills (Directory cards, QR cards).
 */
@Composable
fun SocialLinksButtonRow(
    socialLinks: Map<String, String>,
    modifier: Modifier = Modifier,
    title: String? = null,
    compact: Boolean = false,
    verifiedBadge: Boolean = false,
    onEditClick: (() -> Unit)? = null,
    emptyActionLabel: String? = null
) {
    val context = LocalContext.current
    val resolvedEntries = remember(socialLinks) {
        SocialPlatform.entries.mapNotNull { platform ->
            val raw = socialLinks[platform.key] ?: return@mapNotNull null
            val safe = SocialLinkUtils.normalizeUrl(platform, raw) ?: return@mapNotNull null
            platform to safe
        }
    }

    if (resolvedEntries.isEmpty() && (onEditClick == null || emptyActionLabel == null)) return

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compact) 4.dp else 8.dp)
    ) {
        if (title != null || onEditClick != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    if (verifiedBadge && resolvedEntries.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = StatusGreen.copy(alpha = 0.16f)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    Icons.Default.Verified,
                                    contentDescription = "Verified social links",
                                    tint = StatusGreen,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = "Verified",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = StatusGreen,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
                if (onEditClick != null && resolvedEntries.isNotEmpty()) {
                    TextButton(
                        onClick = onEditClick,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                        modifier = Modifier.testTag("edit_social_links_btn")
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        if (resolvedEntries.isEmpty() && onEditClick != null && emptyActionLabel != null) {
            OutlinedButton(
                onClick = onEditClick,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, RideOrange.copy(alpha = 0.45f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("connect_social_profiles_btn")
            ) {
                Icon(Icons.Default.AddLink, contentDescription = null, tint = RideOrangeBright)
                Spacer(Modifier.width(8.dp))
                Text(emptyActionLabel, color = RideOrangeBright, fontWeight = FontWeight.SemiBold)
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                resolvedEntries.forEach { (platform, url) ->
                    val accent = socialPlatformColor(platform)
                    if (compact) {
                        Surface(
                            onClick = { NativeIntents.openExternalUrl(context, url) },
                            shape = RoundedCornerShape(10.dp),
                            color = accent.copy(alpha = 0.13f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .heightIn(min = 34.dp)
                                .testTag("social_chip_${platform.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = socialPlatformIcon(platform),
                                    contentDescription = "Open ${platform.label}",
                                    tint = accent,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = platform.shortLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Surface(
                            onClick = { NativeIntents.openExternalUrl(context, url) },
                            shape = RoundedCornerShape(12.dp),
                            color = accent.copy(alpha = 0.14f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("social_btn_${platform.key}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Icon(
                                    imageVector = socialPlatformIcon(platform),
                                    contentDescription = "Open ${platform.label}",
                                    tint = accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = SocialLinkUtils.displayLabel(platform, url),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = TextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Inline reusable form section allowing riders, stores, service centres, online portals,
 * clubs, or event organisers to connect, edit, or disconnect social profile links.
 */
@Composable
fun SocialLinksEditorSection(
    platforms: List<SocialPlatform>,
    links: Map<String, String>,
    onLinksChanged: (Map<String, String>) -> Unit,
    modifier: Modifier = Modifier,
    title: String = "Social Profiles & Connect Links",
    subtitle: String = "Enter a @handle, WhatsApp number, or full https:// link"
) {
    var rawInputs by remember(platforms) {
        mutableStateOf(
            platforms.associate { p -> p.key to (links[p.key] ?: "") }
        )
    }
    var activePlatform by remember(platforms) {
        mutableStateOf<SocialPlatform?>(
            platforms.firstOrNull { links[it.key].isNullOrBlank() } ?: platforms.firstOrNull()
        )
    }

    // Keep synced if parent updates initial map externally
    LaunchedEffect(links) {
        val updated = rawInputs.toMutableMap()
        var changed = false
        platforms.forEach { p ->
            val ext = links[p.key].orEmpty()
            if (ext.isNotBlank() && updated[p.key].isNullOrBlank()) {
                updated[p.key] = ext
                changed = true
            }
        }
        if (changed) rawInputs = updated
    }

    fun emitUpdated(nextRaw: Map<String, String>) {
        rawInputs = nextRaw
        val clean = LinkedHashMap<String, String>()
        nextRaw.forEach { (k, v) ->
            val p = SocialPlatform.fromKey(k) ?: return@forEach
            val norm = SocialLinkUtils.normalizeUrl(p, v)
            if (norm != null) clean[k] = norm
        }
        onLinksChanged(clean)
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ElevatedCard,
        border = BorderStroke(1.dp, SubtleBorder)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = RideOrangeBright, modifier = Modifier.size(18.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        color = TextPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
            }

            // Platform quick-connect selector chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                platforms.forEach { platform ->
                    val connected = SocialLinkUtils.normalizeUrl(platform, rawInputs[platform.key].orEmpty()) != null
                    val selected = activePlatform == platform
                    val accent = socialPlatformColor(platform)
                    FilterChip(
                        selected = selected || connected,
                        onClick = { activePlatform = platform },
                        leadingIcon = {
                            Icon(
                                imageVector = if (connected) Icons.Default.CheckCircle else socialPlatformIcon(platform),
                                contentDescription = platform.label,
                                tint = if (connected) StatusGreen else accent,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        label = { Text(platform.label, maxLines = 1) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = if (selected) RideOrange.copy(alpha = 0.22f) else accent.copy(alpha = 0.14f),
                            selectedLabelColor = TextPrimary,
                            containerColor = CharcoalSurface,
                            labelColor = TextSecondary
                        ),
                        modifier = Modifier.testTag("social_platform_chip_${platform.key}")
                    )
                }
            }

            // Active platform editor field
            activePlatform?.let { platform ->
                val currentVal = rawInputs[platform.key].orEmpty()
                val normalizedPreview = SocialLinkUtils.normalizeUrl(platform, currentVal)
                val isError = currentVal.isNotBlank() && normalizedPreview == null

                OutlinedTextField(
                    value = currentVal,
                    onValueChange = { next ->
                        emitUpdated(rawInputs + (platform.key to next))
                    },
                    label = { Text("${platform.label} handle or URL") },
                    placeholder = { Text(platform.placeholder) },
                    leadingIcon = {
                        Icon(
                            socialPlatformIcon(platform),
                            contentDescription = null,
                            tint = socialPlatformColor(platform)
                        )
                    },
                    trailingIcon = {
                        if (currentVal.isNotBlank()) {
                            IconButton(
                                onClick = { emitUpdated(rawInputs + (platform.key to "")) },
                                modifier = Modifier.testTag("clear_social_${platform.key}")
                            ) {
                                Icon(Icons.Default.Close, contentDescription = "Remove ${platform.label}", tint = TextSecondary)
                            }
                        }
                    },
                    singleLine = true,
                    isError = isError,
                    supportingText = {
                        when {
                            isError -> Text("Enter a valid @handle, phone number, or https:// link", color = MaterialTheme.colorScheme.error)
                            normalizedPreview != null -> Text("Opens: $normalizedPreview", color = StatusGreen, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            else -> Text("Optional — leave blank to keep disconnected", color = TextMuted)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("social_input_${platform.key}")
                )
            }

            // Connected summary pills
            val connectedCount = platforms.count { SocialLinkUtils.normalizeUrl(it, rawInputs[it.key].orEmpty()) != null }
            if (connectedCount > 0) {
                Text(
                    text = "$connectedCount social profile${if (connectedCount == 1) "" else "s"} connected",
                    style = MaterialTheme.typography.labelSmall,
                    color = StatusGreen,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

/**
 * Modal dialog for editing connected social profiles from Profile or Settings.
 */
@Composable
fun SocialLinksEditorDialog(
    platforms: List<SocialPlatform>,
    initialLinks: Map<String, String>,
    title: String = "Connect Social Profiles",
    onDismiss: () -> Unit,
    onSave: (Map<String, String>) -> Unit
) {
    var draftLinks by remember(initialLinks) { mutableStateOf(initialLinks) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CharcoalSurface,
        title = {
            Text(title, color = TextPrimary, fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                SocialLinksEditorSection(
                    platforms = platforms,
                    links = draftLinks,
                    onLinksChanged = { draftLinks = it }
                )
                if (draftLinks.isNotEmpty()) {
                    SocialLinksButtonRow(
                        socialLinks = draftLinks,
                        title = "Button Preview"
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(SocialLinkUtils.sanitizeLinksMap(draftLinks)) },
                colors = ButtonDefaults.buttonColors(containerColor = RideOrange),
                modifier = Modifier.testTag("save_social_links_dialog_btn")
            ) {
                Text("Save Links", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}
