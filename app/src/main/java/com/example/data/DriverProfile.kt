package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

const val DEFAULT_DRIVER_PROFILE_DOC_ID = "default"
const val MAX_PROFILE_AVATAR_BASE64_LENGTH = 220_000

enum class CdlClass(val label: String, val shortLabel: String) {
    CLASS_A("Class A CDL", "Class A"),
    CLASS_B("Class B CDL", "Class B"),
    CLASS_C("Class C CDL", "Class C"),
    NON_CDL("Non-CDL / Hotshot", "Non-CDL");

    companion object {
        fun fromRaw(raw: String?): CdlClass =
            entries.firstOrNull { it.name.equals(raw?.trim(), ignoreCase = true) } ?: CLASS_A
    }
}

val CDL_ENDORSEMENT_OPTIONS = listOf(
    "H" to "Hazmat (H)",
    "N" to "Tanker (N)",
    "T" to "Doubles/Triples (T)",
    "X" to "Tank + Hazmat (X)",
    "P" to "Passenger (P)",
    "TWIC" to "TWIC Card",
)

@Keep
@IgnoreExtraProperties
data class DriverProfile(
    @DocumentId
    val id: String = DEFAULT_DRIVER_PROFILE_DOC_ID,
    val userId: String = "",
    val fullName: String = "",
    val handleOrNickname: String? = null,
    val phone: String? = null,
    val email: String? = null,
    val companyName: String? = null,
    val mcNumber: String? = null,
    val dotNumber: String? = null,
    val cdlNumber: String? = null,
    val cdlClass: String = CdlClass.CLASS_A.name,
    val cdlState: String? = null,
    val cdlEndorsements: String? = null,
    val cdlExpirationMillis: Long? = null,
    val medicalCardExpirationMillis: Long? = null,
    val homeBaseCityState: String? = null,
    val yearsExperience: Int? = null,
    val emergencyContactName: String? = null,
    val emergencyContactPhone: String? = null,
    val bioOrNotes: String? = null,
    val photoBase64: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
) {
    val cdlClassEnum: CdlClass
        get() = CdlClass.fromRaw(cdlClass)

    val endorsementSet: Set<String>
        get() = cdlEndorsements
            ?.split(",")
            ?.map { it.trim().uppercase() }
            ?.filter { it.isNotEmpty() }
            ?.toSet()
            ?: emptySet()

    val hasAvatarPhoto: Boolean
        get() = !photoBase64.isNullOrBlank()

    val completenessPercent: Int
        get() {
            val checks = listOf(
                fullName.isNotBlank(),
                !phone.isNullOrBlank(),
                !companyName.isNullOrBlank(),
                !cdlNumber.isNullOrBlank(),
                cdlExpirationMillis != null,
                medicalCardExpirationMillis != null,
                !homeBaseCityState.isNullOrBlank(),
                !emergencyContactName.isNullOrBlank() && !emergencyContactPhone.isNullOrBlank(),
                hasAvatarPhoto,
            )
            return ((checks.count { it }.toFloat() / checks.size.toFloat()) * 100f).toInt()
        }
}
