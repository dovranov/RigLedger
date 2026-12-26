package com.example.ui.profile

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.Business
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContactEmergency
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CDL_ENDORSEMENT_OPTIONS
import com.example.data.CarrierInvoiceProfile
import com.example.data.CdlClass
import com.example.data.DriverProfile
import com.example.data.formatDateShort
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.encodeAvatarBitmapToBase64
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.components.rememberReceiptImageBitmap
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class ProfileDateTarget {
    CDL_EXPIRATION,
    MEDICAL_CARD_EXPIRATION,
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DriverProfileScreen(
    driverProfile: DriverProfile,
    carrierProfile: CarrierInvoiceProfile,
    userDisplayName: String,
    userEmail: String,
    alertLeadDays: Int,
    isSaving: Boolean,
    onSaveProfile: (profile: DriverProfile, syncToCarrierInvoice: Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf("") }
    var handleOrNickname by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var homeBaseCityState by remember { mutableStateOf("") }
    var yearsExperienceText by remember { mutableStateOf("") }

    var cdlClass by remember { mutableStateOf(CdlClass.CLASS_A) }
    var cdlNumber by remember { mutableStateOf("") }
    var cdlState by remember { mutableStateOf("") }
    var selectedEndorsements by remember { mutableStateOf<Set<String>>(emptySet()) }
    var cdlExpirationMillis by remember { mutableStateOf<Long?>(null) }
    var medicalCardExpirationMillis by remember { mutableStateOf<Long?>(null) }

    var companyName by remember { mutableStateOf("") }
    var mcNumber by remember { mutableStateOf("") }
    var dotNumber by remember { mutableStateOf("") }
    var syncCarrierToInvoices by remember { mutableStateOf(true) }

    var emergencyContactName by remember { mutableStateOf("") }
    var emergencyContactPhone by remember { mutableStateOf("") }
    var bioOrNotes by remember { mutableStateOf("") }
    var photoBase64 by remember { mutableStateOf<String?>(null) }

    var isProcessingPhoto by remember { mutableStateOf(false) }
    var fullNameError by remember { mutableStateOf<String?>(null) }
    var activeDateTarget by remember { mutableStateOf<ProfileDateTarget?>(null) }
    var hasInitializedForm by remember { mutableStateOf(false) }
    var lastSyncedUpdatedAt by remember { mutableStateOf(driverProfile.updatedAt) }

    LaunchedEffect(
        driverProfile.updatedAt,
        driverProfile.createdAt,
        driverProfile.fullName,
        carrierProfile.companyName,
    ) {
        val syncedChanged = driverProfile.updatedAt != lastSyncedUpdatedAt
        val newlyLoadedRemote = !hasInitializedForm || syncedChanged
        if (!newlyLoadedRemote) return@LaunchedEffect
        hasInitializedForm = true
        lastSyncedUpdatedAt = driverProfile.updatedAt

        val hasSavedProfile = driverProfile.createdAt != null || driverProfile.fullName.isNotBlank()
        fullName = driverProfile.fullName.ifBlank { userDisplayName }
        handleOrNickname = driverProfile.handleOrNickname.orEmpty()
        phone = driverProfile.phone.orEmpty().ifBlank { if (!hasSavedProfile) carrierProfile.remitPhone else "" }
        email = driverProfile.email.orEmpty().ifBlank {
            if (!hasSavedProfile) carrierProfile.remitEmail.ifBlank { userEmail } else userEmail
        }
        homeBaseCityState = driverProfile.homeBaseCityState.orEmpty()
        yearsExperienceText = driverProfile.yearsExperience?.toString().orEmpty()

        cdlClass = driverProfile.cdlClassEnum
        cdlNumber = driverProfile.cdlNumber.orEmpty()
        cdlState = driverProfile.cdlState.orEmpty()
        selectedEndorsements = driverProfile.endorsementSet
        cdlExpirationMillis = driverProfile.cdlExpirationMillis
        medicalCardExpirationMillis = driverProfile.medicalCardExpirationMillis

        companyName = driverProfile.companyName.orEmpty().ifBlank {
            if (!hasSavedProfile) carrierProfile.companyName else ""
        }
        mcNumber = driverProfile.mcNumber.orEmpty().ifBlank {
            if (!hasSavedProfile) carrierProfile.mcNumber else ""
        }
        dotNumber = driverProfile.dotNumber.orEmpty().ifBlank {
            if (!hasSavedProfile) carrierProfile.dotNumber else ""
        }

        emergencyContactName = driverProfile.emergencyContactName.orEmpty()
        emergencyContactPhone = driverProfile.emergencyContactPhone.orEmpty()
        bioOrNotes = driverProfile.bioOrNotes.orEmpty()
        photoBase64 = driverProfile.photoBase64
    }

    val launchCameraCapture = rememberCameraReceiptCapture(
        onCaptured = { bitmap, _ ->
            scope.launch {
                isProcessingPhoto = true
                val encoded = withContext(Dispatchers.IO) {
                    encodeAvatarBitmapToBase64(bitmap)
                }
                isProcessingPhoto = false
                if (encoded != null) {
                    photoBase64 = encoded
                    onShowMessage("Profile photo ready — tap Save Driver Profile to sync.")
                } else {
                    onShowMessage("Could not compress profile photo. Please try another photo.")
                }
            }
        },
        onError = { message -> onShowMessage(message) },
    )

    val pickPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            isProcessingPhoto = true
            val encoded = withContext(Dispatchers.IO) {
                val decoded = decodeReceiptUriToBitmap(context, uri)
                val result = decoded?.let { encodeAvatarBitmapToBase64(it) }
                decoded?.recycle()
                result
            }
            isProcessingPhoto = false
            if (encoded != null) {
                photoBase64 = encoded
                onShowMessage("Profile photo selected — tap Save Driver Profile to sync.")
            } else {
                onShowMessage("Could not load selected image. Please try another photo.")
            }
        }
    }

    val avatarBitmap = rememberReceiptImageBitmap(photoBase64)

    val liveDraftProfile = remember(
        driverProfile,
        fullName,
        handleOrNickname,
        phone,
        email,
        companyName,
        mcNumber,
        dotNumber,
        cdlNumber,
        cdlClass,
        cdlState,
        selectedEndorsements,
        cdlExpirationMillis,
        medicalCardExpirationMillis,
        homeBaseCityState,
        yearsExperienceText,
        emergencyContactName,
        emergencyContactPhone,
        bioOrNotes,
        photoBase64,
    ) {
        driverProfile.copy(
            fullName = fullName.trim(),
            handleOrNickname = handleOrNickname.trim().ifBlank { null },
            phone = phone.trim().ifBlank { null },
            email = email.trim().ifBlank { null },
            companyName = companyName.trim().ifBlank { null },
            mcNumber = mcNumber.trim().ifBlank { null },
            dotNumber = dotNumber.trim().ifBlank { null },
            cdlNumber = cdlNumber.trim().ifBlank { null },
            cdlClass = cdlClass.name,
            cdlState = cdlState.trim().uppercase().ifBlank { null },
            cdlEndorsements = selectedEndorsements.sorted().joinToString(",").ifBlank { null },
            cdlExpirationMillis = cdlExpirationMillis,
            medicalCardExpirationMillis = medicalCardExpirationMillis,
            homeBaseCityState = homeBaseCityState.trim().ifBlank { null },
            yearsExperience = yearsExperienceText.trim().toIntOrNull()?.coerceIn(0, 70),
            emergencyContactName = emergencyContactName.trim().ifBlank { null },
            emergencyContactPhone = emergencyContactPhone.trim().ifBlank { null },
            bioOrNotes = bioOrNotes.trim().ifBlank { null },
            photoBase64 = photoBase64,
        )
    }

    val completeness = liveDraftProfile.completenessPercent

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("driver_profile_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Hero Avatar & Credential Status Card
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = "${cdlClass.shortLabel} · $completeness% Complete",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                            TextButton(
                                onClick = onOpenSettings,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_open_settings_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = stringResource(R.string.cd_open_settings),
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Settings")
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Box(contentAlignment = Alignment.Center) {
                            Surface(
                                modifier = Modifier.size(104.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                border = BorderStroke(3.dp, HighwayAmber),
                            ) {
                                if (avatarBitmap != null) {
                                    Image(
                                        bitmap = avatarBitmap,
                                        contentDescription = stringResource(R.string.cd_driver_avatar),
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                    )
                                } else {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = fullName.ifBlank { userDisplayName.ifBlank { "D" } }
                                                .take(1)
                                                .uppercase(),
                                            style = MaterialTheme.typography.displaySmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        )
                                    }
                                }
                            }
                            if (isProcessingPhoto) {
                                Box(
                                    modifier = Modifier
                                        .size(104.dp)
                                        .clip(CircleShape)
                                        .background(Color.Black.copy(alpha = 0.45f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(
                                        color = Color.White,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = fullName.ifBlank { "Add Your Name" },
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (handleOrNickname.isNotBlank() || companyName.isNotBlank()) {
                            Text(
                                text = listOfNotNull(
                                    handleOrNickname.takeIf { it.isNotBlank() }?.let { "\"$it\"" },
                                    companyName.takeIf { it.isNotBlank() },
                                ).joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Zero-permission Photo Picker & Camera actions
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                enabled = !isProcessingPhoto,
                                onClick = { launchCameraCapture() },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_take_photo_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.profile_take_photo))
                            }

                            OutlinedButton(
                                enabled = !isProcessingPhoto,
                                onClick = {
                                    try {
                                        pickPhotoLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    } catch (_: Exception) {
                                        onShowMessage("No photo picker is available on this device.")
                                    }
                                },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_pick_photo_button"),
                                shape = RoundedCornerShape(12.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoLibrary,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.profile_pick_photo))
                            }

                            if (!photoBase64.isNullOrBlank()) {
                                OutlinedButton(
                                    enabled = !isProcessingPhoto,
                                    onClick = { photoBase64 = null },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("profile_remove_photo_button"),
                                    shape = RoundedCornerShape(12.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = null,
                                        tint = CrimsonAlert,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.profile_remove_photo),
                                        color = CrimsonAlert,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        LinearProgressIndicator(
                            progress = { completeness / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(50)),
                            color = if (completeness >= 75) DieselEmerald else HighwayAmber,
                        )

                        if (cdlExpirationMillis != null || medicalCardExpirationMillis != null) {
                            Spacer(modifier = Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                cdlExpirationMillis?.let { exp ->
                                    ExpirationStatusBadge(
                                        label = "CDL",
                                        expirationMillis = exp,
                                        alertLeadDays = alertLeadDays,
                                    )
                                }
                                medicalCardExpirationMillis?.let { exp ->
                                    ExpirationStatusBadge(
                                        label = "DOT Med Card",
                                        expirationMillis = exp,
                                        alertLeadDays = alertLeadDays,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Section 1: Driver Identity & Contact
            item {
                ProfileSectionCard(
                    title = "Driver Identity & Contact",
                    icon = Icons.Rounded.Person,
                    iconTint = HighwayAmber,
                ) {
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = {
                            fullName = it.take(80)
                            if (fullNameError != null && it.isNotBlank()) fullNameError = null
                        },
                        label = { Text("Full Name *") },
                        isError = fullNameError != null,
                        supportingText = fullNameError?.let { err -> { Text(err) } },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_full_name_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = handleOrNickname,
                            onValueChange = { handleOrNickname = it.take(40) },
                            label = { Text("CB Handle / Driver ID") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("profile_handle_input"),
                        )
                        OutlinedTextField(
                            value = yearsExperienceText,
                            onValueChange = { input ->
                                yearsExperienceText = input.filter { it.isDigit() }.take(2)
                            },
                            label = { Text("Yrs Exp") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .weight(0.8f)
                                .testTag("profile_years_exp_input"),
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it.take(32) },
                        label = { Text("Phone Number") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_phone_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it.take(80) },
                        label = { Text("Dispatch / Contact Email") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_email_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = homeBaseCityState,
                        onValueChange = { homeBaseCityState = it.take(60) },
                        label = { Text("Home Base (City, State)") },
                        placeholder = { Text("e.g. Dallas, TX") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_home_base_input"),
                    )
                }
            }

            // Section 2: CDL & DOT Credentials
            item {
                ProfileSectionCard(
                    title = "CDL & DOT Credentials",
                    icon = Icons.Rounded.Badge,
                    iconTint = DieselEmerald,
                ) {
                    Text(
                        text = "License Class",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CdlClass.entries.forEach { option ->
                            FilterChip(
                                selected = cdlClass == option,
                                onClick = { cdlClass = option },
                                label = { Text(option.shortLabel) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_cdl_class_${option.name.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = cdlNumber,
                            onValueChange = { cdlNumber = it.take(32) },
                            label = { Text("CDL Number") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .weight(1.35f)
                                .testTag("profile_cdl_number_input"),
                        )
                        OutlinedTextField(
                            value = cdlState,
                            onValueChange = { cdlState = it.uppercase().take(10) },
                            label = { Text("State") },
                            placeholder = { Text("TX") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters),
                            modifier = Modifier
                                .weight(0.65f)
                                .testTag("profile_cdl_state_input"),
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = "Endorsements & Clearances",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CDL_ENDORSEMENT_OPTIONS.forEach { (code, label) ->
                            val selected = code in selectedEndorsements
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    selectedEndorsements = if (selected) {
                                        selectedEndorsements - code
                                    } else {
                                        selectedEndorsements + code
                                    }
                                },
                                label = { Text(label) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("profile_endorsement_${code.lowercase()}"),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    ProfileDateFieldRow(
                        label = "CDL Expiration Date",
                        dateMillis = cdlExpirationMillis,
                        onPickDate = { activeDateTarget = ProfileDateTarget.CDL_EXPIRATION },
                        onClearDate = { cdlExpirationMillis = null },
                        testTag = "profile_cdl_expiration_row",
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    ProfileDateFieldRow(
                        label = "DOT Medical Card Expiration",
                        dateMillis = medicalCardExpirationMillis,
                        onPickDate = { activeDateTarget = ProfileDateTarget.MEDICAL_CARD_EXPIRATION },
                        onClearDate = { medicalCardExpirationMillis = null },
                        testTag = "profile_med_card_expiration_row",
                    )
                }
            }

            // Section 3: Carrier & Authority Details
            item {
                ProfileSectionCard(
                    title = "Carrier & Operating Authority",
                    icon = Icons.Rounded.Business,
                    iconTint = CatDispatchColor,
                ) {
                    OutlinedTextField(
                        value = companyName,
                        onValueChange = { companyName = it.take(80) },
                        label = { Text("Carrier / LLC Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_company_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedTextField(
                            value = mcNumber,
                            onValueChange = { mcNumber = it.take(24) },
                            label = { Text("MC Number") },
                            placeholder = { Text("MC-123456") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_mc_input"),
                        )
                        OutlinedTextField(
                            value = dotNumber,
                            onValueChange = { dotNumber = it.take(24) },
                            label = { Text("USDOT Number") },
                            placeholder = { Text("DOT 1234567") },
                            singleLine = true,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("profile_dot_input"),
                        )
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { syncCarrierToInvoices = !syncCarrierToInvoices }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Sync to PDF Invoices & Pay Stubs",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Update your carrier letterhead, MC/DOT, email, and phone on generated PDFs.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Switch(
                            checked = syncCarrierToInvoices,
                            onCheckedChange = { syncCarrierToInvoices = it },
                            modifier = Modifier.testTag("profile_sync_carrier_switch"),
                        )
                    }
                }
            }

            // Section 4: Emergency Contact & Notes
            item {
                ProfileSectionCard(
                    title = "Emergency Contact & Driver Notes",
                    icon = Icons.Rounded.ContactEmergency,
                    iconTint = CrimsonAlert,
                ) {
                    OutlinedTextField(
                        value = emergencyContactName,
                        onValueChange = { emergencyContactName = it.take(80) },
                        label = { Text("Emergency Contact Name") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_emergency_name_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = emergencyContactPhone,
                        onValueChange = { emergencyContactPhone = it.take(32) },
                        label = { Text("Emergency Contact Phone") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_emergency_phone_input"),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = bioOrNotes,
                        onValueChange = { bioOrNotes = it.take(400) },
                        label = { Text("Driver Bio / Dispatch & Equipment Notes") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("profile_notes_input"),
                    )
                }
            }

            // Primary Save Action
            item {
                Button(
                    enabled = !isSaving && !isProcessingPhoto,
                    onClick = {
                        if (fullName.trim().isEmpty()) {
                            fullNameError = "Please enter your full name."
                            onShowMessage("Driver full name is required.")
                            return@Button
                        }
                        fullNameError = null
                        onSaveProfile(liveDraftProfile, syncCarrierToInvoices)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 52.dp)
                        .testTag("profile_save_button"),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text("Saving Profile…")
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.profile_save_button),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    val currentTarget = activeDateTarget
    if (currentTarget != null) {
        val initialMillis = when (currentTarget) {
            ProfileDateTarget.CDL_EXPIRATION -> cdlExpirationMillis ?: System.currentTimeMillis()
            ProfileDateTarget.MEDICAL_CARD_EXPIRATION -> medicalCardExpirationMillis ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { activeDateTarget = null },
            confirmButton = {
                TextButton(
                    onClick = {
                        val picked = datePickerState.selectedDateMillis
                        if (picked != null && picked > 0L) {
                            when (currentTarget) {
                                ProfileDateTarget.CDL_EXPIRATION -> cdlExpirationMillis = picked
                                ProfileDateTarget.MEDICAL_CARD_EXPIRATION -> medicalCardExpirationMillis = picked
                            }
                        }
                        activeDateTarget = null
                    }
                ) {
                    Text("Set Date")
                }
            },
            dismissButton = {
                TextButton(onClick = { activeDateTarget = null }) {
                    Text(stringResource(R.string.action_cancel))
                }
            },
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun ProfileSectionCard(
    title: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(19.dp),
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun ProfileDateFieldRow(
    label: String,
    dateMillis: Long?,
    onPickDate: () -> Unit,
    onClearDate: () -> Unit,
    testTag: String,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onPickDate)
            .testTag(testTag),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.CalendarMonth,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text = dateMillis?.let { formatDateShort(it) } ?: "Tap to set expiration date",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = if (dateMillis != null) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (dateMillis != null) {
                        MaterialTheme.colorScheme.onSurface
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                )
            }
            if (dateMillis != null) {
                IconButton(onClick = onClearDate) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear $label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpirationStatusBadge(
    label: String,
    expirationMillis: Long,
    alertLeadDays: Int,
) {
    val diffDays = ((expirationMillis - System.currentTimeMillis()) / 86_400_000L).toInt()
    val (color, status) = when {
        diffDays < 0 -> CrimsonAlert to "Expired"
        diffDays <= alertLeadDays -> HighwayAmber to "Due in ${diffDays}d"
        else -> DieselEmerald to "Valid · ${formatDateShort(expirationMillis)}"
    }
    Surface(
        shape = RoundedCornerShape(50),
        color = color.copy(alpha = 0.14f),
    ) {
        Text(
            text = "$label: $status",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}
