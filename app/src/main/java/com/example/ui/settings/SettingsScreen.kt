package com.example.ui.settings

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.R
import com.example.data.AppSettingsPreferences
import com.example.data.CarrierInvoiceProfile
import com.example.data.DistanceUnit
import com.example.data.DriverProfile
import com.example.data.ThemeAppearanceConfig
import com.example.data.ThemeMode
import com.example.ui.components.rememberReceiptImageBitmap
import com.example.ui.theme.CatDispatchColor
import com.example.ui.theme.CatPermitsColor
import com.example.ui.theme.CrimsonAlert
import com.example.ui.theme.DieselEmerald
import com.example.ui.theme.HighwayAmber
import java.io.File
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal const val PLAY_INTERNAL_TEST_INVITE_URL =
    "https://play.google.com/apps/internaltest/4700258191671621274"

private data class PermissionAuditSnapshot(
    val internetGranted: Boolean,
    val hasCameraHardware: Boolean,
    val notificationsEnabled: Boolean,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    themeMode: ThemeMode,
    isDarkTheme: Boolean,
    onSelectThemeMode: (ThemeMode) -> Unit,
    themeAppearance: ThemeAppearanceConfig = ThemeAppearanceConfig(themeMode = themeMode),
    onUpdateThemeAppearance: (ThemeAppearanceConfig) -> Unit = {},
    onResetThemeAppearance: () -> Unit = {},
    isRoadModeOverview: Boolean,
    onToggleRoadModeOverview: (Boolean) -> Unit,
    onOpenRoadModeCustomizer: () -> Unit,
    appSettings: AppSettingsPreferences,
    onUpdateAppSettings: (AppSettingsPreferences) -> Unit,
    carrierProfile: CarrierInvoiceProfile,
    onUpdatePaymentTermsDays: (Int) -> Unit,
    driverProfile: DriverProfile,
    userDisplayName: String,
    userEmail: String,
    isDemoMode: Boolean = false,
    onOpenDriverProfile: () -> Unit,
    onRequestSignOut: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var resumeTick by remember { mutableIntStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                resumeTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionSnapshot = remember(context, resumeTick) {
        readPermissionAuditSnapshot(context)
    }

    var cacheBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        cacheBytes = withContext(Dispatchers.IO) { computeExportCacheBytes(context) }
    }

    val appVersionLabel = remember(context) { resolveAppVersionLabel(context) }
    val avatarBitmap = rememberReceiptImageBitmap(driverProfile.photoBase64)
    val effectiveDriverName = driverProfile.fullName.ifBlank { userDisplayName.ifBlank { "Owner-Operator" } }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp)
                .testTag("settings_screen_list"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Driver Profile Quick Shortcut Card
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.large)
                        .clickable(onClick = onOpenDriverProfile)
                        .testTag("settings_open_profile_card"),
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            modifier = Modifier.size(56.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary),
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
                                        text = effectiveDriverName.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = effectiveDriverName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (driverProfile.completenessPercent >= 70) {
                                        DieselEmerald.copy(alpha = 0.14f)
                                    } else {
                                        HighwayAmber.copy(alpha = 0.16f)
                                    },
                                ) {
                                    Text(
                                        text = "${driverProfile.completenessPercent}%",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = if (driverProfile.completenessPercent >= 70) {
                                            DieselEmerald
                                        } else {
                                            HighwayAmber
                                        },
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = buildString {
                                    append(driverProfile.cdlClassEnum.shortLabel)
                                    driverProfile.companyName?.takeIf { it.isNotBlank() }?.let {
                                        append(" · ")
                                        append(it)
                                    }
                                    if (driverProfile.companyName.isNullOrBlank()) {
                                        append(" · Edit CDL, photo & driver details")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = stringResource(R.string.cd_open_driver_profile),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Section 1: Theme & Appearance Studio
            item {
                ThemeAppearanceStudioSection(
                    appearance = themeAppearance,
                    isDarkTheme = isDarkTheme,
                    onSelectThemeMode = onSelectThemeMode,
                    onUpdateAppearance = onUpdateThemeAppearance,
                    onResetAppearance = {
                        onResetThemeAppearance()
                        onShowMessage("Theme reset to Highway Amber default.")
                    },
                    isRoadModeOverview = isRoadModeOverview,
                    onToggleRoadModeOverview = onToggleRoadModeOverview,
                    onOpenRoadModeCustomizer = onOpenRoadModeCustomizer,
                )
            }

            // Section 2: Permissions & Privacy Posture
            item {
                SettingsSectionCard(
                    title = "Permissions & Privacy Controls",
                    subtitle = "RigLedger follows zero-permission media and camera access for Google Play privacy.",
                    icon = Icons.Rounded.Security,
                    iconTint = DieselEmerald,
                ) {
                    PermissionStatusRow(
                        icon = Icons.Rounded.CloudDone,
                        title = "Internet & Cloud Sync",
                        detail = "Required for encrypted Firestore sync, Google Sign-In, and AI document scanning.",
                        badgeText = if (permissionSnapshot.internetGranted) "Active" else "Restricted",
                        badgeColor = if (permissionSnapshot.internetGranted) DieselEmerald else CrimsonAlert,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    PermissionStatusRow(
                        icon = Icons.Rounded.CameraAlt,
                        title = "Camera Capture",
                        detail = if (permissionSnapshot.hasCameraHardware) {
                            "Uses secure Android system camera handoff — no background camera permission needed."
                        } else {
                            "No camera hardware detected on this device; Gallery & PDF import remain available."
                        },
                        badgeText = if (permissionSnapshot.hasCameraHardware) "Zero-Perm Ready" else "No Hardware",
                        badgeColor = if (permissionSnapshot.hasCameraHardware) DieselEmerald else HighwayAmber,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    PermissionStatusRow(
                        icon = Icons.Rounded.FolderOpen,
                        title = "Photos, Gallery & PDF Picker",
                        detail = "Uses Android Photo Picker & Storage Access Framework — app only sees files you pick.",
                        badgeText = "Private Picker",
                        badgeColor = CatDispatchColor,
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

                    PermissionStatusRow(
                        icon = if (permissionSnapshot.notificationsEnabled) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Rounded.NotificationsOff
                        },
                        title = "Android App Notifications",
                        detail = "Control OS-level notification preferences and app permissions in Android Settings.",
                        badgeText = if (permissionSnapshot.notificationsEnabled) "Allowed" else "Blocked",
                        badgeColor = if (permissionSnapshot.notificationsEnabled) DieselEmerald else HighwayAmber,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            val opened = openAndroidAppDetailsSettings(context)
                            if (!opened) {
                                onShowMessage("Unable to open Android App Settings on this device.")
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_open_android_settings_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(stringResource(R.string.settings_open_android_settings))
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    OutlinedButton(
                        onClick = { showPrivacyPolicyDialog = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_privacy_policy_button"),
                        shape = RoundedCornerShape(12.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Policy,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Privacy Policy & Play Data Safety")
                    }
                }
            }

            // Section 3: Ledger & Driving Preferences
            item {
                SettingsSectionCard(
                    title = "Ledger & Dispatch Defaults",
                    subtitle = "Tailor default percentages, alert lead times, and scanning behavior.",
                    icon = Icons.Rounded.Tune,
                    iconTint = CatPermitsColor,
                ) {
                    Text(
                        text = "Default Driver Split %",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val splitOptions = listOf(25.0, 30.0, 75.0, 80.0, 88.0, 100.0)
                        splitOptions.forEach { pct ->
                            val selected = kotlin.math.abs(appSettings.defaultDriverSplitPercent - pct) < 0.1
                            FilterChip(
                                selected = selected,
                                onClick = {
                                    onUpdateAppSettings(appSettings.copy(defaultDriverSplitPercent = pct))
                                },
                                label = { Text("${pct.toInt()}%") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_split_${pct.toInt()}"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = "Default Broker Invoice Payment Terms",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(15, 30, 45).forEach { days ->
                            FilterChip(
                                selected = carrierProfile.clampedPaymentTermsDays == days,
                                onClick = { onUpdatePaymentTermsDays(days) },
                                label = { Text("Net $days") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_terms_$days"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = "Distance Display Unit",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        DistanceUnit.entries.forEach { unit ->
                            FilterChip(
                                selected = appSettings.distanceUnit == unit,
                                onClick = {
                                    onUpdateAppSettings(appSettings.copy(distanceUnit = unit))
                                },
                                label = { Text(unit.label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_unit_${unit.name.lowercase()}"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Text(
                        text = "DOT Compliance & PM Alert Window",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(14, 30, 60).forEach { days ->
                            FilterChip(
                                selected = appSettings.alertLeadDays == days,
                                onClick = {
                                    onUpdateAppSettings(appSettings.copy(alertLeadDays = days))
                                },
                                label = { Text("$days days") },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_alert_days_$days"),
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    SettingsSwitchRow(
                        title = "Auto-Open Load Form After Rate Con Scan",
                        subtitle = "Automatically launch the pre-filled Earning sheet once AI reads a rate confirmation.",
                        checked = appSettings.autoOpenScanSheet,
                        onCheckedChange = { enabled ->
                            onUpdateAppSettings(appSettings.copy(autoOpenScanSheet = enabled))
                        },
                        testTag = "settings_auto_open_scan_switch",
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    SettingsSwitchRow(
                        title = "Confirm Before Deleting Records",
                        subtitle = "Require a confirmation dialog before removing trucks, expenses, or settlements.",
                        checked = appSettings.confirmBeforeDelete,
                        onCheckedChange = { enabled ->
                            onUpdateAppSettings(appSettings.copy(confirmBeforeDelete = enabled))
                        },
                        testTag = "settings_confirm_delete_switch",
                    )
                }
            }

            // Section 4: Storage, App Info & Account
            item {
                SettingsSectionCard(
                    title = "Storage, App Info & Account",
                    subtitle = "Manage cached PDFs and your signed-in Google cloud account.",
                    icon = Icons.Rounded.Info,
                    iconTint = MaterialTheme.colorScheme.primary,
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Temporary Export & Capture Cache",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = "Cached PDFs & temporary camera files: ${formatFileSize(cacheBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        OutlinedButton(
                            enabled = !isClearingCache,
                            onClick = {
                                scope.launch {
                                    isClearingCache = true
                                    val clearedCount = withContext(Dispatchers.IO) {
                                        clearExportCacheFiles(context)
                                    }
                                    cacheBytes = withContext(Dispatchers.IO) {
                                        computeExportCacheBytes(context)
                                    }
                                    isClearingCache = false
                                    onShowMessage(
                                        if (clearedCount > 0) {
                                            "Cleared $clearedCount temporary cache file(s)."
                                        } else {
                                            "Export cache is already clean."
                                        }
                                    )
                                }
                            },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_clear_cache_button"),
                            shape = RoundedCornerShape(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Clear")
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.app_name),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.app_about_description),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "v$appVersionLabel",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    val shareSubject = stringResource(R.string.settings_tester_invite_share_subject)
                    val shareBody = stringResource(
                        R.string.settings_tester_invite_share_body,
                        PLAY_INTERNAL_TEST_INVITE_URL,
                    )
                    val copiedMessage = stringResource(R.string.settings_tester_invite_copied)
                    val shareErrorMessage = stringResource(R.string.settings_tester_invite_share_error)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_tester_invite_section"),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.settings_tester_invite_title),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = stringResource(R.string.settings_tester_invite_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Button(
                                onClick = {
                                    val launched = shareTesterInviteLink(
                                        context = context,
                                        subject = shareSubject,
                                        message = shareBody,
                                    )
                                    if (!launched) {
                                        onShowMessage(shareErrorMessage)
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_share_tester_invite_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_tester_invite_share_cta),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            OutlinedButton(
                                onClick = {
                                    copyTesterInviteLink(context, PLAY_INTERNAL_TEST_INVITE_URL)
                                    onShowMessage(copiedMessage)
                                },
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = 48.dp)
                                    .testTag("settings_copy_tester_invite_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.settings_tester_invite_copy_cta),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isDemoMode) {
                                    stringResource(R.string.demo_mode_dialog_title)
                                } else {
                                    "Signed-in Google Account"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (isDemoMode) {
                                    stringResource(R.string.demo_mode_settings_subtitle)
                                } else {
                                    userEmail.ifBlank { "Google Account Active" }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    OutlinedButton(
                        onClick = onRequestSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("settings_sign_out_button"),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = if (isDemoMode) MaterialTheme.colorScheme.primary else CrimsonAlert,
                        ),
                        border = BorderStroke(
                            1.dp,
                            if (isDemoMode) {
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
                            } else {
                                CrimsonAlert.copy(alpha = 0.5f)
                            },
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            stringResource(
                                if (isDemoMode) R.string.demo_mode_sign_in_or_exit else R.string.sign_out
                            )
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }

    if (showPrivacyPolicyDialog) {
        PrivacyPolicyDataSafetyDialog(
            onDismiss = { showPrivacyPolicyDialog = false },
        )
    }
}

@Composable
private fun PrivacyPolicyDataSafetyDialog(
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(22.dp),
        icon = {
            Icon(
                imageVector = Icons.Rounded.Policy,
                contentDescription = null,
                tint = DieselEmerald,
                modifier = Modifier.size(28.dp),
            )
        },
        title = {
            Text(
                text = "Privacy Policy & Data Safety",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PrivacyDisclosureItem(
                    title = "1. Financial Ledger Isolation",
                    body = "Your loads, fuel receipts, expenses, trucks, settlements, and DVIR logs are stored under your private Google account UID in encrypted Firebase Cloud Firestore. Security rules block any other user from reading or modifying your data.",
                )
                PrivacyDisclosureItem(
                    title = "2. Offline-First Sync & Demo Mode",
                    body = "When signed in, Firestore caches your ledger locally on your device so you can log fuel and loads without cell signal; queued changes sync automatically when connectivity returns. Demo Mode runs 100% locally in memory and transmits no personal records.",
                )
                PrivacyDisclosureItem(
                    title = "3. Zero-Permission Camera & Media Access",
                    body = "RigLedger uses Android's system Photo Picker, Storage Access Framework, and system camera handoff. The app never requests broad gallery, storage, or background location permissions.",
                )
                PrivacyDisclosureItem(
                    title = "4. AI Document Scanning (Optional)",
                    body = "When you tap Scan Receipt, Scan Rate Con, or AI Advisor, only the document or prompt you explicitly submit is sent over HTTPS via Firebase AI Logic to extract fields or answer your question. No data is used for advertising.",
                )
                PrivacyDisclosureItem(
                    title = "5. No Ads, No Data Brokers, Full Portability",
                    body = "RigLedger contains zero ad SDKs and never sells driver or carrier financial data. You can export your full ledger as CSV or PDF at any time, delete individual entries, or sign out to clear local session access.",
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("privacy_policy_close_button"),
            ) {
                Text("Close", fontWeight = FontWeight.SemiBold)
            }
        },
    )
}

@Composable
private fun PrivacyDisclosureItem(
    title: String,
    body: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = body,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            content()
        }
    }
}

@Composable
private fun ThemeModeOptionChip(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
        },
        label = {
            Text(
                text = label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ),
    )
}

@Composable
private fun PermissionStatusRow(
    icon: ImageVector,
    title: String,
    detail: String,
    badgeText: String,
    badgeColor: Color,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = badgeColor,
            modifier = Modifier
                .padding(top = 2.dp)
                .size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = badgeColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = badgeText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = badgeColor,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}

private fun readPermissionAuditSnapshot(context: Context): PermissionAuditSnapshot {
    val internetGranted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.INTERNET,
    ) == PackageManager.PERMISSION_GRANTED
    val hasCamera = context.packageManager.hasSystemFeature(PackageManager.FEATURE_CAMERA_ANY)
    val notificationsEnabled = runCatching {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }.getOrDefault(true)
    return PermissionAuditSnapshot(
        internetGranted = internetGranted,
        hasCameraHardware = hasCamera,
        notificationsEnabled = notificationsEnabled,
    )
}

private fun openAndroidAppDetailsSettings(context: Context): Boolean {
    return try {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null),
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
        true
    } catch (_: Exception) {
        false
    }
}

private fun shareTesterInviteLink(
    context: Context,
    subject: String,
    message: String,
): Boolean {
    return try {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, message)
        }
        val chooser = Intent.createChooser(sendIntent, subject).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        true
    } catch (_: Exception) {
        false
    }
}

private fun copyTesterInviteLink(context: Context, url: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    clipboard?.setPrimaryClip(ClipData.newPlainText("RigLedger Tester Invite", url))
}

private fun exportCacheDirs(context: Context): List<File> = listOf(
    File(context.cacheDir, "reports"),
    File(context.cacheDir, "receipts"),
    File(context.cacheDir, "receipt_captures"),
)

private fun computeExportCacheBytes(context: Context): Long {
    var total = 0L
    exportCacheDirs(context).forEach { dir ->
        if (dir.exists() && dir.isDirectory) {
            dir.walkTopDown().filter { it.isFile }.forEach { file ->
                total += file.length()
            }
        }
    }
    return total
}

private fun clearExportCacheFiles(context: Context): Int {
    var deleted = 0
    exportCacheDirs(context).forEach { dir ->
        if (dir.exists() && dir.isDirectory) {
            dir.walkBottomUp().filter { it.isFile }.forEach { file ->
                if (file.delete()) deleted++
            }
        }
    }
    return deleted
}

private fun formatFileSize(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    return if (kb < 1024.0) {
        String.format(Locale.US, "%.1f KB", kb)
    } else {
        String.format(Locale.US, "%.2f MB", kb / 1024.0)
    }
}

private fun resolveAppVersionLabel(context: Context): String {
    return try {
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.PackageInfoFlags.of(0),
            )
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0)
        }
        info.versionName ?: "1.0"
    } catch (_: Exception) {
        "1.0"
    }
}
