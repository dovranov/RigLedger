package com.example.ui.earnings

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.DocumentScanner
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.AttachedDocument
import com.example.ui.ai.SUPPORTED_DOC_MIME_TYPES
import com.example.ui.ai.readAttachedDocument
import com.example.ui.components.decodeReceiptUriToBitmap
import com.example.ui.components.rememberCameraReceiptCapture
import com.example.ui.theme.DieselEmerald
import com.example.viewmodel.EarningParseState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EarningsScanAutoEntryCard(
    earningParseState: EarningParseState,
    onScanBitmap: (Bitmap) -> Unit,
    onScanDocument: (AttachedDocument) -> Unit,
    onQuickParseNote: (String) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    autoFillNotice: String? = null,
    onDismissNotice: () -> Unit = {},
    testTagPrefix: String = "earnings_scan",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showNoteBox by remember { mutableStateOf(false) }
    var quickNoteText by remember { mutableStateOf("") }
    var isReadingLocalFile by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val isParsing = earningParseState is EarningParseState.Parsing || isReadingLocalFile
    val activeError = localError ?: (earningParseState as? EarningParseState.Error)?.message

    LaunchedEffect(earningParseState) {
        if (earningParseState is EarningParseState.Success) {
            quickNoteText = ""
            showNoteBox = false
            localError = null
        }
    }

    val launchCameraCapture = rememberCameraReceiptCapture(
        onCaptured = { bitmap, _ ->
            localError = null
            onScanBitmap(bitmap)
        },
        onError = { message ->
            localError = message
        },
    )

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isReadingLocalFile = true
                localError = null
                val bitmap = withContext(Dispatchers.IO) {
                    decodeReceiptUriToBitmap(context, uri)
                }
                isReadingLocalFile = false
                if (bitmap != null) {
                    onScanBitmap(bitmap)
                } else {
                    localError = "Unable to decode the selected photo."
                }
            }
        }
    }

    val documentPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                isReadingLocalFile = true
                localError = null
                val result = withContext(Dispatchers.IO) {
                    readAttachedDocument(context, uri)
                }
                isReadingLocalFile = false
                result.fold(
                    onSuccess = { doc -> onScanDocument(doc) },
                    onFailure = { e ->
                        localError = e.localizedMessage ?: "Unable to read the selected file."
                    },
                )
            }
        }
    }

    Surface(
        shape = RoundedCornerShape(if (compact) 16.dp else 22.dp),
        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = if (compact) 0.34f else 0.36f),
        border = BorderStroke(
            width = 1.dp,
            color = DieselEmerald.copy(alpha = 0.25f),
        ),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(if (compact) 10.dp else 14.dp),
            verticalArrangement = Arrangement.spacedBy(if (compact) 8.dp else 10.dp),
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(if (compact) 34.dp else 40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(DieselEmerald.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DocumentScanner,
                        contentDescription = null,
                        tint = DieselEmerald,
                        modifier = Modifier.size(if (compact) 18.dp else 22.dp),
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.earning_scan_title),
                            style = if (compact) {
                                MaterialTheme.typography.titleSmall
                            } else {
                                MaterialTheme.typography.titleMedium
                            },
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = DieselEmerald.copy(alpha = 0.16f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = DieselEmerald,
                                    modifier = Modifier.size(12.dp),
                                )
                                Text(
                                    text = "AI",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = DieselEmerald,
                                )
                            }
                        }
                    }
                    if (!compact) {
                        Text(
                            text = stringResource(R.string.earning_scan_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                IconButton(
                    onClick = { showNoteBox = !showNoteBox },
                    enabled = !isParsing,
                    modifier = Modifier.testTag("${testTagPrefix}_note_toggle"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EditNote,
                        contentDescription = stringResource(R.string.earning_scan_note_button),
                        tint = if (showNoteBox) DieselEmerald else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // 3 Primary Scan Action Buttons (Camera, Gallery, PDF/File) — >= 48.dp touch targets
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                FilledTonalButton(
                    onClick = {
                        localError = null
                        onClearError()
                        launchCameraCapture()
                    },
                    enabled = !isParsing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = DieselEmerald,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_camera_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CameraAlt,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.earning_scan_camera_button),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = {
                        localError = null
                        onClearError()
                        try {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        } catch (_: Exception) {
                            localError = "Photo picker is unavailable on this device."
                        }
                    },
                    enabled = !isParsing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(0.95f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_gallery_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.earning_scan_gallery_button),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                OutlinedButton(
                    onClick = {
                        localError = null
                        onClearError()
                        try {
                            documentPickerLauncher.launch(SUPPORTED_DOC_MIME_TYPES)
                        } catch (_: Exception) {
                            localError = "No file picker app is available on this device."
                        }
                    },
                    enabled = !isParsing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("${testTagPrefix}_file_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Description,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp),
                    )
                    Spacer(Modifier.width(5.dp))
                    Text(
                        text = stringResource(R.string.earning_scan_file_button),
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // Expandable Quick Note Auto-Entry Row
            AnimatedVisibility(visible = showNoteBox) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = quickNoteText,
                        onValueChange = {
                            quickNoteText = it
                            localError = null
                        },
                        enabled = !isParsing,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.earning_scan_note_placeholder),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("${testTagPrefix}_note_input"),
                    )
                    FilledTonalButton(
                        onClick = {
                            localError = null
                            onQuickParseNote(quickNoteText)
                        },
                        enabled = !isParsing && quickNoteText.isNotBlank(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 52.dp)
                            .testTag("${testTagPrefix}_note_submit"),
                    ) {
                        Text(
                            text = stringResource(R.string.earning_scan_fill_button),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }

            // Live Parsing Status Indicator
            AnimatedVisibility(visible = isParsing) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("${testTagPrefix}_loading_indicator"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.2.dp,
                            color = DieselEmerald,
                        )
                        Text(
                            text = stringResource(R.string.earning_scan_parsing_status),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Success Auto-Fill Confirmation Notice (shown inside EarningFormSheet)
            AnimatedVisibility(visible = autoFillNotice != null && !isParsing) {
                if (autoFillNotice != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = DieselEmerald.copy(alpha = 0.14f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_autofill_notice"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = DieselEmerald,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = autoFillNotice,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onDismissNotice,
                                modifier = Modifier.testTag("${testTagPrefix}_dismiss_notice"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Error Banner
            AnimatedVisibility(visible = activeError != null && !isParsing) {
                if (activeError != null) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("${testTagPrefix}_error_banner"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = activeError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    localError = null
                                    onClearError()
                                },
                                modifier = Modifier.testTag("${testTagPrefix}_dismiss_error"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = stringResource(R.string.cd_close),
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
