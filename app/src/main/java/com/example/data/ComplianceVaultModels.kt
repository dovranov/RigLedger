package com.example.data

import androidx.annotation.Keep
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.LocalGasStation
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CatFuelColor
import com.example.ui.theme.CatInsuranceColor
import com.example.ui.theme.CatMaintenanceColor
import com.example.ui.theme.CatOtherColor
import com.example.ui.theme.CatPaymentColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CatRepairsColor
import com.example.ui.theme.CatTiresColor
import com.example.ui.theme.DieselEmerald
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.concurrent.TimeUnit

const val COMPLIANCE_EXPIRING_SOON_DAYS = 30L

enum class ComplianceDocCategory(
    val label: String,
    val shortLabel: String,
    val icon: ImageVector,
    val accentColor: Color,
    val isDriverCredential: Boolean,
    val defaultRoadsideRequired: Boolean,
    val defaultRenewalMonths: Int?,
    val linkedMaintenanceKind: MaintenanceKind?,
) {
    CDL_LICENSE(
        label = "Commercial Driver's License (CDL)",
        shortLabel = "CDL",
        icon = Icons.Rounded.Badge,
        accentColor = CatPaymentColor,
        isDriverCredential = true,
        defaultRoadsideRequired = true,
        defaultRenewalMonths = 48,
        linkedMaintenanceKind = MaintenanceKind.DOT_COMPLIANCE,
    ),
    MEDICAL_CARD(
        label = "DOT Medical Card",
        shortLabel = "Med Card",
        icon = Icons.Rounded.HealthAndSafety,
        accentColor = DieselEmerald,
        isDriverCredential = true,
        defaultRoadsideRequired = true,
        defaultRenewalMonths = 24,
        linkedMaintenanceKind = MaintenanceKind.DOT_COMPLIANCE,
    ),
    INSURANCE_COI(
        label = "Insurance Certificate (COI)",
        shortLabel = "Insurance",
        icon = Icons.Rounded.Security,
        accentColor = CatInsuranceColor,
        isDriverCredential = false,
        defaultRoadsideRequired = true,
        defaultRenewalMonths = 12,
        linkedMaintenanceKind = MaintenanceKind.PERMIT_RENEWAL,
    ),
    CAB_CARD_IRP(
        label = "Cab Card / IRP Registration",
        shortLabel = "Cab Card",
        icon = Icons.Rounded.DirectionsCar,
        accentColor = CatMaintenanceColor,
        isDriverCredential = false,
        defaultRoadsideRequired = true,
        defaultRenewalMonths = 12,
        linkedMaintenanceKind = MaintenanceKind.PERMIT_RENEWAL,
    ),
    IFTA_LICENSE(
        label = "IFTA License & Decal",
        shortLabel = "IFTA",
        icon = Icons.Rounded.LocalGasStation,
        accentColor = CatFuelColor,
        isDriverCredential = false,
        defaultRoadsideRequired = true,
        defaultRenewalMonths = 12,
        linkedMaintenanceKind = MaintenanceKind.PERMIT_RENEWAL,
    ),
    DOT_INSPECTION(
        label = "Annual DOT Inspection",
        shortLabel = "DOT Insp.",
        icon = Icons.Rounded.VerifiedUser,
        accentColor = CatTiresColor,
        isDriverCredential = false,
        defaultRoadsideRequired = true,
        defaultRenewalMonths = 12,
        linkedMaintenanceKind = MaintenanceKind.DOT_COMPLIANCE,
    ),
    MC_AUTHORITY(
        label = "MC / USDOT Authority",
        shortLabel = "MC Auth",
        icon = Icons.Rounded.Gavel,
        accentColor = CatDispatchColor,
        isDriverCredential = false,
        defaultRoadsideRequired = false,
        defaultRenewalMonths = 24,
        linkedMaintenanceKind = MaintenanceKind.PERMIT_RENEWAL,
    ),
    UCR_PERMIT(
        label = "UCR / 2290 / State Permit",
        shortLabel = "Permits",
        icon = Icons.Rounded.Public,
        accentColor = CatPermitsColor,
        isDriverCredential = false,
        defaultRoadsideRequired = false,
        defaultRenewalMonths = 12,
        linkedMaintenanceKind = MaintenanceKind.PERMIT_RENEWAL,
    ),
    HAZMAT_TWIC(
        label = "HazMat / TWIC Card",
        shortLabel = "TWIC",
        icon = Icons.Rounded.WarningAmber,
        accentColor = CatRepairsColor,
        isDriverCredential = true,
        defaultRoadsideRequired = false,
        defaultRenewalMonths = 60,
        linkedMaintenanceKind = MaintenanceKind.DOT_COMPLIANCE,
    ),
    OTHER_DOC(
        label = "Other Compliance Doc",
        shortLabel = "Other",
        icon = Icons.Rounded.Description,
        accentColor = CatOtherColor,
        isDriverCredential = false,
        defaultRoadsideRequired = false,
        defaultRenewalMonths = 12,
        linkedMaintenanceKind = null,
    );

    companion object {
        fun fromRaw(raw: String?): ComplianceDocCategory =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: OTHER_DOC
    }
}

enum class ComplianceDocUrgency(val label: String, val sortRank: Int) {
    EXPIRED("Expired", 0),
    EXPIRING_SOON("Expiring Soon", 1),
    CURRENT("Current", 2),
    NO_EXPIRY("On File", 3),
}

@Keep
@IgnoreExtraProperties
data class ComplianceDoc(
    @DocumentId val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = FLEET_GENERAL_TRUCK_NAME,
    val category: String = ComplianceDocCategory.CAB_CARD_IRP.name,
    val title: String = "",
    val documentNumber: String? = null,
    val issuingAuthority: String? = null,
    val issueDateMillis: Long? = null,
    val expirationDateMillis: Long? = null,
    val roadsideRequired: Boolean = true,
    val hasPhoto: Boolean = false,
    val notes: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val categoryEnum: ComplianceDocCategory
        get() = ComplianceDocCategory.fromRaw(category)
}

data class ComplianceDocStatusItem(
    val doc: ComplianceDoc,
    val urgency: ComplianceDocUrgency,
    val daysRemaining: Long?,
    val statusBadgeText: String,
    val expirySummaryText: String,
    val needsPhotoWarning: Boolean,
)

data class ComplianceVaultSummary(
    val statuses: List<ComplianceDocStatusItem> = emptyList(),
    val totalCount: Int = 0,
    val roadsideTotalCount: Int = 0,
    val roadsideReadyCount: Int = 0,
    val expiredCount: Int = 0,
    val expiringSoonCount: Int = 0,
    val missingPhotoCount: Int = 0,
    val roadsideMissingPhotoCount: Int = 0,
    val photosAttachedCount: Int = 0,
    val readinessScorePercent: Int = 0,
    val nextExpiringItem: ComplianceDocStatusItem? = null,
) {
    val urgentCount: Int
        get() = expiredCount + expiringSoonCount
}

data class ComplianceDocPreset(
    val id: String,
    val title: String,
    val shortLabel: String,
    val category: ComplianceDocCategory,
    val defaultIssuingAuthority: String,
    val renewalMonths: Int?,
    val truckSpecific: Boolean,
    val roadsideRequired: Boolean,
    val starterPack: Boolean,
    val helperSubtitle: String,
)

val CAB_CARD_DOC_PRESETS: List<ComplianceDocPreset> = listOf(
    ComplianceDocPreset(
        id = "preset_cdl",
        title = "Commercial Driver's License (CDL)",
        shortLabel = "CDL",
        category = ComplianceDocCategory.CDL_LICENSE,
        defaultIssuingAuthority = "State DMV / DPS",
        renewalMonths = 48,
        truckSpecific = false,
        roadsideRequired = true,
        starterPack = true,
        helperSubtitle = "Class A CDL front & endorsements",
    ),
    ComplianceDocPreset(
        id = "preset_med_card",
        title = "DOT Medical Examiner's Card",
        shortLabel = "DOT Med Card",
        category = ComplianceDocCategory.MEDICAL_CARD,
        defaultIssuingAuthority = "FMCSA Certified Examiner",
        renewalMonths = 24,
        truckSpecific = false,
        roadsideRequired = true,
        starterPack = true,
        helperSubtitle = "MCSA-5876 physical card",
    ),
    ComplianceDocPreset(
        id = "preset_insurance_coi",
        title = "Commercial Auto Insurance (COI)",
        shortLabel = "Insurance COI",
        category = ComplianceDocCategory.INSURANCE_COI,
        defaultIssuingAuthority = "Commercial Insurer",
        renewalMonths = 12,
        truckSpecific = false,
        roadsideRequired = true,
        starterPack = true,
        helperSubtitle = "Liability & cargo proof of coverage",
    ),
    ComplianceDocPreset(
        id = "preset_cab_card_irp",
        title = "Cab Card / IRP Apportioned Reg.",
        shortLabel = "IRP Cab Card",
        category = ComplianceDocCategory.CAB_CARD_IRP,
        defaultIssuingAuthority = "Base State IRP",
        renewalMonths = 12,
        truckSpecific = true,
        roadsideRequired = true,
        starterPack = true,
        helperSubtitle = "Vehicle registration & weight card",
    ),
    ComplianceDocPreset(
        id = "preset_ifta_license",
        title = "IFTA Fuel Tax License",
        shortLabel = "IFTA License",
        category = ComplianceDocCategory.IFTA_LICENSE,
        defaultIssuingAuthority = "Base Jurisdiction IFTA",
        renewalMonths = 12,
        truckSpecific = false,
        roadsideRequired = true,
        starterPack = true,
        helperSubtitle = "Annual IFTA cab copy & decals",
    ),
    ComplianceDocPreset(
        id = "preset_annual_dot",
        title = "Annual DOT Vehicle Inspection",
        shortLabel = "Annual DOT",
        category = ComplianceDocCategory.DOT_INSPECTION,
        defaultIssuingAuthority = "DOT Certified Inspector",
        renewalMonths = 12,
        truckSpecific = true,
        roadsideRequired = true,
        starterPack = true,
        helperSubtitle = "FMCSA 396.17 inspection report",
    ),
    ComplianceDocPreset(
        id = "preset_mc_authority",
        title = "MC / USDOT Operating Authority",
        shortLabel = "MC Authority",
        category = ComplianceDocCategory.MC_AUTHORITY,
        defaultIssuingAuthority = "FMCSA",
        renewalMonths = 24,
        truckSpecific = false,
        roadsideRequired = false,
        starterPack = true,
        helperSubtitle = "MC certificate & MCS-150 biennial",
    ),
    ComplianceDocPreset(
        id = "preset_ucr_2290",
        title = "Form 2290 HVUT Stamped Schedule 1",
        shortLabel = "Form 2290",
        category = ComplianceDocCategory.UCR_PERMIT,
        defaultIssuingAuthority = "IRS",
        renewalMonths = 12,
        truckSpecific = true,
        roadsideRequired = false,
        starterPack = false,
        helperSubtitle = "Heavy Vehicle Use Tax receipt",
    ),
    ComplianceDocPreset(
        id = "preset_ucr_annual",
        title = "UCR Annual Registration Receipt",
        shortLabel = "UCR Permit",
        category = ComplianceDocCategory.UCR_PERMIT,
        defaultIssuingAuthority = "UCR Plan",
        renewalMonths = 12,
        truckSpecific = false,
        roadsideRequired = false,
        starterPack = false,
        helperSubtitle = "Unified Carrier Registration proof",
    ),
    ComplianceDocPreset(
        id = "preset_twic",
        title = "TWIC / HazMat Endorsement",
        shortLabel = "TWIC Card",
        category = ComplianceDocCategory.HAZMAT_TWIC,
        defaultIssuingAuthority = "TSA",
        renewalMonths = 60,
        truckSpecific = false,
        roadsideRequired = false,
        starterPack = false,
        helperSubtitle = "Port & secure facility access card",
    ),
    ComplianceDocPreset(
        id = "preset_eld_cab_card",
        title = "ELD Cab Card & Malfunction Sheet",
        shortLabel = "ELD Cab Card",
        category = ComplianceDocCategory.OTHER_DOC,
        defaultIssuingAuthority = "ELD Provider",
        renewalMonths = null,
        truckSpecific = true,
        roadsideRequired = true,
        starterPack = false,
        helperSubtitle = "Required in-cab ELD transfer instructions",
    ),
)

fun buildComplianceDocFromPreset(
    preset: ComplianceDocPreset,
    truck: Truck?,
    carrierProfile: CarrierInvoiceProfile,
    nowMillis: Long = System.currentTimeMillis(),
): ComplianceDoc {
    val useTruck = preset.truckSpecific && truck != null
    val truckId = if (useTruck) truck!!.id else FLEET_GENERAL_TRUCK_ID
    val truckName = if (useTruck) truck!!.name else FLEET_GENERAL_TRUCK_NAME
    val expiry = preset.renewalMonths?.let { addMonthsToMillis(nowMillis, it.toLong()) }

    val autoDocNumber = when (preset.category) {
        ComplianceDocCategory.CAB_CARD_IRP -> {
            truck?.plateNumber?.trim()?.takeIf { it.isNotEmpty() }
                ?: truck?.vin?.trim()?.takeIf { it.isNotEmpty() }
        }
        ComplianceDocCategory.DOT_INSPECTION -> {
            truck?.vin?.trim()?.takeIf { it.isNotEmpty() }
                ?: truck?.unitNumber?.trim()?.takeIf { it.isNotEmpty() }
        }
        ComplianceDocCategory.MC_AUTHORITY -> {
            listOfNotNull(
                carrierProfile.mcNumber.trim().takeIf { it.isNotEmpty() }?.let { "MC-$it" },
                carrierProfile.dotNumber.trim().takeIf { it.isNotEmpty() }?.let { "DOT-$it" },
            ).joinToString(" / ").takeIf { it.isNotEmpty() }
        }
        else -> null
    }

    val autoNotes = buildString {
        if (useTruck && truck != null) {
            val parts = listOfNotNull(
                truck.unitNumber?.trim()?.takeIf { it.isNotEmpty() }?.let { "Unit $it" },
                truck.plateNumber?.trim()?.takeIf { it.isNotEmpty() }?.let { "Plate $it" },
                truck.vin?.trim()?.takeIf { it.isNotEmpty() }?.let { "VIN ${it.takeLast(8)}" },
            )
            if (parts.isNotEmpty()) append(parts.joinToString(" · "))
        }
    }.takeIf { it.isNotBlank() }

    return ComplianceDoc(
        truckId = truckId,
        truckName = truckName,
        category = preset.category.name,
        title = preset.title,
        documentNumber = autoDocNumber?.take(60),
        issuingAuthority = preset.defaultIssuingAuthority.take(80),
        issueDateMillis = nowMillis,
        expirationDateMillis = expiry,
        roadsideRequired = preset.roadsideRequired,
        hasPhoto = false,
        notes = autoNotes,
    )
}

fun evaluateComplianceDocStatus(
    doc: ComplianceDoc,
    nowMillis: Long = System.currentTimeMillis(),
): ComplianceDocStatusItem {
    val expiry = doc.expirationDateMillis
    val daysRemaining = expiry?.let { exp ->
        val diffMs = exp - nowMillis
        if (diffMs >= 0L) {
            TimeUnit.MILLISECONDS.toDays(diffMs)
        } else {
            -((TimeUnit.MILLISECONDS.toDays(-diffMs)) + 1L)
        }
    }

    val urgency = when {
        daysRemaining == null -> ComplianceDocUrgency.NO_EXPIRY
        daysRemaining < 0L -> ComplianceDocUrgency.EXPIRED
        daysRemaining <= COMPLIANCE_EXPIRING_SOON_DAYS -> ComplianceDocUrgency.EXPIRING_SOON
        else -> ComplianceDocUrgency.CURRENT
    }

    val statusBadgeText = when (urgency) {
        ComplianceDocUrgency.EXPIRED -> {
            val overdueDays = -(daysRemaining ?: 0L)
            if (overdueDays <= 1L) "EXPIRED" else "EXPIRED ${overdueDays}d"
        }
        ComplianceDocUrgency.EXPIRING_SOON -> {
            val left = (daysRemaining ?: 0L).coerceAtLeast(0L)
            if (left == 0L) "EXPIRES TODAY" else "DUE ${left}d"
        }
        ComplianceDocUrgency.CURRENT -> "VALID"
        ComplianceDocUrgency.NO_EXPIRY -> "ON FILE"
    }

    val expirySummaryText = when {
        expiry == null -> "No expiration date"
        urgency == ComplianceDocUrgency.EXPIRED -> "Expired ${formatDateShort(expiry)}"
        urgency == ComplianceDocUrgency.EXPIRING_SOON -> "Expires ${formatDateShort(expiry)} (${(daysRemaining ?: 0L).coerceAtLeast(0L)}d left)"
        else -> "Expires ${formatDateShort(expiry)}"
    }

    val needsPhotoWarning = doc.roadsideRequired && !doc.hasPhoto

    return ComplianceDocStatusItem(
        doc = doc,
        urgency = urgency,
        daysRemaining = daysRemaining,
        statusBadgeText = statusBadgeText,
        expirySummaryText = expirySummaryText,
        needsPhotoWarning = needsPhotoWarning,
    )
}

fun computeComplianceVaultSummary(
    docs: List<ComplianceDoc>,
    selectedTruckId: String?,
    nowMillis: Long = System.currentTimeMillis(),
): ComplianceVaultSummary {
    val scoped = if (selectedTruckId == null) {
        docs
    } else {
        docs.filter { it.truckId == selectedTruckId || it.truckId == FLEET_GENERAL_TRUCK_ID }
    }

    val statuses = scoped
        .map { evaluateComplianceDocStatus(it, nowMillis) }
        .sortedWith(
            compareBy<ComplianceDocStatusItem> { it.urgency.sortRank }
                .thenByDescending { it.doc.roadsideRequired && !it.doc.hasPhoto }
                .thenBy { it.daysRemaining ?: Long.MAX_VALUE }
                .thenBy { it.doc.title.lowercase() }
        )

    val expiredCount = statuses.count { it.urgency == ComplianceDocUrgency.EXPIRED }
    val expiringSoonCount = statuses.count { it.urgency == ComplianceDocUrgency.EXPIRING_SOON }
    val missingPhotoCount = statuses.count { !it.doc.hasPhoto }
    val photosAttachedCount = statuses.size - missingPhotoCount

    val roadsideDocs = statuses.filter { it.doc.roadsideRequired }
    val roadsideMissingPhoto = roadsideDocs.count { !it.doc.hasPhoto }
    val roadsideReady = roadsideDocs.count {
        it.doc.hasPhoto && it.urgency != ComplianceDocUrgency.EXPIRED
    }

    val readinessScore = when {
        roadsideDocs.isNotEmpty() -> {
            ((roadsideReady.toDouble() / roadsideDocs.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }
        statuses.isNotEmpty() -> {
            val validCount = statuses.count { it.urgency != ComplianceDocUrgency.EXPIRED }
            ((validCount.toDouble() / statuses.size.toDouble()) * 100.0).toInt().coerceIn(0, 100)
        }
        else -> 0
    }

    val nextExpiring = statuses
        .filter { it.daysRemaining != null }
        .minByOrNull { it.daysRemaining ?: Long.MAX_VALUE }

    return ComplianceVaultSummary(
        statuses = statuses,
        totalCount = statuses.size,
        roadsideTotalCount = roadsideDocs.size,
        roadsideReadyCount = roadsideReady,
        expiredCount = expiredCount,
        expiringSoonCount = expiringSoonCount,
        missingPhotoCount = missingPhotoCount,
        roadsideMissingPhotoCount = roadsideMissingPhoto,
        photosAttachedCount = photosAttachedCount,
        readinessScorePercent = readinessScore,
        nextExpiringItem = nextExpiring,
    )
}
