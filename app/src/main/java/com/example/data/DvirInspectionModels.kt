package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import java.util.Calendar
import java.util.Locale

enum class DvirInspectionType(
    val label: String,
    val shortLabel: String,
) {
    PRE_TRIP("Pre-Trip", "Pre-Trip"),
    POST_TRIP("Post-Trip", "Post-Trip"),
    EN_ROUTE("En-Route Check", "En-Route");

    companion object {
        fun fromRaw(raw: String?): DvirInspectionType =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: PRE_TRIP
    }
}

enum class DvirVehiclePreset(
    val label: String,
    val shortLabel: String,
    val subtitle: String,
    val includesTrailer: Boolean,
) {
    TRACTOR_TRAILER(
        label = "Tractor + 53' Van",
        shortLabel = "53' Van",
        subtitle = "Full 14-point FMCSA tractor & dry van walk-around",
        includesTrailer = true,
    ),
    REEFER_COMBO(
        label = "Tractor + Reefer",
        shortLabel = "Reefer",
        subtitle = "Full walk-around plus reefer unit, fuel & temp check",
        includesTrailer = true,
    ),
    FLATBED_COMBO(
        label = "Tractor + Flatbed",
        shortLabel = "Flatbed",
        subtitle = "Full walk-around plus chains, straps & load securement",
        includesTrailer = true,
    ),
    BOBTAIL_SOLO(
        label = "Bobtail Tractor",
        shortLabel = "Bobtail",
        subtitle = "Power-unit only walk-around (no trailer attached)",
        includesTrailer = false,
    ),
    QUICK_ROADSIDE(
        label = "Quick 8-Pt Check",
        shortLabel = "Quick 8-Pt",
        subtitle = "Rapid DOT Out-of-Service critical items check",
        includesTrailer = false,
    );

    companion object {
        fun fromRaw(raw: String?): DvirVehiclePreset =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: TRACTOR_TRAILER
    }
}

enum class DvirCheckCategory(val label: String) {
    ENGINE_FLUIDS("Engine & Fluids"),
    BRAKES_AIR("Brakes & Air System"),
    TIRES_WHEELS("Tires, Wheels & Rims"),
    LIGHTS_SIGNALS("Lights & Reflectors"),
    COUPLING_FRAME("Coupling & Suspension"),
    CAB_SAFETY("Cab & Safety Gear"),
    TRAILER_CARGO("Trailer & Cargo"),
}

data class DvirChecklistItem(
    val id: String,
    val label: String,
    val category: DvirCheckCategory,
    val trailerItem: Boolean = false,
    val outOfServiceRisk: Boolean = false,
)

enum class DvirStatus(
    val label: String,
    val shortLabel: String,
) {
    SATISFACTORY("No Defects — Safe to Operate", "Safe / Pass"),
    DEFECTS_NOTED("Defects Noted — Needs Attention", "Defects Open"),
    DEFECTS_CORRECTED("Defects Corrected — Certified Safe", "Corrected");

    companion object {
        fun fromRaw(raw: String?): DvirStatus =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: SATISFACTORY
    }
}

object DvirChecklistCatalog {
    val allItems: List<DvirChecklistItem> = listOf(
        // Engine & Fluids
        DvirChecklistItem("engine_fluids", "Engine Oil, Coolant & Leaks", DvirCheckCategory.ENGINE_FLUIDS),
        DvirChecklistItem("steering_belts", "Steering Linkage, Belts & Hoses", DvirCheckCategory.ENGINE_FLUIDS, outOfServiceRisk = true),
        // Brakes & Air
        DvirChecklistItem("air_brakes", "Air Brakes, Lines, Glad Hands & Psi", DvirCheckCategory.BRAKES_AIR, outOfServiceRisk = true),
        DvirChecklistItem("parking_brake", "Service & Parking Brake Hold Test", DvirCheckCategory.BRAKES_AIR, outOfServiceRisk = true),
        // Tires & Wheels
        DvirChecklistItem("steer_tires", "Steer Tires (4/32\" Tread, Lug Nuts)", DvirCheckCategory.TIRES_WHEELS, outOfServiceRisk = true),
        DvirChecklistItem("drive_tires", "Drive Tires (2/32\" Tread, Duals, Hubs)", DvirCheckCategory.TIRES_WHEELS, outOfServiceRisk = true),
        // Lights & Signals
        DvirChecklistItem("lights_signals", "Headlights, Turn, Brake & Clearance", DvirCheckCategory.LIGHTS_SIGNALS, outOfServiceRisk = true),
        DvirChecklistItem("mirrors_wipers", "Mirrors, Windshield, Wipers & Horn", DvirCheckCategory.LIGHTS_SIGNALS),
        // Coupling & Frame
        DvirChecklistItem("fifth_wheel", "5th Wheel, Locking Jaws & Kingpin", DvirCheckCategory.COUPLING_FRAME, outOfServiceRisk = true),
        DvirChecklistItem("suspension_frame", "Suspension, Springs, Airbags & Exhaust", DvirCheckCategory.COUPLING_FRAME),
        // Cab & Safety
        DvirChecklistItem("emergency_gear", "Fire Extinguisher, Triangles & Fuses", DvirCheckCategory.CAB_SAFETY),
        DvirChecklistItem("cab_docs_eld", "ELD, Cab Card, IFTA & Permits Present", DvirCheckCategory.CAB_SAFETY),
        // Trailer & Cargo
        DvirChecklistItem("trailer_tires_brakes", "Trailer Tires, Brakes, Lights & ABS", DvirCheckCategory.TRAILER_CARGO, trailerItem = true, outOfServiceRisk = true),
        DvirChecklistItem("trailer_doors_landing", "Trailer Doors, Seals & Landing Gear", DvirCheckCategory.TRAILER_CARGO, trailerItem = true),
        DvirChecklistItem("reefer_unit", "Reefer Temp, Fuel Level & Belts", DvirCheckCategory.TRAILER_CARGO, trailerItem = true),
        DvirChecklistItem("flatbed_securement", "Chains, Straps, Winches & Tarps", DvirCheckCategory.TRAILER_CARGO, trailerItem = true, outOfServiceRisk = true),
    )

    private val quickRoadsideIds = setOf(
        "steering_belts",
        "air_brakes",
        "steer_tires",
        "drive_tires",
        "lights_signals",
        "fifth_wheel",
        "emergency_gear",
        "cab_docs_eld",
    )

    fun itemsForPreset(preset: DvirVehiclePreset): List<DvirChecklistItem> = when (preset) {
        DvirVehiclePreset.TRACTOR_TRAILER -> allItems.filter {
            it.id != "reefer_unit" && it.id != "flatbed_securement"
        }
        DvirVehiclePreset.REEFER_COMBO -> allItems.filter {
            it.id != "flatbed_securement"
        }
        DvirVehiclePreset.FLATBED_COMBO -> allItems.filter {
            it.id != "reefer_unit" && it.id != "trailer_doors_landing"
        }
        DvirVehiclePreset.BOBTAIL_SOLO -> allItems.filter { !it.trailerItem }
        DvirVehiclePreset.QUICK_ROADSIDE -> allItems.filter { it.id in quickRoadsideIds }
    }

    fun itemById(id: String): DvirChecklistItem? = allItems.firstOrNull { it.id == id }
}

@Keep
@IgnoreExtraProperties
data class DvirInspection(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val truckId: String = FLEET_GENERAL_TRUCK_ID,
    val truckName: String = "Fleet General",
    val inspectionType: String = DvirInspectionType.PRE_TRIP.name,
    val vehiclePreset: String = DvirVehiclePreset.TRACTOR_TRAILER.name,
    val inspectionDateMillis: Long = System.currentTimeMillis(),
    val odometerMiles: Long = 0L,
    val trailerNumber: String? = null,
    val locationLabel: String? = null,
    val driverName: String = "",
    val checkedItemIds: List<String> = emptyList(),
    val defectItemIds: List<String> = emptyList(),
    val outOfServiceDefect: Boolean = false,
    val status: String = DvirStatus.SATISFACTORY.name,
    val defectNotes: String? = null,
    val correctiveActionNotes: String? = null,
    val mechanicSignOff: String? = null,
    val driverCertified: Boolean = true,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val typeEnum: DvirInspectionType
        get() = DvirInspectionType.fromRaw(inspectionType)

    val presetEnum: DvirVehiclePreset
        get() = DvirVehiclePreset.fromRaw(vehiclePreset)

    val statusEnum: DvirStatus
        get() = DvirStatus.fromRaw(status)

    val hasOpenDefects: Boolean
        get() = statusEnum == DvirStatus.DEFECTS_NOTED && defectItemIds.isNotEmpty()

    val defectLabels: List<String>
        get() = defectItemIds.map { id ->
            DvirChecklistCatalog.itemById(id)?.label ?: id.replace('_', ' ').replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(Locale.US) else it.toString()
            }
        }
}

data class DvirSummary(
    val totalInspections: Int = 0,
    val todayPreTripDone: Boolean = false,
    val todayPostTripDone: Boolean = false,
    val openDefectCount: Int = 0,
    val outOfServiceCount: Int = 0,
    val latestInspection: DvirInspection? = null,
) {
    val completedToday: Boolean
        get() = todayPreTripDone || todayPostTripDone
}

fun computeDvirSummary(
    inspections: List<DvirInspection>,
    nowMillis: Long = System.currentTimeMillis(),
): DvirSummary {
    if (inspections.isEmpty()) return DvirSummary()

    val startOfToday = Calendar.getInstance().apply {
        timeInMillis = nowMillis
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    val endOfToday = startOfToday + 24L * 60L * 60L * 1000L

    val todayInspections = inspections.filter {
        it.inspectionDateMillis in startOfToday until endOfToday
    }
    val todayPreTrip = todayInspections.any { it.typeEnum == DvirInspectionType.PRE_TRIP }
    val todayPostTrip = todayInspections.any { it.typeEnum == DvirInspectionType.POST_TRIP }

    val openDefectInspections = inspections.filter { it.hasOpenDefects }
    val oosCount = openDefectInspections.count { it.outOfServiceDefect }
    val sorted = inspections.sortedByDescending { it.inspectionDateMillis }

    return DvirSummary(
        totalInspections = inspections.size,
        todayPreTripDone = todayPreTrip,
        todayPostTripDone = todayPostTrip,
        openDefectCount = openDefectInspections.size,
        outOfServiceCount = oosCount,
        latestInspection = sorted.firstOrNull(),
    )
}
