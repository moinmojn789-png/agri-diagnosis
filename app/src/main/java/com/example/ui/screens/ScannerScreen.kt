package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Sensors
import androidx.compose.material.icons.filled.SensorsOff
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.data.model.AppLanguage
import com.example.data.model.DiagnosisResult
import com.example.data.model.SampleLeafPreset
import com.example.ml.ImagePreprocessor
import com.example.ui.components.CropFilterChipRow
import com.example.ui.components.SeverityBadge
import com.example.ui.components.t
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicReference
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScannerScreen(
    language: AppLanguage,
    selectedCropHint: String,
    supportedCrops: List<String>,
    liveScanEnabled: Boolean,
    livePrediction: DiagnosisResult?,
    isAnalyzing: Boolean,
    samplePresets: List<SampleLeafPreset>,
    onSelectCropHint: (String) -> Unit,
    onToggleLiveScan: (Boolean) -> Unit,
    onLiveFrame: (Bitmap) -> Unit,
    onCaptureFrame: (Bitmap) -> Unit,
    onPickGalleryPhoto: (android.net.Uri) -> Unit,
    onSelectSamplePreset: (SampleLeafPreset) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }
    var cameraUnavailableError by remember { mutableStateOf<String?>(null) }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var showSamplesSheet by remember { mutableStateOf(false) }

    // Holds the most recent correctly-rotated Bitmap straight from ImageProxy (zero JPEG round-trip!)
    val latestFrameRef = remember { AtomicReference<Bitmap?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            latestFrameRef.getAndSet(null)?.recycle()
        }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onPickGalleryPhoto(uri)
        }
    }

    val cropOptions = remember(supportedCrops) { listOf("Auto") + supportedCrops }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0A140F))
    ) {
        if (hasCameraPermission && cameraUnavailableError == null) {
            CameraXLiveViewfinder(
                liveScanEnabled = liveScanEnabled,
                onCameraBound = { camera -> boundCamera = camera },
                onCameraError = { err -> cameraUnavailableError = err },
                onFrameAvailable = { bitmap ->
                    val previous = latestFrameRef.getAndSet(bitmap)
                    previous?.recycle()
                },
                onLiveAnalyzeFrame = onLiveFrame,
                modifier = Modifier.fillMaxSize()
            )
            BotanicalReticleOverlay(modifier = Modifier.fillMaxSize())
        } else {
            CameraFallbackPanel(
                language = language,
                hasPermission = hasCameraPermission,
                cameraError = cameraUnavailableError,
                onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                onOpenGallery = {
                    photoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                onOpenSamples = { showSamplesSheet = true }
            )
        }

        // Top HUD Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = Color(0xB30B1A13),
                    shape = RoundedCornerShape(50)
                ) {
                    Text(
                        text = t(language, "CameraX • Direct ImageProxy", "कैमराएक्स • ऑफ़लाइन स्कैन"),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(0xFFD6F5E0),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        color = Color(0xB30B1A13),
                        shape = CircleShape
                    ) {
                        IconButton(
                            onClick = { onToggleLiveScan(!liveScanEnabled) },
                            modifier = Modifier.testTag("toggle_live_scan_button")
                        ) {
                            Icon(
                                imageVector = if (liveScanEnabled) Icons.Filled.Sensors else Icons.Filled.SensorsOff,
                                contentDescription = t(language, "Toggle live detection", "लाइव जांच चालू/बंद"),
                                tint = if (liveScanEnabled) Color(0xFF7ED8A0) else Color.White.copy(alpha = 0.6f)
                            )
                        }
                    }

                    if (hasCameraPermission && cameraUnavailableError == null) {
                        Surface(
                            color = Color(0xB30B1A13),
                            shape = CircleShape
                        ) {
                            IconButton(
                                onClick = {
                                    val next = !torchEnabled
                                    torchEnabled = next
                                    boundCamera?.cameraControl?.enableTorch(next)
                                },
                                modifier = Modifier.testTag("toggle_torch_button")
                            ) {
                                Icon(
                                    imageVector = if (torchEnabled) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                                    contentDescription = t(language, "Toggle flashlight", "फ्लैशलाइट"),
                                    tint = if (torchEnabled) Color(0xFFF5B75B) else Color.White
                                )
                            }
                        }
                    }
                }
            }

            CropFilterChipRow(
                crops = cropOptions,
                selectedCrop = selectedCropHint,
                onSelectCrop = onSelectCropHint
            )
        }

        // Bottom Live HUD + Capture Controls
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (liveScanEnabled && livePrediction != null && hasCameraPermission && cameraUnavailableError == null) {
                LiveInferenceHudCard(
                    prediction = livePrediction,
                    language = language
                )
            }

            Surface(
                color = Color(0xCC0D1B14),
                shape = RoundedCornerShape(28.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("scanner_gallery_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PhotoLibrary,
                            contentDescription = t(language, "Pick leaf from gallery", "गैलरी से पत्ती चुनें"),
                            tint = Color.White,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = t(language, "Gallery", "गैलरी"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFD0E3D7)
                        )
                    }

                    // Primary Capture & Diagnose Shutter Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .border(3.dp, Color(0xFF7ED8A0), CircleShape)
                            .padding(5.dp)
                            .clip(CircleShape)
                            .background(if (isAnalyzing) Color(0xFF3E634F) else Color(0xFF7ED8A0))
                            .clickable(enabled = !isAnalyzing) {
                                val frame = latestFrameRef.get()
                                if (frame != null && !frame.isRecycled) {
                                    val copy = frame.copy(Bitmap.Config.ARGB_8888, false)
                                    onCaptureFrame(copy)
                                } else {
                                    showSamplesSheet = true
                                }
                            }
                            .testTag("capture_leaf_button")
                    ) {
                        if (isAnalyzing) {
                            CircularProgressIndicator(
                                color = Color(0xFF0A291A),
                                strokeWidth = 3.dp,
                                modifier = Modifier.size(28.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Filled.CameraAlt,
                                contentDescription = t(language, "Capture and diagnose leaf", "पत्ती स्कैन करें"),
                                tint = Color(0xFF0A291A),
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { showSamplesSheet = true }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("scanner_samples_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Science,
                            contentDescription = t(language, "Test offline samples", "ऑफ़लाइन नमूने"),
                            tint = Color(0xFFF5B75B),
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = t(language, "Samples", "नमूने"),
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFFF5D8A8)
                        )
                    }
                }
            }
        }
    }

    if (showSamplesSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSamplesSheet = false },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = t(language, "Offline Leaf Test Samples", "ऑफ़लाइन पत्ती नमूने"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = { showSamplesSheet = false }) {
                        Icon(Icons.Filled.Close, contentDescription = "Close")
                    }
                }
                Text(
                    text = t(
                        language,
                        "Select a bundled field reference leaf to test the complete offline preprocessing and inference pipeline.",
                        "ऑफ़लाइन जांच परखने के लिए नीचे से कोई भी नमूना पत्ती चुनें।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                LazyRow(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(samplePresets, key = { it.id }) { preset ->
                        Surface(
                            onClick = {
                                showSamplesSheet = false
                                onSelectSamplePreset(preset)
                            },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.width(164.dp)
                        ) {
                            Column {
                                Image(
                                    painter = painterResource(id = preset.drawableRes),
                                    contentDescription = preset.titleEn,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(110.dp)
                                )
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (language == AppLanguage.HINDI) preset.titleHi else preset.titleEn,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (language == AppLanguage.HINDI) preset.subtitleHi else preset.subtitleEn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CameraXLiveViewfinder(
    liveScanEnabled: Boolean,
    onCameraBound: (Camera) -> Unit,
    onCameraError: (String) -> Unit,
    onFrameAvailable: (Bitmap) -> Unit,
    onLiveAnalyzeFrame: (Bitmap) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var lastLiveTimestamp by remember { mutableLongStateOf(0L) }
    val liveScanRef = remember { AtomicReference(liveScanEnabled) }
    liveScanRef.set(liveScanEnabled)

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            val previewView = PreviewView(ctx).apply {
                scaleType = PreviewView.ScaleType.FILL_CENTER
            }
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                runCatching {
                    val cameraProvider = cameraProviderFuture.get()
                    val preview = Preview.Builder().build().also {
                        it.surfaceProvider = previewView.surfaceProvider
                    }
                    val imageAnalysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()

                    imageAnalysis.setAnalyzer(analysisExecutor) { imageProxy ->
                        try {
                            val rotatedBitmap = ImagePreprocessor.imageProxyToBitmap(imageProxy)
                            val latestCopy = rotatedBitmap.copy(Bitmap.Config.ARGB_8888, false)
                            onFrameAvailable(latestCopy)

                            val now = SystemClock.elapsedRealtime()
                            if (liveScanRef.get() && now - lastLiveTimestamp >= 750L) {
                                lastLiveTimestamp = now
                                onLiveAnalyzeFrame(rotatedBitmap)
                            } else {
                                rotatedBitmap.recycle()
                            }
                        } catch (_: Exception) {
                            // Gracefully skip transient frame conversion error
                        } finally {
                            imageProxy.close()
                        }
                    }

                    cameraProvider.unbindAll()
                    val camera = cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        CameraSelector.DEFAULT_BACK_CAMERA,
                        preview,
                        imageAnalysis
                    )
                    onCameraBound(camera)
                }.onFailure { err ->
                    onCameraError(err.message ?: "Camera hardware unavailable on this device.")
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        }
    )
}

@Composable
private fun BotanicalReticleOverlay(modifier: Modifier = Modifier) {
    val infiniteTransition = rememberInfiniteTransition(label = "scan_sweep")
    val sweepFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "sweep_y"
    )

    Canvas(modifier = modifier) {
        val boxSide = minOf(size.width, size.height) * 0.68f
        val left = (size.width - boxSide) / 2f
        val top = (size.height - boxSide) / 2f - 28.dp.toPx()
        val cornerLen = 28.dp.toPx()
        val strokeWidth = 3.dp.toPx()
        val accent = Color(0xFF7ED8A0)

        // Subtle bounding frame
        drawRoundRect(
            color = Color.White.copy(alpha = 0.25f),
            topLeft = Offset(left, top),
            size = Size(boxSide, boxSide),
            cornerRadius = CornerRadius(24.dp.toPx()),
            style = Stroke(width = 1.dp.toPx())
        )

        // Animated horizontal scan beam
        val sweepY = top + 14.dp.toPx() + (boxSide - 28.dp.toPx()) * sweepFraction
        drawLine(
            color = accent.copy(alpha = 0.55f),
            start = Offset(left + 14.dp.toPx(), sweepY),
            end = Offset(left + boxSide - 14.dp.toPx(), sweepY),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )

        // 4 crisp corner brackets
        val corners = listOf(
            // Top-left
            Offset(left, top + cornerLen) to Offset(left, top),
            Offset(left, top) to Offset(left + cornerLen, top),
            // Top-right
            Offset(left + boxSide - cornerLen, top) to Offset(left + boxSide, top),
            Offset(left + boxSide, top) to Offset(left + boxSide, top + cornerLen),
            // Bottom-left
            Offset(left, top + boxSide - cornerLen) to Offset(left, top + boxSide),
            Offset(left, top + boxSide) to Offset(left + cornerLen, top + boxSide),
            // Bottom-right
            Offset(left + boxSide - cornerLen, top + boxSide) to Offset(left + boxSide, top + boxSide),
            Offset(left + boxSide, top + boxSide) to Offset(left + boxSide, top + boxSide - cornerLen)
        )
        corners.forEach { (start, end) ->
            drawLine(
                color = accent,
                start = start,
                end = end,
                strokeWidth = strokeWidth,
                cap = StrokeCap.Round
            )
        }
    }
}

@Composable
private fun LiveInferenceHudCard(
    prediction: DiagnosisResult,
    language: AppLanguage
) {
    Surface(
        color = Color(0xD90E1E16),
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (prediction.leafDetected) {
                        "${prediction.primaryDisease.localizedCrop(language)} • ${prediction.primaryDisease.localizedDiseaseName(language)}"
                    } else {
                        t(language, "Center a crop leaf inside the frame", "पत्ती को फ्रेम के बीच में रखें")
                    },
                    style = MaterialTheme.typography.titleSmall,
                    color = Color.White,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (prediction.leafDetected) {
                        "${(prediction.confidence * 100).roundToInt()}% conf • ${prediction.inferenceTimeMs} ms • ${prediction.telemetry.affectedAreaPercent}% spots"
                    } else {
                        "Foliage coverage: ${prediction.telemetry.leafCoveragePercent}% • ${prediction.inferenceTimeMs} ms"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                    color = Color(0xFFA7D9B9)
                )
            }
            if (prediction.leafDetected) {
                Spacer(modifier = Modifier.width(8.dp))
                SeverityBadge(
                    severity = prediction.primaryDisease.severity,
                    language = language
                )
            }
        }
    }
}

@Composable
private fun CameraFallbackPanel(
    language: AppLanguage,
    hasPermission: Boolean,
    cameraError: String?,
    onRequestPermission: () -> Unit,
    onOpenGallery: () -> Unit,
    onOpenSamples: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                color = Color(0xFF1A3A2A),
                shape = CircleShape,
                modifier = Modifier.size(68.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.CameraAlt,
                        contentDescription = null,
                        tint = Color(0xFF7ED8A0),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
            Text(
                text = if (!hasPermission) {
                    t(language, "Camera Access Needed", "कैमरा अनुमति आवश्यक है")
                } else {
                    t(language, "Camera Preview Unavailable", "कैमरा प्रीव्यू उपलब्ध नहीं है")
                },
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                text = cameraError ?: t(
                    language,
                    "AgriDiagnose analyzes leaves strictly on-device with zero internet usage. You can also diagnose from Gallery or built-in Samples.",
                    "AgriDiagnose पत्तियों की जांच पूरी तरह ऑफ़लाइन करता है। आप गैलरी या नमूना पत्तियों से भी जांच कर सकते हैं।"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFB8CEBE),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            if (!hasPermission) {
                Button(
                    onClick = onRequestPermission,
                    modifier = Modifier.testTag("grant_camera_permission_button")
                ) {
                    Text(t(language, "Enable Camera", "कैमरा चालू करें"))
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilledTonalButton(onClick = onOpenGallery) {
                    Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t(language, "Gallery", "गैलरी"))
                }
                FilledTonalButton(onClick = onOpenSamples) {
                    Icon(Icons.Filled.Science, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(t(language, "Test Samples", "नमूने आज़माएं"))
                }
            }
        }
    }
}
