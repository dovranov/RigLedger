package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatMaintenanceColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.DieselEmerald
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar

const val DEFAULT_FINANCIAL_GOAL_DOC_ID = "default"

enum class ReserveBucketType(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val icon: ImageVector,
    val accentColor: Color,
) {
    TAX(
        label = "IRS Quarterly Tax Vault",
        shortLabel = "Tax Vault",
        subtitle = "1040-ES & self-employment tax set-aside",
        icon = Icons.Rounded.AccountBalance,
        accentColor = CatPermitsColor,
    ),
    MAINTENANCE(
        label = "Maintenance & Tire Fund",
        shortLabel = "PM Reserve",
        subtitle = "Per-mile reserve for PM, tires & overhauls",
        icon = Icons.Rounded.Build,
        accentColor = CatMaintenanceColor,
    ),
    EMERGENCY(
        label = "Downtime & Emergency Fund",
        shortLabel = "Emergency",
        subtitle = "Safety runway for breakdowns & slow weeks",
        icon = Icons.Rounded.Shield,
        accentColor = DieselEmerald,
    ),
}

@Keep
@IgnoreExtraProperties
data class FinancialGoal(
    @DocumentId val id: String = DEFAULT_FINANCIAL_GOAL_DOC_ID,
    val userId: String = "",
    val presetKey: String = "solo_balanced",
    val weeklyProfitGoalCents: Long = 250_000L,
    val monthlyProfitGoalCents: Long = 1_000_000L,
    val taxReservePercent: Double = 25.0,
    val maintenanceReserveCentsPerMile: Long = 15L,
    val emergencyReservePercent: Double = 10.0,
    val taxGoalCents: Long = 500_000L,
    val maintenanceGoalCents: Long = 1_000_000L,
    val emergencyGoalCents: Long = 1_000_000L,
    val taxSavedCents: Long = 0L,
    val maintenanceSavedCents: Long = 0L,
    val emergencySavedCents: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val totalSavedReservesCents: Long
        get() = taxSavedCents + maintenanceSavedCents + emergencySavedCents

    val totalTargetReservesCents: Long
        get() = taxGoalCents + maintenanceGoalCents + emergencyGoalCents

    val maintenanceDollarsPerMile: Double
        get() = maintenanceReserveCentsPerMile / 100.0
}

data class FinancialGoalPreset(
    val key: String,
    val name: String,
    val shortName: String,
    val description: String,
    val weeklyProfitGoalCents: Long,
    val monthlyProfitGoalCents: Long,
    val taxReservePercent: Double,
    val maintenanceReserveCentsPerMile: Long,
    val emergencyReservePercent: Double,
    val taxGoalCents: Long,
    val maintenanceGoalCents: Long,
    val emergencyGoalCents: Long,
)

val OWNER_OPERATOR_GOAL_PRESETS: List<FinancialGoalPreset> = listOf(
    FinancialGoalPreset(
        key = "solo_balanced",
        name = "Solo Balanced",
        shortName = "Solo Balanced",
        description = "$2,500/wk · 25% Tax · $0.15/mi PM · 10% Emergency",
        weeklyProfitGoalCents = 250_000L,
        monthlyProfitGoalCents = 1_000_000L,
        taxReservePercent = 25.0,
        maintenanceReserveCentsPerMile = 15L,
        emergencyReservePercent = 10.0,
        taxGoalCents = 500_000L,
        maintenanceGoalCents = 1_000_000L,
        emergencyGoalCents = 1_000_000L,
    ),
    FinancialGoalPreset(
        key = "new_truck_shield",
        name = "Financed Rig Shield",
        shortName = "Rig Shield",
        description = "$3,000/wk · 25% Tax · $0.20/mi PM · 12% Emergency",
        weeklyProfitGoalCents = 300_000L,
        monthlyProfitGoalCents = 1_200_000L,
        taxReservePercent = 25.0,
        maintenanceReserveCentsPerMile = 20L,
        emergencyReservePercent = 12.0,
        taxGoalCents = 600_000L,
        maintenanceGoalCents = 1_500_000L,
        emergencyGoalCents = 1_200_000L,
    ),
    FinancialGoalPreset(
        key = "high_mile_growth",
        name = "High-Mile OTR",
        shortName = "High-Mile OTR",
        description = "$3,500/wk · 28% Tax · $0.18/mi PM · 10% Emergency",
        weeklyProfitGoalCents = 350_000L,
        monthlyProfitGoalCents = 1_400_000L,
        taxReservePercent = 28.0,
        maintenanceReserveCentsPerMile = 18L,
        emergencyReservePercent = 10.0,
        taxGoalCents = 800_000L,
        maintenanceGoalCents = 1_500_000L,
        emergencyGoalCents = 1_200_000L,
    ),
    FinancialGoalPreset(
        key = "paid_off_max",
        name = "Paid-Off Truck",
        shortName = "Paid-Off Rig",
        description = "$2,200/wk · 22% Tax · $0.12/mi PM · 8% Emergency",
        weeklyProfitGoalCents = 220_000L,
        monthlyProfitGoalCents = 900_000L,
        taxReservePercent = 22.0,
        maintenanceReserveCentsPerMile = 12L,
        emergencyReservePercent = 8.0,
        taxGoalCents = 450_000L,
        maintenanceGoalCents = 800_000L,
        emergencyGoalCents = 800_000L,
    ),
)

data class WeekWindowInfo(
    val startMillis: Long,
    val endMillis: Long,
    val dayOfWeekIndex: Int, // 1 = Mon .. 7 = Sun
    val rangeLabel: String,
)

fun currentWeekWindowInfo(nowMillis: Long = System.currentTimeMillis()): WeekWindowInfo {
    val startCal = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        firstDayOfWeek = Calendar.MONDAY
        val dow = get(Calendar.DAY_OF_WEEK)
        val daysSinceMonday = if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY)
        add(Calendar.DAY_OF_YEAR, -daysSinceMonday)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val endCal = (startCal.clone() as Calendar).apply {
        add(Calendar.DAY_OF_YEAR, 6)
        set(Calendar.HOUR_OF_DAY, 23)
        set(Calendar.MINUTE, 59)
        set(Calendar.SECOND, 59)
        set(Calendar.MILLISECOND, 999)
    }
    val todayCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val todayDow = todayCal.get(Calendar.DAY_OF_WEEK)
    val dayIndex = if (todayDow == Calendar.SUNDAY) 7 else (todayDow - Calendar.MONDAY + 1)
    val label = "${formatDateShort(startCal.timeInMillis)} – ${formatDateShort(endCal.timeInMillis)}"
    return WeekWindowInfo(
        startMillis = startCal.timeInMillis,
        endMillis = endCal.timeInMillis,
        dayOfWeekIndex = dayIndex.coerceIn(1, 7),
        rangeLabel = label,
    )
}

data class IrsQuarterDeadline(
    val label: String,
    val dueDateLabel: String,
    val daysRemaining: Long,
)

fun nextIrsEstimatedTaxDeadline(nowMillis: Long = System.currentTimeMillis()): IrsQuarterDeadline {
    val nowCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val year = nowCal.get(Calendar.YEAR)

    data class Candidate(val label: String, val y: Int, val monthZeroBased: Int, val day: Int)
    val candidates = listOf(
        Candidate("Q4 IRS 1040-ES", year, Calendar.JANUARY, 15),
        Candidate("Q1 IRS 1040-ES", year, Calendar.APRIL, 15),
        Candidate("Q2 IRS 1040-ES", year, Calendar.JUNE, 15),
        Candidate("Q3 IRS 1040-ES", year, Calendar.SEPTEMBER, 15),
        Candidate("Q4 IRS 1040-ES", year + 1, Calendar.JANUARY, 15),
    )

    val chosen = candidates.firstNotNullOf { c ->
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, c.y)
            set(Calendar.MONTH, c.monthZeroBased)
            set(Calendar.DAY_OF_MONTH, c.day)
            set(Calendar.HOUR_OF_DAY, 23)
            set(Calendar.MINUTE, 59)
            set(Calendar.SECOND, 59)
            set(Calendar.MILLISECOND, 0)
        }
        if (cal.timeInMillis >= nowMillis) {
            val days = ((cal.timeInMillis - nowMillis) + 86_399_999L) / 86_400_000L
            IrsQuarterDeadline(
                label = c.label,
                dueDateLabel = formatDateShort(cal.timeInMillis),
                daysRemaining = days.coerceAtLeast(0L),
            )
        } else {
            null
        }
    }
    return chosen
}
