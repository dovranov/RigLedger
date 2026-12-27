package com.example.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import android.util.Base64
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.example.R
import com.example.data.MAX_PROFILE_AVATAR_BASE64_LENGTH
import com.example.data.MAX_RECEIPT_BASE64_LENGTH
import com.example.ui.theme.AsphaltDeep
import com.example.ui.theme.HighwayAmberBright
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.UUID
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

private const val RECEIPT_MAX_EDGE_PX = 960
private const val RECEIPT_TARGET_BASE64_LEN = 360_000
private const val AVATAR_MAX_EDGE_PX = 320
private const val AVATAR_TARGET_BASE64_LEN = 180_000

fun createReceiptCaptureFileAndUri(context: Context): Pair<File, Uri>? {
    return try {
        val dir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val file = File(dir, "receipt_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        file to uri
    } catch (_: Exception) {
        null
    }
}

fun decodeReceiptUriToBitmap(context: Context, uri: Uri): Bitmap? {
    return try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val source = ImageDecoder.createSource(context.contentResolver, uri)
            ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val longest = max(info.size.width, info.size.height)
                if (longest > 1600) {
                    val sample = (longest / 1200).coerceAtLeast(1)
                    decoder.setTargetSampleSize(sample)
                }
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            val longest = max(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (longest / sampleSize > 1600) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            context.contentResolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            }
        }
    } catch (_: Exception) {
        null
    }
}

fun encodeReceiptBitmapToBase64(source: Bitmap): String? {
    return try {
        val longest = max(source.width, source.height)
        val scaled = if (longest > RECEIPT_MAX_EDGE_PX) {
            val ratio = RECEIPT_MAX_EDGE_PX.toFloat() / longest.toFloat()
            val targetW = (source.width * ratio).roundToInt().coerceAtLeast(1)
            val targetH = (source.height * ratio).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(source, targetW, targetH, true)
        } else {
            source
        }

        val qualities = intArrayOf(78, 64, 50, 38)
        var encoded: String? = null
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val candidate = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded = candidate
            if (candidate.length <= RECEIPT_TARGET_BASE64_LEN) break
        }
        if (scaled !== source) {
            scaled.recycle()
        }
        encoded?.takeIf { it.length <= MAX_RECEIPT_BASE64_LENGTH }
    } catch (_: Exception) {
        null
    }
}

fun encodeAvatarBitmapToBase64(source: Bitmap): String? {
    var cropped: Bitmap? = null
    var scaled: Bitmap? = null
    return try {
        val side = min(source.width, source.height).coerceAtLeast(1)
        val xOffset = ((source.width - side) / 2).coerceAtLeast(0)
        val yOffset = ((source.height - side) / 2).coerceAtLeast(0)
        cropped = if (source.width != source.height) {
            Bitmap.createBitmap(source, xOffset, yOffset, side, side)
        } else {
            source
        }
        scaled = if (side > AVATAR_MAX_EDGE_PX) {
            Bitmap.createScaledBitmap(cropped, AVATAR_MAX_EDGE_PX, AVATAR_MAX_EDGE_PX, true)
        } else {
            cropped
        }
        val qualities = intArrayOf(84, 72, 60, 48)
        var encoded: String? = null
        for (q in qualities) {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, q, out)
            val candidate = Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP)
            encoded = candidate
            if (candidate.length <= AVATAR_TARGET_BASE64_LEN) break
        }
        encoded?.takeIf { it.length <= MAX_PROFILE_AVATAR_BASE64_LENGTH }
    } catch (_: Exception) {
        null
    } finally {
        if (scaled != null && scaled !== cropped && scaled !== source) {
            scaled.recycle()
        }
        if (cropped != null && cropped !== source) {
            cropped.recycle()
        }
    }
}

fun decodeBase64ToBitmap(base64: String): Bitmap? {
    return try {
        val bytes = Base64.decode(base64, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (_: Exception) {
        null
    }
}

@Composable
fun rememberReceiptImageBitmap(base64: String?): ImageBitmap? {
    val imageBitmap by produceState<ImageBitmap?>(initialValue = null, key1 = base64) {
        if (base64.isNullOrBlank()) {
            value = null
            return@produceState
        }
        value = withContext(Dispatchers.IO) {
            decodeBase64ToBitmap(base64)?.asImageBitmap()
        }
    }
    return imageBitmap
}

/**
 * Extends [ActivityResultContracts.TakePicture] with explicit [ClipData] and read/write
 * URI permission flags so all OEM camera apps (API 24-36) can write to our FileProvider URI
 * without requiring the dangerous CAMERA permission in AndroidManifest.xml.
 */
private class GrantingTakePictureContract : ActivityResultContracts.TakePicture() {
    override fun createIntent(context: Context, input: Uri): Intent {
        return super.createIntent(context, input).apply {
            clipData = ClipData.newRawUri(null, input)
            addFlags(
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }
}

/**
 * Reusable Compose camera capture launcher using zero-permission system camera delegation,
 * FileProvider temporary URI creation, GrantingTakePictureContract, and background JPEG
 * compression into Base64 for Firestore attachment.
 */
@Composable
fun rememberCameraReceiptCapture(
    onCaptured: (bitmap: Bitmap, base64: String) -> Unit,
    onError: (String) -> Unit,
    onCancelled: () -> Unit = {},
): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pendingFile by remember { mutableStateOf<File?>(null) }
    var pendingUri by remember { mutableStateOf<Uri?>(null) }

    val takePictureLauncher = rememberLauncherForActivityResult(
        contract = GrantingTakePictureContract(),
    ) { success ->
        val file = pendingFile
        val uri = pendingUri
        pendingFile = null
        pendingUri = null

        if (success && uri != null) {
            scope.launch {
                val result = withContext(Dispatchers.IO) {
                    val bitmap = decodeReceiptUriToBitmap(context, uri)
                    val base64 = bitmap?.let { encodeReceiptBitmapToBase64(it) }
                    runCatching { file?.delete() }
                    if (bitmap != null && base64 != null) bitmap to base64 else null
                }
                if (result != null) {
                    onCaptured(result.first, result.second)
                } else {
                    onError("Could not process captured photo. Please try again.")
                }
            }
        } else {
            runCatching { file?.delete() }
            onCancelled()
        }
    }

    return {
        val created = createReceiptCaptureFileAndUri(context)
        if (created == null) {
            onError("Unable to prepare temporary file for camera capture.")
        } else {
            pendingFile = created.first
            pendingUri = created.second
            try {
                takePictureLauncher.launch(created.second)
            } catch (_: ActivityNotFoundException) {
                runCatching { created.first.delete() }
                pendingFile = null
                pendingUri = null
                onError("No camera app is available on this device. Try selecting from Gallery.")
            } catch (_: SecurityException) {
                runCatching { created.first.delete() }
                pendingFile = null
                pendingUri = null
                onError("Camera access was blocked by the system. Try selecting a photo from Gallery.")
            } catch (_: Exception) {
                runCatching { created.first.delete() }
                pendingFile = null
                pendingUri = null
                onError("Unable to open the camera app on this device.")
            }
        }
    }
}

/**
 * Full-screen receipt photo viewer with pinch-to-zoom, retake with camera, and remove controls.
 */
@Composable
fun ReceiptPhotoViewerDialog(
    title: String,
    subtitle: String?,
    receiptPhotoBase64: String,
    onDismiss: () -> Unit,
    onRetakeWithCamera: (() -> Unit)? = null,
    onRemovePhoto: (() -> Unit)? = null,
) {
    val imageBitmap = rememberReceiptImageBitmap(receiptPhotoBase64)
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            color = AsphaltDeep,
            modifier = Modifier.fillMaxSize(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing),
            ) {
                // Header bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ReceiptLong,
                            contentDescription = null,
                            tint = HighwayAmberBright,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!subtitle.isNullOrBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFB4C3D4),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("receipt_viewer_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.cd_close),
                            tint = Color.White,
                        )
                    }
                }

                // Zoomable image area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .padding(horizontal = 12.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.55f))
                        .pointerInput(Unit) {
                            detectTransformGestures { _, pan, zoom, _ ->
                                val nextScale = (scale * zoom).coerceIn(1f, 4f)
                                scale = nextScale
                                offset = if (nextScale > 1f) {
                                    Offset(
                                        x = (offset.x + pan.x).coerceIn(-600f, 600f),
                                        y = (offset.y + pan.y).coerceIn(-600f, 600f),
                                    )
                                } else {
                                    Offset.Zero
                                }
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    if (imageBitmap != null) {
                        Image(
                            bitmap = imageBitmap,
                            contentDescription = stringResource(R.string.cd_view_receipt_photo),
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y,
                                )
                                .testTag("receipt_viewer_image"),
                        )
                    } else {
                        CircularProgressIndicator(color = HighwayAmberBright)
                    }
                }

                // Action footer
                if (onRetakeWithCamera != null || onRemovePhoto != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        if (onRemovePhoto != null) {
                            OutlinedButton(
                                onClick = onRemovePhoto,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    contentColor = Color(0xFFFFB4AB),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("receipt_viewer_remove_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.receipt_photo_remove_button))
                            }
                        }
                        if (onRetakeWithCamera != null) {
                            Button(
                                onClick = onRetakeWithCamera,
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = HighwayAmberBright,
                                    contentColor = AsphaltDeep,
                                ),
                                modifier = Modifier
                                    .weight(1.3f)
                                    .height(48.dp)
                                    .testTag("receipt_viewer_retake_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PhotoCamera,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.receipt_photo_retake_button),
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }
                    }
                } else {
                    Spacer(Modifier.height(14.dp))
                }
            }
        }
    }
}
