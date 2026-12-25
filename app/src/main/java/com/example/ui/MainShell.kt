package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Route
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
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
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.AiChatRole
import com.example.ai.AiHubTab
import com.example.auth.signOutUser
import com.example.data.Earning
import com.example.data.EarningCategory
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.FleetRepository
import com.example.data.MaintenanceItem
import com.example.data.RecurringBill
import com.example.data.ThemePreferenceStore
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.ui.ai.FleetAiAdvisorSheet
import com.example.ui.bills.BillsScreen
import com.example.ui.components.ReceiptPhotoViewerDialog
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.dashboard.OverviewScreen
import com.example.ui.earnings.EarningsScreen
import com.example.ui.expenses.ExpensesLedgerScreen
import com.example.ui.fleet.FleetScreen
import com.example.ui.fuel.FuelCalculatorScreen
import com.example.ui.maintenance.MaintenanceScreen
import com.example.ui.quote.LoadQuoteScreen
import com.example.ui.reports.ReportsScreen
import com.example.ui.search.GlobalSearchDialog
import com.example.ui.sheets.BillFormSheet
import com.example.ui.sheets.EarningFormSheet
import com.example.ui.sheets.ExpenseFormSheet
import com.example.ui.sheets.MaintenanceFormSheet
import com.example.ui.sheets.TruckFormSheet
import com.example.viewmodel.FleetAiViewModel
import com.example.viewmodel.FleetViewModel
import com.example.viewmodel.UiState
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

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
    LOAD_QUOTE("load_quote", R.string.nav_load_quote, R.string.nav_short_quote, Icons.Rounded.Route, Icons.Outlined.Route, isPrimaryBottomNav = true),
    MAINTENANCE("maintenance", R.string.nav_maintenance, R.string.nav_maintenance, Icons.Rounded.VerifiedUser, Icons.Outlined.VerifiedUser),
    BILLS("bills", R.string.nav_bills, R.string.nav_bills, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
    FLEET("fleet", R.string.nav_fleet, R.string.nav_fleet, Icons.Rounded.LocalShipping, Icons.Outlined.LocalShipping),
    FUEL_CALC("fuel_calc", R.string.nav_fuel_calc, R.string.nav_fuel_calc, Icons.Rounded.Calculate, Icons.Outlined.Calculate),
    REPORTS("reports", R.string.nav_reports, R.string.nav_reports, Icons.Rounded.Assessment, Icons.Outlined.Assessment),
}

private val PRIMARY_BOTTOM_TABS = MainTab.entries.filter { it.isPrimaryBottomNav }
private val SECONDARY_MENU_TABS = MainTab.entries.filter { !it.isPrimaryBottomNav }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShell(
    currentUser: FirebaseUser,
    onSignedOut: () -> Unit,
    isDarkTheme: Boolean = false,
    isUsingSystemTheme: Boolean = true,
    onToggleDarkTheme: (Boolean) -> Unit = {},
) {
    val currentUserId = currentUser.uid
    val viewModel: FleetViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                FleetViewModel(FleetRepository(db), currentUserId)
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
    val receiptParseState by aiViewModel.receiptParseState.collectAsStateWithLifecycle()
    val earningPrefillDraft by aiViewModel.earningPrefillDraft.collectAsStateWithLifecycle()
    val advisorState by aiViewModel.advisorState.collectAsStateWithLifecycle()
    val documentState by aiViewModel.documentState.collectAsStateWithLifecycle()
    val smartSearchState by aiViewModel.smartSearchState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefStore = remember(context) { ThemePreferenceStore(context) }
    val isOverviewRoadView by prefStore.overviewRoadViewFlow.collectAsStateWithLifecycle(initialValue = false)

    var selectedTab by rememberSaveable { mutableStateOf(MainTab.OVERVIEW) }
    var showNavDropdown by remember { mutableStateOf(false) }
    var showGlobalSearch by remember { mutableStateOf(false) }
    var showAccountDialog by remember { mutableStateOf(false) }
    var showAiAdvisorSheet by remember { mutableStateOf(false) }
    var aiHubInitialTab by remember { mutableStateOf(AiHubTab.CHAT) }
    var aiHubInitialRole by remember { mutableStateOf<AiChatRole?>(null) }

    // Modal sheet states
    var showExpenseSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<Expense?>(null) }
    var presetExpenseCategory by remember { mutableStateOf(ExpenseCategory.FUEL) }
    var presetExpenseTruckId by remember { mutableStateOf<String?>(null) }

    var showEarningSheet by remember { mutableStateOf(false) }
    var editingEarning by remember { mutableStateOf<Earning?>(null) }
    var presetEarningCategory by remember { mutableStateOf(EarningCategory.FREIGHT_LOAD) }
    var presetEarningTruckId by remember { mutableStateOf<String?>(null) }

    var showTruckSheet by remember { mutableStateOf(false) }
    var editingTruck by remember { mutableStateOf<Truck?>(null) }

    var showBillSheet by remember { mutableStateOf(false) }
    var editingBill by remember { mutableStateOf<RecurringBill?>(null) }

    var showMaintenanceSheet by remember { mutableStateOf(false) }
    var editingMaintenance by remember { mutableStateOf<MaintenanceItem?>(null) }

    // Direct camera receipt capture & full-screen viewer for specific expense entries
    var cameraTargetExpense by remember { mutableStateOf<Expense?>(null) }
    var viewingReceiptExpenseId by remember { mutableStateOf<String?>(null) }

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
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                ),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.LocalShipping,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(selectedTab.labelRes),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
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

                    // Combined Upper-Right More Tools & Profile Dropdown Menu
                    val isSecondaryTabActive = !selectedTab.isPrimaryBottomNav
                    Box(modifier = Modifier.padding(end = 6.dp)) {
                        Surface(
                            onClick = { showNavDropdown = true },
                            shape = RoundedCornerShape(24.dp),
                            color = if (isSecondaryTabActive) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHigh
                            },
                            modifier = Modifier
                                .border(
                                    1.dp,
                                    if (isSecondaryTabActive) {
                                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    },
                                    RoundedCornerShape(24.dp),
                                )
                                .testTag("account_menu_button"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(
                                    start = 10.dp,
                                    end = 6.dp,
                                    top = 6.dp,
                                    bottom = 6.dp,
                                ),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Menu,
                                    contentDescription = "Open navigation and profile menu",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primaryContainer),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    val initial = currentUser.displayName?.firstOrNull()?.uppercaseChar()
                                        ?: currentUser.email?.firstOrNull()?.uppercaseChar()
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
                                Icon(
                                    imageVector = Icons.Rounded.ExpandMore,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp),
                                )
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
                            // Profile Header inside Dropdown
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 10.dp),
                            ) {
                                Text(
                                    text = currentUser.displayName?.takeIf { it.isNotBlank() } ?: "RigLedger Driver",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                currentUser.email?.let { email ->
                                    Text(
                                        text = email,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            // Secondary Tools: Bills, Fleet, MPG & Fuel Calc, Tax & IFTA Reports
                            Text(
                                text = "TOOLS & MORE",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
                            )
                            SECONDARY_MENU_TABS.forEach { tab ->
                                val isSelected = selectedTab == tab
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                        )
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = if (isSelected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = null,
                                            tint = if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                        )
                                    },
                                    trailingIcon = if (isSelected) {
                                        {
                                            Icon(
                                                imageVector = Icons.Rounded.Check,
                                                contentDescription = "Current section",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(18.dp),
                                            )
                                        }
                                    } else {
                                        null
                                    },
                                    onClick = {
                                        selectedTab = tab
                                        showNavDropdown = false
                                    },
                                    modifier = Modifier
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                                            } else {
                                                androidx.compose.ui.graphics.Color.Transparent
                                            }
                                        )
                                        .testTag("nav_menu_${tab.route}"),
                                )
                            }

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

                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                            // Profile & Sign Out item
                            DropdownMenuItem(
                                text = { Text("Profile & Sign Out") },
                                leadingIcon = {
                                    Icon(
                                        imageVector = Icons.Rounded.AccountCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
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
                    if (selectedTab != MainTab.REPORTS && selectedTab != MainTab.LOAD_QUOTE) {
                        val isEarningsTab = selectedTab == MainTab.EARNINGS
                        ExtendedFloatingActionButton(
                            onClick = {
                                when (selectedTab) {
                                    MainTab.EARNINGS -> openNewEarning(EarningCategory.FREIGHT_LOAD, null)
                                    MainTab.MAINTENANCE -> {
                                        editingMaintenance = null
                                        showMaintenanceSheet = true
                                    }
                                    MainTab.BILLS -> {
                                        editingBill = null
                                        showBillSheet = true
                                    }
                                    MainTab.FLEET -> {
                                        editingTruck = null
                                        showTruckSheet = true
                                    }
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
                                    imageVector = if (selectedTab == MainTab.FUEL_CALC) {
                                        Icons.Rounded.LocalGasStation
                                    } else {
                                        Icons.Rounded.Add
                                    },
                                    contentDescription = null,
                                )
                            },
                            text = {
                                Text(
                                    text = when (selectedTab) {
                                        MainTab.EARNINGS -> stringResource(R.string.action_log_earning)
                                        MainTab.MAINTENANCE -> stringResource(R.string.action_add_maintenance)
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
                            when (selectedTab) {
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
                                    },
                                    onLogBillPaid = { bill -> viewModel.logBillPaid(bill, data.trucks) },
                                    onOpenAllExpenses = { selectedTab = MainTab.EXPENSES },
                                    onOpenEarnings = { selectedTab = MainTab.EARNINGS },
                                    onOpenBills = { selectedTab = MainTab.BILLS },
                                    onOpenFleet = { selectedTab = MainTab.FLEET },
                                    onOpenFuelCalculator = { selectedTab = MainTab.FUEL_CALC },
                                    onOpenReports = { selectedTab = MainTab.REPORTS },
                                    onOpenLoadQuote = { selectedTab = MainTab.LOAD_QUOTE },
                                    onOpenMaintenance = { selectedTab = MainTab.MAINTENANCE },
                                    onSelectPeriodMode = viewModel::selectPeriodMode,
                                    isRoadView = isOverviewRoadView,
                                    onToggleRoadView = { enabled ->
                                        scope.launch { prefStore.setOverviewRoadView(enabled) }
                                    },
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
                                    },
                                    onAddExpenseClick = {
                                        openNewExpense(
                                            data.selectedCategory ?: ExpenseCategory.FUEL,
                                            data.selectedTruckId,
                                        )
                                    },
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

                                MainTab.LOAD_QUOTE -> LoadQuoteScreen(
                                    data = data,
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
                                    onShowMessage = viewModel::showMessage,
                                )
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
                            if (showExpenseSheet) {
                                ExpenseFormSheet(
                                    existingExpense = editingExpense,
                                    initialCategory = presetExpenseCategory,
                                    initialTruckId = presetExpenseTruckId,
                                    trucks = data.trucks,
                                    isSaving = isSaving,
                                    receiptParseState = receiptParseState,
                                    onScanReceiptBitmap = aiViewModel::parseReceiptImage,
                                    onQuickParseNote = aiViewModel::parseExpenseNote,
                                    onConsumeParseState = aiViewModel::resetReceiptParseState,
                                    onDismiss = {
                                        aiViewModel.resetReceiptParseState()
                                        showExpenseSheet = false
                                    },
                                    onSave = { expense, isEdit ->
                                        viewModel.saveExpense(expense, isEdit) {
                                            aiViewModel.resetReceiptParseState()
                                            showExpenseSheet = false
                                        }
                                    },
                                    onDelete = { expenseId ->
                                        viewModel.deleteExpense(expenseId) {
                                            aiViewModel.resetReceiptParseState()
                                            showExpenseSheet = false
                                        }
                                    },
                                )
                            }

                            if (showEarningSheet) {
                                EarningFormSheet(
                                    existingEarning = editingEarning,
                                    initialCategory = presetEarningCategory,
                                    initialTruckId = presetEarningTruckId,
                                    trucks = data.trucks,
                                    isSaving = isSaving,
                                    prefillDraft = earningPrefillDraft,
                                    onConsumePrefill = aiViewModel::clearEarningDraft,
                                    onDismiss = {
                                        aiViewModel.clearEarningDraft()
                                        showEarningSheet = false
                                    },
                                    onSave = { earning, isEdit ->
                                        viewModel.saveEarning(earning, isEdit) {
                                            aiViewModel.clearEarningDraft()
                                            showEarningSheet = false
                                        }
                                    },
                                    onDelete = { earningId ->
                                        viewModel.deleteEarning(earningId) {
                                            aiViewModel.clearEarningDraft()
                                            showEarningSheet = false
                                        }
                                    },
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

                            // Full-screen receipt photo viewer for a specific expense entry
                            val viewingExpense = viewingReceiptExpenseId?.let { id ->
                                data.expenses.firstOrNull { it.id == id }
                            }
                            val viewingBase64 = viewingExpense?.receiptPhotoBase64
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
                            }
                        }
                    }
                }
            }

    if (showAccountDialog) {
        AlertDialog(
            onDismissRequest = { showAccountDialog = false },
            title = { Text("Account") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    currentUser.displayName?.takeIf { it.isNotBlank() }?.let {
                        Text(text = it, style = MaterialTheme.typography.titleMedium)
                    }
                    currentUser.email?.let {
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
