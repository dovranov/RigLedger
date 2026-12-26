package com.example.ui.maintenance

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.MaintenanceItem
import com.example.data.MaintenanceKind
import com.example.data.MaintenancePreset
import com.example.data.MaintenanceUrgency
import com.example.data.TRUCKING_MAINTENANCE_PRESETS
import com.example.data.addMonthsToMillis
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.formatDollarsInput
import com.example.data.formatNumber
import com.example.data.parseDollarsToCents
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
import com.example.viewmodel.MaintenanceStatusItem
import java.util.Calendar
import java.util.TimeZone

private enum class MaintenanceFilterTab(val label: String) {
    ALL("All"),
    URGENT("Urgent"),
    PM_TIRES("PM & Tires"),
    DOT_PERMITS("DOT & Permits"),
}

@Composable
fun MaintenanceScreen(
    data: FleetUiData,
    isSaving: Boolean,
    onSelectTruckFilter: (String?) -> Unit,
    onAddMaintenanceClick: () -> Unit,
    onEditMaintenanceClick: (MaintenanceItem) -> Unit,
    onInstallStarterPack: () -> Unit,
    onQuickAddPreset: (MaintenancePreset) -> Unit,
    onCompleteMaintenance: (
        item: MaintenanceItem,
        serviceDateMillis: Long,
        serviceOdometer: Long?,
        costCents: Long,
        vendor: String?,
        notes: String?,
        logToExpenses: Boolean,
        onDone: () -> Unit,
    ) -> Unit,
    onOpenCabCardVault: () -> Unit = {},
) {
    var selectedFilter by remember { mutableStateOf(MaintenanceFilterTab.ALL) }
    var completingStatus by remember { mutableStateOf<MaintenanceStatusItem?>(null) }

    val activeItems = remember(data.maintenanceStatuses) {
        data.maintenanceStatuses.filter { it.item.active }
    }
    val compliantCount = remember(activeItems) {
        activeItems.count { it.urgency == MaintenanceUrgency.OK }
    }
    val urgentCount = data.overdueMaintenanceCount + data.dueSoonMaintenanceCount

    val displayedStatuses = remember(data.maintenanceStatuses, selectedFilter) {
        when (selectedFilter) {
            MaintenanceFilterTab.ALL -> data.maintenanceStatuses
            MaintenanceFilterTab.URGENT -> data.maintenanceStatuses.filter {
                it.urgency == MaintenanceUrgency.OVERDUE || it.urgency == MaintenanceUrgency.DUE_SOON
            }
            MaintenanceFilterTab.PM_TIRES -> data.maintenanceStatuses.filter {
                it.item.kindEnum == MaintenanceKind.PM_SERVICE ||
                    it.item.kindEnum == MaintenanceKind.TIRES_BRAKES
            }
            MaintenanceFilterTab.DOT_PERMITS -> data.maintenanceStatuses.filter {
                it.item.kindEnum == MaintenanceKind.DOT_COMPLIANCE ||
                    it.item.kindEnum == MaintenanceKind.PERMIT_RENEWAL
            }
        }
    }

    val existingTitlesLower = remember(data.maintenanceStatuses) {
        data.maintenanceStatuses.map { it.item.title.trim().lowercase() }.toSet()
    }

    val primaryOdo = remember(data.trucks, data.truckLiveOdometers, data.selectedTruckId) {
        when {
            data.selectedTruckId != null -> data.truckLiveOdometers[data.selectedTruckId] ?: 0L
            else -> {
                val active = data.trucks.filter { !it.archived }
                if (active.size == 1) {
                    data.truckLiveOdometers[active.first().id] ?: active.first().odometerMiles
                } else {
                    data.truckLiveOdometers.values.maxOrNull() ?: 0L
                }
            }
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("maintenance_screen_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Asphalt Slate PM & DOT Compliance Hero Card
            item(key = "maintenance_hero") {
                MaintenanceHeroCard(
                    activeTotal = activeItems.size,
                    compliantCount = compliantCount,
                    overdueCount = data.overdueMaintenanceCount,
                    dueSoonCount = data.dueSoonMaintenanceCount,
                    liveOdometerMiles = primaryOdo,
                )
            }

            // 1-Tap Cross-Link to DOT Cab-Card Document Photo Vault
            item(key = "maintenance_vault_link") {
                val vault = data.complianceVaultSummary
                val vaultAccent = when {
                    vault.expiredCount > 0 -> CrimsonAlert
                    vault.expiringSoonCount > 0 || vault.roadsideMissingPhotoCount > 0 -> HighwayAmber
                    vault.totalCount > 0 -> DieselEmerald
                    else -> MaterialTheme.colorScheme.primary
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 1.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 56.dp)
                        .border(1.dp, vaultAccent.copy(alpha = 0.35f), RoundedCornerShape(16.dp))
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(onClick = onOpenCabCardVault)
                        .testTag("maintenance_open_cab_card_vault"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(vaultAccent.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.FolderShared,
                                contentDescription = null,
                                tint = vaultAccent,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "DOT Cab-Card Photo Vault",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = if (vault.totalCount > 0) {
                                    "${vault.readinessScorePercent}% roadside ready · ${vault.photosAttachedCount}/${vault.totalCount} scans saved"
                                } else {
                                    "Store CDL, IRP cab card, IFTA & COI scans + PDF packet"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = "Open DOT Cab-Card Photo Vault",
                            tint = vaultAccent,
                        )
                    }
                }
            }

            // Fleet Truck Filter Chips
            if (data.trucks.isNotEmpty()) {
                item(key = "maintenance_truck_filter") {
                    TruckFilterRow(
                        trucks = data.trucks,
                        selectedTruckId = data.selectedTruckId,
                        onSelectTruck = onSelectTruckFilter,
                    )
                }
            }

            // Prominent 1-Tap Solo Owner-Operator Starter Pack Banner when empty or < 3 items
            if (data.maintenanceStatuses.size < 3) {
                item(key = "maintenance_starter_pack") {
                    StarterPackCard(
                        isEmpty = data.maintenanceStatuses.isEmpty(),
                        isSaving = isSaving,
                        onInstallStarterPack = onInstallStarterPack,
                        onAddCustom = onAddMaintenanceClick,
                    )
                }
            }

            // 1-Tap Presets Strip for fast roadside addition
            item(key = "maintenance_presets_strip") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "1-Tap Trucking Presets",
                        actionLabel = "Custom",
                        onActionClick = onAddMaintenanceClick,
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        TRUCKING_MAINTENANCE_PRESETS.forEach { preset ->
                            val alreadyAdded = preset.title.trim().lowercase() in existingTitlesLower
                            AssistChip(
                                onClick = {
                                    if (!alreadyAdded && !isSaving) {
                                        onQuickAddPreset(preset)
                                    }
                                },
                                enabled = !isSaving,
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (alreadyAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                        contentDescription = null,
                                        tint = if (alreadyAdded) DieselEmerald else preset.kind.accentColor,
                                        modifier = Modifier.size(16.dp),
                                    )
                                },
                                label = { Text(preset.shortTitle) },
                                modifier = Modifier.testTag("quick_preset_${preset.key}"),
                            )
                        }
                    }
                }
            }

            // Filter Chips Row
            if (data.maintenanceStatuses.isNotEmpty()) {
                item(key = "maintenance_filter_chips") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MaintenanceFilterTab.entries.forEach { tab ->
                            val label = if (tab == MaintenanceFilterTab.URGENT && urgentCount > 0) {
                                "${tab.label} ($urgentCount)"
                            } else {
                                tab.label
                            }
                            FilterChip(
                                selected = selectedFilter == tab,
                                onClick = { selectedFilter = tab },
                                label = { Text(label) },
                                modifier = Modifier.testTag("maintenance_filter_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            }

            // Schedule List or Filtered Empty State
            if (displayedStatuses.isEmpty() && data.maintenanceStatuses.isNotEmpty()) {
                item(key = "maintenance_filtered_empty") {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = DieselEmerald,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = if (selectedFilter == MaintenanceFilterTab.URGENT) {
                                    "All caught up — no urgent PM or DOT items!"
                                } else {
                                    "No schedules in this category yet"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            } else {
                items(displayedStatuses, key = { it.item.id }) { status ->
                    MaintenanceScheduleCard(
                        status = status,
                        onEditClick = { onEditMaintenanceClick(status.item) },
                        onLogDoneClick = { completingStatus = status },
                    )
                }
            }
        }
    }

    completingStatus?.let { status ->
        CompleteMaintenanceDialog(
            status = status,
            isSaving = isSaving,
            onDismiss = { completingStatus = null },
            onConfirm = { dateMillis, odo, costCents, vendor, notes, logToExpenses ->
                onCompleteMaintenance(
                    status.item,
                    dateMillis,
                    odo,
                    costCents,
                    vendor,
                    notes,
                    logToExpenses,
                ) {
                    completingStatus = null
                }
            },
        )
    }
}

@Composable
private fun MaintenanceHeroCard(
    activeTotal: Int,
    compliantCount: Int,
    overdueCount: Int,
    dueSoonCount: Int,
    liveOdometerMiles: Long,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = AsphaltSlate,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("maintenance_hero_card"),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(AsphaltDeep, AsphaltSlate, AsphaltElevated)
                    )
                )
                .padding(20.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(HighwayAmberBright.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                tint = HighwayAmberBright,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "PM & DOT Compliance",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                            )
                            Text(
                                text = if (activeTotal == 0) {
                                    "Add schedules to auto-track alerts"
                                } else {
                                    "$compliantCount of $activeTotal schedules current"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.72f),
                            )
                        }
                    }

                    if (liveOdometerMiles > 0L) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.12f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = null,
                                    tint = HighwayAmberBright,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "${formatNumber(liveOdometerMiles)} mi",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = MonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.White,
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    HeroMetricPill(
                        label = "Overdue",
                        value = overdueCount.toString(),
                        accent = if (overdueCount > 0) CrimsonAlertDark else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricPill(
                        label = "Due Soon",
                        value = dueSoonCount.toString(),
                        accent = if (dueSoonCount > 0) HighwayAmberBright else Color.White.copy(alpha = 0.65f),
                        modifier = Modifier.weight(1f),
                    )
                    HeroMetricPill(
                        label = "Current",
                        value = compliantCount.toString(),
                        accent = DieselEmerald,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.08f),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.72f),
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = accent,
            )
        }
    }
}

@Composable
private fun StarterPackCard(
    isEmpty: Boolean,
    isSaving: Boolean,
    onInstallStarterPack: () -> Unit,
    onAddCustom: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                RoundedCornerShape(20.dp),
            )
            .testTag("maintenance_starter_pack_card"),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isEmpty) {
                            "1-Tap Solo Owner-Operator Setup"
                        } else {
                            "Complete Your Owner-Op Pack"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "Adds Oil PM (15k), Fuel Filters, Tires (25k), Annual DOT, IRP Plates & IRS Form 2290 — synced to your live truck odometer.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = onInstallStarterPack,
                    enabled = !isSaving,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("install_starter_pack_button"),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(R.string.maintenance_install_pack),
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (isEmpty) {
                    FilledTonalButton(
                        onClick = onAddCustom,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("add_custom_maintenance_button"),
                    ) {
                        Text("Custom")
                    }
                }
            }
        }
    }
}

@Composable
private fun MaintenanceScheduleCard(
    status: MaintenanceStatusItem,
    onEditClick: () -> Unit,
    onLogDoneClick: () -> Unit,
) {
    val item = status.item
    val urgencyColor = when (status.urgency) {
        MaintenanceUrgency.OVERDUE -> CrimsonAlert
        MaintenanceUrgency.DUE_SOON -> HighwayAmber
        MaintenanceUrgency.OK -> DieselEmerald
        MaintenanceUrgency.PAUSED -> MaterialTheme.colorScheme.outline
    }
    val urgencyTextColor = when (status.urgency) {
        MaintenanceUrgency.OVERDUE -> CrimsonAlert
        MaintenanceUrgency.DUE_SOON -> HighwayAmber
        MaintenanceUrgency.OK -> DieselEmeraldDark
        MaintenanceUrgency.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(
                width = if (status.urgency == MaintenanceUrgency.OVERDUE) 1.5.dp else 1.dp,
                color = if (status.urgency == MaintenanceUrgency.OVERDUE) {
                    CrimsonAlert.copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                shape = RoundedCornerShape(18.dp),
            )
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onEditClick)
            .testTag("maintenance_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(item.kindEnum.accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = item.kindEnum.icon,
                        contentDescription = null,
                        tint = item.kindEnum.accentColor,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalShipping,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${item.truckName} · ${item.kindEnum.shortLabel}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = urgencyColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = status.urgency.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = urgencyTextColor,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Due countdown + progress bar
            Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = status.primaryDueText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFamily = MonoFontFamily,
                        fontWeight = FontWeight.Bold,
                    ),
                    color = if (status.urgency == MaintenanceUrgency.OVERDUE) {
                        CrimsonAlert
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    },
                )
                status.secondaryDueText?.let { secondary ->
                    Text(
                        text = secondary,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoFontFamily),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (item.active) {
                    LinearProgressIndicator(
                        progress = { status.progressFraction.coerceIn(0.03f, 1f) },
                        color = urgencyColor,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp)),
                    )
                }
            }

            // Bottom meta + 1-tap Log Done CTA
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    val metaParts = buildList {
                        item.estimatedCostCents?.takeIf { it > 0L }?.let {
                            add("Est. ${formatCurrency(it)}")
                        }
                        item.vendor?.takeIf { it.isNotBlank() }?.let { add(it) }
                        if (item.tracksMileage && status.liveOdometerMiles > 0L) {
                            add("Now ${formatNumber(status.liveOdometerMiles)} mi")
                        }
                    }
                    Text(
                        text = metaParts.joinToString(" · ").ifBlank { "Tap card to edit schedule" },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(10.dp))
                FilledTonalButton(
                    onClick = onLogDoneClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = if (status.urgency == MaintenanceUrgency.OVERDUE) {
                            CrimsonAlert.copy(alpha = 0.14f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (status.urgency == MaintenanceUrgency.OVERDUE) {
                            CrimsonAlert
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("log_done_maintenance_${item.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Build,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_log_done),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CompleteMaintenanceDialog(
    status: MaintenanceStatusItem,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onConfirm: (
        serviceDateMillis: Long,
        serviceOdometer: Long?,
        costCents: Long,
        vendor: String?,
        notes: String?,
        logToExpenses: Boolean,
    ) -> Unit,
) {
    val item = status.item
    var serviceDateMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var odometerText by remember {
        mutableStateOf(
            status.liveOdometerMiles.takeIf { it > 0L }?.toString()
                ?: item.nextDueOdometer?.toString().orEmpty()
        )
    }
    var costText by remember {
        mutableStateOf(item.estimatedCostCents?.takeIf { it > 0L }?.let { formatDollarsInput(it) }.orEmpty())
    }
    var vendorText by remember { mutableStateOf(item.vendor.orEmpty()) }
    var notesText by remember { mutableStateOf("") }
    var logToExpenses by remember { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }

    val parsedOdo = odometerText.toLongOrNull()
    val nextOdoPreview = if (item.tracksMileage && parsedOdo != null && item.intervalMiles != null) {
        parsedOdo + item.intervalMiles
    } else {
        null
    }
    val nextDatePreview = if (item.tracksDate && item.intervalMonths != null) {
        addMonthsToMillis(serviceDateMillis, item.intervalMonths)
    } else {
        null
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Complete & Reschedule",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = "${item.title} · ${item.truckName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Service Date Picker Field
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { showDatePicker = true }
                        .testTag("complete_service_date_button"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CalendarMonth,
                                contentDescription = "Select service date",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text("Service Date", style = MaterialTheme.typography.bodyMedium)
                        }
                        Text(
                            text = formatDateShort(serviceDateMillis),
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = MonoFontFamily,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                    }
                }

                if (item.tracksMileage) {
                    OutlinedTextField(
                        value = odometerText,
                        onValueChange = { odometerText = it.filter { ch -> ch.isDigit() }.take(7) },
                        label = { Text("Odometer at Service (mi)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complete_service_odo_input"),
                    )
                }

                OutlinedTextField(
                    value = costText,
                    onValueChange = { input ->
                        val f = input.filter { it.isDigit() || it == '.' }
                        if (f.count { it == '.' } <= 1) costText = f
                    },
                    label = { Text("Actual Cost ($)") },
                    prefix = { Text("$") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complete_service_cost_input"),
                )

                OutlinedTextField(
                    value = vendorText,
                    onValueChange = { if (it.length <= 80) vendorText = it },
                    label = { Text("Shop / Vendor") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = notesText,
                    onValueChange = { if (it.length <= 400) notesText = it },
                    label = { Text("Service Notes (optional)") },
                    maxLines = 2,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                // Auto-log to expenses switch
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Log as Tax-Deductible Expense",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                        )
                        Text(
                            text = "Posts to ${item.expenseCategoryEnum.label} & updates odometer",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = logToExpenses,
                        onCheckedChange = { logToExpenses = it },
                        modifier = Modifier.testTag("complete_log_expense_switch"),
                    )
                }

                // Live Preview of Next Due
                if (nextOdoPreview != null || nextDatePreview != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DieselEmerald.copy(alpha = 0.12f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Next Due Will Auto-Advance To:",
                                style = MaterialTheme.typography.labelSmall,
                                color = DieselEmeraldDark,
                                fontWeight = FontWeight.Bold,
                            )
                            val previewParts = buildList {
                                nextOdoPreview?.let { add("${formatNumber(it)} mi") }
                                nextDatePreview?.let { add(formatDateShort(it)) }
                            }
                            Text(
                                text = previewParts.joinToString(" or "),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = MonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val costCents = parseDollarsToCents(costText) ?: 0L
                    onConfirm(
                        serviceDateMillis,
                        parsedOdo,
                        costCents,
                        vendorText.trim().takeIf { it.isNotEmpty() },
                        notesText.trim().takeIf { it.isNotEmpty() },
                        logToExpenses && costCents > 0L,
                    )
                },
                enabled = !isSaving,
                modifier = Modifier.testTag("confirm_complete_maintenance_button"),
            ) {
                Text("Mark Completed")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = serviceDateMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            serviceDateMillis = Calendar.getInstance().apply {
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                                set(Calendar.HOUR_OF_DAY, 12)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }.timeInMillis
                        }
                        showDatePicker = false
                    },
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }
}
