package com.example.ui

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.compose.material.icons.outlined.BusinessCenter
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import com.example.R
import com.example.ai.AiChatRole
import com.example.ai.AiHubTab
import com.example.ai.ParsedEarningDraft
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOutUser
import com.example.data.AccessorialDockTab
import com.example.data.ActiveTripEngine
import com.example.data.ActiveTripState
import com.example.data.AppSettingsPreferences
import com.example.data.CarrierInvoiceProfile
import com.example.data.ComplianceDoc
import com.example.data.CompliancePacketExporter
import com.example.data.DEMO_DISPLAY_NAME
import com.example.data.DEMO_USER_ID
import com.example.data.DemoFleetRepository
import com.example.data.DetentionTimerState
import com.example.data.DriverSettlementExporter
import com.example.data.DvirPdfExporter
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FleetRepository
import com.example.data.FreightInvoiceExporter
import com.example.data.MaintenanceItem
import com.example.data.QuickFuelDefaults
import com.example.data.RecurringBill
import com.example.data.RoadBriefExporter
import com.example.data.RoadModeConfig
import com.example.data.RoadQuickAction
import com.example.data.ThemeAppearanceConfig
import com.example.data.ThemeMode
import com.example.data.ThemePreferenceStore
import com.example.data.Truck
import com.example.data.TruckingCostProfile
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.ui.ai.FleetAiAdvisorSheet
import com.example.ui.bills.BillsScreen
import com.example.ui.brokers.BrokersLanesScreen
import com.example.ui.calculator.CalculatorHubMode
import com.example.ui.calculator.TruckingCalculatorsHubScreen
import com.example.ui.components.ReceiptPhotoViewerDialog
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.encodeReceiptBitmapToBase64
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.components.rememberReceiptImageBitmap
import com.example.ui.dashboard.OverviewScreen
import com.example.ui.dvir.DvirInspectionScreen
import com.example.ui.earnings.EarningsScreen
import com.example.ui.expenses.ExpensesLedgerScreen
import com.example.ui.fleet.FleetScreen
import com.example.ui.fuel.FuelCalculatorScreen
import com.example.ui.ifta.IftaCalculatorScreen
import com.example.ui.maintenance.MaintenanceScreen
import com.example.ui.profile.DriverProfileScreen
import com.example.ui.quote.LoadQuoteScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.reserves.ReservesScreen
import com.example.ui.search.GlobalSearchDialog
import com.example.ui.settings.SettingsScreen
import com.example.ui.sheets.AccessorialsDockSheet
import com.example.ui.sheets.ActiveTripSheet
import com.example.ui.sheets.ActiveTripSheetTab
import com.example.ui.sheets.BillFormSheet
import com.example.ui.sheets.ComplianceDocFormSheet
import com.example.ui.sheets.EarningFormSheet
import com.example.ui.sheets.ExpenseFormSheet
import com.example.ui.sheets.ExpressFuelStopSheet
import com.example.ui.sheets.MaintenanceFormSheet
import com.example.ui.sheets.ReserveGoalsSheet
import com.example.ui.sheets.RoadModeCustomizerSheet
import com.example.ui.sheets.TruckFormSheet
import com.example.ui.settlements.DriverSettlementScreen
import com.example.ui.tools.ToolsHubScreen
import com.example.ui.vault.CabCardVaultScreen
import com.example.viewmodel.EarningParseState
import com.example.viewmodel.FleetAiViewModel
import com.example.viewmodel.FleetViewModel
import com.example.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class MainTab(
    val route: String,
    val labelRes: Int,
    val shortLabelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val isPrimaryBottomNav: Boolean = false,
) {
    OVERVIEW("overview", R.string.nav_overview, R.string.nav_short_overview, Icons.Rounded.Dashboard, Icons.Outlined.Dashboard, isPrimaryBottomNav = true),
    EXPENSES("expenses", R.string.nav_expenses, R.string.nav_short_expenses, Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong, isPrimaryBottomNav = true),
    EARNINGS("earnings", R.string.nav_earnings, R.string.nav_short_earnings, Icons.Rounded.TrendingUp, Icons.Outlined.TrendingUp, isPrimaryBottomNav = true),
    LOAD_QUOTE("load_quote", R.string.nav_cost_calculator, R.string.nav_short_calc, Icons.Rounded.Calculate, Icons.Outlined.Calculate, isPrimaryBottomNav = true),
    TOOLS_HUB("tools_hub", R.string.nav_tools_hub, R.string.nav_short_tools, Icons.Rounded.GridView, Icons.Outlined.GridView, isPrimaryBottomNav = true),
    DRIVER_SETTLEMENTS("driver_settlements", R.string.nav_driver_settlements, R.string.nav_driver_settlements, Icons.Rounded.Payments, Icons.Outlined.Payments),
    BROKERS("brokers", R.string.nav_brokers_lanes, R.string.nav_brokers_lanes, Icons.Rounded.BusinessCenter, Icons.Outlined.BusinessCenter),
    RESERVES("reserves", R.string.nav_reserves, R.string.nav_reserves, Icons.Rounded.Savings, Icons.Outlined.Savings),
    MAINTENANCE("maintenance", R.string.nav_maintenance, R.string.nav_maintenance, Icons.Rounded.VerifiedUser, Icons.Outlined.VerifiedUser),
    DVIR_INSPECTION("dvir", R.string.nav_dvir_inspection, R.string.nav_short_dvir, Icons.Rounded.FactCheck, Icons.Outlined.FactCheck),
    VAULT("vault", R.string.nav_cab_card_vault, R.string.nav_cab_card_vault, Icons.Rounded.FolderShared, Icons.Outlined.FolderShared),
    BILLS("bills", R.string.nav_bills, R.string.nav_bills, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    FLEET("fleet", R.string.nav_fleet, R.string.nav_fleet, Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
    FUEL_CALC("fuel_calc", R.string.nav_fuel_calc, R.string.nav_fuel_calc, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    IFTA_CALCULATOR("ifta_calc", R.string.nav_ifta_calculator, R.string.nav_short_ifta, Icons.Rounded.Map, Icons.Outlined.Map),
    REPORTS("reports", R.string.nav_reports, R.string.nav_reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment),
    DRIVER_PROFILE("driver_profile", R.string.nav_driver_profile, R.string.nav_driver_profile, Icons.Rounded.Person, Icons.Outlined.Person),
    SETTINGS("settings", R.string.nav_settings, R.string.nav_settings, Icons.Rounded.Settings, Icons.Outlined.Settings),
}

private val PRIMARY_BOTTOM_TABS = MainTab.entries.filter { it.isPrimaryBottomNav }
private val SECONDARY_MENU_TABS = MainTab.entries.filter {
    !it.isPrimaryBottomNav && it != MainTab.DRIVER_PROFILE && it != MainTab.SETTINGS
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    currentUser: FirebaseUser?,
    isDemoMode: Boolean = false,
    onSignedOut: () -> Unit,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    themeAppearance: ThemeAppearanceConfig = ThemeAppearanceConfig(themeMode = themeMode),
    isDarkTheme: Boolean = false,
    isUsingSystemTheme: Boolean = true,
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onToggleDarkTheme: (Boolean) -> Unit = {},
    onUpdateThemeAppearance: (ThemeAppearanceConfig) -> Unit = {},
    onResetThemeAppearance: () -> Unit = {},
) {
    val currentUserId = if (isDemoMode || currentUser == null) DEMO_USER_ID else currentUser.uid
    val viewModel: FleetViewModel = viewModel(
        key = if (isDemoMode) "demo_$currentUserId" else currentUserId,
        factory = viewModelFactory {
            initializer {
                if (isDemoMode || currentUser == null) {
                    FleetViewModel(DemoFleetRepository(), currentUserId)
                } else {
                    val app = checkNotNull(this[APPLICATION_KEY]) {
                        "APPLICATION_KEY missing from CreationExtras"
                    }
                    val databaseId = app.getString(R.string.firestore_database_id)
                    val db = FirebaseFirestore.getInstance(databaseId)
                    runCatching {
                        db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                            .setLocalCacheSettings(
                                PersistentCacheSettings.newBuilder()
                                    .setSizeBytes(FirebaseFirestoreSettings.CACHE_SIZE_UNLIMITED)
                                    .build()
                            )
                            .build()
                    }
                    FleetViewModel(FleetRepository(db), currentUserId)
                }
            }
        }
    )

    val aiViewModel: FleetAiViewModel = viewModel(
        key = "ai_$currentUserId",
        factory = viewModelFactory {
            initializer { FleetAiViewModel() }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val receiptCache by viewModel.receiptCache.collectAsStateWithLifecycle()
    val loadingReceiptIds by viewModel.loadingReceiptIds.collectAsStateWithLifecycle()
    val docPhotoCache by viewModel.docPhotoCache.collectAsStateWithLifecycle()
    val loadingDocPhotoIds by viewModel.loadingDocPhotoIds.collectAsStateWithLifecycle()
    val receiptParseState by aiViewModel.receiptParseState.collectAsStateWithLifecycle()
    val earningParseState by aiViewModel.earningParseState.collectAsStateWithLifecycle()
    val earningPrefillDraft by aiViewModel.earningPrefillDraft.collectAsStateWithLifecycle()
    val advisorState by aiViewModel.advisorState.collectAsStateWithLifecycle()
    val documentState by aiViewModel.documentState.collectAsStateWithLifecycle()
    val smartSearchState by aiViewModel.smartSearchState.collectAsStateWithLifecycle()
    val settlementCoachState by aiViewModel.settlementCoachState.collectAsStateWithLifecycle()
    val roadAuditState by aiViewModel.roadAuditState.collectAsStateWithLifecycle()
    val dvirTipsState by aiViewModel.dvirTipsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val isDeviceOnline = rememberIsDeviceOnline(context)
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefStore = remember(context) { ThemePreferenceStore(context) }
    val isOverviewRoadView by prefStore.overviewRoadViewFlow.collectAsStateWithLifecycle(initialValue = false)
    val roadModeConfig by prefStore.roadModeConfigFlow.collectAsStateWithLifecycle(initialValue = RoadModeConfig())
    val carrierInvoiceProfile by prefStore.carrierInvoiceProfileFlow.collectAsStateWithLifecycle(
        initialValue = CarrierInvoiceProfile(),
    )
    val truckingCostProfile by prefStore.truckingCostProfileFlow.collectAsStateWithLifecycle(
        initialValue = TruckingCostProfile(),
    )
    val appSettings by prefStore.appSettingsFlow.collectAsStateWithLifecycle(
        initialValue = AppSettingsPreferences(),
    )
    val savedIftaEntries by prefStore.iftaWorksheetEntriesFlow.collectAsStateWithLifecycle(
        initialValue = emptyList(),
    )
    val detentionTimerState by prefStore.detentionTimerStateFlow.collectAsStateWithLifecycle(
        initialValue = DetentionTimerState(),
    )
    val quickFuelDefaults by prefStore.quickFuelDefaultsFlow.collectAsStateWithLifecycle(
        initialValue = QuickFuelDefaults(),
    )
    val activeTripState by prefStore.activeTripStateFlow.collectAsStateWithLifecycle(
        initialValue = ActiveTripState(),
    )
    val loadedDriverProfile = (uiState as? UiState.Success)?.data?.driverProfile
    val headerAvatarBitmap = rememberReceiptImageBitmap(loadedDriverProfile?.photoBase64)
    val headerDriverName = loadedDriverProfile?.fullName?.takeIf { it.isNotBlank() }
        ?: currentUser?.displayName?.takeIf { it.isNotBlank() }
        ?: if (isDemoMode) DEMO_DISPLAY_NAME else "RigLedger Driver"

    LaunchedEffect(carrierInvoiceProfile.clampedPaymentTermsDays) {
        viewModel.updateInvoicePaymentTermsDays(carrierInvoiceProfile.clampedPaymentTermsDays)
    }

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.OVERVIEW) }
    var calculatorMode by rememberSaveable { mutableStateOf(CalculatorHubMode.COST_CPM) }
    var showNavDropdown by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var isDemoSigningIn by remember { mutableStateOf(false) }
    var showAiAdvisorSheet by remember { mutableStateOf(false) }
    var showRoadModeCustomizerSheet by remember { mutableStateOf(false) }
    var isExportingRoadBriefPdf by remember { mutableStateOf(false) }
    var isExportingDvirPdf by remember { mutableStateOf(false) }
    var aiHubInitialTab by remember { mutableStateOf(AiHubTab.CHAT) }
    var aiHubInitialRole by remember { mutableStateOf<AiChatRole?>(null) }

    // Modal sheet states
    var showExpressFuelSheet by remember { mutableStateOf(false) }
    var expressFuelInitialReceiptBase64 by remember { mutableStateOf<String?>(null) }
    var expressFuelInitialCaptureError by remember { mutableStateOf<String?>(null) }
    var expressFuelOverrideTruckId by remember { mutableStateOf<String?>(null) }
    var expressFuelOverrideStateCode by remember { mutableStateOf<String?>(null) }
    var showAccessorialsSheet by remember { mutableStateOf(false) }
    var accessorialsInitialTab by remember { mutableStateOf(AccessorialDockTab.DETENTION) }
    var showActiveTripSheet by remember { mutableStateOf(false) }
    var activeTripInitialTab by remember { mutableStateOf(ActiveTripSheetTab.IFTA_STATES) }
    var activeTripPrefillDraft by remember { mutableStateOf<ParsedEarningDraft?>(null) }

    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var presetExpenseCategory by remember { mutableStateOf(ExpenseCategory.FUEL) }
    var presetExpenseTruckId by remember { mutableStateOf<String?>(null) }

    var showEarningSheet by remember { mutableStateOf(false) }
    var editingEarning by remember { mutableStateOf<Earning?>(null) }
    var presetEarningCategory by remember { mutableStateOf(EarningCategory.FREIGHT_LOAD) }
    var presetEarningTruckId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(earningParseState, showEarningSheet, showActiveTripSheet, appSettings.autoOpenScanSheet) {
        val parsed = earningParseState as? EarningParseState.Success ?: return@LaunchedEffect
        if (!showEarningSheet && !showActiveTripSheet && appSettings.autoOpenScanSheet) {
            editingEarning = null
            presetEarningCategory = parsed.draft.category
            presetEarningTruckId = (uiState as? UiState.Success)?.data?.selectedTruckId
            showEarningSheet = true
        }
    }

    var showTruckSheet by remember { mutableStateOf(false) }
    var editingTruck by remember { mutableStateOf<Truck?>(null) }

    var showBillSheet by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<RecurringBill?>(null) }

    var showMaintenanceSheet by remember { mutableStateOf(false) }
    var editingMaintenance by remember { mutableStateOf<MaintenanceItem?>(null) }

    var showReserveGoalsSheet by remember { mutableStateOf(false) }

    var showComplianceDocSheet by remember { mutableStateOf(false) }
    var editingComplianceDoc by remember { mutableStateOf<ComplianceDoc?>(null) }

    // Direct camera receipt capture & full-screen viewer for specific expense entries
    var cameraTargetExpense by remember { mutableStateOf<Expense?>(null) }
    var viewingReceiptExpenseId by remember { mutableStateOf<String?>(null) }

    // Direct camera / gallery photo capture & full-screen viewer for DOT Cab-Card Vault docs
    var cameraTargetComplianceDoc by remember { mutableStateOf<ComplianceDoc?>(null) }
    var galleryTargetComplianceDoc by remember { mutableStateOf<ComplianceDoc?>(null) }
    var viewingComplianceDocId by remember { mutableStateOf<String?>(null) }
    var isExportingCompliancePdf by remember { mutableStateOf(false) }
    var isExportingSettlementPdf by remember { mutableStateOf(false) }

    val launchReceiptCameraForExpense = rememberCameraReceiptCapture(
        onCaptured = { _, base64 ->
            val target = cameraTargetExpense
            cameraTargetExpense = null
            if (target != null) {
                viewModel.attachExpenseReceipt(
                    expenseId = target.id,
                    expenseTitle = target.title,
                    receiptPhotoBase64 = base64,
                )
            }
        },
        onError = { errMsg ->
            cameraTargetExpense = null
            viewModel.showMessage(errMsg)
        },
    )

    val startCameraCaptureForExpense: (Expense) -> Unit = { expense ->
        cameraTargetExpense = expense
        launchReceiptCameraForExpense()
    }

    // 1-Tap Fuel Stop OCR camera launcher: immediately snaps receipt -> opens sheet & parses
    // gallons, $/gal, and state IFTA fuel tax automatically (gracefully falls back to sheet on error).
    val launchOneTapFuelCamera = rememberCameraReceiptCapture(
        onCaptured = { bitmap, base64 ->
            expressFuelInitialReceiptBase64 = base64
            expressFuelInitialCaptureError = null
            showExpressFuelSheet = true
            aiViewModel.parseFuelStopReceipt(bitmap)
        },
        onError = { errMsg ->
            expressFuelInitialReceiptBase64 = null
            expressFuelInitialCaptureError = errMsg
            showExpressFuelSheet = true
        },
        onCancelled = {
            expressFuelInitialReceiptBase64 = null
            expressFuelInitialCaptureError = null
            showExpressFuelSheet = true
        },
    )

    val launchCameraForComplianceDoc = rememberCameraReceiptCapture(
        onCaptured = { _, base64 ->
            val target = cameraTargetComplianceDoc
            cameraTargetComplianceDoc = null
            if (target != null) {
                viewModel.attachComplianceDocPhoto(
                    docId = target.id,
                    docTitle = target.title,
                    photoBase64 = base64,
                )
            }
        },
        onError = { errMsg ->
            cameraTargetComplianceDoc = null
            viewModel.showMessage(errMsg)
        },
    )

    val startCameraCaptureForComplianceDoc: (ComplianceDoc) -> Unit = { doc ->
        cameraTargetComplianceDoc = doc
        launchCameraForComplianceDoc()
    }

    val launchGalleryForComplianceDoc = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        val target = galleryTargetComplianceDoc
        galleryTargetComplianceDoc = null
        if (uri != null && target != null) {
            scope.launch {
                val base64 = withContext(Dispatchers.IO) {
                    val bmp = decodeReceiptUriToBitmap(context, uri)
                    if (bmp != null) encodeReceiptBitmapToBase64(bmp) else null
                }
                if (base64 != null) {
                    viewModel.attachComplianceDocPhoto(
                        docId = target.id,
                        docTitle = target.title,
                        photoBase64 = base64,
                    )
                } else {
                    viewModel.showMessage("Could not read selected image")
                }
            }
        }
    }

    val startGalleryPickerForComplianceDoc: (ComplianceDoc) -> Unit = { doc ->
        galleryTargetComplianceDoc = doc
        try {
            launchGalleryForComplianceDoc.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        } catch (_: Exception) {
            galleryTargetComplianceDoc = null
            viewModel.showMessage("No photo picker available on this device.")
        }
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearSnackbar()
        }
    }

    // Return to Overview tab on system back press from secondary tabs
    BackHandler(enabled = selectedTab != MainTab.OVERVIEW) {
        selectedTab = MainTab.OVERVIEW
    }

    val openNewExpense: (ExpenseCategory, String?) -> Unit = { cat, truckId ->
        editingExpense = null
        presetExpenseCategory = cat
        presetExpenseTruckId = truckId
        showExpenseSheet = true
    }

    val openNewEarning: (EarningCategory, String?) -> Unit = { cat, truckId ->
        editingEarning = null
        presetEarningCategory = cat
        presetEarningTruckId = truckId
        showEarningSheet = true
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            ) { snackbarData ->
                SlideUpToastBanner(message = snackbarData.visuals.message)
            }
        },
        topBar = {
            val isSecondaryScreen = !selectedTab.isPrimaryBottomNav
            Column(modifier = Modifier.fillMaxWidth()) {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                navigationIcon = {
                    if (isSecondaryScreen) {
                        IconButton(
                            onClick = { selectedTab = MainTab.OVERVIEW },
                            modifier = Modifier.testTag("top_bar_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Back to Overview",
                            )
                        }
                    }
                },
                title = {
                    if (selectedTab == MainTab.OVERVIEW) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.LocalShipping,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(selectedTab.labelRes),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showGlobalSearch = true },
                        modifier = Modifier.testTag("open_global_search_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = stringResource(R.string.cd_global_search),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    IconButton(
                        onClick = {
                            aiHubInitialTab = AiHubTab.CHAT
                            aiHubInitialRole = null
                            showAiAdvisorSheet = true
                        },
                        modifier = Modifier.testTag("open_ai_advisor_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = "Open RigLedger AI Hub",
                            tint = MaterialTheme.colorScheme.primary,
                        )
                    }

                    // Clean circular avatar account menu button (48dp touch target)
                    Box {
                        IconButton(
                            onClick = { showNavDropdown = true },
                            modifier = Modifier.testTag("account_menu_button"),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer)
                                    .border(
                                        1.5.dp,
                                        if (selectedTab == MainTab.DRIVER_PROFILE || selectedTab == MainTab.SETTINGS) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        CircleShape,
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (headerAvatarBitmap != null) {
                                    Image(
                                        bitmap = headerAvatarBitmap,
                                        contentDescription = stringResource(R.string.cd_driver_avatar),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    val initial = headerDriverName.firstOrNull()?.uppercaseChar()
                                        ?: currentUser?.email?.firstOrNull()?.uppercaseChar()
                                    if (initial != null) {
                                        Text(
                                            text = initial.toString(),
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.AccountCircle,
                                            contentDescription = stringResource(R.string.cd_account_menu),
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                        }

                        DropdownMenu(
                            expanded = showNavDropdown,
                            onDismissRequest = { showNavDropdown = false },
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .widthIn(min = 240.dp)
                                .testTag("top_right_nav_dropdown"),
                        ) {
                            // Profile Header inside Dropdown (taps directly into Driver Profile)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clickable {
                                        selectedTab = MainTab.DRIVER_PROFILE
                                        showNavDropdown = false
                                    }
                                    .padding(horizontal = 16.dp, vertical = 10.dp)
                                    .testTag("nav_menu_profile_header"),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (headerAvatarBitmap != null) {
                                        Image(
                                            bitmap = headerAvatarBitmap,
                                            contentDescription = stringResource(R.string.cd_driver_avatar),
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize(),
                                        )
                                    } else {
                                        Text(
                                            text = headerDriverName.take(1).uppercase(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = headerDriverName,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = if (isDemoMode) {
                                            stringResource(R.string.demo_mode_menu_subtitle)
                                        } else {
                                            currentUser?.email ?: "Edit Driver Profile"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            if (activeTripState.isActive) {
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = "Active Trip · ${activeTripState.routeBadge}",
                                            fontWeight = FontWeight.Bold,
                                            color = com.example.ui.theme.DieselEmeraldDark,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Rounded.Route,
                                            contentDescription = null,
                                            tint = com.example.ui.theme.DieselEmeraldDark,
                                        )
                                    },
                                    onClick = {
                                        showNavDropdown = false
                                        activeTripInitialTab = ActiveTripSheetTab.IFTA_STATES
                                        showActiveTripSheet = true
                                    },
                                    modifier = Modifier.testTag("nav_menu_active_trip"),
                                )
                            }

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.nav_tools_hub),
                                        fontWeight = FontWeight.Medium,
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.GridView,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                },
                                onClick = {
                                    selectedTab = MainTab.TOOLS_HUB
                                    showNavDropdown = false
                                },
                                modifier = Modifier.testTag("nav_menu_tools_hub"),
                            )

                            val activeTruckCountForMenu = (uiState as? UiState.Success)?.data?.trucks?.count { !it.archived } ?: 0
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = "Fleet & Unit P&L",
                                        fontWeight = if (selectedTab == MainTab.FLEET) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedTab == MainTab.FLEET) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.LocalShipping,
                                        contentDescription = null,
                                        tint = if (selectedTab == MainTab.FLEET) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                                trailingIcon = if (activeTruckCountForMenu > 0) {
                                    {
                                        Text(
                                            text = "$activeTruckCountForMenu",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                    }
                                } else {
                                    null
                                },
                                onClick = {
                                    selectedTab = MainTab.FLEET
                                    showNavDropdown = false
                                },
                                modifier = Modifier.testTag("nav_menu_fleet"),
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            // Dedicated Dark / Light Theme Switch Row (stays open for live preview)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 52.dp)
                                    .toggleable(
                                        value = isDarkTheme,
                                        role = Role.Switch,
                                        onValueChange = onToggleDarkTheme,
                                    )
                                    .padding(horizontal = 16.dp, vertical = 6.dp)
                                    .testTag("nav_menu_theme_toggle"),
                            ) {
                                Crossfade(
                                    targetState = isDarkTheme,
                                    label = "theme_toggle_icon",
                                ) { dark ->
                                    Icon(
                                        imageVector = if (dark) {
                                            Icons.Rounded.DarkMode
                                        } else {
                                            Icons.Rounded.LightMode
                                        },
                                        contentDescription = stringResource(R.string.cd_toggle_dark_mode),
                                        tint = if (dark) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = stringResource(R.string.theme_dark_mode_label),
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = when {
                                            isUsingSystemTheme && isDarkTheme ->
                                                stringResource(R.string.theme_status_system_dark)
                                            isUsingSystemTheme && !isDarkTheme ->
                                                stringResource(R.string.theme_status_system_light)
                                            isDarkTheme ->
                                                stringResource(R.string.theme_status_dark)
                                            else ->
                                                stringResource(R.string.theme_status_light)
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Switch(
                                    checked = isDarkTheme,
                                    onCheckedChange = null,
                                    thumbContent = {
                                        Icon(
                                            imageVector = if (isDarkTheme) {
                                                Icons.Rounded.DarkMode
                                            } else {
                                                Icons.Rounded.LightMode
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                        )
                                    },
                                    modifier = Modifier.testTag("theme_mode_switch"),
                                )
                            }

                            // 1-Tap Theme, Colors & Fonts Studio Shortcut
                            DropdownMenuItem(
                                text = {
                                    Column {
                                        Text(
                                            text = stringResource(R.string.nav_menu_theme_studio),
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "${if (themeAppearance.useDynamicColor) "Material You" else themeAppearance.accentPalette.label} · ${themeAppearance.fontPreset.label}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Palette,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                    )
                                },
                                trailingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (themeAppearance.useDynamicColor) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    Color(themeAppearance.accentPalette.swatchHex)
                                                }
                                            )
                                            .border(
                                                width = 1.dp,
                                                color = MaterialTheme.colorScheme.outlineVariant,
                                                shape = CircleShape,
                                            ),
                                    )
                                },
                                onClick = {
                                    selectedTab = MainTab.SETTINGS
                                    showNavDropdown = false
                                },
                                modifier = Modifier.testTag("nav_menu_theme_studio"),
                            )

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            // Driver Profile, App Settings & Sign Out
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.nav_driver_profile),
                                        fontWeight = if (selectedTab == MainTab.DRIVER_PROFILE) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedTab == MainTab.DRIVER_PROFILE) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = if (selectedTab == MainTab.DRIVER_PROFILE) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                                onClick = {
                                    selectedTab = MainTab.DRIVER_PROFILE
                                    showNavDropdown = false
                                },
                                modifier = Modifier.testTag("nav_menu_driver_profile"),
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(R.string.nav_settings),
                                        fontWeight = if (selectedTab == MainTab.SETTINGS) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selectedTab == MainTab.SETTINGS) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = null,
                                        tint = if (selectedTab == MainTab.SETTINGS) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                                onClick = {
                                    selectedTab = MainTab.SETTINGS
                                    showNavDropdown = false
                                },
                                modifier = Modifier.testTag("nav_menu_settings"),
                            )

                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(
                                            if (isDemoMode) R.string.demo_mode_sign_in_or_exit else R.string.sign_out
                                        ),
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (isDemoMode) Icons.Rounded.Login else Icons.Rounded.Logout,
                                        contentDescription = null,
                                        tint = if (isDemoMode) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                    )
                                },
                                onClick = {
                                    showNavDropdown = false
                                    showAccountDialog = true
                                },
                                modifier = Modifier.testTag("nav_menu_profile"),
                            )
                        }
                    }
                },
            )
            if (isDemoMode) {
                DemoModeIndicatorBanner(
                    isSigningIn = isDemoSigningIn,
                    onBannerClick = { showAccountDialog = true },
                    onSignInClick = {
                        if (!isDemoSigningIn) {
                            isDemoSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isDemoSigningIn = false
                                },
                                onAuthError = { msg ->
                                    isDemoSigningIn = false
                                    viewModel.showMessage(msg)
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isDemoSigningIn = false
                                },
                            )
                        }
                    },
                )
            }
            if (!isDemoMode && !isDeviceOnline) {
                OfflineQueueIndicatorBanner()
            }
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp,
                modifier = Modifier.testTag("bottom_navigation_bar"),
            ) {
                PRIMARY_BOTTOM_TABS.forEach { tab ->
                    val isSelected = selectedTab == tab
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                contentDescription = stringResource(tab.labelRes),
                            )
                        },
                        label = {
                            Text(
                                text = stringResource(tab.shortLabelRes),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        modifier = Modifier.testTag("bottom_nav_${tab.route}"),
                    )
                }
            }
        },
        floatingActionButton = {
                    if (selectedTab != MainTab.REPORTS &&
                        selectedTab != MainTab.IFTA_CALCULATOR &&
                        selectedTab != MainTab.LOAD_QUOTE &&
                        selectedTab != MainTab.DRIVER_SETTLEMENTS &&
                        selectedTab != MainTab.DVIR_INSPECTION &&
                        selectedTab != MainTab.TOOLS_HUB &&
                        selectedTab != MainTab.DRIVER_PROFILE &&
                        selectedTab != MainTab.SETTINGS
                    ) {
                        val isEarningsTab = selectedTab == MainTab.EARNINGS || selectedTab == MainTab.BROKERS
                        ExtendedFloatingActionButton(
                            onClick = {
                                when (selectedTab) {
                                    MainTab.EARNINGS, MainTab.BROKERS -> openNewEarning(EarningCategory.FREIGHT_LOAD, null)
                                    MainTab.RESERVES -> {
                                        showReserveGoalsSheet = true
                                    }
                                    MainTab.MAINTENANCE -> {
                                        editingMaintenance = null
                                        showMaintenanceSheet = true
                                    }
                                    MainTab.VAULT -> {
                                        editingComplianceDoc = null
                                        showComplianceDocSheet = true
                                    }
                                    MainTab.BILLS -> {
                                        editingBill = null
                                        showBillSheet = true
                                    }
                                    MainTab.FLEET -> {
                                        editingTruck = null
                                        showTruckSheet = true
                                    }
                                    MainTab.FUEL_CALC -> launchOneTapFuelCamera()
                                    else -> openNewExpense(ExpenseCategory.FUEL, null)
                                }
                            },
                            containerColor = if (isEarningsTab) {
                                MaterialTheme.colorScheme.secondary
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (isEarningsTab) {
                                MaterialTheme.colorScheme.onSecondary
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            },
                            icon = {
                                Icon(
                                    imageVector = when (selectedTab) {
                                        MainTab.FUEL_CALC -> Icons.Rounded.LocalGasStation
                                        MainTab.RESERVES -> Icons.Rounded.Tune
                                        else -> Icons.Rounded.Add
                                    },
                                    contentDescription = null,
                                )
                            },
                            text = {
                                Text(
                                    text = when (selectedTab) {
                                        MainTab.EARNINGS, MainTab.BROKERS -> stringResource(R.string.action_log_earning)
                                        MainTab.RESERVES -> stringResource(R.string.action_edit_targets)
                                        MainTab.MAINTENANCE -> stringResource(R.string.action_add_maintenance)
                                        MainTab.VAULT -> stringResource(R.string.action_add_compliance_doc)
                                        MainTab.BILLS -> stringResource(R.string.action_add_bill)
                                        MainTab.FLEET -> stringResource(R.string.action_add_truck)
                                        MainTab.FUEL_CALC -> stringResource(R.string.action_log_fuel)
                                        else -> stringResource(R.string.action_log_expense)
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                )
                            },
                            modifier = Modifier.testTag("fab_primary_action"),
                        )
                    }
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    when (val state = uiState) {
                        is UiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                CircularProgressIndicator()
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Syncing your fleet ledger…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = "Unable to load ledger",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            AnimatedContent(
                                targetState = selectedTab,
                                transitionSpec = {
                                    (fadeIn(tween(durationMillis = 180, easing = FastOutSlowInEasing)) +
                                        slideInVertically(tween(durationMillis = 180, easing = FastOutSlowInEasing)) { it / 28 })
                                        .togetherWith(fadeOut(tween(durationMillis = 150)))
                                },
                                label = "main_tab_transition",
                            ) { activeTab ->
                            when (activeTab) {
                                MainTab.OVERVIEW -> OverviewScreen(
                                    data = data,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onQuickAddCategory = { cat -> openNewExpense(cat, data.selectedTruckId) },
                                    onExpenseClick = { expense ->
                                        editingExpense = expense
                                        showExpenseSheet = true
                                    },
                                    onCaptureReceiptClick = startCameraCaptureForExpense,
                                    onViewReceiptClick = { expense ->
                                        viewingReceiptExpenseId = expense.id
                                        viewModel.loadExpenseReceipt(expense)
                                    },
                                    onLogBillPaid = { bill -> viewModel.logBillPaid(bill, data.trucks) },
                                    onOpenAllExpenses = { selectedTab = MainTab.EXPENSES },
                                    onOpenEarnings = { selectedTab = MainTab.EARNINGS },
                                    onOpenBills = { selectedTab = MainTab.BILLS },
                                    onOpenFleet = { selectedTab = MainTab.FLEET },
                                    onOpenFuelCalculator = {
                                        calculatorMode = CalculatorHubMode.FUEL_MPG
                                        selectedTab = MainTab.LOAD_QUOTE
                                    },
                                    onOpenReports = { selectedTab = MainTab.REPORTS },
                                    onOpenLoadQuote = {
                                        calculatorMode = CalculatorHubMode.LOAD_QUOTE
                                        selectedTab = MainTab.LOAD_QUOTE
                                    },
                                    onOpenCostCalculator = {
                                        calculatorMode = CalculatorHubMode.COST_CPM
                                        selectedTab = MainTab.LOAD_QUOTE
                                    },
                                    onOpenMaintenance = { selectedTab = MainTab.MAINTENANCE },
                                    onOpenReserves = { selectedTab = MainTab.RESERVES },
                                    onOpenBrokers = { selectedTab = MainTab.BROKERS },
                                    onOpenCabCardVault = { selectedTab = MainTab.VAULT },
                                    onOpenDvir = { selectedTab = MainTab.DVIR_INSPECTION },
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    isRoadView = isOverviewRoadView,
                                    onToggleRoadView = { enabled ->
                                        scope.launch { prefStore.setOverviewRoadView(enabled) }
                                    },
                                    roadModeConfig = roadModeConfig,
                                    onRoadQuickAction = { action ->
                                        when (action) {
                                            RoadQuickAction.LOG_FUEL -> launchOneTapFuelCamera()
                                            RoadQuickAction.LOG_LOAD -> openNewEarning(EarningCategory.FREIGHT_LOAD, data.selectedTruckId)
                                            RoadQuickAction.LOG_EXPENSE -> openNewExpense(ExpenseCategory.OTHER, data.selectedTruckId)
                                            RoadQuickAction.QUOTE_LOAD -> {
                                                calculatorMode = CalculatorHubMode.LOAD_QUOTE
                                                selectedTab = MainTab.LOAD_QUOTE
                                            }
                                            RoadQuickAction.CAB_CARD_VAULT -> selectedTab = MainTab.VAULT
                                            RoadQuickAction.DVIR_INSPECTION -> selectedTab = MainTab.DVIR_INSPECTION
                                            RoadQuickAction.BROKERS_INVOICES -> selectedTab = MainTab.BROKERS
                                            RoadQuickAction.DRIVER_SETTLEMENTS -> selectedTab = MainTab.DRIVER_SETTLEMENTS
                                            RoadQuickAction.MAINTENANCE_DOT -> selectedTab = MainTab.MAINTENANCE
                                            RoadQuickAction.TAX_IFTA_REPORTS -> selectedTab = MainTab.REPORTS
                                            RoadQuickAction.IFTA_CALCULATOR -> selectedTab = MainTab.IFTA_CALCULATOR
                                            RoadQuickAction.AI_HUB -> {
                                                aiHubInitialTab = AiHubTab.CHAT
                                                aiHubInitialRole = null
                                                showAiAdvisorSheet = true
                                            }
                                        }
                                    },
                                    onOpenToolsHub = { selectedTab = MainTab.TOOLS_HUB },
                                    onOpenCustomizeRoadMode = { showRoadModeCustomizerSheet = true },
                                    onOpenAddExpense = { openNewExpense(ExpenseCategory.FUEL, data.selectedTruckId) },
                                    onOpenAddEarning = {
                                        openNewEarning(EarningCategory.FREIGHT_LOAD, data.selectedTruckId)
                                    },
                                    onOpenAddTruck = {
                                        editingTruck = null
                                        showTruckSheet = true
                                    },
                                    onOpenAiHub = { tab, role ->
                                        aiHubInitialTab = tab
                                        aiHubInitialRole = role
                                        showAiAdvisorSheet = true
                                    },
                                    detentionTimerState = detentionTimerState,
                                    onOpenExpressFuel = { launchOneTapFuelCamera() },
                                    onOpenAccessorialsDock = { tab ->
                                        accessorialsInitialTab = tab
                                        showAccessorialsSheet = true
                                    },
                                    onToggleDetentionClock = {
                                        val now = System.currentTimeMillis()
                                        val updated = if (detentionTimerState.isRunning) {
                                            detentionTimerState.pause(now)
                                        } else {
                                            detentionTimerState.start(now)
                                        }
                                        scope.launch { prefStore.saveDetentionTimerState(updated) }
                                    },
                                    activeTripState = activeTripState,
                                    onStartActiveTrip = {
                                        activeTripInitialTab = ActiveTripSheetTab.IFTA_STATES
                                        showActiveTripSheet = true
                                    },
                                    onScanRateConToStartTrip = {
                                        aiViewModel.resetEarningParseState()
                                        activeTripInitialTab = ActiveTripSheetTab.IFTA_STATES
                                        showActiveTripSheet = true
                                    },
                                    onCrossTripState = {
                                        activeTripInitialTab = ActiveTripSheetTab.IFTA_STATES
                                        showActiveTripSheet = true
                                    },
                                    onLogActiveTripFuel = {
                                        expressFuelOverrideTruckId = activeTripState.truckId ?: data.selectedTruckId
                                        expressFuelOverrideStateCode = activeTripState.effectiveCurrentState.takeIf { it.isNotBlank() }
                                        launchOneTapFuelCamera()
                                    },
                                    onManageActiveTrip = {
                                        activeTripInitialTab = ActiveTripSheetTab.FINISH
                                        showActiveTripSheet = true
                                    },
                                )

                                MainTab.EXPENSES -> ExpensesLedgerScreen(
                                    data = data,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onToggleCategoryFilter = viewModel::toggleExpenseCategoryFilter,
                                    onSelectSortOrder = viewModel::updateExpenseSortOrder,
                                    onClearFilters = viewModel::clearExpenseFilters,
                                    onSearchQueryChange = viewModel::updateSearchQuery,
                                    onExpenseClick = { expense ->
                                        editingExpense = expense
                                        showExpenseSheet = true
                                    },
                                    onCaptureReceiptClick = startCameraCaptureForExpense,
                                    onViewReceiptClick = { expense ->
                                        viewingReceiptExpenseId = expense.id
                                        viewModel.loadExpenseReceipt(expense)
                                    },
                                    onAddExpenseClick = {
                                        openNewExpense(
                                            data.selectedCategory ?: ExpenseCategory.FUEL,
                                            data.selectedTruckId,
                                        )
                                    },
                                    onOneTapFuelOcr = { launchOneTapFuelCamera() },
                                    onOpenExpressFuelSheet = {
                                        expressFuelInitialReceiptBase64 = null
                                        expressFuelInitialCaptureError = null
                                        showExpressFuelSheet = true
                                    },
                                    onLoadMoreExpenses = viewModel::loadMoreExpenses,
                                )

                                MainTab.EARNINGS -> EarningsScreen(
                                    data = data,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onToggleCategoryFilter = viewModel::toggleEarningCategoryFilter,
                                    onSelectSortOrder = viewModel::updateEarningSortOrder,
                                    onClearFilters = viewModel::clearEarningFilters,
                                    onSearchQueryChange = viewModel::updateEarningSearchQuery,
                                    onEarningClick = { earning ->
                                        editingEarning = earning
                                        showEarningSheet = true
                                    },
                                    onMarkEarningPaid = { earning ->
                                        viewModel.markEarningPaid(earning.id)
                                    },
                                    onAddEarningClick = {
                                        openNewEarning(
                                            data.selectedEarningCategories.singleOrNull()
                                                ?: EarningCategory.FREIGHT_LOAD,
                                            data.selectedTruckId,
                                        )
                                    },
                                    onLoadMoreEarnings = viewModel::loadMoreEarnings,
                                    earningParseState = earningParseState,
                                    onScanEarningBitmap = aiViewModel::parseEarningImage,
                                    onScanEarningDocument = aiViewModel::parseEarningDocument,
                                    onQuickParseEarningNote = aiViewModel::parseEarningNote,
                                    onClearEarningParseError = aiViewModel::resetEarningParseState,
                                )

                                MainTab.TOOLS_HUB -> ToolsHubScreen(
                                    data = data,
                                    roadModeConfig = roadModeConfig,
                                    isRoadView = isOverviewRoadView,
                                    roadAuditState = roadAuditState,
                                    isExportingPdf = isExportingRoadBriefPdf,
                                    onApplyPreset = { preset ->
                                        scope.launch {
                                            prefStore.saveRoadModeConfig(preset.toConfig(roadModeConfig.cabFocusNote))
                                            prefStore.setOverviewRoadView(true)
                                            viewModel.showMessage("${preset.label} preset active")
                                        }
                                    },
                                    onOpenCustomizeRoadHome = { showRoadModeCustomizerSheet = true },
                                    onTogglePinTool = { routeKey ->
                                        scope.launch { prefStore.togglePinnedToolRoute(routeKey) }
                                    },
                                    onExportRoadBriefPdf = {
                                        if (!isExportingRoadBriefPdf) {
                                            isExportingRoadBriefPdf = true
                                            scope.launch {
                                                val result = RoadBriefExporter.exportAndShareRoadBriefPdf(
                                                    context = context,
                                                    config = roadModeConfig,
                                                    fleetData = data,
                                                    carrierProfile = carrierInvoiceProfile,
                                                    aiAudit = roadAuditState.result,
                                                )
                                                isExportingRoadBriefPdf = false
                                                result.fold(
                                                    onSuccess = { file ->
                                                        viewModel.showMessage("Road Brief PDF ready: $file")
                                                    },
                                                    onFailure = { e ->
                                                        viewModel.showMessage(
                                                            e.localizedMessage ?: "Failed to generate Road Brief PDF"
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    },
                                    onRunAiRoadAudit = {
                                        aiViewModel.runRoadOperationsAudit(roadModeConfig, data)
                                    },
                                    onClearAiRoadAudit = aiViewModel::clearRoadAudit,
                                    onQuickLogFuel = { launchOneTapFuelCamera() },
                                    onQuickLogLoad = { openNewEarning(EarningCategory.FREIGHT_LOAD, data.selectedTruckId) },
                                    onQuickLogExpense = { openNewExpense(ExpenseCategory.OTHER, data.selectedTruckId) },
                                    onOpenScanRateCon = {
                                        if (!activeTripState.isActive) {
                                            aiViewModel.resetEarningParseState()
                                            activeTripInitialTab = ActiveTripSheetTab.IFTA_STATES
                                            showActiveTripSheet = true
                                        } else {
                                            selectedTab = MainTab.EARNINGS
                                        }
                                    },
                                    onOpenCostCalculator = {
                                        calculatorMode = CalculatorHubMode.COST_CPM
                                        selectedTab = MainTab.LOAD_QUOTE
                                    },
                                    onOpenFuelCalculator = {
                                        calculatorMode = CalculatorHubMode.FUEL_MPG
                                        selectedTab = MainTab.LOAD_QUOTE
                                    },
                                    onOpenBrokers = { selectedTab = MainTab.BROKERS },
                                    onOpenDriverSettlements = { selectedTab = MainTab.DRIVER_SETTLEMENTS },
                                    onOpenReserves = { selectedTab = MainTab.RESERVES },
                                    onOpenBills = { selectedTab = MainTab.BILLS },
                                    onOpenReports = { selectedTab = MainTab.REPORTS },
                                    onOpenIftaCalculator = { selectedTab = MainTab.IFTA_CALCULATOR },
                                    onOpenCabCardVault = { selectedTab = MainTab.VAULT },
                                    onOpenMaintenance = { selectedTab = MainTab.MAINTENANCE },
                                    onOpenFleet = { selectedTab = MainTab.FLEET },
                                    onOpenAiHub = {
                                        aiHubInitialTab = AiHubTab.CHAT
                                        aiHubInitialRole = null
                                        showAiAdvisorSheet = true
                                    },
                                    onOpenDvir = { selectedTab = MainTab.DVIR_INSPECTION },
                                    onOpenDriverProfile = { selectedTab = MainTab.DRIVER_PROFILE },
                                    onOpenSettings = { selectedTab = MainTab.SETTINGS },
                                )

                                MainTab.DVIR_INSPECTION -> DvirInspectionScreen(
                                    data = data,
                                    dvirTipsState = dvirTipsState,
                                    isSaving = isSaving,
                                    isExportingPdf = isExportingDvirPdf,
                                    onSaveDvir = { inspection, onSaved ->
                                        viewModel.saveDvirInspection(
                                            inspection = inspection,
                                            isEdit = false,
                                            onSuccess = { onSaved() },
                                        )
                                    },
                                    onMarkCorrected = { inspectionId, notes, mechanic, onDone ->
                                        viewModel.markDvirDefectsCorrected(
                                            inspectionId = inspectionId,
                                            correctiveActionNotes = notes,
                                            mechanicSignOff = mechanic,
                                            onSuccess = onDone,
                                        )
                                    },
                                    onDeleteDvir = { inspectionId ->
                                        viewModel.deleteDvirInspection(inspectionId)
                                    },
                                    onCreatePmTask = { inspection ->
                                        viewModel.createMaintenanceTaskFromDvir(inspection)
                                    },
                                    onSharePdf = { inspection, truck ->
                                        if (!isExportingDvirPdf) {
                                            isExportingDvirPdf = true
                                            scope.launch {
                                                val result = DvirPdfExporter.exportAndShareDvirPdf(
                                                    context = context,
                                                    inspection = inspection,
                                                    truck = truck,
                                                    carrierProfile = carrierInvoiceProfile,
                                                    driverProfile = data.driverProfile,
                                                    aiTips = dvirTipsState.result,
                                                )
                                                isExportingDvirPdf = false
                                                result.fold(
                                                    onSuccess = { file ->
                                                        viewModel.showMessage("DVIR PDF ready: $file")
                                                    },
                                                    onFailure = { e ->
                                                        viewModel.showMessage(
                                                            e.localizedMessage ?: "Failed to generate DVIR PDF"
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    },
                                    onRunAiTips = { inspection, truck, openPm ->
                                        aiViewModel.runDvirAiTips(
                                            inspection = inspection,
                                            truck = truck,
                                            openMaintenanceForTruck = openPm,
                                        )
                                    },
                                    onClearAiTips = aiViewModel::clearDvirAiTips,
                                    onShowMessage = viewModel::showMessage,
                                )

                                MainTab.RESERVES -> ReservesScreen(
                                    data = data,
                                    isSaving = isSaving,
                                    onPreviousPeriod = viewModel::selectPreviousMonth,
                                    onNextPeriod = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onOpenEditTargets = { showReserveGoalsSheet = true },
                                    onApplyPreset = { preset ->
                                        viewModel.applyFinancialGoalPreset(
                                            preset = preset,
                                            currentGoal = data.profitReservesSummary.goal,
                                        )
                                    },
                                    onTransferAllRecommended = {
                                        viewModel.transferAllRecommendedReserves(data.profitReservesSummary)
                                    },
                                    onAdjustBucket = { bucket, delta, absVal, onDone ->
                                        viewModel.adjustReserveBucket(
                                            currentGoal = data.profitReservesSummary.goal,
                                            bucket = bucket,
                                            deltaCents = delta,
                                            newAbsoluteCents = absVal,
                                            onSuccess = onDone,
                                        )
                                    },
                                )

                                MainTab.DRIVER_SETTLEMENTS -> DriverSettlementScreen(
                                    data = data,
                                    coachState = settlementCoachState,
                                    isSaving = isSaving,
                                    isExportingPdf = isExportingSettlementPdf,
                                    onSaveSettlement = { settlement, isEdit, onSaved ->
                                        viewModel.saveDriverSettlement(
                                            settlement = settlement,
                                            isEdit = isEdit,
                                            onSuccess = onSaved,
                                        )
                                    },
                                    onTogglePaid = viewModel::toggleDriverSettlementStatus,
                                    onDeleteSettlement = { settlementId ->
                                        viewModel.deleteDriverSettlement(settlementId)
                                    },
                                    onExportPdf = { settlement ->
                                        if (!isExportingSettlementPdf) {
                                            isExportingSettlementPdf = true
                                            scope.launch {
                                                val result = DriverSettlementExporter.exportAndSharePayStubPdf(
                                                    context = context,
                                                    settlement = settlement,
                                                    carrierProfile = carrierInvoiceProfile,
                                                )
                                                isExportingSettlementPdf = false
                                                result.fold(
                                                    onSuccess = { file ->
                                                        viewModel.showMessage("Pay stub PDF ready: $file")
                                                    },
                                                    onFailure = { e ->
                                                        viewModel.showMessage(
                                                            e.localizedMessage ?: "Failed to generate pay stub PDF"
                                                        )
                                                    },
                                                )
                                            }
                                        }
                                    },
                                    onRunAiAudit = { settlement, truck ->
                                        aiViewModel.auditDriverSettlement(
                                            settlement = settlement,
                                            truck = truck,
                                            fleetData = data,
                                        )
                                    },
                                    onClearAiAudit = aiViewModel::clearSettlementAudit,
                                    onShowMessage = viewModel::showMessage,
                                )

                                MainTab.BROKERS -> BrokersLanesScreen(
                                    data = data,
                                    carrierProfile = carrierInvoiceProfile,
                                    isSaving = isSaving,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onExportLoadInvoicePdf = { earning, invNo ->
                                        FreightInvoiceExporter.exportAndShareLoadInvoicePdf(
                                            context = context,
                                            earning = earning,
                                            profile = carrierInvoiceProfile,
                                            invoiceNumberOverride = invNo,
                                        ).fold(
                                            onSuccess = { file ->
                                                viewModel.showMessage("Invoice PDF ready: $file")
                                            },
                                            onFailure = { e ->
                                                viewModel.showMessage(e.localizedMessage ?: "Failed to generate invoice PDF")
                                            },
                                        )
                                    },
                                    onExportBrokerStatementPdf = { scorecard ->
                                        FreightInvoiceExporter.exportAndShareBrokerStatementPdf(
                                            context = context,
                                            scorecard = scorecard,
                                            profile = carrierInvoiceProfile,
                                        ).fold(
                                            onSuccess = { file ->
                                                viewModel.showMessage("Broker statement ready: $file")
                                            },
                                            onFailure = { e ->
                                                viewModel.showMessage(e.localizedMessage ?: "Failed to generate broker statement")
                                            },
                                        )
                                    },
                                    onSendPaymentReminder = { pendingItem ->
                                        FreightInvoiceExporter.sharePaymentReminder(
                                            context = context,
                                            item = pendingItem,
                                            profile = carrierInvoiceProfile,
                                        ).onFailure { e ->
                                            viewModel.showMessage(e.localizedMessage ?: "Unable to open share menu")
                                        }
                                    },
                                    onMarkEarningPaid = viewModel::markEarningPaid,
                                    onMarkBrokerAllPaid = viewModel::markBrokerPendingPaid,
                                    onEditLoad = { earning ->
                                        editingEarning = earning
                                        showEarningSheet = true
                                    },
                                    onLogLoadClick = {
                                        openNewEarning(EarningCategory.FREIGHT_LOAD, data.selectedTruckId)
                                    },
                                    onSaveCarrierProfile = { updatedProfile ->
                                        scope.launch {
                                            prefStore.saveCarrierInvoiceProfile(updatedProfile)
                                            viewModel.showMessage("Carrier invoice profile saved")
                                        }
                                    },
                                )

                                MainTab.MAINTENANCE -> MaintenanceScreen(
                                    data = data,
                                    isSaving = isSaving,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onAddMaintenanceClick = {
                                        editingMaintenance = null
                                        showMaintenanceSheet = true
                                    },
                                    onEditMaintenanceClick = { item ->
                                        editingMaintenance = item
                                        showMaintenanceSheet = true
                                    },
                                    onInstallStarterPack = {
                                        viewModel.installStarterMaintenancePack(
                                            trucks = data.trucks,
                                            truckLiveOdometers = data.truckLiveOdometers,
                                            selectedTruckId = data.selectedTruckId,
                                            existingItems = data.maintenanceItems,
                                        )
                                    },
                                    onQuickAddPreset = { preset ->
                                        viewModel.quickAddMaintenancePreset(
                                            preset = preset,
                                            trucks = data.trucks,
                                            truckLiveOdometers = data.truckLiveOdometers,
                                            selectedTruckId = data.selectedTruckId,
                                        )
                                    },
                                    onCompleteMaintenance = { item, serviceDateMillis, serviceOdometer, costCents, vendor, notes, logToExpenses, onDone ->
                                        viewModel.completeMaintenanceItem(
                                            item = item,
                                            serviceDateMillis = serviceDateMillis,
                                            serviceOdometer = serviceOdometer,
                                            costCents = costCents,
                                            vendor = vendor,
                                            notes = notes,
                                            logToExpenses = logToExpenses,
                                            trucks = data.trucks,
                                            onSuccess = onDone,
                                        )
                                    },
                                    onOpenCabCardVault = { selectedTab = MainTab.VAULT },
                                )

                                MainTab.VAULT -> CabCardVaultScreen(
                                    data = data,
                                    carrierProfile = carrierInvoiceProfile,
                                    isSaving = isSaving,
                                    isExportingPdf = isExportingCompliancePdf,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onAddDocumentClick = {
                                        editingComplianceDoc = null
                                        showComplianceDocSheet = true
                                    },
                                    onEditDocumentClick = { doc ->
                                        editingComplianceDoc = doc
                                        showComplianceDocSheet = true
                                    },
                                    onCapturePhotoClick = startCameraCaptureForComplianceDoc,
                                    onPickGalleryPhotoClick = startGalleryPickerForComplianceDoc,
                                    onViewPhotoClick = { doc ->
                                        viewingComplianceDocId = doc.id
                                        viewModel.loadComplianceDocPhoto(doc)
                                    },
                                    onInstallStarterPack = {
                                        viewModel.installCabCardStarterPack(
                                            trucks = data.trucks,
                                            selectedTruckId = data.selectedTruckId,
                                            carrierProfile = carrierInvoiceProfile,
                                            existingDocs = data.complianceDocs,
                                        )
                                    },
                                    onQuickAddPreset = { preset ->
                                        viewModel.quickAddCompliancePreset(
                                            preset = preset,
                                            trucks = data.trucks,
                                            selectedTruckId = data.selectedTruckId,
                                            carrierProfile = carrierInvoiceProfile,
                                        )
                                    },
                                    onExportPdfPacket = { roadsideOnly ->
                                        if (!isExportingCompliancePdf) {
                                            isExportingCompliancePdf = true
                                            scope.launch {
                                                val targetDocs = if (roadsideOnly) {
                                                    data.complianceVaultSummary.statuses
                                                        .filter { it.doc.roadsideRequired }
                                                        .map { it.doc }
                                                        .ifEmpty { data.complianceVaultSummary.statuses.map { it.doc } }
                                                } else {
                                                    data.complianceVaultSummary.statuses.map { it.doc }
                                                }
                                                val photos = viewModel.fetchComplianceDocPhotosForExport(targetDocs)
                                                val result = CompliancePacketExporter.exportAndShareInspectionPacketPdf(
                                                    context = context,
                                                    summary = data.complianceVaultSummary,
                                                    photosByDocId = photos,
                                                    carrierProfile = carrierInvoiceProfile,
                                                    trucks = data.trucks,
                                                    selectedTruckId = data.selectedTruckId,
                                                    roadsideOnly = roadsideOnly,
                                                )
                                                isExportingCompliancePdf = false
                                                result.fold(
                                                    onSuccess = { file ->
                                                        viewModel.showMessage("DOT Inspection PDF ready: $file")
                                                    },
                                                    onFailure = { e ->
                                                        viewModel.showMessage(e.localizedMessage ?: "Failed to build DOT Inspection PDF")
                                                    },
                                                )
                                            }
                                        }
                                    },
                                    onOpenMaintenance = { selectedTab = MainTab.MAINTENANCE },
                                )

                                MainTab.BILLS -> BillsScreen(
                                    data = data,
                                    onAddBillClick = {
                                        editingBill = null
                                        showBillSheet = true
                                    },
                                    onEditBillClick = { bill ->
                                        editingBill = bill
                                        showBillSheet = true
                                    },
                                    onLogBillPaid = { bill -> viewModel.logBillPaid(bill, data.trucks) },
                                )

                                MainTab.FLEET -> FleetScreen(
                                    data = data,
                                    onAddTruckClick = {
                                        editingTruck = null
                                        showTruckSheet = true
                                    },
                                    onEditTruckClick = { truck ->
                                        editingTruck = truck
                                        showTruckSheet = true
                                    },
                                    onUpdateOdometer = viewModel::updateTruckOdometer,
                                    onLogExpenseForTruck = { truck ->
                                        openNewExpense(ExpenseCategory.FUEL, truck.id)
                                    },
                                )

                                MainTab.FUEL_CALC -> FuelCalculatorScreen(
                                    data = data,
                                    isSaving = isSaving,
                                    onPreviousMonth = viewModel::selectPreviousMonth,
                                    onNextMonth = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onSaveCalculatedFuelExpense = { expense ->
                                        viewModel.saveExpense(expense, isEdit = false) {}
                                    },
                                    onLogFuelForTruck = { truck ->
                                        openNewExpense(ExpenseCategory.FUEL, truck.id)
                                    },
                                    onAddTruckClick = {
                                        editingTruck = null
                                        showTruckSheet = true
                                    },
                                )

                                MainTab.LOAD_QUOTE -> TruckingCalculatorsHubScreen(
                                    data = data,
                                    activeMode = calculatorMode,
                                    onSelectMode = { calculatorMode = it },
                                    savedCostProfile = truckingCostProfile,
                                    carrierProfile = carrierInvoiceProfile,
                                    isSaving = isSaving,
                                    onSaveCostProfile = { updated ->
                                        scope.launch { prefStore.saveTruckingCostProfile(updated) }
                                    },
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onPreviousPeriod = viewModel::selectPreviousMonth,
                                    onNextPeriod = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onAcceptAndLogLoad = { draft ->
                                        editingEarning = null
                                        presetEarningCategory = draft.category
                                        presetEarningTruckId = data.selectedTruckId
                                        aiViewModel.applyEarningDraft(draft)
                                        showEarningSheet = true
                                    },
                                    onSaveCalculatedFuelExpense = { expense ->
                                        viewModel.saveExpense(expense, isEdit = false) {}
                                    },
                                    onLogFuelForTruck = { truck ->
                                        openNewExpense(ExpenseCategory.FUEL, truck.id)
                                    },
                                    onAddTruckClick = {
                                        editingTruck = null
                                        showTruckSheet = true
                                    },
                                    onShowMessage = viewModel::showMessage,
                                )

                                MainTab.IFTA_CALCULATOR -> IftaCalculatorScreen(
                                    data = data,
                                    savedEntries = savedIftaEntries,
                                    carrierName = data.driverProfile.companyName
                                        ?.takeIf { it.isNotBlank() }
                                        ?: carrierInvoiceProfile.companyName,
                                    onSaveEntries = { updated ->
                                        scope.launch {
                                            prefStore.saveIftaWorksheetEntries(updated)
                                        }
                                    },
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onShowMessage = viewModel::showMessage,
                                )

                                MainTab.REPORTS -> ReportsScreen(
                                    data = data,
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    onPreviousPeriod = viewModel::selectPreviousMonth,
                                    onNextPeriod = viewModel::selectNextMonth,
                                    onToggleAllTime = viewModel::toggleAllTime,
                                    onSelectTruckFilter = viewModel::selectTruckFilter,
                                    onOpenExpenses = { selectedTab = MainTab.EXPENSES },
                                    onOpenFuelLog = {
                                        openNewExpense(ExpenseCategory.FUEL, data.selectedTruckId)
                                    },
                                    onOpenCabCardVault = { selectedTab = MainTab.VAULT },
                                    onOpenDvir = { selectedTab = MainTab.DVIR_INSPECTION },
                                    onOpenIftaCalculator = { selectedTab = MainTab.IFTA_CALCULATOR },
                                    onShowMessage = viewModel::showMessage,
                                )

                                MainTab.DRIVER_PROFILE -> DriverProfileScreen(
                                    driverProfile = data.driverProfile,
                                    carrierProfile = carrierInvoiceProfile,
                                    userDisplayName = currentUser?.displayName.orEmpty().ifBlank {
                                        if (isDemoMode) DEMO_DISPLAY_NAME else ""
                                    },
                                    userEmail = currentUser?.email.orEmpty(),
                                    alertLeadDays = appSettings.alertLeadDays,
                                    isSaving = isSaving,
                                    onSaveProfile = { updatedProfile, syncToCarrierInvoice ->
                                        viewModel.saveDriverProfile(updatedProfile) {
                                            if (syncToCarrierInvoice) {
                                                scope.launch {
                                                    prefStore.saveCarrierInvoiceProfile(
                                                        carrierInvoiceProfile.copy(
                                                            companyName = updatedProfile.companyName.orEmpty(),
                                                            mcNumber = updatedProfile.mcNumber.orEmpty(),
                                                            dotNumber = updatedProfile.dotNumber.orEmpty(),
                                                            remitEmail = updatedProfile.email.orEmpty(),
                                                            remitPhone = updatedProfile.phone.orEmpty(),
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    },
                                    onOpenSettings = { selectedTab = MainTab.SETTINGS },
                                    onShowMessage = viewModel::showMessage,
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    themeMode = themeMode,
                                    isDarkTheme = isDarkTheme,
                                    onSelectThemeMode = onSelectThemeMode,
                                    themeAppearance = themeAppearance,
                                    onUpdateThemeAppearance = onUpdateThemeAppearance,
                                    onResetThemeAppearance = onResetThemeAppearance,
                                    isRoadModeOverview = isOverviewRoadView,
                                    onToggleRoadModeOverview = { enabled ->
                                        scope.launch { prefStore.setOverviewRoadView(enabled) }
                                    },
                                    onOpenRoadModeCustomizer = { showRoadModeCustomizerSheet = true },
                                    appSettings = appSettings,
                                    onUpdateAppSettings = { updated ->
                                        scope.launch { prefStore.saveAppSettings(updated) }
                                    },
                                    carrierProfile = carrierInvoiceProfile,
                                    onUpdatePaymentTermsDays = { days ->
                                        scope.launch {
                                            prefStore.saveCarrierInvoiceProfile(
                                                carrierInvoiceProfile.copy(paymentTermsDays = days)
                                            )
                                        }
                                    },
                                    driverProfile = data.driverProfile,
                                    userDisplayName = currentUser?.displayName.orEmpty().ifBlank {
                                        if (isDemoMode) DEMO_DISPLAY_NAME else ""
                                    },
                                    userEmail = currentUser?.email.orEmpty(),
                                    isDemoMode = isDemoMode,
                                    onOpenDriverProfile = { selectedTab = MainTab.DRIVER_PROFILE },
                                    onRequestSignOut = { showAccountDialog = true },
                                    onShowMessage = viewModel::showMessage,
                                )
                            }
                            }

                            // Global Instant Search Overlay
                            if (showGlobalSearch) {
                                GlobalSearchDialog(
                                    data = data,
                                    onDismiss = { showGlobalSearch = false },
                                    onSelectExpense = { expense ->
                                        editingExpense = expense
                                        showExpenseSheet = true
                                    },
                                    onSelectEarning = { earning ->
                                        editingEarning = earning
                                        showEarningSheet = true
                                    },
                                    onSelectMaintenance = { item ->
                                        editingMaintenance = item
                                        showMaintenanceSheet = true
                                    },
                                    onSelectComplianceDoc = { doc ->
                                        editingComplianceDoc = doc
                                        showComplianceDocSheet = true
                                    },
                                    onSelectBill = { bill ->
                                        editingBill = bill
                                        showBillSheet = true
                                    },
                                    onSelectTruck = { truck ->
                                        editingTruck = truck
                                        showTruckSheet = true
                                    },
                                    onJumpToTab = { tab ->
                                        selectedTab = tab
                                    },
                                )
                            }

                            // Sheets
                            if (showActiveTripSheet) {
                                val liveTripSummary = remember(activeTripState, data.expenses) {
                                    ActiveTripEngine.computeLiveSummary(activeTripState, data.expenses)
                                }
                                ActiveTripSheet(
                                    trip = activeTripState,
                                    summary = liveTripSummary,
                                    trucks = data.trucks,
                                    initialTruckId = data.selectedTruckId,
                                    defaultDriverSplitPercent = appSettings.defaultDriverSplitPercent,
                                    initialTab = activeTripInitialTab,
                                    isSaving = isSaving,
                                    earningParseState = earningParseState,
                                    prefillDraft = activeTripPrefillDraft,
                                    onConsumePrefillDraft = { activeTripPrefillDraft = null },
                                    onScanRateConBitmap = aiViewModel::parseEarningImage,
                                    onScanRateConDocument = aiViewModel::parseEarningDocument,
                                    onQuickParseRateConNote = aiViewModel::parseEarningNote,
                                    onConsumeRateConParseState = aiViewModel::resetEarningParseState,
                                    onOpenIftaCalculator = {
                                        showActiveTripSheet = false
                                        selectedTab = MainTab.IFTA_CALCULATOR
                                    },
                                    onStartTrip = { startedTrip ->
                                        scope.launch {
                                            prefStore.saveActiveTripState(startedTrip)
                                            aiViewModel.resetEarningParseState()
                                            activeTripPrefillDraft = null
                                            showActiveTripSheet = false
                                            viewModel.showMessage("Active trip started (${startedTrip.routeBadge})")
                                        }
                                    },
                                    onUpdateTrip = { updatedTrip ->
                                        scope.launch {
                                            prefStore.saveActiveTripState(updatedTrip)
                                        }
                                    },
                                    onLogFuelForTrip = { tripTruckId, tripStateCode ->
                                        showActiveTripSheet = false
                                        expressFuelOverrideTruckId = tripTruckId ?: data.selectedTruckId
                                        expressFuelOverrideStateCode = tripStateCode
                                        expressFuelInitialReceiptBase64 = null
                                        expressFuelInitialCaptureError = null
                                        showExpressFuelSheet = true
                                    },
                                    onLogTripExpense = { tripTruckId ->
                                        showActiveTripSheet = false
                                        openNewExpense(ExpenseCategory.TOLLS_SCALES, tripTruckId ?: data.selectedTruckId)
                                    },
                                    onFinishAndSettleTrip = { tripToFinish, finishSummary, logEarning, syncIftaMiles, updateOdo ->
                                        val finishCleanup: () -> Unit = {
                                            scope.launch {
                                                if (syncIftaMiles) {
                                                    val mergedIfta = ActiveTripEngine.mergeTripMilesIntoIftaEntries(
                                                        existingEntries = savedIftaEntries,
                                                        trip = tripToFinish,
                                                    )
                                                    prefStore.saveIftaWorksheetEntries(mergedIfta)
                                                }
                                                prefStore.clearActiveTripState()
                                                showActiveTripSheet = false
                                                val doneParts = buildList {
                                                    if (logEarning) add("load logged")
                                                    if (syncIftaMiles) add("IFTA miles synced")
                                                    if (updateOdo) add("odometer updated")
                                                }
                                                val summaryMsg = if (doneParts.isNotEmpty()) {
                                                    "Trip settled: ${doneParts.joinToString(", ")}"
                                                } else {
                                                    "Active trip closed"
                                                }
                                                viewModel.showMessage(summaryMsg)
                                            }
                                        }

                                        val maybeUpdateTruckOdo: () -> Unit = {
                                            val truck = data.trucks.firstOrNull { it.id == tripToFinish.truckId }
                                            val newOdo = tripToFinish.currentOdometerMiles
                                            if (updateOdo && truck != null && newOdo != null && newOdo > truck.odometerMiles) {
                                                viewModel.saveTruck(
                                                    truck = truck.copy(odometerMiles = newOdo),
                                                    isEdit = true,
                                                ) {
                                                    finishCleanup()
                                                }
                                            } else {
                                                finishCleanup()
                                            }
                                        }

                                        if (logEarning && tripToFinish.grossRateCents > 0L) {
                                            val earning = ActiveTripEngine.buildSettlementEarning(
                                                trip = tripToFinish,
                                                summary = finishSummary,
                                            )
                                            viewModel.saveEarning(
                                                earning = earning,
                                                isEdit = false,
                                            ) {
                                                maybeUpdateTruckOdo()
                                            }
                                        } else {
                                            maybeUpdateTruckOdo()
                                        }
                                    },
                                    onDiscardTrip = {
                                        val discardedTrip = activeTripState
                                        scope.launch {
                                            prefStore.clearActiveTripState()
                                            showActiveTripSheet = false
                                            snackbarHostState.currentSnackbarData?.dismiss()
                                            val result = snackbarHostState.showSnackbar(
                                                message = "Discarded active trip (${discardedTrip.routeBadge})",
                                                actionLabel = "Undo",
                                                duration = SnackbarDuration.Long,
                                            )
                                            if (result == SnackbarResult.ActionPerformed) {
                                                prefStore.saveActiveTripState(discardedTrip)
                                                viewModel.showMessage("Active trip restored")
                                            }
                                        }
                                    },
                                    onDismiss = {
                                        aiViewModel.resetEarningParseState()
                                        activeTripPrefillDraft = null
                                        showActiveTripSheet = false
                                    },
                                )
                            }

                            if (showExpressFuelSheet) {
                                val effectiveFuelDefaults = remember(quickFuelDefaults, expressFuelOverrideStateCode) {
                                    if (!expressFuelOverrideStateCode.isNullOrBlank()) {
                                        quickFuelDefaults.copy(lastStateCode = expressFuelOverrideStateCode)
                                    } else {
                                        quickFuelDefaults
                                    }
                                }
                                ExpressFuelStopSheet(
                                    trucks = data.trucks,
                                    initialTruckId = expressFuelOverrideTruckId ?: data.selectedTruckId,
                                    quickDefaults = effectiveFuelDefaults,
                                    isSaving = isSaving,
                                    receiptParseState = receiptParseState,
                                    existingExpenses = data.expenses,
                                    initialReceiptBase64 = expressFuelInitialReceiptBase64,
                                    initialCaptureError = expressFuelInitialCaptureError,
                                    onToggleAutoLogOcr = { enabled ->
                                        scope.launch { prefStore.setQuickFuelAutoLog(enabled) }
                                    },
                                    onScanReceiptBitmap = aiViewModel::parseFuelStopReceipt,
                                    onConsumeParseState = aiViewModel::resetReceiptParseState,
                                    onOpenFullExpenseForm = {
                                        aiViewModel.resetReceiptParseState()
                                        expressFuelInitialReceiptBase64 = null
                                        expressFuelInitialCaptureError = null
                                        expressFuelOverrideTruckId = null
                                        expressFuelOverrideStateCode = null
                                        showExpressFuelSheet = false
                                        openNewExpense(ExpenseCategory.FUEL, data.selectedTruckId)
                                    },
                                    onDismiss = {
                                        aiViewModel.resetReceiptParseState()
                                        expressFuelInitialReceiptBase64 = null
                                        expressFuelInitialCaptureError = null
                                        expressFuelOverrideTruckId = null
                                        expressFuelOverrideStateCode = null
                                        showExpressFuelSheet = false
                                    },
                                    onSaveFuelStop = { expense, fuelCardProgram, stateCode, toastSummary ->
                                        viewModel.saveExpense(
                                            expense = expense,
                                            isEdit = false,
                                            receiptModified = true,
                                        ) {
                                            scope.launch {
                                                prefStore.saveQuickFuelDefaults(fuelCardProgram, stateCode)
                                            }
                                            aiViewModel.resetReceiptParseState()
                                            expressFuelInitialReceiptBase64 = null
                                            expressFuelInitialCaptureError = null
                                            expressFuelOverrideTruckId = null
                                            expressFuelOverrideStateCode = null
                                            showExpressFuelSheet = false
                                            viewModel.showMessage(toastSummary ?: "Fuel stop logged")
                                        }
                                    },
                                )
                            }

                            if (showAccessorialsSheet) {
                                AccessorialsDockSheet(
                                    initialTab = accessorialsInitialTab,
                                    timerState = detentionTimerState,
                                    trucks = data.trucks,
                                    initialTruckId = data.selectedTruckId,
                                    defaultDriverSplitPercent = appSettings.defaultDriverSplitPercent,
                                    isSaving = isSaving,
                                    receiptParseState = receiptParseState,
                                    onUpdateTimerState = { updated ->
                                        scope.launch { prefStore.saveDetentionTimerState(updated) }
                                    },
                                    onScanLumperReceiptBitmap = aiViewModel::parseReceiptImage,
                                    onConsumeParseState = aiViewModel::resetReceiptParseState,
                                    onLogDetentionEarning = { earning, resetTimer ->
                                        viewModel.saveEarning(earning = earning, isEdit = false) {
                                            scope.launch { prefStore.saveDetentionTimerState(resetTimer) }
                                            showAccessorialsSheet = false
                                            viewModel.showMessage("Detention logged to Earnings")
                                        }
                                    },
                                    onLogLayoverEarning = { earning ->
                                        viewModel.saveEarning(earning = earning, isEdit = false) {
                                            showAccessorialsSheet = false
                                            viewModel.showMessage("Layover logged to Earnings")
                                        }
                                    },
                                    onLogLumperFee = { lumperExpense, reimbursementEarning ->
                                        viewModel.saveExpense(
                                            expense = lumperExpense,
                                            isEdit = false,
                                            receiptModified = true,
                                        ) {
                                            if (reimbursementEarning != null) {
                                                viewModel.saveEarning(
                                                    earning = reimbursementEarning,
                                                    isEdit = false,
                                                ) {
                                                    aiViewModel.resetReceiptParseState()
                                                    showAccessorialsSheet = false
                                                    viewModel.showMessage("Lumper expense & broker reimbursement logged")
                                                }
                                            } else {
                                                aiViewModel.resetReceiptParseState()
                                                showAccessorialsSheet = false
                                                viewModel.showMessage("Lumper expense logged")
                                            }
                                        }
                                    },
                                    onDismiss = {
                                        aiViewModel.resetReceiptParseState()
                                        showAccessorialsSheet = false
                                    },
                                )
                            }

                            if (showExpenseSheet) {
                                val currentEdit = editingExpense
                                LaunchedEffect(currentEdit?.id) {
                                    if (currentEdit != null && currentEdit.hasReceiptPhoto) {
                                        viewModel.loadExpenseReceipt(currentEdit)
                                    }
                                }
                                val cachedEditReceipt = currentEdit?.let {
                                    receiptCache[it.id] ?: it.receiptPhotoBase64
                                }
                                ExpenseFormSheet(
                                    existingExpense = currentEdit,
                                    initialCategory = presetExpenseCategory,
                                    initialTruckId = presetExpenseTruckId,
                                    trucks = data.trucks,
                                    isSaving = isSaving,
                                    receiptParseState = receiptParseState,
                                    existingExpenses = data.expenses,
                                    loadedReceiptBase64 = cachedEditReceipt,
                                    isLoadingReceipt = currentEdit?.id in loadingReceiptIds,
                                    onScanReceiptBitmap = { bitmap ->
                                        val isFuel = (currentEdit?.categoryEnum ?: presetExpenseCategory) == ExpenseCategory.FUEL
                                        if (isFuel) {
                                            aiViewModel.parseFuelStopReceipt(bitmap)
                                        } else {
                                            aiViewModel.parseReceiptImage(bitmap)
                                        }
                                    },
                                    onQuickParseNote = aiViewModel::parseExpenseNote,
                                    onConsumeParseState = aiViewModel::resetReceiptParseState,
                                    onDismiss = {
                                        aiViewModel.resetReceiptParseState()
                                        showExpenseSheet = false
                                    },
                                    onSave = { expense, isEdit, receiptModified ->
                                        viewModel.saveExpense(expense, isEdit, receiptModified) {
                                            aiViewModel.resetReceiptParseState()
                                            showExpenseSheet = false
                                        }
                                    },
                                    onDelete = { expenseId ->
                                        val deletedSnapshot = (currentEdit ?: data.expenses.firstOrNull { it.id == expenseId })?.let { exp ->
                                            if (cachedEditReceipt != null && exp.receiptPhotoBase64.isNullOrBlank()) {
                                                exp.copy(receiptPhotoBase64 = cachedEditReceipt)
                                            } else {
                                                exp
                                            }
                                        }
                                        viewModel.deleteExpense(expenseId) {
                                            aiViewModel.resetReceiptParseState()
                                            showExpenseSheet = false
                                            if (deletedSnapshot != null) {
                                                viewModel.clearSnackbar()
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val label = deletedSnapshot.title.ifBlank { deletedSnapshot.categoryEnum.label }
                                                    val result = snackbarHostState.showSnackbar(
                                                        message = "Deleted $label",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Long,
                                                    )
                                                    if (result == SnackbarResult.ActionPerformed) {
                                                        viewModel.saveExpense(
                                                            expense = deletedSnapshot,
                                                            isEdit = false,
                                                            receiptModified = !deletedSnapshot.receiptPhotoBase64.isNullOrBlank(),
                                                        ) {
                                                            viewModel.showMessage("Expense restored")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            if (showEarningSheet) {
                                val currentEditEarning = editingEarning
                                EarningFormSheet(
                                    existingEarning = currentEditEarning,
                                    initialCategory = presetEarningCategory,
                                    initialTruckId = presetEarningTruckId,
                                    trucks = data.trucks,
                                    isSaving = isSaving,
                                    defaultDriverSplitPercent = appSettings.defaultDriverSplitPercent,
                                    prefillDraft = earningPrefillDraft,
                                    onConsumePrefill = aiViewModel::clearEarningDraft,
                                    earningParseState = earningParseState,
                                    onScanEarningBitmap = aiViewModel::parseEarningImage,
                                    onScanEarningDocument = aiViewModel::parseEarningDocument,
                                    onQuickParseEarningNote = aiViewModel::parseEarningNote,
                                    onConsumeParseState = aiViewModel::resetEarningParseState,
                                    onDismiss = {
                                        aiViewModel.clearEarningDraft()
                                        aiViewModel.resetEarningParseState()
                                        showEarningSheet = false
                                    },
                                    onSave = { earning, isEdit ->
                                        viewModel.saveEarning(earning, isEdit) {
                                            aiViewModel.clearEarningDraft()
                                            aiViewModel.resetEarningParseState()
                                            showEarningSheet = false
                                            if (!isEdit && !activeTripState.isActive && earning.categoryEnum == EarningCategory.FREIGHT_LOAD) {
                                                viewModel.clearSnackbar()
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val res = snackbarHostState.showSnackbar(
                                                        message = "Load logged (${formatCurrency(earning.amountCents)})",
                                                        actionLabel = "Track Trip",
                                                        duration = SnackbarDuration.Long,
                                                    )
                                                    if (res == SnackbarResult.ActionPerformed) {
                                                        activeTripPrefillDraft = ParsedEarningDraft(
                                                            title = earning.title,
                                                            amountCents = earning.amountCents,
                                                            category = earning.categoryEnum,
                                                            brokerOrClient = earning.brokerOrClient,
                                                            loadNumber = earning.loadNumber,
                                                            originState = earning.originState,
                                                            destinationState = earning.destinationState,
                                                            loadedMiles = earning.loadedMiles,
                                                            driverSharePercent = earning.driverSharePercent,
                                                            notes = earning.notes,
                                                            status = earning.statusEnum,
                                                        )
                                                        activeTripInitialTab = ActiveTripSheetTab.IFTA_STATES
                                                        showActiveTripSheet = true
                                                    }
                                                }
                                            }
                                        }
                                    },
                                    onDelete = { earningId ->
                                        val deletedSnapshot = currentEditEarning ?: data.earnings.firstOrNull { it.id == earningId }
                                        viewModel.deleteEarning(earningId) {
                                            aiViewModel.clearEarningDraft()
                                            aiViewModel.resetEarningParseState()
                                            showEarningSheet = false
                                            if (deletedSnapshot != null) {
                                                viewModel.clearSnackbar()
                                                scope.launch {
                                                    snackbarHostState.currentSnackbarData?.dismiss()
                                                    val label = deletedSnapshot.title.ifBlank { deletedSnapshot.categoryEnum.label }
                                                    val result = snackbarHostState.showSnackbar(
                                                        message = "Deleted $label",
                                                        actionLabel = "Undo",
                                                        duration = SnackbarDuration.Long,
                                                    )
                                                    if (result == SnackbarResult.ActionPerformed) {
                                                        viewModel.saveEarning(
                                                            earning = deletedSnapshot,
                                                            isEdit = false,
                                                        ) {
                                                            viewModel.showMessage("Earning restored")
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                            }

                            if (showRoadModeCustomizerSheet) {
                                RoadModeCustomizerSheet(
                                    currentConfig = roadModeConfig,
                                    isRoadViewActive = isOverviewRoadView,
                                    onSave = { updatedConfig, enableRoadView ->
                                        scope.launch {
                                            prefStore.saveRoadModeConfig(updatedConfig)
                                            prefStore.setOverviewRoadView(enableRoadView)
                                            showRoadModeCustomizerSheet = false
                                            viewModel.showMessage("Road Mode Home updated")
                                        }
                                    },
                                    onDismiss = { showRoadModeCustomizerSheet = false },
                                )
                            }

                            if (showAiAdvisorSheet) {
                                FleetAiAdvisorSheet(
                                    fleetData = data,
                                    initialTab = aiHubInitialTab,
                                    initialRole = aiHubInitialRole,
                                    advisorState = advisorState,
                                    documentState = documentState,
                                    smartSearchState = smartSearchState,
                                    onSelectRole = aiViewModel::selectChatRole,
                                    onToggleWebSearch = aiViewModel::toggleWebSearch,
                                    onToggleGoogleMaps = aiViewModel::toggleGoogleMaps,
                                    onSendPrompt = { prompt ->
                                        aiViewModel.sendAdvisorMessage(prompt, data)
                                    },
                                    onClearChat = aiViewModel::clearAdvisorChat,
                                    onAnalyzeDocument = aiViewModel::analyzeDocument,
                                    onClearDocument = aiViewModel::clearAttachedDocument,
                                    onLogDocAsExpense = { draft ->
                                        showAiAdvisorSheet = false
                                        editingExpense = null
                                        presetExpenseCategory = draft.category
                                        presetExpenseTruckId = data.selectedTruckId
                                        aiViewModel.applyExpenseDraft(draft)
                                        showExpenseSheet = true
                                    },
                                    onLogDocAsEarning = { draft ->
                                        showAiAdvisorSheet = false
                                        editingEarning = null
                                        presetEarningCategory = draft.category
                                        presetEarningTruckId = data.selectedTruckId
                                        aiViewModel.applyEarningDraft(draft)
                                        showEarningSheet = true
                                    },
                                    onSmartSearchQueryChange = aiViewModel::updateSmartSearchQuery,
                                    onRunSmartSearch = { query ->
                                        aiViewModel.runSmartSearch(query, data)
                                    },
                                    onClearSmartSearch = aiViewModel::clearSmartSearch,
                                    onOpenMatchedExpense = { expense ->
                                        showAiAdvisorSheet = false
                                        editingExpense = expense
                                        showExpenseSheet = true
                                    },
                                    onOpenMatchedEarning = { earning ->
                                        showAiAdvisorSheet = false
                                        editingEarning = earning
                                        showEarningSheet = true
                                    },
                                    onOpenMatchedBill = { bill ->
                                        showAiAdvisorSheet = false
                                        editingBill = bill
                                        showBillSheet = true
                                    },
                                    onOpenMatchedTruck = { truck ->
                                        showAiAdvisorSheet = false
                                        editingTruck = truck
                                        showTruckSheet = true
                                    },
                                    onDismiss = { showAiAdvisorSheet = false },
                                )
                            }

                            if (showTruckSheet) {
                                TruckFormSheet(
                                    existingTruck = editingTruck,
                                    isSaving = isSaving,
                                    onDismiss = { showTruckSheet = false },
                                    onSave = { truck, isEdit ->
                                        viewModel.saveTruck(truck, isEdit) {
                                            showTruckSheet = false
                                        }
                                    },
                                    onDelete = { truckId ->
                                        viewModel.deleteTruck(truckId) {
                                            showTruckSheet = false
                                        }
                                    },
                                )
                            }

                            if (showBillSheet) {
                                BillFormSheet(
                                    existingBill = editingBill,
                                    trucks = data.trucks,
                                    isSaving = isSaving,
                                    onDismiss = { showBillSheet = false },
                                    onSave = { bill, isEdit ->
                                        viewModel.saveRecurringBill(bill, isEdit) {
                                            showBillSheet = false
                                        }
                                    },
                                    onDelete = { billId ->
                                        viewModel.deleteRecurringBill(billId) {
                                            showBillSheet = false
                                        }
                                    },
                                )
                            }

                            if (showMaintenanceSheet) {
                                MaintenanceFormSheet(
                                    existingItem = editingMaintenance,
                                    initialTruckId = data.selectedTruckId,
                                    trucks = data.trucks,
                                    truckLiveOdometers = data.truckLiveOdometers,
                                    isSaving = isSaving,
                                    onDismiss = { showMaintenanceSheet = false },
                                    onSave = { item, isEdit ->
                                        viewModel.saveMaintenanceItem(item, isEdit) {
                                            showMaintenanceSheet = false
                                        }
                                    },
                                    onDelete = { itemId ->
                                        viewModel.deleteMaintenanceItem(itemId) {
                                            showMaintenanceSheet = false
                                        }
                                    },
                                )
                            }

                            if (showReserveGoalsSheet) {
                                ReserveGoalsSheet(
                                    existingGoal = data.profitReservesSummary.goal,
                                    isSaving = isSaving,
                                    onDismiss = { showReserveGoalsSheet = false },
                                    onSave = { updatedGoal ->
                                        viewModel.saveFinancialGoal(updatedGoal) {
                                            showReserveGoalsSheet = false
                                        }
                                    },
                                )
                            }

                            if (showComplianceDocSheet) {
                                val currentEditDoc = editingComplianceDoc
                                LaunchedEffect(currentEditDoc?.id) {
                                    if (currentEditDoc != null && currentEditDoc.hasPhoto) {
                                        viewModel.loadComplianceDocPhoto(currentEditDoc)
                                    }
                                }
                                val cachedDocPhoto = currentEditDoc?.let { docPhotoCache[it.id] }
                                ComplianceDocFormSheet(
                                    existingDoc = currentEditDoc,
                                    initialTruckId = data.selectedTruckId,
                                    trucks = data.trucks,
                                    loadedPhotoBase64 = cachedDocPhoto,
                                    isLoadingPhoto = currentEditDoc?.id in loadingDocPhotoIds,
                                    isSaving = isSaving,
                                    onDismiss = { showComplianceDocSheet = false },
                                    onSave = { doc, photoBase64, isEdit, photoModified, syncToMaintenance ->
                                        viewModel.saveComplianceDoc(
                                            doc = doc,
                                            photoBase64 = photoBase64,
                                            isEdit = isEdit,
                                            photoModified = photoModified,
                                            syncToMaintenance = syncToMaintenance,
                                        ) {
                                            showComplianceDocSheet = false
                                        }
                                    },
                                    onDelete = { docId ->
                                        viewModel.deleteComplianceDoc(docId) {
                                            showComplianceDocSheet = false
                                        }
                                    },
                                )
                            }

                            // Full-screen lazy-loaded receipt photo viewer for a specific expense entry
                            val viewingExpense = viewingReceiptExpenseId?.let { id ->
                                data.expenses.firstOrNull { it.id == id }
                            }
                            LaunchedEffect(viewingExpense?.id) {
                                if (viewingExpense != null && viewingExpense.hasReceiptPhoto) {
                                    viewModel.loadExpenseReceipt(viewingExpense)
                                }
                            }
                            val viewingBase64 = viewingExpense?.let {
                                receiptCache[it.id] ?: it.receiptPhotoBase64
                            }
                            val isViewingReceiptLoading = viewingExpense?.id in loadingReceiptIds
                            if (viewingExpense != null && !viewingBase64.isNullOrBlank()) {
                                ReceiptPhotoViewerDialog(
                                    title = viewingExpense.title,
                                    subtitle = "${formatCurrency(viewingExpense.amountCents)} · ${formatDateShort(viewingExpense.expenseDateMillis)}",
                                    receiptPhotoBase64 = viewingBase64,
                                    onDismiss = { viewingReceiptExpenseId = null },
                                    onRetakeWithCamera = {
                                        viewingReceiptExpenseId = null
                                        startCameraCaptureForExpense(viewingExpense)
                                    },
                                    onRemovePhoto = {
                                        viewingReceiptExpenseId = null
                                        viewModel.attachExpenseReceipt(
                                            expenseId = viewingExpense.id,
                                            expenseTitle = viewingExpense.title,
                                            receiptPhotoBase64 = null,
                                        )
                                    },
                                )
                            } else if (viewingExpense != null && isViewingReceiptLoading) {
                                AlertDialog(
                                    onDismissRequest = { viewingReceiptExpenseId = null },
                                    title = { Text("Loading Receipt") },
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.5.dp,
                                            )
                                            Text("Fetching receipt photo…")
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { viewingReceiptExpenseId = null }) {
                                            Text(stringResource(R.string.action_cancel))
                                        }
                                    },
                                )
                            }

                            // Full-screen lazy-loaded cab-card document photo viewer
                            val viewingDoc = viewingComplianceDocId?.let { id ->
                                data.complianceDocs.firstOrNull { it.id == id }
                            }
                            LaunchedEffect(viewingDoc?.id) {
                                if (viewingDoc != null && viewingDoc.hasPhoto) {
                                    viewModel.loadComplianceDocPhoto(viewingDoc)
                                }
                            }
                            val viewingDocBase64 = viewingDoc?.let { docPhotoCache[it.id] }
                            val isViewingDocLoading = viewingDoc?.id in loadingDocPhotoIds
                            if (viewingDoc != null && !viewingDocBase64.isNullOrBlank()) {
                                val docSub = listOfNotNull(
                                    viewingDoc.truckName,
                                    viewingDoc.documentNumber?.takeIf { it.isNotBlank() }?.let { "#$it" },
                                    viewingDoc.expirationDateMillis?.let { "Exp ${formatDateShort(it)}" },
                                ).joinToString(" · ")
                                ReceiptPhotoViewerDialog(
                                    title = viewingDoc.title,
                                    subtitle = docSub,
                                    receiptPhotoBase64 = viewingDocBase64,
                                    onDismiss = { viewingComplianceDocId = null },
                                    onRetakeWithCamera = {
                                        viewingComplianceDocId = null
                                        startCameraCaptureForComplianceDoc(viewingDoc)
                                    },
                                    onRemovePhoto = {
                                        viewingComplianceDocId = null
                                        viewModel.attachComplianceDocPhoto(
                                            docId = viewingDoc.id,
                                            docTitle = viewingDoc.title,
                                            photoBase64 = null,
                                        )
                                    },
                                )
                            } else if (viewingDoc != null && isViewingDocLoading) {
                                AlertDialog(
                                    onDismissRequest = { viewingComplianceDocId = null },
                                    title = { Text("Loading Cab-Card Scan") },
                                    text = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(22.dp),
                                                strokeWidth = 2.5.dp,
                                            )
                                            Text("Fetching document photo…")
                                        }
                                    },
                                    confirmButton = {
                                        TextButton(onClick = { viewingComplianceDocId = null }) {
                                            Text(stringResource(R.string.action_cancel))
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }

    if (showAccountDialog) {
        if (isDemoMode) {
            AlertDialog(
                onDismissRequest = { showAccountDialog = false },
                title = { Text(stringResource(R.string.demo_mode_dialog_title)) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.demo_mode_dialog_body),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        enabled = !isDemoSigningIn,
                        onClick = {
                            showAccountDialog = false
                            isDemoSigningIn = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    isDemoSigningIn = false
                                },
                                onAuthError = { msg ->
                                    isDemoSigningIn = false
                                    viewModel.showMessage(msg)
                                },
                                scope = scope,
                                onAuthCancelled = {
                                    isDemoSigningIn = false
                                },
                            )
                        },
                        modifier = Modifier.testTag("demo_dialog_sign_in_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_in_with_google))
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = {
                            showAccountDialog = false
                            onSignedOut()
                        },
                        modifier = Modifier.testTag("demo_dialog_exit_button"),
                    ) {
                        Text(stringResource(R.string.demo_mode_exit_cta))
                    }
                },
            )
        } else {
            AlertDialog(
                onDismissRequest = { showAccountDialog = false },
                title = { Text("Account") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        currentUser?.displayName?.takeIf { it.isNotBlank() }?.let {
                            Text(text = it, style = MaterialTheme.typography.titleMedium)
                        }
                        currentUser?.email?.let {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Your trucks, expenses, and recurring monthly bills are securely synced to this Google account.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            showAccountDialog = false
                            signOutUser(
                                credentialManager = credentialManager,
                                scope = scope,
                                onSignOutComplete = onSignedOut,
                            )
                        },
                        modifier = Modifier.testTag("confirm_sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(R.string.sign_out))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showAccountDialog = false }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                },
            )
        }
    }
}

@Composable
private fun SlideUpToastBanner(message: String) {
    var visible by remember(message) { mutableStateOf(false) }
    LaunchedEffect(message) { visible = true }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(durationMillis = 160, easing = FastOutSlowInEasing)) +
            slideInVertically(tween(durationMillis = 180, easing = FastOutSlowInEasing)) { it / 2 },
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.inverseSurface,
            contentColor = MaterialTheme.colorScheme.inverseOnSurface,
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .testTag("toast_banner"),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = com.example.ui.theme.DieselEmeraldDark,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.inverseOnSurface,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
private fun DemoModeIndicatorBanner(
    isSigningIn: Boolean,
    onBannerClick: () -> Unit,
    onSignInClick: () -> Unit,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("demo_mode_banner"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(onClick = onBannerClick)
                    .padding(start = 16.dp, end = 8.dp),
            ) {
                Surface(
                    color = com.example.ui.theme.WarningAmber.copy(alpha = 0.2f),
                    contentColor = com.example.ui.theme.WarningAmber,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.border(
                        1.dp,
                        com.example.ui.theme.WarningAmber.copy(alpha = 0.45f),
                        RoundedCornerShape(8.dp),
                    ),
                ) {
                    Text(
                        text = stringResource(R.string.demo_mode_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.ExtraBold,
                        ),
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                    )
                }

                Text(
                    text = stringResource(R.string.demo_mode_banner_title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )

                TextButton(
                    onClick = onSignInClick,
                    enabled = !isSigningIn,
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("demo_banner_sign_in_button"),
                ) {
                    if (isSigningIn) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(15.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Login,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.demo_mode_sign_in_cta),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant,
            )
        }
    }
}

@Composable
private fun rememberIsDeviceOnline(context: Context): Boolean {
    val connectivityManager = remember(context) {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }

    fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return true
        return runCatching {
            val activeNetwork = cm.activeNetwork ?: return@runCatching false
            val caps = cm.getNetworkCapabilities(activeNetwork) ?: return@runCatching false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        }.getOrDefault(true)
    }

    var isOnline by remember(connectivityManager) { mutableStateOf(checkCurrentlyOnline()) }

    DisposableEffect(connectivityManager) {
        val cm = connectivityManager
        if (cm == null) {
            onDispose {}
        } else {
            val callback = object : ConnectivityManager.NetworkCallback() {
                override fun onAvailable(network: Network) {
                    isOnline = true
                }

                override fun onLost(network: Network) {
                    isOnline = checkCurrentlyOnline()
                }

                override fun onCapabilitiesChanged(
                    network: Network,
                    networkCapabilities: NetworkCapabilities,
                ) {
                    isOnline = networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                }
            }
            val registered = runCatching {
                cm.registerDefaultNetworkCallback(callback)
                true
            }.getOrDefault(false)
            onDispose {
                if (registered) {
                    runCatching { cm.unregisterNetworkCallback(callback) }
                }
            }
        }
    }
    return isOnline
}

@Composable
private fun OfflineQueueIndicatorBanner() {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("offline_queue_banner"),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.CloudOff,
                    contentDescription = "Offline mode active",
                    modifier = Modifier.size(18.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Offline Mode · Local Sync Queue Active",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "New fuel, loads, and DVIR entries save on-device and auto-sync when signal returns.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            HorizontalDivider(
                thickness = 1.dp,
                color = MaterialTheme.colorScheme.tertiary.copy(alpha = 0.25f),
            )
        }
    }
}

