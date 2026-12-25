package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatMaintenanceColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CatTiresColor
import com.example.ui.theme.DieselEmerald
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

enum class MaintenanceKind(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val accentColor: Color,
    val defaultExpenseCategory: ExpenseCategory,
) {
    PM_SERVICE(
        label = "PM Service",
        shortLabel = "PM",
        icon = Icons.Rounded.Build,
        accentColor = CatMaintenanceColor,
        defaultExpenseCategory = ExpenseCategory.MAINTENANCE,
    ),
    TIRES_BRAKES(
        label = "Tires & Brakes",
        shortLabel = "Tires",
        icon = Icons.Rounded.DirectionsCar,
        accentColor = CatTiresColor,
        defaultExpenseCategory = ExpenseCategory.TIRES,
    ),
    DOT_COMPLIANCE(
        label = "DOT Compliance",
        shortLabel = "DOT",
        icon = Icons.Rounded.VerifiedUser,
        accentColor = DieselEmerald,
        defaultExpenseCategory = ExpenseCategory.MAINTENANCE,
    ),
    PERMIT_RENEWAL(
        label = "Permits & Renewals",
        shortLabel = "Permits",
        icon = Icons.Rounded.Gavel,
        accentColor = CatPermitsColor,
        defaultExpenseCategory = ExpenseCategory.PERMITS_TAXES,
    );

    companion object {
        fun fromRaw(raw: String?): MaintenanceKind =
            entries.firstOrNull { it.name == raw } ?: PM_SERVICE
    }
}

enum class MaintenanceTrackingMode(val label: String) {
    MILEAGE("Mileage"),
    DATE("Date"),
    BOTH("Miles & Date");

    companion object {
        fun fromRaw(raw: String?): MaintenanceTrackingMode =
            entries.firstOrNull { it.name == raw } ?: MILEAGE
    }
}

enum class MaintenanceUrgency(val label: String, val sortPriority: Int) {
    OVERDUE("Overdue", 0),
    DUE_SOON("Due Soon", 1),
    OK("Good", 2),
    PAUSED("Paused", 3),
}

@Keep
@IgnoreExtraProperties
data class MaintenanceItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = FLEET_GENERAL_TRUCK_NAME,
    val title: String = "",
    val kind: String = MaintenanceKind.PM_SERVICE.name,
    val trackingMode: String = MaintenanceTrackingMode.MILEAGE.name,
    val expenseCategory: String = ExpenseCategory.MAINTENANCE.name,
    val intervalMiles: Long? = null,
    val lastServiceOdometer: Long? = null,
    val nextDueOdometer: Long? = null,
    val intervalMonths: Long? = null,
    val lastServiceDateMillis: Long? = null,
    val nextDueDateMillis: Long? = null,
    val estimatedCostCents: Long? = null,
    val vendor: String? = null,
    val notes: String? = null,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val kindEnum: MaintenanceKind
        get() = MaintenanceKind.fromRaw(kind)

    val trackingModeEnum: MaintenanceTrackingMode
        get() = MaintenanceTrackingMode.fromRaw(trackingMode)

    val expenseCategoryEnum: ExpenseCategory
        get() = ExpenseCategory.fromRaw(expenseCategory)

    val tracksMileage: Boolean
        get() = trackingModeEnum == MaintenanceTrackingMode.MILEAGE ||
            trackingModeEnum == MaintenanceTrackingMode.BOTH

    val tracksDate: Boolean
        get() = trackingModeEnum == MaintenanceTrackingMode.DATE ||
            trackingModeEnum == MaintenanceTrackingMode.BOTH
}

data class MaintenancePreset(
    val key: String,
    val title: String,
    val shortTitle: String,
    val subtitle: String,
    val kind: MaintenanceKind,
    val trackingMode: MaintenanceTrackingMode,
    val expenseCategory: ExpenseCategory,
    val intervalMiles: Long? = null,
    val intervalMonths: Long? = null,
    val estimatedCostCents: Long? = null,
    val starterPack: Boolean = false,
)

val TRUCKING_MAINTENANCE_PRESETS: List<MaintenancePreset> = listOf(
    MaintenancePreset(
        key = "oil_pm",
        title = "Engine Oil & Filter PM",
        shortTitle = "Oil PM (15k)",
        subtitle = "Every 15,000 mi · Oil, filters & grease",
        kind = MaintenanceKind.PM_SERVICE,
        trackingMode = MaintenanceTrackingMode.MILEAGE,
        expenseCategory = ExpenseCategory.MAINTENANCE,
        intervalMiles = 15_000L,
        estimatedCostCents = 45_000L,
        starterPack = true,
    ),
    MaintenancePreset(
        key = "fuel_filters",
        title = "Fuel & Water Separator Filters",
        shortTitle = "Fuel Filters",
        subtitle = "Every 15,000 mi · Primary & secondary",
        kind = MaintenanceKind.PM_SERVICE,
        trackingMode = MaintenanceTrackingMode.MILEAGE,
        expenseCategory = ExpenseCategory.MAINTENANCE,
        intervalMiles = 15_000L,
        estimatedCostCents = 14_000L,
        starterPack = true,
    ),
    MaintenancePreset(
        key = "tire_rotation",
        title = "Tire Rotation & Alignment Check",
        shortTitle = "Tires (25k)",
        subtitle = "Every 25,000 mi · Steer & drive wear",
        kind = MaintenanceKind.TIRES_BRAKES,
        trackingMode = MaintenanceTrackingMode.MILEAGE,
        expenseCategory = ExpenseCategory.TIRES,
        intervalMiles = 25_000L,
        estimatedCostCents = 22_000L,
        starterPack = true,
    ),
    MaintenancePreset(
        key = "dot_annual",
        title = "Annual DOT Safety Inspection",
        shortTitle = "Annual DOT",
        subtitle = "Every 12 mo · FMCSA 396.17 sticker",
        kind = MaintenanceKind.DOT_COMPLIANCE,
        trackingMode = MaintenanceTrackingMode.DATE,
        expenseCategory = ExpenseCategory.MAINTENANCE,
        intervalMonths = 12L,
        estimatedCostCents = 12_500L,
        starterPack = true,
    ),
    MaintenancePreset(
        key = "irp_tags",
        title = "IRP Apportioned Plates & Tags",
        shortTitle = "IRP Plates",
        subtitle = "Every 12 mo · Cab card & registration",
        kind = MaintenanceKind.PERMIT_RENEWAL,
        trackingMode = MaintenanceTrackingMode.DATE,
        expenseCategory = ExpenseCategory.PERMITS_TAXES,
        intervalMonths = 12L,
        estimatedCostCents = 175_000L,
        starterPack = true,
    ),
    MaintenancePreset(
        key = "hvut_2290",
        title = "IRS Form 2290 (HVUT)",
        shortTitle = "Form 2290",
        subtitle = "Annual · Heavy Vehicle Use Tax",
        kind = MaintenanceKind.PERMIT_RENEWAL,
        trackingMode = MaintenanceTrackingMode.DATE,
        expenseCategory = ExpenseCategory.PERMITS_TAXES,
        intervalMonths = 12L,
        estimatedCostCents = 55_000L,
        starterPack = true,
    ),
    MaintenancePreset(
        key = "brakes_air",
        title = "Brakes, Drums & Air Dryer Check",
        shortTitle = "Brakes (30k)",
        subtitle = "Every 30,000 mi · Chambers & pads",
        kind = MaintenanceKind.TIRES_BRAKES,
        trackingMode = MaintenanceTrackingMode.MILEAGE,
        expenseCategory = ExpenseCategory.REPAIRS,
        intervalMiles = 30_000L,
        estimatedCostCents = 18_000L,
        starterPack = false,
    ),
    MaintenancePreset(
        key = "dpf_clean",
        title = "DPF / DOC Filter Cleaning",
        shortTitle = "DPF (150k)",
        subtitle = "Every 150,000 mi · Aftertreatment PM",
        kind = MaintenanceKind.PM_SERVICE,
        trackingMode = MaintenanceTrackingMode.MILEAGE,
        expenseCategory = ExpenseCategory.MAINTENANCE,
        intervalMiles = 150_000L,
        estimatedCostCents = 75_000L,
        starterPack = false,
    ),
    MaintenancePreset(
        key = "insurance_renewal",
        title = "Commercial Truck Insurance Policy",
        shortTitle = "Insurance",
        subtitle = "Every 12 mo · Liability & cargo COI",
        kind = MaintenanceKind.PERMIT_RENEWAL,
        trackingMode = MaintenanceTrackingMode.DATE,
        expenseCategory = ExpenseCategory.INSURANCE,
        intervalMonths = 12L,
        estimatedCostCents = 115_000L,
        starterPack = false,
    ),
    MaintenancePreset(
        key = "dot_med_card",
        title = "DOT Medical Examiner Card",
        shortTitle = "Med Card",
        subtitle = "Every 24 mo · CDL physical renewal",
        kind = MaintenanceKind.DOT_COMPLIANCE,
        trackingMode = MaintenanceTrackingMode.DATE,
        expenseCategory = ExpenseCategory.OTHER,
        intervalMonths = 24L,
        estimatedCostCents = 12_000L,
        starterPack = false,
    ),
)

fun addMonthsToMillis(baseMillis: Long, months: Long): Long {
    val cal = Calendar.getInstance()
    cal.timeInMillis = baseMillis
    cal.add(Calendar.MONTH, months.toInt())
    return cal.timeInMillis
}

fun buildMaintenanceItemFromPreset(
    preset: MaintenancePreset,
    truckId: String,
    truckName: String,
    liveOdometerMiles: Long,
    nowMillis: Long = System.currentTimeMillis(),
): MaintenanceItem {
    val safeOdo = liveOdometerMiles.coerceAtLeast(0L)
    val nextOdo = if (preset.intervalMiles != null) {
        (safeOdo + preset.intervalMiles).coerceAtMost(5_500_000L)
    } else {
        null
    }
    val nextDate = if (preset.intervalMonths != null) {
        addMonthsToMillis(nowMillis, preset.intervalMonths)
    } else {
        null
    }
    return MaintenanceItem(
        truckId = truckId,
        truckName = truckName,
        title = preset.title,
        kind = preset.kind.name,
        trackingMode = preset.trackingMode.name,
        expenseCategory = preset.expenseCategory.name,
        intervalMiles = preset.intervalMiles,
        lastServiceOdometer = if (preset.intervalMiles != null && safeOdo > 0L) safeOdo else null,
        nextDueOdometer = nextOdo,
        intervalMonths = preset.intervalMonths,
        lastServiceDateMillis = if (preset.intervalMonths != null) nowMillis else null,
        nextDueDateMillis = nextDate,
        estimatedCostCents = preset.estimatedCostCents,
        active = true,
    )
}
