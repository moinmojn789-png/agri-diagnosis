package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.BenchmarkResult
import com.example.data.model.ModelStatusInfo
import com.example.ui.components.t
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDiagnosticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OfflineLabScreen(
    language: AppLanguage,
    isAirplaneMode: Boolean,
    modelStatus: ModelStatusInfo,
    benchmarkResult: BenchmarkResult?,
    isBenchmarking: Boolean,
    onBack: () -> Unit,
    onRefreshAirplaneMode: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onImportTfliteUri: (android.net.Uri) -> Unit,
    onResetModel: () -> Unit,
    onRunBenchmark: () -> Unit,
    modifier: Modifier = Modifier
) {
    LaunchedEffect(Unit) {
        onRefreshAirplaneMode()
    }

    val modelPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportTfliteUri(uri)
        }
    }

    val diag = LocalDiagnosticColors.current

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = t(language, "Offline AI Lab & Settings", "ऑफ़लाइन एआई लैब व सेटिंग्स"),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("offline_lab_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t(language, "Back", "वापस")
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 760.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Airplane Mode & Zero-Network Verification Card
                item {
                    Surface(
                        color = if (isAirplaneMode) diag.healthyBg else MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAirplaneMode) Icons.Filled.AirplanemodeActive else Icons.Filled.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (isAirplaneMode) diag.healthy else MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = if (isAirplaneMode) {
                                            t(language, "Airplane Mode: ACTIVE", "एयरप्लेन मोड: सक्रिय")
                                        } else {
                                            t(language, "Zero-Internet Architecture", "शून्य-इंटरनेट आर्किटेक्चर")
                                        },
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (isAirplaneMode) diag.healthy else MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                                IconButton(
                                    onClick = onRefreshAirplaneMode,
                                    modifier = Modifier.testTag("refresh_airplane_status_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Refresh,
                                        contentDescription = "Refresh status",
                                        tint = if (isAirplaneMode) diag.healthy else MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Text(
                                text = t(
                                    language,
                                    "AndroidManifest.xml declares zero INTERNET permissions. All leaf preprocessing, TFLite inference, treatment JSON lookups, and SQLite scan history execute 100% locally on your device.",
                                    "इस ऐप में कोई इंटरनेट अनुमति नहीं है। सभी पत्ती विश्लेषण, TFLite मॉडल, उपचार जानकारी और इतिहास 100% फ़ोन पर ऑफ़लाइन चलते हैं।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                // Active TFLite Model Inspector & Custom Model Drop-In
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = t(language, "On-Device Model Runtime", "ऑन-डिवाइस मॉडल इंजन"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }

                            SpecRow(t(language, "Engine", "इंजन"), modelStatus.engineName)
                            SpecRow(t(language, "Model File", "मॉडल फ़ाइल"), modelStatus.modelFileName)
                            SpecRow(t(language, "Input Tensor", "इनपुट आकार"), modelStatus.inputResolution)
                            SpecRow(t(language, "Precision", "क्वांटाइज़ेशन"), modelStatus.quantization)
                            SpecRow(
                                t(language, "Model Footprint", "मॉडल आकार"),
                                "${String.format(java.util.Locale.US, "%.2f", modelStatus.modelSizeKb / 1024f)} MB (<50 MB target)"
                            )
                            SpecRow(t(language, "Knowledge Base", "रोग वर्ग"), "${modelStatus.classCount} offline classes")

                            HorizontalDivider()

                            Text(
                                text = t(
                                    language,
                                    "Drop in your custom MobileNetV2 or MobileNetV3Small PlantVillage .tflite file anytime — loaded via MappedByteBuffer with zero recompilation.",
                                    "अपना प्रशिक्षित MobileNetV2 या MobileNetV3Small .tflite मॉडल सीधे फ़ोन स्टोरेज से लोड करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                FilledTonalButton(
                                    onClick = { modelPickerLauncher.launch(arrayOf("*/*")) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("import_tflite_button")
                                ) {
                                    Icon(Icons.Filled.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(t(language, "Load .tflite", ".tflite लोड करें"))
                                }
                                if (modelStatus.isCustomTfliteActive) {
                                    OutlinedButton(
                                        onClick = onResetModel,
                                        modifier = Modifier.testTag("reset_model_button")
                                    ) {
                                        Icon(Icons.Filled.Restore, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(t(language, "Reset", "रीसेट"))
                                    }
                                }
                            }
                        }
                    }
                }

                // Live Offline CPU Inference Benchmark (<3s milestone verification)
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Speed,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                                Text(
                                    text = t(language, "Airplane Mode Benchmark", "ऑफ़लाइन गति परीक्षण"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = t(
                                    language,
                                    "Runs 5 consecutive 224×224 leaf preprocessing + inference cycles on CPU to verify the <3,000 ms latency target.",
                                    "CPU पर लगातार 5 पत्ती परीक्षण चलाकर <3 सेकंड गति लक्ष्य की पुष्टि करें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Button(
                                onClick = onRunBenchmark,
                                enabled = !isBenchmarking,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("run_benchmark_button")
                            ) {
                                if (isBenchmarking) {
                                    CircularProgressIndicator(
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(t(language, "Running 5× Offline Cycles...", "परीक्षण जारी..."))
                                } else {
                                    Icon(Icons.Filled.Speed, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(t(language, "Run 5× Offline Inference Benchmark", "5× ऑफ़लाइन गति परीक्षण चलाएं"))
                                }
                            }

                            if (benchmarkResult != null) {
                                Surface(
                                    color = if (benchmarkResult.passedUnderThreeSeconds) diag.healthyBg else diag.highBg,
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.CheckCircle,
                                                contentDescription = null,
                                                tint = diag.healthy,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = if (benchmarkResult.passedUnderThreeSeconds) {
                                                    t(language, "PASSED: All runs under 3,000 ms offline", "सफल: सभी परीक्षण 3 सेकंड से कम में पूर्ण")
                                                } else {
                                                    t(language, "Completed (>3,000 ms peak)", "परीक्षण पूर्ण")
                                                },
                                                style = MaterialTheme.typography.labelLarge,
                                                color = diag.healthy
                                            )
                                        }
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            BenchmarkStat("MIN", "${benchmarkResult.minLatencyMs} ms")
                                            BenchmarkStat("AVG", "${benchmarkResult.avgLatencyMs} ms")
                                            BenchmarkStat("MAX", "${benchmarkResult.maxLatencyMs} ms")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Regional Language Preference (English / Hindi)
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Translate,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Text(
                                    text = t(language, "Field Interface Language", "ऐप की भाषा"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                AppLanguage.entries.forEach { lang ->
                                    FilterChip(
                                        selected = language == lang,
                                        onClick = { onSelectLanguage(lang) },
                                        label = { Text(lang.displayLabel) },
                                        modifier = Modifier.testTag("lang_chip_${lang.code}")
                                    )
                                }
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun BenchmarkStat(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
