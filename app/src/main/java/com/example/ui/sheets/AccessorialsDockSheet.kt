package com.example.ui.sheets

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Hotel
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccessorialDockTab
import com.example.data.CabQuickCaptureHelpers
import com.example.data.DetentionTimerState
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FLEET_GENERAL_TRUCK_ID
import com.example.data.FLEET_GENERAL_TRUCK_NAME
import com.example.data.PaymentMethod
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDollarsInput
import com.example.data.parseDollarsToCents
import com.example.ui.components.TactilePrimaryButton
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.encodeReceiptBitmapToBase64
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.components.rememberReceiptImageBitmap
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.AsphaltSlate
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.MonoFontFamily
import com.example.ui.theme.WarningAmber
import com.example.viewmodel.ReceiptParseState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccessorialsDockSheet(
    initialTab: AccessorialDockTab,
    timerState: DetentionTimerState,
    trucks: List<Truck>,
    initialTruckId: String?,
    defaultDriverSplitPercent: Double,
    isSaving: Boolean,
    receiptParseState: ReceiptParseState,
    onUpdateTimerState: (DetentionTimerState) -> Unit,
    onScanLumperReceiptBitmap: (Bitmap) -> Unit,
    onConsumeParseState: () -> Unit,
    onLogDetentionEarning: (Earning, DetentionTimerState) -> Unit,
    onLogLayoverEarning: (Earning) -> Unit,
    onLogLumperFee: (lumperExpense: Expense, brokerReimbursementEarning: Earning?) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }

    val activeTrucks = remember(trucks) { trucks.filter { !it.archived } }
    val defaultTruck = remember(activeTrucks, initialTruckId, timerState.truckId) {
        activeTrucks.firstOrNull { it.id == (timerState.truckId ?: initialTruckId) }
            ?: activeTrucks.firstOrNull()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .testTag("accessorials_dock_sheet"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Detention, Layover & Lumper",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Track dock wait time and capture reimbursable fees",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("accessorials_close_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close Accessorials Sheet",
                    )
                }
            }

            // 3-Way Tab Switcher
            SingleChoiceSegmentedButtonRow(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("accessorials_tab_bar"),
            ) {
                AccessorialDockTab.entries.forEachIndexed { index, tab ->
                    SegmentedButton(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        shape = SegmentedButtonDefaults.itemShape(
                            index = index,
                            count = AccessorialDockTab.entries.size,
                        ),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("accessorial_tab_${tab.name.lowercase(Locale.US)}"),
                    ) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                        )
                    }
                }
            }

            when (selectedTab) {
                AccessorialDockTab.DETENTION -> DetentionClockTabContent(
                    timerState = timerState,
                    activeTrucks = activeTrucks,
                    defaultTruck = defaultTruck,
                    defaultDriverSplitPercent = defaultDriverSplitPercent,
                    isSaving = isSaving,
                    onUpdateTimerState = onUpdateTimerState,
                    onLogDetentionEarning = onLogDetentionEarning,
                )

                AccessorialDockTab.LAYOVER -> LayoverTabContent(
                    activeTrucks = activeTrucks,
                    defaultTruck = defaultTruck,
                    defaultDriverSplitPercent = defaultDriverSplitPercent,
                    isSaving = isSaving,
                    onLogLayoverEarning = onLogLayoverEarning,
                )

                AccessorialDockTab.LUMPER -> LumperTabContent(
                    activeTrucks = activeTrucks,
                    defaultTruck = defaultTruck,
                    isSaving = isSaving,
                    receiptParseState = receiptParseState,
                    onScanLumperReceiptBitmap = onScanLumperReceiptBitmap,
                    onConsumeParseState = onConsumeParseState,
                    onLogLumperFee = onLogLumperFee,
                )
            }

            Spacer(Modifier.height(6.dp))
        }
    }
}

@Composable
private fun DetentionClockTabContent(
    timerState: DetentionTimerState,
    activeTrucks: List<Truck>,
    defaultTruck: Truck?,
    defaultDriverSplitPercent: Double,
    isSaving: Boolean,
    onUpdateTimerState: (DetentionTimerState) -> Unit,
    onLogDetentionEarning: (Earning, DetentionTimerState) -> Unit,
) {
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(timerState.isRunning) {
        nowMillis = System.currentTimeMillis()
        while (timerState.isRunning) {
            delay(1000L)
            nowMillis = System.currentTimeMillis()
        }
    }

    var facilityText by remember(timerState.facilityName) { mutableStateOf(timerState.facilityName) }
    var brokerText by remember(timerState.brokerName) { mutableStateOf(timerState.brokerName) }
    var loadNumText by remember(timerState.loadNumber) { mutableStateOf(timerState.loadNumber) }
    var selectedTruckId by remember(timerState.truckId, defaultTruck?.id) {
        mutableStateOf(timerState.truckId ?: defaultTruck?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var customAmountText by remember { mutableStateOf("") }
    var keepFullDriverPay by remember { mutableStateOf(true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val elapsedMs = timerState.elapsedMillis(nowMillis)
    val freeRemainingMs = timerState.freeTimeRemainingMillis(nowMillis)
    val billableMs = timerState.billableMillis(nowMillis)
    val isBillableNow = billableMs > 0L
    val autoBillableCents = timerState.billableAmountCents(nowMillis)
    val effectiveAmountCents = parseDollarsToCents(customAmountText)?.takeIf { it > 0L } ?: autoBillableCents

    fun buildCurrentState(): DetentionTimerState = timerState.copy(
        facilityName = facilityText,
        brokerName = brokerText,
        loadNumber = loadNumText,
        truckId = selectedTruckId.takeIf { it != FLEET_GENERAL_TRUCK_ID },
    )

    // Live Stopwatch Hero Card
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AsphaltDeep,
        border = BorderStroke(
            1.dp,
            when {
                isBillableNow -> DieselEmeraldDark.copy(alpha = 0.65f)
                timerState.isRunning -> WarningAmber.copy(alpha = 0.6f)
                else -> Color.White.copy(alpha = 0.12f)
            },
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detention_clock_hero_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = null,
                        tint = if (isBillableNow) DieselEmeraldDark else WarningAmber,
                        modifier = Modifier.size(17.dp),
                    )
                    Text(
                        text = when {
                            isBillableNow -> "BILLABLE DETENTION ACTIVE"
                            timerState.isRunning -> "FREE TIME COUNTING DOWN"
                            elapsedMs > 0L -> "CLOCK PAUSED"
                            else -> "SHIPPER / RECEIVER DOCK CLOCK"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = if (isBillableNow) DieselEmeraldDark else WarningAmber,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (isBillableNow) DieselEmerald.copy(alpha = 0.2f) else Color.White.copy(alpha = 0.08f),
                ) {
                    Text(
                        text = if (isBillableNow) {
                            "+${formatCurrency(autoBillableCents)}"
                        } else {
                            "Free ${CabQuickCaptureHelpers.formatDurationShort(freeRemainingMs)} left"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = MonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = if (isBillableNow) DieselEmeraldDark else Color(0xFFD5DFEA),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            // Large Tabular Stopwatch Readout
            Text(
                text = CabQuickCaptureHelpers.formatDurationHms(elapsedMs),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = 40.sp,
                    lineHeight = 46.sp,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum",
                ),
                color = Color.White,
                modifier = Modifier.testTag("detention_clock_readout"),
            )

            // Transparent math breakdown line
            Text(
                text = if (isBillableNow) {
                    String.format(
                        Locale.US,
                        "Billable %s × $%.0f/hr = %s (after %.0fh free)",
                        CabQuickCaptureHelpers.formatDurationShort(billableMs),
                        timerState.hourlyRateDollars,
                        formatCurrency(autoBillableCents),
                        timerState.freeHours,
                    )
                } else {
                    String.format(
                        Locale.US,
                        "Billing starts at %.0fh · Rate $%.0f/hr",
                        timerState.freeHours,
                        timerState.hourlyRateDollars,
                    )
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontFeatureSettings = "tnum",
                ),
                color = Color(0xFFB4C3D4),
            )

            // Start / Pause / Reset Controls (48dp full-round buttons)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val updated = if (timerState.isRunning) {
                            buildCurrentState().pause(now)
                        } else {
                            buildCurrentState().start(now)
                        }
                        onUpdateTimerState(updated)
                    },
                    shape = RoundedCornerShape(999.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (timerState.isRunning) WarningAmber else MaterialTheme.colorScheme.primary,
                        contentColor = if (timerState.isRunning) Color(0xFF1A1200) else MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .heightIn(min = 48.dp)
                        .testTag("detention_start_pause_button"),
                ) {
                    Icon(
                        imageVector = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = when {
                            timerState.isRunning -> "Pause Clock"
                            elapsedMs > 0L -> "Resume Clock"
                            else -> "Start Dock Clock"
                        },
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (elapsedMs > 0L) {
                    OutlinedButton(
                        onClick = {
                            customAmountText = ""
                            onUpdateTimerState(buildCurrentState().reset(keepSettings = true))
                        },
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        modifier = Modifier
                            .weight(0.8f)
                            .heightIn(min = 48.dp)
                            .testTag("detention_reset_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = "Reset Detention Clock",
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }
        }
    }

    // Free Time & Hourly Rate Quick Presets
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "FREE HOURS",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.7.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CabQuickCaptureHelpers.FREE_HOUR_PRESETS.forEach { hrs ->
                    FilterChip(
                        selected = timerState.freeHours == hrs,
                        onClick = { onUpdateTimerState(buildCurrentState().copy(freeHours = hrs)) },
                        shape = RoundedCornerShape(8.dp),
                        label = { Text("${hrs.toInt()}h") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1.25f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = "RATE / HR",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.7.sp),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CabQuickCaptureHelpers.DETENTION_RATE_PRESETS.forEach { rate ->
                    FilterChip(
                        selected = timerState.hourlyRateDollars == rate,
                        onClick = { onUpdateTimerState(buildCurrentState().copy(hourlyRateDollars = rate)) },
                        shape = RoundedCornerShape(8.dp),
                        label = { Text("$${rate.toInt()}") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }

    OutlinedTextField(
        value = facilityText,
        onValueChange = {
            facilityText = it
            if (timerState.hasActiveSession) onUpdateTimerState(timerState.copy(facilityName = it))
        },
        label = { Text("Shipper / Receiver Facility") },
        placeholder = { Text("Sysco Dallas DC, Walmart #6020…") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detention_facility_input"),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = brokerText,
            onValueChange = {
                brokerText = it
                if (timerState.hasActiveSession) onUpdateTimerState(timerState.copy(brokerName = it))
            },
            label = { Text("Broker") },
            placeholder = { Text("TQL, CH Robinson") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(1.2f)
                .testTag("detention_broker_input"),
        )
        OutlinedTextField(
            value = loadNumText,
            onValueChange = {
                loadNumText = it
                if (timerState.hasActiveSession) onUpdateTimerState(timerState.copy(loadNumber = it))
            },
            label = { Text("Load #") },
            placeholder = { Text("44819") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .weight(0.8f)
                .testTag("detention_load_input"),
        )
    }

    OutlinedTextField(
        value = customAmountText,
        onValueChange = {
            val clean = it.filter { ch -> ch.isDigit() || ch == '.' }
            if (clean.count { ch -> ch == '.' } <= 1) {
                customAmountText = clean
                validationError = null
            }
        },
        label = { Text("Detention Amount Override ($)") },
        placeholder = {
            Text(
                if (autoBillableCents > 0L) {
                    "Auto: ${formatDollarsInput(autoBillableCents)}"
                } else {
                    "Enter approved $ if logging manually"
                }
            )
        },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detention_amount_override_input"),
    )

    if (activeTrucks.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            activeTrucks.forEach { truck ->
                FilterChip(
                    selected = selectedTruckId == truck.id,
                    onClick = {
                        selectedTruckId = truck.id
                        if (timerState.hasActiveSession) {
                            onUpdateTimerState(buildCurrentState().copy(truckId = truck.id))
                        }
                    },
                    shape = RoundedCornerShape(8.dp),
                    label = { Text(truck.name) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }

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
                text = "100% Driver Pass-Through",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (keepFullDriverPay) {
                    "Full detention goes to driver take-home"
                } else {
                    "Uses default ${defaultDriverSplitPercent.toInt()}% driver split"
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = keepFullDriverPay,
            onCheckedChange = { keepFullDriverPay = it },
        )
    }

    if (!validationError.isNullOrBlank()) {
        Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = WarningAmber,
        )
    }

    TactilePrimaryButton(
        text = if (effectiveAmountCents > 0L) {
            "Log Detention (${formatCurrency(effectiveAmountCents)})"
        } else {
            "Log Detention to Earnings"
        },
        onClick = {
            if (effectiveAmountCents <= 0L) {
                validationError = "Wait past free hours or enter an approved detention amount to log"
                return@TactilePrimaryButton
            }
            val chosenTruck = activeTrucks.firstOrNull { it.id == selectedTruckId }
            val facility = facilityText.trim().takeIf { it.isNotEmpty() }
            val title = if (facility != null) "Detention · $facility" else "Shipper Detention"
            val durationNote = if (elapsedMs > 0L) {
                "Dock wait ${CabQuickCaptureHelpers.formatDurationShort(elapsedMs)} · " +
                    "Billable ${CabQuickCaptureHelpers.formatDurationShort(billableMs)} @ $${timerState.hourlyRateDollars.toInt()}/hr"
            } else {
                "Logged via Cab Accessorials"
            }
            val earning = Earning(
                truckId = chosenTruck?.id ?: FLEET_GENERAL_TRUCK_ID,
                truckName = chosenTruck?.name ?: FLEET_GENERAL_TRUCK_NAME,
                category = EarningCategory.DETENTION_LAYOVER.name,
                title = title,
                amountCents = effectiveAmountCents,
                earningDateMillis = System.currentTimeMillis(),
                brokerOrClient = brokerText.trim().takeIf { it.isNotEmpty() },
                loadNumber = loadNumText.trim().takeIf { it.isNotEmpty() },
                driverSharePercent = if (keepFullDriverPay) 100.0 else defaultDriverSplitPercent,
                status = SettlementStatus.PENDING.name,
                notes = durationNote,
            )
            onLogDetentionEarning(earning, buildCurrentState().reset(keepSettings = true))
        },
        isLoading = isSaving,
        loadingText = "Logging Detention…",
        modifier = Modifier
            .fillMaxWidth()
            .testTag("detention_log_earning_button"),
    )
}

@Composable
private fun LayoverTabContent(
    activeTrucks: List<Truck>,
    defaultTruck: Truck?,
    defaultDriverSplitPercent: Double,
    isSaving: Boolean,
    onLogLayoverEarning: (Earning) -> Unit,
) {
    var daysCount by remember { mutableIntStateOf(1) }
    var amountText by remember { mutableStateOf("350.00") }
    var locationText by remember { mutableStateOf("") }
    var brokerText by remember { mutableStateOf("") }
    var loadNumText by remember { mutableStateOf("") }
    var selectedTruckId by remember(defaultTruck?.id) {
        mutableStateOf(defaultTruck?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var markPaid by remember { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Hotel,
                    contentDescription = null,
                    tint = WarningAmber,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = "Quick Layover Presets",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CabQuickCaptureHelpers.LAYOVER_AMOUNT_PRESETS.forEach { presetCents ->
                    val presetStr = formatDollarsInput(presetCents)
                    FilterChip(
                        selected = parseDollarsToCents(amountText) == presetCents,
                        onClick = {
                            amountText = presetStr
                            validationError = null
                        },
                        shape = RoundedCornerShape(8.dp),
                        label = { Text("$${presetCents / 100L}", fontWeight = FontWeight.SemiBold) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "DAYS HELD:",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, letterSpacing = 0.7.sp),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                listOf(1, 2, 3).forEach { day ->
                    FilterChip(
                        selected = daysCount == day,
                        onClick = { daysCount = day },
                        shape = RoundedCornerShape(8.dp),
                        label = { Text("$day ${if (day == 1) "Day" else "Days"}") },
                        modifier = Modifier.heightIn(min = 48.dp),
                    )
                }
            }
        }
    }

    OutlinedTextField(
        value = amountText,
        onValueChange = {
            val clean = it.filter { ch -> ch.isDigit() || ch == '.' }
            if (clean.count { ch -> ch == '.' } <= 1) {
                amountText = clean
                validationError = null
            }
        },
        label = { Text("Layover Pay ($)") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("layover_amount_input"),
    )

    OutlinedTextField(
        value = locationText,
        onValueChange = { locationText = it },
        label = { Text("City / Facility") },
        placeholder = { Text("Atlanta, GA · Receiver rescheduled") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth(),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = brokerText,
            onValueChange = { brokerText = it },
            label = { Text("Broker") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1.2f),
        )
        OutlinedTextField(
            value = loadNumText,
            onValueChange = { loadNumText = it },
            label = { Text("Load #") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(0.8f),
        )
    }

    if (activeTrucks.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            activeTrucks.forEach { truck ->
                FilterChip(
                    selected = selectedTruckId == truck.id,
                    onClick = { selectedTruckId = truck.id },
                    shape = RoundedCornerShape(8.dp),
                    label = { Text(truck.name) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = if (markPaid) "Already Paid on Settlement" else "Track as Pending Broker A/R",
            style = MaterialTheme.typography.labelLarge,
        )
        Switch(
            checked = markPaid,
            onCheckedChange = { markPaid = it },
        )
    }

    if (!validationError.isNullOrBlank()) {
        Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = WarningAmber,
        )
    }

    TactilePrimaryButton(
        text = "Log Layover to Earnings",
        onClick = {
            val cents = parseDollarsToCents(amountText)
            if (cents == null || cents <= 0L) {
                validationError = "Enter a layover amount above $0.00"
                return@TactilePrimaryButton
            }
            val chosenTruck = activeTrucks.firstOrNull { it.id == selectedTruckId }
            val place = locationText.trim().takeIf { it.isNotEmpty() }
            val earning = Earning(
                truckId = chosenTruck?.id ?: FLEET_GENERAL_TRUCK_ID,
                truckName = chosenTruck?.name ?: FLEET_GENERAL_TRUCK_NAME,
                category = EarningCategory.DETENTION_LAYOVER.name,
                title = if (place != null) "Layover ($daysCount d) · $place" else "Layover ($daysCount ${if (daysCount == 1) "Day" else "Days"})",
                amountCents = cents,
                earningDateMillis = System.currentTimeMillis(),
                brokerOrClient = brokerText.trim().takeIf { it.isNotEmpty() },
                loadNumber = loadNumText.trim().takeIf { it.isNotEmpty() },
                driverSharePercent = defaultDriverSplitPercent,
                status = if (markPaid) SettlementStatus.PAID.name else SettlementStatus.PENDING.name,
                notes = "$daysCount-day layover logged via Cab Accessorials",
            )
            onLogLayoverEarning(earning)
        },
        isLoading = isSaving,
        loadingText = "Logging Layover…",
        modifier = Modifier
            .fillMaxWidth()
            .testTag("layover_log_button"),
    )
}

@Composable
private fun LumperTabContent(
    activeTrucks: List<Truck>,
    defaultTruck: Truck?,
    isSaving: Boolean,
    receiptParseState: ReceiptParseState,
    onScanLumperReceiptBitmap: (Bitmap) -> Unit,
    onConsumeParseState: () -> Unit,
    onLogLumperFee: (lumperExpense: Expense, brokerReimbursementEarning: Earning?) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var amountText by remember { mutableStateOf("") }
    var facilityText by remember { mutableStateOf("") }
    var receiptNumberText by remember { mutableStateOf("") }
    var brokerText by remember { mutableStateOf("") }
    var loadNumText by remember { mutableStateOf("") }
    var selectedTruckId by remember(defaultTruck?.id) {
        mutableStateOf(defaultTruck?.id ?: FLEET_GENERAL_TRUCK_ID)
    }
    var billBrokerForReimbursement by remember { mutableStateOf(true) }
    var receiptPhotoBase64 by remember { mutableStateOf<String?>(null) }
    var ocrNotice by remember { mutableStateOf<String?>(null) }
    var captureError by remember { mutableStateOf<String?>(null) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val launchCamera = rememberCameraReceiptCapture(
        onCaptured = { bitmap, base64 ->
            receiptPhotoBase64 = base64
            captureError = null
            ocrNotice = null
            onScanLumperReceiptBitmap(bitmap)
        },
        onError = { captureError = it },
    )

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    val bmp = decodeReceiptUriToBitmap(context, uri)
                    val b64 = bmp?.let { encodeReceiptBitmapToBase64(it) }
                    if (bmp != null && b64 != null) bmp to b64 else null
                }
                if (decoded != null) {
                    receiptPhotoBase64 = decoded.second
                    captureError = null
                    ocrNotice = null
                    onScanLumperReceiptBitmap(decoded.first)
                } else {
                    captureError = "Could not load selected lumper receipt."
                }
            }
        }
    }

    LaunchedEffect(receiptParseState) {
        if (receiptParseState is ReceiptParseState.Success) {
            val draft = receiptParseState.draft
            draft.amountCents?.takeIf { it > 0L }?.let { amountText = formatDollarsInput(it) }
            draft.vendor?.takeIf { it.isNotBlank() }?.let { facilityText = it }
            ocrNotice = "Lumper receipt scanned & attached for reimbursement"
            validationError = null
            onConsumeParseState()
        }
    }

    val receiptBitmap = rememberReceiptImageBitmap(receiptPhotoBase64)

    // Lumper Receipt OCR Capture Card
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = AsphaltDeep,
        border = BorderStroke(
            1.dp,
            if (receiptBitmap != null) DieselEmeraldDark.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.12f),
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.ReceiptLong,
                    contentDescription = null,
                    tint = DieselEmeraldDark,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Lumper Receipt Photo (Required by Most Brokers)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Button(
                    onClick = launchCamera,
                    enabled = receiptParseState !is ReceiptParseState.Parsing,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .weight(1.3f)
                        .heightIn(min = 48.dp)
                        .testTag("lumper_snap_receipt_button"),
                ) {
                    if (receiptParseState is ReceiptParseState.Parsing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("Scanning…")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (receiptBitmap == null) "Snap Lumper" else "Retake")
                    }
                }
                OutlinedButton(
                    onClick = {
                        try {
                            galleryPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } catch (_: Exception) {
                            captureError = "Photo picker unavailable."
                        }
                    },
                    enabled = receiptParseState !is ReceiptParseState.Parsing,
                    shape = RoundedCornerShape(999.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text("Gallery")
                }
            }
            if (receiptBitmap != null || ocrNotice != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(AsphaltSlate)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    if (receiptBitmap != null) {
                        Image(
                            bitmap = receiptBitmap,
                            contentDescription = "Lumper receipt preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(8.dp)),
                        )
                    }
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = DieselEmeraldDark,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = ocrNotice ?: "Receipt photo attached",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                    )
                }
            }
            val err = captureError ?: (receiptParseState as? ReceiptParseState.Error)?.message
            if (!err.isNullOrBlank()) {
                Text(text = err, style = MaterialTheme.typography.labelSmall, color = WarningAmber)
            }
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = amountText,
            onValueChange = {
                val clean = it.filter { ch -> ch.isDigit() || ch == '.' }
                if (clean.count { ch -> ch == '.' } <= 1) {
                    amountText = clean
                    validationError = null
                }
            },
            label = { Text("Lumper Fee ($)") },
            placeholder = { Text("285.00") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier
                .weight(1f)
                .testTag("lumper_amount_input"),
        )
        OutlinedTextField(
            value = receiptNumberText,
            onValueChange = { receiptNumberText = it },
            label = { Text("Comcheck / Receipt #") },
            placeholder = { Text("Optional") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1f),
        )
    }

    OutlinedTextField(
        value = facilityText,
        onValueChange = { facilityText = it },
        label = { Text("Receiver / Lumper Service") },
        placeholder = { Text("Capstone Logistics, Kroger DC…") },
        singleLine = true,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lumper_facility_input"),
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        OutlinedTextField(
            value = brokerText,
            onValueChange = { brokerText = it },
            label = { Text("Broker to Bill") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(1.2f),
        )
        OutlinedTextField(
            value = loadNumText,
            onValueChange = { loadNumText = it },
            label = { Text("Load #") },
            singleLine = true,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.weight(0.8f),
        )
    }

    if (activeTrucks.size > 1) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            activeTrucks.forEach { truck ->
                FilterChip(
                    selected = selectedTruckId == truck.id,
                    onClick = { selectedTruckId = truck.id },
                    shape = RoundedCornerShape(8.dp),
                    label = { Text(truck.name) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Bill Broker for Reimbursement",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = "Logs expense AND adds pending broker A/R reimbursement (100%)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = billBrokerForReimbursement,
            onCheckedChange = { billBrokerForReimbursement = it },
            modifier = Modifier.testTag("lumper_reimbursement_switch"),
        )
    }

    if (!validationError.isNullOrBlank()) {
        Text(
            text = validationError.orEmpty(),
            style = MaterialTheme.typography.labelMedium,
            color = WarningAmber,
        )
    }

    TactilePrimaryButton(
        text = if (billBrokerForReimbursement) {
            "Log Lumper + Bill Broker"
        } else {
            "Save Lumper Expense"
        },
        onClick = {
            val cents = parseDollarsToCents(amountText)
            if (cents == null || cents <= 0L) {
                validationError = "Enter a lumper fee amount above $0.00"
                return@TactilePrimaryButton
            }
            val chosenTruck = activeTrucks.firstOrNull { it.id == selectedTruckId }
            val facility = facilityText.trim().takeIf { it.isNotEmpty() }
            val receiptNum = receiptNumberText.trim().takeIf { it.isNotEmpty() }
            val now = System.currentTimeMillis()
            val noteParts = buildList {
                receiptNum?.let { add("Receipt/Comcheck #$it") }
                loadNumText.trim().takeIf { it.isNotEmpty() }?.let { add("Load #$it") }
                if (billBrokerForReimbursement) add("Pending broker reimbursement")
            }.joinToString(" · ").takeIf { it.isNotEmpty() }

            val lumperExpense = Expense(
                truckId = chosenTruck?.id ?: FLEET_GENERAL_TRUCK_ID,
                truckName = chosenTruck?.name ?: FLEET_GENERAL_TRUCK_NAME,
                category = ExpenseCategory.PARKING_LUMPER.name,
                title = if (facility != null) "Lumper · $facility" else "Lumper Unloading Fee",
                amountCents = cents,
                expenseDateMillis = now,
                vendor = facility,
                notes = noteParts,
                paymentMethod = PaymentMethod.FUEL_CARD.name,
                recurring = false,
                taxDeductible = true,
                hasReceipt = !receiptPhotoBase64.isNullOrBlank(),
                receiptPhotoBase64 = receiptPhotoBase64,
            )

            val reimbursementEarning = if (billBrokerForReimbursement) {
                Earning(
                    truckId = chosenTruck?.id ?: FLEET_GENERAL_TRUCK_ID,
                    truckName = chosenTruck?.name ?: FLEET_GENERAL_TRUCK_NAME,
                    category = EarningCategory.ACCESSORIAL_BONUS.name,
                    title = if (facility != null) "Lumper Reimb. · $facility" else "Lumper Reimbursement",
                    amountCents = cents,
                    earningDateMillis = now,
                    brokerOrClient = brokerText.trim().takeIf { it.isNotEmpty() },
                    loadNumber = loadNumText.trim().takeIf { it.isNotEmpty() },
                    driverSharePercent = 100.0,
                    status = SettlementStatus.PENDING.name,
                    notes = noteParts ?: "Reimbursable lumper fee",
                )
            } else {
                null
            }

            onLogLumperFee(lumperExpense, reimbursementEarning)
        },
        enabled = receiptParseState !is ReceiptParseState.Parsing,
        isLoading = isSaving,
        loadingText = "Saving Lumper…",
        modifier = Modifier
            .fillMaxWidth()
            .testTag("lumper_save_button"),
    )
}
