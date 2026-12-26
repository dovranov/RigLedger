package com.example.ui.vault

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalPolice
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.CAB_CARD_DOC_PRESETS
import com.example.data.CarrierInvoiceProfile
import com.example.data.ComplianceDoc
import com.example.data.ComplianceDocPreset
import com.example.data.ComplianceDocStatusItem
import com.example.data.ComplianceDocUrgency
import com.example.data.ComplianceVaultSummary
import com.example.data.Truck
import com.example.ui.components.SectionHeader
import com.example.ui.components.TruckFilterRow
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltElevated
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.CrimsonAlertDark
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.HighwayAmberBright
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData

private enum class VaultFilterTab(val label: String) {
    ALL("All"),
    ROADSIDE("Roadside"),
    URGENT("Urgent"),
    DRIVER("Driver"),
    TRUCK_PERMITS("Truck & Permits"),
}

@Composable
fun CabCardVaultScreen(
    data: FleetUiData,
    carrierProfile: CarrierInvoiceProfile,
    isSaving: Boolean,
    isExportingPdf: Boolean,
    onSelectTruckFilter: (String?) -> Unit,
    onAddDocumentClick: () -> Unit,
    onEditDocumentClick: (ComplianceDoc) -> Unit,
    onCapturePhotoClick: (ComplianceDoc) -> Unit,
    onPickGalleryPhotoClick: (ComplianceDoc) -> Unit,
    onViewPhotoClick: (ComplianceDoc) -> Unit,
    onInstallStarterPack: () -> Unit,
    onQuickAddPreset: (ComplianceDocPreset) -> Unit,
    onExportPdfPacket: (roadsideOnly: Boolean) -> Unit,
    onOpenMaintenance: () -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(VaultFilterTab.ALL) }
    var showRoadsideDeck by remember { mutableStateOf(false) }

    val summary = data.complianceVaultSummary
    val displayedStatuses = remember(summary.statuses, selectedFilter) {
        when (selectedFilter) {
            VaultFilterTab.ALL -> summary.statuses
            VaultFilterTab.ROADSIDE -> summary.statuses.filter { it.doc.roadsideRequired }
            VaultFilterTab.URGENT -> summary.statuses.filter {
                it.urgency == ComplianceDocUrgency.EXPIRED ||
                    it.urgency == ComplianceDocUrgency.EXPIRING_SOON ||
                    it.needsPhotoWarning
            }
            VaultFilterTab.DRIVER -> summary.statuses.filter { it.doc.categoryEnum.isDriverCredential }
            VaultFilterTab.TRUCK_PERMITS -> summary.statuses.filter { !it.doc.categoryEnum.isDriverCredential }
        }
    }

    val existingTitlesLower = remember(summary.statuses) {
        summary.statuses.map { it.doc.title.trim().lowercase() }.toSet()
    }
    val hasMissingStarterDocs = remember(existingTitlesLower) {
        CAB_CARD_DOC_PRESETS.any { it.starterPack && it.title.trim().lowercase() !in existingTitlesLower }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("cab_card_vault_screen"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Truck Filter Row
            if (data.trucks.isNotEmpty()) {
                item(key = "vault_truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Asphalt DOT Roadside Readiness Hero Card
            item(key = "vault_hero") {
                VaultReadinessHeroCard(
                    summary = summary,
                    carrierProfile = carrierProfile,
                    isExportingPdf = isExportingPdf,
                    onOpenRoadsideDeck = { showRoadsideDeck = true },
                    onExportPdfPacket = { onExportPdfPacket(false) },
                    onOpenMaintenance = onOpenMaintenance,
                )
            }

            // 1-Tap FMCSA Cab-Card Starter Pack Banner
            if (hasMissingStarterDocs) {
                item(key = "vault_starter_pack") {
                    CabCardStarterPackCard(
                        isEmptyVault = summary.totalCount == 0,
                        isSaving = isSaving,
                        onInstallStarterPack = onInstallStarterPack,
                        onAddCustomDoc = onAddDocumentClick,
                    )
                }
            }

            // 1-Tap Quick Presets Strip
            item(key = "vault_quick_presets") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionHeader(title = "1-Tap Cab-Card Presets")
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CAB_CARD_DOC_PRESETS.forEach { preset ->
                            val alreadyAdded = preset.title.trim().lowercase() in existingTitlesLower
                            AssistChip(
                                onClick = { if (!isSaving) onQuickAddPreset(preset) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (alreadyAdded) Icons.Rounded.CheckCircle else preset.category.icon,
                                        contentDescription = null,
                                        tint = if (alreadyAdded) DieselEmeraldDark else preset.category.accentColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = {
                                    Text(
                                        text = if (alreadyAdded) "${preset.shortLabel} +" else preset.shortLabel,
                                        maxLines = 1,
                                    )
                                },
                                modifier = Modifier.testTag("vault_preset_${preset.id}"),
                            )
                        }
                    }
                }
            }

            // Filter Chips Row
            item(key = "vault_filter_tabs") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    VaultFilterTab.entries.forEach { tab ->
                        val count = when (tab) {
                            VaultFilterTab.ALL -> summary.totalCount
                            VaultFilterTab.ROADSIDE -> summary.roadsideTotalCount
                            VaultFilterTab.URGENT -> summary.statuses.count {
                                it.urgency == ComplianceDocUrgency.EXPIRED ||
                                    it.urgency == ComplianceDocUrgency.EXPIRING_SOON ||
                                    it.needsPhotoWarning
                            }
                            VaultFilterTab.DRIVER -> summary.statuses.count { it.doc.categoryEnum.isDriverCredential }
                            VaultFilterTab.TRUCK_PERMITS -> summary.statuses.count { !it.doc.categoryEnum.isDriverCredential }
                        }
                        FilterChip(
                            selected = selectedFilter == tab,
                            onClick = { selectedFilter = tab },
                            label = {
                                Text(
                                    text = if (count > 0) "${tab.label} ($count)" else tab.label,
                                    maxLines = 1,
                                )
                            },
                            modifier = Modifier.testTag("vault_filter_${tab.name.lowercase()}"),
                        )
                    }
                }
            }

            // Document List or Empty State
            if (displayedStatuses.isEmpty()) {
                item(key = "vault_empty_state") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(18.dp)),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderShared,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp),
                            )
                            Text(
                                text = if (summary.totalCount == 0) {
                                    "Your Cab-Card Vault is empty"
                                } else {
                                    "No documents match \"${selectedFilter.label}\""
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (summary.totalCount == 0) {
                                    "Tap Install FMCSA Cab-Card Pack above to create slots for CDL, Med Card, Insurance COI, IRP Cab Card, IFTA, and Annual DOT."
                                } else {
                                    "Switch filters or add a new compliance document to track its expiration and scan."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            } else {
                items(displayedStatuses, key = { it.doc.id }) { status ->
                    ComplianceDocCard(
                        status = status,
                        onEditClick = { onEditDocumentClick(status.doc) },
                        onCameraClick = { onCapturePhotoClick(status.doc) },
                        onGalleryClick = { onPickGalleryPhotoClick(status.doc) },
                        onViewPhotoClick = { onViewPhotoClick(status.doc) },
                    )
                }
            }
        }
    }

    if (showRoadsideDeck) {
        RoadsideInspectionDeckDialog(
            summary = summary,
            carrierProfile = carrierProfile,
            trucks = data.trucks,
            selectedTruckId = data.selectedTruckId,
            isExportingPdf = isExportingPdf,
            onDismiss = { showRoadsideDeck = false },
            onViewPhoto = { doc ->
                onViewPhotoClick(doc)
            },
            onSnapPhoto = { doc ->
                onCapturePhotoClick(doc)
            },
            onExportRoadsidePdf = { onExportPdfPacket(true) },
        )
    }
}

@Composable
private fun VaultReadinessHeroCard(
    summary: ComplianceVaultSummary,
    carrierProfile: CarrierInvoiceProfile,
    isExportingPdf: Boolean,
    onOpenRoadsideDeck: () -> Unit,
    onExportPdfPacket: () -> Unit,
    onOpenMaintenance: () -> Unit,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (summary.readinessScorePercent / 100f).coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "vault_readiness_sweep",
    )
    val scoreColor = when {
        summary.expiredCount > 0 -> CrimsonAlertDark
        summary.readinessScorePercent >= 90 -> DieselEmeraldDark
        summary.readinessScorePercent >= 50 -> HighwayAmberBright
        else -> Color(0xFFD5DFEA)
    }

    val authorityLine = listOfNotNull(
        carrierProfile.dotNumber.trim().takeIf { it.isNotEmpty() }?.let { "USDOT #$it" },
        carrierProfile.mcNumber.trim().takeIf { it.isNotEmpty() }?.let { "MC #$it" },
    ).joinToString(" · ").ifBlank { "FMCSA Cab-Card Vault" }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                )
            )
            .border(1.dp, HighwayAmberBright.copy(alpha = 0.28f), RoundedCornerShape(24.dp))
            .padding(20.dp)
            .testTag("vault_readiness_hero_card"),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalPolice,
                        contentDescription = null,
                        tint = HighwayAmberBright,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = authorityLine.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = HighwayAmberBright,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onOpenMaintenance)
                        .testTag("vault_link_pm_dot"),
                ) {
                    Text(
                        text = "PM & DOT →",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD5DFEA),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
            ) {
                Column {
                    Text(
                        text = "${summary.readinessScorePercent}%",
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = scoreColor,
                    )
                    Text(
                        text = if (summary.roadsideTotalCount > 0) {
                            "${summary.roadsideReadyCount}/${summary.roadsideTotalCount} roadside docs valid & photographed"
                        } else {
                            "Add cab-card credentials to score readiness"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFD5DFEA),
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress.coerceAtLeast(0.02f) },
                color = scoreColor,
                trackColor = Color.White.copy(alpha = 0.14f),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp)),
            )

            // 4 Compact Telemetry Counters
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                HeroVaultStatPill(
                    label = "Photos",
                    value = "${summary.photosAttachedCount}/${summary.totalCount}",
                    accent = if (summary.totalCount > 0 && summary.missingPhotoCount == 0) DieselEmeraldDark else Color.White,
                    modifier = Modifier.weight(1f),
                )
                HeroVaultStatPill(
                    label = "Expiring",
                    value = "${summary.expiringSoonCount}",
                    accent = if (summary.expiringSoonCount > 0) HighwayAmberBright else Color(0xFFB4C3D4),
                    modifier = Modifier.weight(1f),
                )
                HeroVaultStatPill(
                    label = "Expired",
                    value = "${summary.expiredCount}",
                    accent = if (summary.expiredCount > 0) CrimsonAlertDark else DieselEmeraldDark,
                    modifier = Modifier.weight(1f),
                )
            }

            // Primary Road-Ready Action Row: Roadside Mode + Share PDF Packet
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onOpenRoadsideDeck,
                    enabled = summary.totalCount > 0,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = HighwayAmberBright,
                        contentColor = AsphaltDeep,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vault_roadside_mode_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.vault_roadside_mode),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
                OutlinedButton(
                    onClick = onExportPdfPacket,
                    enabled = summary.totalCount > 0 && !isExportingPdf,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color.White,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("vault_export_pdf_button"),
                ) {
                    if (isExportingPdf) {
                        CircularProgressIndicator(
                            color = HighwayAmberBright,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PictureAsPdf,
                            contentDescription = null,
                            tint = HighwayAmberBright,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isExportingPdf) "Building…" else stringResource(R.string.vault_share_pdf_packet),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroVaultStatPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFB4C3D4),
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold,
            ),
            color = accent,
            maxLines = 1,
        )
    }
}

@Composable
private fun CabCardStarterPackCard(
    isEmptyVault: Boolean,
    isSaving: Boolean,
    onInstallStarterPack: () -> Unit,
    onAddCustomDoc: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
            .testTag("vault_starter_pack_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEmptyVault) "Set Up Your Cab-Card Folder in 1 Tap" else "Complete FMCSA Starter Pack",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Creates slots for CDL, Med Card, Insurance COI, IRP Cab Card, IFTA, Annual DOT & MC Authority linked to your rig.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = onInstallStarterPack,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("vault_install_starter_button"),
                ) {
                    Text(
                        text = stringResource(R.string.vault_install_starter_pack),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isEmptyVault) {
                    OutlinedButton(
                        onClick = onAddCustomDoc,
                        enabled = !isSaving,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(0.7f)
                            .heightIn(min = 48.dp)
                            .testTag("vault_empty_add_custom_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Custom", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ComplianceDocCard(
    status: ComplianceDocStatusItem,
    onEditClick: () -> Unit,
    onCameraClick: () -> Unit,
    onGalleryClick: () -> Unit,
    onViewPhotoClick: () -> Unit,
) {
    val doc = status.doc
    val cat = doc.categoryEnum
    val badgeColor = when (status.urgency) {
        ComplianceDocUrgency.EXPIRED -> CrimsonAlert
        ComplianceDocUrgency.EXPIRING_SOON -> HighwayAmber
        ComplianceDocUrgency.CURRENT -> DieselEmerald
        ComplianceDocUrgency.NO_EXPIRY -> MaterialTheme.colorScheme.primary
    }
    val borderColor = when {
        status.urgency == ComplianceDocUrgency.EXPIRED -> CrimsonAlert.copy(alpha = 0.55f)
        status.urgency == ComplianceDocUrgency.EXPIRING_SOON -> HighwayAmber.copy(alpha = 0.5f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (status.urgency == ComplianceDocUrgency.EXPIRED) 1.5.dp else 1.dp,
                color = borderColor,
                shape = RoundedCornerShape(18.dp),
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEditClick)
            .testTag("vault_doc_card_${doc.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(cat.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = cat.icon,
                        contentDescription = null,
                        tint = cat.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = badgeColor.copy(alpha = 0.14f),
                        ) {
                            Text(
                                text = status.statusBadgeText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = badgeColor,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            )
                        }
                    }

                    // Metadata line: Truck + Doc # + Authority
                    val metaParts = buildList {
                        add(doc.truckName)
                        doc.documentNumber?.takeIf { it.isNotBlank() }?.let { add("#$it") }
                        doc.issuingAuthority?.takeIf { it.isNotBlank() }?.let { add(it) }
                    }
                    Text(
                        text = metaParts.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    // Expiry + Roadside & Photo Badges
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = status.expirySummaryText,
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                            color = if (status.urgency == ComplianceDocUrgency.EXPIRED) {
                                CrimsonAlert
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (doc.roadsideRequired) {
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            ) {
                                Text(
                                    text = "ROADSIDE",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Photo Status & Action Strip (48dp touch targets)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (doc.hasPhoto) {
                    FilledTonalButton(
                        onClick = onViewPhotoClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .testTag("vault_view_photo_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Visibility,
                            contentDescription = null,
                            tint = DieselEmeraldDark,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "View Cab Scan",
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                        )
                    }
                    OutlinedButton(
                        onClick = onCameraClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("vault_retake_photo_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = "Retake photo for ${doc.title}",
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Retake", maxLines = 1)
                    }
                } else {
                    Button(
                        onClick = onCameraClick,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (status.needsPhotoWarning) HighwayAmber else MaterialTheme.colorScheme.primary,
                            contentColor = if (status.needsPhotoWarning) AsphaltDeep else MaterialTheme.colorScheme.onPrimary,
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1.2f)
                            .heightIn(min = 48.dp)
                            .testTag("vault_snap_photo_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CameraAlt,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (status.needsPhotoWarning) "Snap Required Photo" else "Snap Photo",
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    OutlinedButton(
                        onClick = onGalleryClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 48.dp)
                            .testTag("vault_gallery_photo_${doc.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PhotoLibrary,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Gallery", maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadsideInspectionDeckDialog(
    summary: ComplianceVaultSummary,
    carrierProfile: CarrierInvoiceProfile,
    trucks: List<Truck>,
    selectedTruckId: String?,
    isExportingPdf: Boolean,
    onDismiss: () -> Unit,
    onViewPhoto: (ComplianceDoc) -> Unit,
    onSnapPhoto: (ComplianceDoc) -> Unit,
    onExportRoadsidePdf: () -> Unit,
) {
    val roadsideItems = remember(summary.statuses) {
        summary.statuses.filter { it.doc.roadsideRequired }.ifEmpty { summary.statuses }
    }
    val activeTruck = remember(trucks, selectedTruckId) {
        selectedTruckId?.let { id -> trucks.firstOrNull { it.id == id } }
            ?: trucks.firstOrNull { !it.archived }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = AsphaltDeep,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // High-Contrast Weigh-Station Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(HighwayAmberBright.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalPolice,
                                contentDescription = null,
                                tint = HighwayAmberBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "DOT Roadside Inspection Deck",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = carrierProfile.displayCompanyName,
                                style = MaterialTheme.typography.labelMedium,
                                color = HighwayAmberBright,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("roadside_deck_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White,
                        )
                    }
                }

                // Carrier & Vehicle Quick Reference Banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AsphaltElevated,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .border(1.dp, HighwayAmberBright.copy(alpha = 0.3f), RoundedCornerShape(16.dp)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "USDOT: ${carrierProfile.dotNumber.ifBlank { "Not Set" }}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "MC: ${carrierProfile.mcNumber.ifBlank { "Not Set" }}",
                                style = MaterialTheme.typography.labelLarge.copy(fontFamily = MonoFontFamily),
                                color = HighwayAmberBright,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (activeTruck != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = Color(0xFFB4C3D4),
                                    modifier = Modifier.size(16.dp),
                                )
                                val truckLine = listOfNotNull(
                                    activeTruck.name,
                                    activeTruck.plateNumber?.takeIf { it.isNotBlank() }?.let { "Plate $it" },
                                    activeTruck.vin?.takeIf { it.isNotBlank() }?.let { "VIN $it" },
                                ).joinToString(" · ")
                                Text(
                                    text = truckLine,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = MonoFontFamily),
                                    color = Color(0xFFD5DFEA),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    items(roadsideItems, key = { it.doc.id }) { status ->
                        val doc = status.doc
                        val statusColor = when (status.urgency) {
                            ComplianceDocUrgency.EXPIRED -> CrimsonAlertDark
                            ComplianceDocUrgency.EXPIRING_SOON -> HighwayAmberBright
                            else -> DieselEmeraldDark
                        }
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = AsphaltSlate,
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (doc.hasPhoto) onViewPhoto(doc) else onSnapPhoto(doc)
                                }
                                .testTag("roadside_deck_item_${doc.id}"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(doc.categoryEnum.accentColor.copy(alpha = 0.22f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(
                                        imageVector = doc.categoryEnum.icon,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = doc.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    doc.documentNumber?.takeIf { it.isNotBlank() }?.let { num ->
                                        Text(
                                            text = "ID / Policy: $num",
                                            style = MaterialTheme.typography.labelMedium.copy(fontFamily = MonoFontFamily),
                                            color = HighwayAmberBright,
                                            maxLines = 1,
                                        )
                                    }
                                    Text(
                                        text = "${status.statusBadgeText} · ${status.expirySummaryText}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = statusColor,
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (doc.hasPhoto) DieselEmerald.copy(alpha = 0.25f) else HighwayAmber.copy(alpha = 0.22f),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (doc.hasPhoto) Icons.Rounded.Visibility else Icons.Rounded.CameraAlt,
                                            contentDescription = null,
                                            tint = if (doc.hasPhoto) DieselEmeraldDark else HighwayAmberBright,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (doc.hasPhoto) "Open" else "Snap",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = if (doc.hasPhoto) DieselEmeraldDark else HighwayAmberBright,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Bottom Share Roadside PDF Packet CTA
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                ) {
                    Button(
                        onClick = onExportRoadsidePdf,
                        enabled = !isExportingPdf,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = HighwayAmberBright,
                            contentColor = AsphaltDeep,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("roadside_deck_share_pdf_button"),
                    ) {
                        if (isExportingPdf) {
                            CircularProgressIndicator(
                                color = AsphaltDeep,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(18.dp),
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.PictureAsPdf,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isExportingPdf) "Preparing Inspection PDF…" else "Share Roadside Inspection PDF Packet",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}
