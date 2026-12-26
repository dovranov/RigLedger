package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.BusinessCenter
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.FactCheck
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber

enum class RoadQuickAction(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    LOG_FUEL(
        label = "Log Fuel",
        shortLabel = "Fuel",
        subtitle = "Diesel fill-up & IFTA gallons",
        icon = Icons.Rounded.LocalGasStation,
        accentColor = HighwayAmber,
    ),
    LOG_LOAD(
        label = "Log Load",
        shortLabel = "Load",
        subtitle = "Rate con or settlement earning",
        icon = Icons.Rounded.TrendingUp,
        accentColor = DieselEmerald,
    ),
    LOG_EXPENSE(
        label = "Log Expense",
        shortLabel = "Expense",
        subtitle = "Repairs, tolls, lumper, receipt",
        icon = Icons.Rounded.ReceiptLong,
        accentColor = CrimsonAlert,
    ),
    QUOTE_LOAD(
        label = "Quote Load",
        shortLabel = "Quote",
        subtitle = "Break-even CPM & profit check",
        icon = Icons.Rounded.Calculate,
        accentColor = CatPaymentColor,
    ),
    CAB_CARD_VAULT(
        label = "Cab-Card Vault",
        shortLabel = "Cab-Card",
        subtitle = "DOT inspection documents",
        icon = Icons.Rounded.FolderShared,
        accentColor = CatPermitsColor,
    ),
    DVIR_INSPECTION(
        label = "DVIR Check",
        shortLabel = "DVIR",
        subtitle = "Pre-trip / post-trip DOT log",
        icon = Icons.Rounded.FactCheck,
        accentColor = HighwayAmber,
    ),
    BROKERS_INVOICES(
        label = "Invoices",
        shortLabel = "Invoices",
        subtitle = "Broker AR aging & PDF bills",
        icon = Icons.Rounded.BusinessCenter,
        accentColor = CatDispatchColor,
    ),
    DRIVER_SETTLEMENTS(
        label = "Pay Stubs",
        shortLabel = "Pay Stubs",
        subtitle = "Weekly driver settlements",
        icon = Icons.Rounded.Payments,
        accentColor = DieselEmerald,
    ),
    MAINTENANCE_DOT(
        label = "PM & DOT",
        shortLabel = "PM & DOT",
        subtitle = "Oil, tires & inspection alerts",
        icon = Icons.Rounded.Build,
        accentColor = HighwayAmber,
    ),
    TAX_IFTA_REPORTS(
        label = "Tax & IFTA",
        shortLabel = "Tax/IFTA",
        subtitle = "Quarterly P&L & CSV/PDF",
        icon = Icons.Rounded.Assessment,
        accentColor = CatPaymentColor,
    ),
    IFTA_CALCULATOR(
        label = "IFTA Tax Calc",
        shortLabel = "IFTA Calc",
        subtitle = "State miles & fuel tax estimator",
        icon = Icons.Rounded.Map,
        accentColor = HighwayAmber,
    ),
    AI_HUB(
        label = "AI Copilot",
        shortLabel = "AI Hub",
        subtitle = "Chat, Maps stops & doc scan",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = CatDispatchColor,
    );

    companion object {
        fun fromRaw(raw: String?): RoadQuickAction? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class RoadHomeWidget(
    val label: String,
    val subtitle: String,
) {
    HERO_KPI("Net Profit & Cash Flow", "Gross load pay, expenses & net profit card"),
    NEEDS_ATTENTION("Urgent Alerts", "Overdue invoices, expiring docs & due bills"),
    CPM_SUMMARY("Break-Even CPM", "Live cost-per-mile & quick quote launch"),
    RESERVES_GOAL("Profit & Reserves", "Weekly goal & tax/maintenance vaults"),
    BROKERS_AGING("Broker Receivables", "Unpaid loads, aging & top paying lane"),
    CAB_CARD_VAULT("DOT Cab-Card Status", "Roadside readiness & doc expiration"),
    UPCOMING_BILLS("Upcoming Bills", "Monthly notes, insurance & ELD due dates"),
    RECENT_EXPENSES("Recent Expenses", "Quick look at latest logged receipts");

    companion object {
        fun fromRaw(raw: String?): RoadHomeWidget? =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) }
    }
}

enum class RoadModePreset(
    val label: String,
    val tagline: String,
    val defaultActions: List<RoadQuickAction>,
    val defaultWidgets: Set<RoadHomeWidget>,
    val defaultBigButtons: Boolean,
    val defaultPinnedTools: Set<String>,
) {
    SOLO_OTR(
        label = "OTR Solo",
        tagline = "Fast fuel, load, DVIR & cab-card access for highway runs",
        defaultActions = listOf(
            RoadQuickAction.DVIR_INSPECTION,
            RoadQuickAction.LOG_FUEL,
            RoadQuickAction.LOG_LOAD,
            RoadQuickAction.CAB_CARD_VAULT,
        ),
        defaultWidgets = setOf(
            RoadHomeWidget.HERO_KPI,
            RoadHomeWidget.NEEDS_ATTENTION,
            RoadHomeWidget.CPM_SUMMARY,
            RoadHomeWidget.CAB_CARD_VAULT,
            RoadHomeWidget.RECENT_EXPENSES,
        ),
        defaultBigButtons = false,
        defaultPinnedTools = setOf("dvir", "fleet", "brokers", "vault", "maintenance", "reports"),
    ),
    REGIONAL_LOCAL(
        label = "Regional",
        tagline = "Multi-drop loads, daily DVIR & rapid expense logging",
        defaultActions = listOf(
            RoadQuickAction.DVIR_INSPECTION,
            RoadQuickAction.LOG_LOAD,
            RoadQuickAction.LOG_FUEL,
            RoadQuickAction.LOG_EXPENSE,
        ),
        defaultWidgets = setOf(
            RoadHomeWidget.HERO_KPI,
            RoadHomeWidget.NEEDS_ATTENTION,
            RoadHomeWidget.CPM_SUMMARY,
            RoadHomeWidget.BROKERS_AGING,
            RoadHomeWidget.RECENT_EXPENSES,
        ),
        defaultBigButtons = true,
        defaultPinnedTools = setOf("dvir", "brokers", "fuel_calc", "bills", "reports"),
    ),
    SMALL_FLEET(
        label = "Small Fleet",
        tagline = "Driver settlements, broker AR & cash reserves",
        defaultActions = listOf(
            RoadQuickAction.DRIVER_SETTLEMENTS,
            RoadQuickAction.BROKERS_INVOICES,
            RoadQuickAction.LOG_LOAD,
            RoadQuickAction.TAX_IFTA_REPORTS,
        ),
        defaultWidgets = setOf(
            RoadHomeWidget.HERO_KPI,
            RoadHomeWidget.NEEDS_ATTENTION,
            RoadHomeWidget.RESERVES_GOAL,
            RoadHomeWidget.BROKERS_AGING,
            RoadHomeWidget.UPCOMING_BILLS,
        ),
        defaultBigButtons = false,
        defaultPinnedTools = setOf("driver_settlements", "brokers", "dvir", "reserves", "fleet"),
    ),
    DOT_ROADSIDE(
        label = "DOT Roadside",
        tagline = "One-tap DVIR log, cab-card packet & PM compliance",
        defaultActions = listOf(
            RoadQuickAction.DVIR_INSPECTION,
            RoadQuickAction.CAB_CARD_VAULT,
            RoadQuickAction.MAINTENANCE_DOT,
            RoadQuickAction.TAX_IFTA_REPORTS,
        ),
        defaultWidgets = setOf(
            RoadHomeWidget.NEEDS_ATTENTION,
            RoadHomeWidget.CAB_CARD_VAULT,
            RoadHomeWidget.HERO_KPI,
        ),
        defaultBigButtons = true,
        defaultPinnedTools = setOf("dvir", "vault", "maintenance", "fleet", "reports"),
    );

    fun toConfig(existingNote: String = ""): RoadModeConfig = RoadModeConfig(
        preset = this,
        quickActions = defaultActions,
        visibleWidgets = defaultWidgets,
        bigButtonCabMode = defaultBigButtons,
        pinnedToolRoutes = defaultPinnedTools,
        cabFocusNote = existingNote,
    )

    companion object {
        fun fromRaw(raw: String?): RoadModePreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SOLO_OTR
    }
}

data class RoadModeConfig(
    val preset: RoadModePreset = RoadModePreset.SOLO_OTR,
    val quickActions: List<RoadQuickAction> = RoadModePreset.SOLO_OTR.defaultActions,
    val visibleWidgets: Set<RoadHomeWidget> = RoadModePreset.SOLO_OTR.defaultWidgets,
    val bigButtonCabMode: Boolean = RoadModePreset.SOLO_OTR.defaultBigButtons,
    val pinnedToolRoutes: Set<String> = RoadModePreset.SOLO_OTR.defaultPinnedTools,
    val cabFocusNote: String = "",
) {
    val effectiveQuickActions: List<RoadQuickAction>
        get() = quickActions.distinct().take(6).ifEmpty { RoadModePreset.SOLO_OTR.defaultActions }

    val effectiveWidgets: Set<RoadHomeWidget>
        get() = visibleWidgets.ifEmpty { setOf(RoadHomeWidget.HERO_KPI) }
}
