package com.example.ui.search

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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.LocalShipping
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.data.ComplianceDoc
import com.example.data.ComplianceDocUrgency
import com.example.data.Earning
import com.example.data.Expense
import com.example.data.ExpenseCategory
import com.example.data.MaintenanceItem
import com.example.data.MaintenanceUrgency
import com.example.data.RecurringBill
import com.example.data.SettlementStatus
import com.example.data.Truck
import com.example.data.formatCurrency
import com.example.data.formatDateShort
import com.example.data.formatNumber
import com.example.data.formatOrdinalDay
import com.example.ui.MainTab
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.DieselEmeraldDark
import com.example.ui.theme.HighwayAmber
import com.example.ui.theme.MonoFontFamily
import com.example.viewmodel.FleetUiData
import java.util.Locale

private enum class SearchScope(val label: String) {
    ALL("All"),
    EXPENSES("Expenses"),
    EARNINGS("Loads"),
    VAULT("Cab-Card"),
    MAINTENANCE("PM & DOT"),
    BILLS("Bills"),
    FLEET("Fleet"),
}

@Composable
fun GlobalSearchDialog(
    data: FleetUiData,
    onDismiss: () -> Unit,
    onSelectExpense: (Expense) -> Unit,
    onSelectEarning: (Earning) -> Unit,
    onSelectMaintenance: (MaintenanceItem) -> Unit,
    onSelectComplianceDoc: (ComplianceDoc) -> Unit = {},
    onSelectBill: (RecurringBill) -> Unit,
    onSelectTruck: (Truck) -> Unit,
    onJumpToTab: (MainTab) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.ALL) }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val normalizedQuery = query.trim().lowercase(Locale.US)

    val matchedExpenses = remember(data.expenses, normalizedQuery, scope) {
        if (normalizedQuery.isEmpty() || (scope != SearchScope.ALL && scope != SearchScope.EXPENSES)) {
            emptyList()
        } else {
            data.expenses.filter { exp ->
                exp.title.lowercase(Locale.US).contains(normalizedQuery) ||
                    (exp.vendor?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    exp.categoryEnum.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    exp.truckName.lowercase(Locale.US).contains(normalizedQuery) ||
                    (exp.stateCode?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (exp.notes?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (normalizedQuery == "missing receipt" && exp.taxDeductible && !exp.hasReceiptPhoto) ||
                    (normalizedQuery == "fuel" && exp.categoryEnum == ExpenseCategory.FUEL)
            }.take(20)
        }
    }

    val matchedEarnings = remember(data.earnings, normalizedQuery, scope) {
        if (normalizedQuery.isEmpty() || (scope != SearchScope.ALL && scope != SearchScope.EARNINGS)) {
            emptyList()
        } else {
            data.earnings.filter { earn ->
                earn.title.lowercase(Locale.US).contains(normalizedQuery) ||
                    (earn.brokerOrClient?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (earn.loadNumber?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (earn.originState?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (earn.destinationState?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    earn.truckName.lowercase(Locale.US).contains(normalizedQuery) ||
                    earn.statusEnum.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    (earn.notes?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (normalizedQuery == "pending" && earn.statusEnum == SettlementStatus.PENDING)
            }.take(20)
        }
    }

    val matchedBills = remember(data.recurringBills, normalizedQuery, scope) {
        if (normalizedQuery.isEmpty() || (scope != SearchScope.ALL && scope != SearchScope.BILLS)) {
            emptyList()
        } else {
            data.recurringBills.filter { bill ->
                bill.title.lowercase(Locale.US).contains(normalizedQuery) ||
                    (bill.vendor?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    bill.categoryEnum.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    bill.truckName.lowercase(Locale.US).contains(normalizedQuery) ||
                    (normalizedQuery == "unpaid" && !bill.paidForMonth(data.activeMonthKey))
            }.take(12)
        }
    }

    val matchedTrucks = remember(data.trucks, normalizedQuery, scope) {
        if (normalizedQuery.isEmpty() || (scope != SearchScope.ALL && scope != SearchScope.FLEET)) {
            emptyList()
        } else {
            data.trucks.filter { truck ->
                truck.name.lowercase(Locale.US).contains(normalizedQuery) ||
                    (truck.make?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (truck.model?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (truck.unitNumber?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (truck.plateNumber?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (truck.vin?.lowercase(Locale.US)?.contains(normalizedQuery) == true)
            }.take(10)
        }
    }

    val matchedMaintenance = remember(data.maintenanceStatuses, normalizedQuery, scope) {
        if (normalizedQuery.isEmpty() || (scope != SearchScope.ALL && scope != SearchScope.MAINTENANCE)) {
            emptyList()
        } else {
            data.maintenanceStatuses.filter { status ->
                val item = status.item
                item.title.lowercase(Locale.US).contains(normalizedQuery) ||
                    item.truckName.lowercase(Locale.US).contains(normalizedQuery) ||
                    item.kindEnum.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    (item.vendor?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (item.notes?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    status.urgency.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    (normalizedQuery == "due" && (status.urgency == MaintenanceUrgency.OVERDUE || status.urgency == MaintenanceUrgency.DUE_SOON))
            }.take(15)
        }
    }

    val matchedComplianceDocs = remember(data.complianceVaultSummary.statuses, normalizedQuery, scope) {
        if (normalizedQuery.isEmpty() || (scope != SearchScope.ALL && scope != SearchScope.VAULT)) {
            emptyList()
        } else {
            data.complianceVaultSummary.statuses.filter { status ->
                val doc = status.doc
                doc.title.lowercase(Locale.US).contains(normalizedQuery) ||
                    doc.truckName.lowercase(Locale.US).contains(normalizedQuery) ||
                    doc.categoryEnum.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    (doc.documentNumber?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (doc.issuingAuthority?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    (doc.notes?.lowercase(Locale.US)?.contains(normalizedQuery) == true) ||
                    status.urgency.label.lowercase(Locale.US).contains(normalizedQuery) ||
                    (normalizedQuery == "cab card" && doc.roadsideRequired) ||
                    (normalizedQuery == "missing photo" && !doc.hasPhoto) ||
                    (normalizedQuery == "expired" && status.urgency == ComplianceDocUrgency.EXPIRED)
            }.take(15)
        }
    }

    val totalMatches = matchedExpenses.size + matchedEarnings.size + matchedComplianceDocs.size +
        matchedMaintenance.size + matchedBills.size + matchedTrucks.size

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .testTag("global_search_overlay"),
            color = MaterialTheme.colorScheme.background,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                ) {
                    // Search Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("global_search_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Close global search",
                            )
                        }
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = {
                                Text(
                                    text = stringResource(R.string.global_search_placeholder),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                            },
                            trailingIcon = {
                                if (query.isNotEmpty()) {
                                    IconButton(
                                        onClick = { query = "" },
                                        modifier = Modifier.testTag("global_search_clear_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = stringResource(R.string.cd_clear_search),
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(focusRequester)
                                .testTag("global_search_input"),
                        )
                    }

                    // Scope Filter Chips
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SearchScope.entries.forEach { item ->
                            FilterChip(
                                selected = scope == item,
                                onClick = { scope = item },
                                label = { Text(item.label) },
                                modifier = Modifier.testTag("global_search_scope_${item.name.lowercase()}"),
                            )
                        }
                    }

                    // Body: Quick Shortcuts (when empty) or Instant Grouped Results
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("global_search_results_list"),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (normalizedQuery.isEmpty()) {
                            item(key = "quick_filters_title") {
                                Text(
                                    text = "Quick Filters",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            item(key = "quick_filter_chips") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    AssistChip(
                                        onClick = {
                                            scope = SearchScope.EXPENSES
                                            query = "fuel"
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.LocalGasStation, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Fuel Stops") },
                                    )
                                    AssistChip(
                                        onClick = {
                                            scope = SearchScope.EARNINGS
                                            query = "pending"
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.TrendingUp, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Pending Loads") },
                                    )
                                    AssistChip(
                                        onClick = {
                                            scope = SearchScope.EXPENSES
                                            query = "missing receipt"
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.ReceiptLong, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Missing Receipts") },
                                    )
                                    AssistChip(
                                        onClick = {
                                            scope = SearchScope.BILLS
                                            query = "unpaid"
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.CalendarMonth, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Unpaid Bills") },
                                    )
                                    AssistChip(
                                        onClick = {
                                            scope = SearchScope.VAULT
                                            query = "missing photo"
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.FolderShared, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Missing Cab-Card Photos") },
                                    )
                                    AssistChip(
                                        onClick = {
                                            scope = SearchScope.MAINTENANCE
                                            query = "due"
                                        },
                                        leadingIcon = {
                                            Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(16.dp))
                                        },
                                        label = { Text("Due PM & DOT") },
                                    )
                                }
                            }

                            item(key = "quick_jump_title") {
                                Text(
                                    text = "Jump to Tool",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }

                            val tools = listOf(
                                Triple(MainTab.LOAD_QUOTE, "Trucking Cost Calculator, Load Quote & Fuel MPG", Icons.Rounded.Calculate),
                                Triple(MainTab.VAULT, "DOT Compliance Cab-Card Document Photo Vault", Icons.Rounded.FolderShared),
                                Triple(MainTab.BROKERS, "Broker Invoices, Aging Tracker & Lane Profitability", Icons.Rounded.Route),
                                Triple(MainTab.RESERVES, "Profit Reserves, Tax Buckets & Weekly Goals", Icons.Rounded.Savings),
                                Triple(MainTab.MAINTENANCE, "Preventive Maintenance & DOT Compliance", Icons.Rounded.VerifiedUser),
                                Triple(MainTab.REPORTS, "Tax, IFTA & P&L Reports", Icons.Rounded.Assessment),
                                Triple(MainTab.FUEL_CALC, "MPG & Fuel Cost Calculator", Icons.Rounded.Calculate),
                                Triple(MainTab.BILLS, "Monthly Bills & Commitments", Icons.Rounded.CalendarMonth),
                                Triple(MainTab.FLEET, "Fleet & Truck Profiles", Icons.Rounded.LocalShipping),
                            )
                            items(tools, key = { it.first.route }) { (tab, subtitle, icon) ->
                                SearchResultRow(
                                    icon = icon,
                                    accent = MaterialTheme.colorScheme.primary,
                                    title = stringResource(tab.labelRes),
                                    subtitle = subtitle,
                                    trailingValue = "Open",
                                    trailingColor = MaterialTheme.colorScheme.primary,
                                    onClick = {
                                        onDismiss()
                                        onJumpToTab(tab)
                                    },
                                    testTag = "global_search_jump_${tab.route}",
                                )
                            }
                        } else if (totalMatches == 0) {
                            item(key = "no_results") {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 12.dp),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Search,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(32.dp),
                                        )
                                        Text(
                                            text = "No matches for \"$query\"",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                        )
                                        Text(
                                            text = "Try searching by vendor, broker, state code (e.g. TX), truck name, or bill title.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        } else {
                            if (matchedEarnings.isNotEmpty()) {
                                item(key = "sec_earnings") {
                                    SearchSectionTitle("Loads & Earnings (${matchedEarnings.size})")
                                }
                                items(matchedEarnings, key = { "earn_${it.id}" }) { earning ->
                                    val sub = listOfNotNull(
                                        earning.brokerOrClient?.takeIf { it.isNotBlank() },
                                        earning.laneLabel,
                                        formatDateShort(earning.earningDateMillis),
                                        earning.statusEnum.label,
                                    ).joinToString(" · ")
                                    SearchResultRow(
                                        icon = Icons.Rounded.TrendingUp,
                                        accent = DieselEmerald,
                                        title = earning.title.ifBlank { earning.categoryEnum.label },
                                        subtitle = sub,
                                        trailingValue = "+${formatCurrency(earning.driverTakeHomeCents)}",
                                        trailingColor = DieselEmeraldDark,
                                        onClick = {
                                            onDismiss()
                                            onSelectEarning(earning)
                                        },
                                        testTag = "search_result_earning_${earning.id}",
                                    )
                                }
                            }

                            if (matchedExpenses.isNotEmpty()) {
                                item(key = "sec_expenses") {
                                    SearchSectionTitle("Expenses (${matchedExpenses.size})")
                                }
                                items(matchedExpenses, key = { "exp_${it.id}" }) { expense ->
                                    val sub = listOfNotNull(
                                        expense.vendor?.takeIf { it.isNotBlank() },
                                        expense.categoryEnum.shortLabel,
                                        expense.stateCode?.takeIf { it.isNotBlank() },
                                        formatDateShort(expense.expenseDateMillis),
                                    ).joinToString(" · ")
                                    SearchResultRow(
                                        icon = expense.categoryEnum.icon,
                                        accent = expense.categoryEnum.accentColor,
                                        title = expense.title.ifBlank { expense.categoryEnum.label },
                                        subtitle = sub,
                                        trailingValue = formatCurrency(expense.amountCents),
                                        trailingColor = MaterialTheme.colorScheme.onSurface,
                                        onClick = {
                                            onDismiss()
                                            onSelectExpense(expense)
                                        },
                                        testTag = "search_result_expense_${expense.id}",
                                    )
                                }
                            }

                            if (matchedComplianceDocs.isNotEmpty()) {
                                item(key = "sec_vault") {
                                    SearchSectionTitle("DOT Cab-Card Vault (${matchedComplianceDocs.size})")
                                }
                                items(matchedComplianceDocs, key = { "vault_${it.doc.id}" }) { status ->
                                    val doc = status.doc
                                    val urgencyColor = when (status.urgency) {
                                        ComplianceDocUrgency.EXPIRED -> CrimsonAlert
                                        ComplianceDocUrgency.EXPIRING_SOON -> HighwayAmber
                                        ComplianceDocUrgency.CURRENT, ComplianceDocUrgency.NO_EXPIRY -> DieselEmeraldDark
                                    }
                                    val sub = listOfNotNull(
                                        doc.truckName,
                                        doc.documentNumber?.takeIf { it.isNotBlank() }?.let { "#$it" },
                                        if (doc.hasPhoto) "Scan OK" else "No Photo",
                                    ).joinToString(" · ")
                                    SearchResultRow(
                                        icon = Icons.Rounded.FolderShared,
                                        accent = urgencyColor,
                                        title = doc.title,
                                        subtitle = sub,
                                        trailingValue = status.statusBadgeText,
                                        trailingColor = urgencyColor,
                                        onClick = {
                                            onDismiss()
                                            onSelectComplianceDoc(doc)
                                        },
                                        testTag = "search_result_vault_${doc.id}",
                                    )
                                }
                            }

                            if (matchedMaintenance.isNotEmpty()) {
                                item(key = "sec_maintenance") {
                                    SearchSectionTitle("PM & DOT Compliance (${matchedMaintenance.size})")
                                }
                                items(matchedMaintenance, key = { "maint_${it.item.id}" }) { status ->
                                    val item = status.item
                                    val urgencyColor = when (status.urgency) {
                                        MaintenanceUrgency.OVERDUE -> CrimsonAlert
                                        MaintenanceUrgency.DUE_SOON -> HighwayAmber
                                        MaintenanceUrgency.OK -> DieselEmeraldDark
                                        MaintenanceUrgency.PAUSED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    SearchResultRow(
                                        icon = item.kindEnum.icon,
                                        accent = item.kindEnum.accentColor,
                                        title = item.title,
                                        subtitle = "${item.truckName} · ${status.primaryDueText}",
                                        trailingValue = status.urgency.label,
                                        trailingColor = urgencyColor,
                                        onClick = {
                                            onDismiss()
                                            onSelectMaintenance(item)
                                        },
                                        testTag = "search_result_maintenance_${item.id}",
                                    )
                                }
                            }

                            if (matchedBills.isNotEmpty()) {
                                item(key = "sec_bills") {
                                    SearchSectionTitle("Recurring Bills (${matchedBills.size})")
                                }
                                items(matchedBills, key = { "bill_${it.id}" }) { bill ->
                                    val paid = bill.paidForMonth(data.activeMonthKey)
                                    val sub = listOfNotNull(
                                        bill.vendor?.takeIf { it.isNotBlank() },
                                        "Due ${formatOrdinalDay(bill.dueDayOfMonth)}",
                                        if (paid) "Paid" else "Unpaid",
                                    ).joinToString(" · ")
                                    SearchResultRow(
                                        icon = Icons.Rounded.CalendarMonth,
                                        accent = HighwayAmber,
                                        title = bill.title,
                                        subtitle = sub,
                                        trailingValue = formatCurrency(bill.amountCents),
                                        trailingColor = if (paid) DieselEmeraldDark else HighwayAmber,
                                        onClick = {
                                            onDismiss()
                                            onSelectBill(bill)
                                        },
                                        testTag = "search_result_bill_${bill.id}",
                                    )
                                }
                            }

                            if (matchedTrucks.isNotEmpty()) {
                                item(key = "sec_trucks") {
                                    SearchSectionTitle("Fleet Trucks (${matchedTrucks.size})")
                                }
                                items(matchedTrucks, key = { "truck_${it.id}" }) { truck ->
                                    val sub = listOfNotNull(
                                        truck.specLine.takeIf { it.isNotBlank() },
                                        truck.unitNumber?.takeIf { it.isNotBlank() }?.let { "Unit #$it" },
                                        if (truck.odometerMiles > 0L) "${formatNumber(truck.odometerMiles)} mi" else null,
                                    ).joinToString(" · ")
                                    SearchResultRow(
                                        icon = Icons.Rounded.LocalShipping,
                                        accent = CatPaymentColor,
                                        title = truck.name,
                                        subtitle = sub.ifBlank { "Active Truck" },
                                        trailingValue = if (truck.archived) "Archived" else "Active",
                                        trailingColor = if (truck.archived) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            CatFuelColor
                                        },
                                        onClick = {
                                            onDismiss()
                                            onSelectTruck(truck)
                                        },
                                        testTag = "search_result_truck_${truck.id}",
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp),
    )
}

@Composable
private fun SearchResultRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    trailingValue: String,
    trailingColor: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(19.dp),
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Text(
                text = trailingValue,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.Bold,
                ),
                color = trailingColor,
                maxLines = 1,
            )
        }
    }
}
