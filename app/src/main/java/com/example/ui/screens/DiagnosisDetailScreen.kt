package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.local.ScanRecordEntity
import com.example.data.model.AppLanguage
import com.example.data.model.DiseaseInfo
import com.example.data.model.SeverityLevel
import com.example.ui.components.AnimatedConfidenceRing
import com.example.ui.components.LeafTelemetryPanel
import com.example.ui.components.SeverityBadge
import com.example.ui.components.t
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDiagnosticColors
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DiagnosisDetailScreen(
    scan: ScanRecordEntity?,
    diseaseInfo: DiseaseInfo?,
    language: AppLanguage,
    onBack: () -> Unit,
    onSaveNotes: (String) -> Unit,
    onToggleTreated: (Boolean) -> Unit,
    onDeleteScan: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var notesDraft by remember(scan?.id) { mutableStateOf(scan?.fieldNotes.orEmpty()) }

    LaunchedEffect(scan?.fieldNotes) {
        if (scan != null && notesDraft.isEmpty() && scan.fieldNotes.isNotEmpty()) {
            notesDraft = scan.fieldNotes
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = t(language, "Diagnosis Report", "निदान रिपोर्ट"),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("detail_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = t(language, "Back", "वापस")
                        )
                    }
                },
                actions = {
                    if (scan != null) {
                        IconButton(
                            onClick = { showDeleteDialog = true },
                            modifier = Modifier.testTag("detail_delete_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = t(language, "Delete scan", "स्कैन हटाएं"),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { innerPadding ->
        if (scan == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = t(language, "Scan record not found.", "स्कैन रिकॉर्ड नहीं मिला।"),
                    style = MaterialTheme.typography.bodyLarge
                )
            }
            return@Scaffold
        }

        val severity = SeverityLevel.fromRaw(scan.severity)
        val diagColors = LocalDiagnosticColors.current
        val timestampText = SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.getDefault())
            .format(Date(scan.timestamp))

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
                // Leaf Image Header with Latency Telemetry Pill
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(228.dp)
                            .clip(MaterialTheme.shapes.large)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        AsyncImage(
                            model = File(scan.imagePath),
                            contentDescription = "${scan.cropName} ${scan.diseaseName}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Surface(
                            color = Color(0xCC0D1E15),
                            shape = RoundedCornerShape(50),
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Memory,
                                    contentDescription = null,
                                    tint = Color(0xFF7ED8A0),
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = "${scan.engineMode} • ${scan.inferenceTimeMs} ms",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White
                                )
                            }
                        }
                    }
                }

                // Primary Diagnosis Card + Animated Confidence Ring
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.large,
                        tonalElevation = 2.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = diseaseInfo?.localizedCrop(language) ?: scan.cropName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = diseaseInfo?.localizedDiseaseName(language) ?: scan.diseaseName,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (!diseaseInfo?.scientificName.isNullOrBlank()) {
                                    Text(
                                        text = diseaseInfo!!.scientificName,
                                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    SeverityBadge(severity = severity, language = language)
                                    Text(
                                        text = timestampText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            AnimatedConfidenceRing(
                                confidence = scan.confidence,
                                severity = severity,
                                size = 84.dp
                            )
                        }
                    }
                }

                // Leaf Spectral Breakdown Panel
                item {
                    LeafTelemetryPanel(
                        chlorophyllPct = scan.chlorophyllPercent,
                        chlorosisPct = scan.chlorosisPercent,
                        necrosisPct = scan.necrosisPercent,
                        rustPct = scan.rustPercent,
                        affectedPct = scan.affectedAreaPercent,
                        language = language
                    )
                }

                // Top-3 Differential Confidence Distribution
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surface,
                        shape = MaterialTheme.shapes.medium,
                        tonalElevation = 1.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = t(language, "Top-3 On-Device Predictions", "शीर्ष-3 ऑफ़लाइन अनुमान"),
                                style = MaterialTheme.typography.titleSmall
                            )
                            ConfidenceBarRow(
                                label = "${scan.cropName} • ${scan.diseaseName}",
                                confidence = scan.confidence,
                                accent = if (scan.isHealthy) diagColors.healthy else MaterialTheme.colorScheme.primary
                            )
                            if (scan.secondLabel.isNotBlank()) {
                                ConfidenceBarRow(
                                    label = scan.secondLabel,
                                    confidence = scan.secondConfidence,
                                    accent = MaterialTheme.colorScheme.secondary
                                )
                            }
                            if (scan.thirdLabel.isNotBlank()) {
                                ConfidenceBarRow(
                                    label = scan.thirdLabel,
                                    confidence = scan.thirdConfidence,
                                    accent = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }

                // Offline Knowledge Base Treatment Tabs
                if (diseaseInfo != null) {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = MaterialTheme.shapes.large,
                            tonalElevation = 1.dp,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(bottom = 18.dp)) {
                                val tabs = listOf(
                                    t(language, "Symptoms", "लक्षण") to Icons.Filled.Visibility,
                                    t(language, "Organic", "जैविक उपचार") to Icons.Filled.Eco,
                                    t(language, "Chemical", "रासायनिक") to Icons.Filled.Science,
                                    t(language, "Prevention", "रोकथाम") to Icons.Filled.Shield
                                )
                                SecondaryScrollableTabRow(
                                    selectedTabIndex = selectedTab,
                                    edgePadding = 12.dp,
                                    containerColor = Color.Transparent
                                ) {
                                    tabs.forEachIndexed { idx, (title, icon) ->
                                        Tab(
                                            selected = selectedTab == idx,
                                            onClick = { selectedTab = idx },
                                            text = { Text(title, style = MaterialTheme.typography.labelMedium) },
                                            icon = { Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Column(
                                    modifier = Modifier.padding(horizontal = 18.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    when (selectedTab) {
                                        0 -> {
                                            Text(
                                                text = diseaseInfo.localizedSymptoms(language),
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                            Surface(
                                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                shape = MaterialTheme.shapes.small,
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text(
                                                        text = t(language, "Likely Causes & Spread", "कारण एवं फैलाव"),
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                    Spacer(modifier = Modifier.height(4.dp))
                                                    Text(
                                                        text = diseaseInfo.causes,
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    Spacer(modifier = Modifier.height(6.dp))
                                                    Text(
                                                        text = "${t(language, "Affected Parts:", "प्रभावित भाग:")} ${diseaseInfo.affectedParts}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                }
                                            }
                                        }

                                        1 -> {
                                            Text(
                                                text = t(language, "Low-Cost Organic & Bio Remedy", "जैविक एवं प्राकृतिक उपचार"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = diagColors.healthy
                                            )
                                            Text(
                                                text = diseaseInfo.organicTreatment,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }

                                        2 -> {
                                            Text(
                                                text = t(language, "Targeted Agronomic Control", "अनुशंसित रासायनिक नियंत्रण"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.secondary
                                            )
                                            Text(
                                                text = diseaseInfo.chemicalTreatment,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }

                                        3 -> {
                                            Text(
                                                text = t(language, "Field Prevention & Crop Hygiene", "रोकथाम एवं खेत प्रबंधन"),
                                                style = MaterialTheme.typography.titleSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                            Text(
                                                text = diseaseInfo.prevention,
                                                style = MaterialTheme.typography.bodyLarge
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Local Field Log: Treated Toggle + Notes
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
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = if (scan.isTreated) diagColors.healthy else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Column {
                                        Text(
                                            text = t(language, "Treatment Applied", "उपचार किया गया"),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = t(language, "Track follow-up status locally", "उपचार की स्थिति दर्ज करें"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Switch(
                                    checked = scan.isTreated,
                                    onCheckedChange = onToggleTreated,
                                    modifier = Modifier.testTag("toggle_treated_switch")
                                )
                            }

                            OutlinedTextField(
                                value = notesDraft,
                                onValueChange = { notesDraft = it },
                                label = {
                                    Text(t(language, "Field Notes (Plot #, spray date, observations)", "खेत के नोट्स (प्लॉट, छिड़काव तिथि)"))
                                },
                                minLines = 2,
                                maxLines = 4,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("field_notes_input")
                            )

                            FilledTonalButton(
                                onClick = { onSaveNotes(notesDraft) },
                                modifier = Modifier
                                    .align(Alignment.End)
                                    .testTag("save_notes_button")
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(t(language, "Save Notes Offline", "नोट्स सहेजें"))
                            }
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(16.dp)) }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(t(language, "Delete Scan Record?", "स्कैन रिकॉर्ड हटाएं?")) },
            text = {
                Text(
                    t(
                        language,
                        "This removes the scan photo and field notes from local SQLite storage.",
                        "यह फ़ोटो और खेत के नोट्स को फ़ोन से स्थायी रूप से हटा देगा।"
                    )
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteScan()
                    }
                ) {
                    Text(t(language, "Delete", "हटाएं"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(t(language, "Cancel", "रद्द करें"))
                }
            }
        )
    }
}

@Composable
private fun ConfidenceBarRow(
    label: String,
    confidence: Float,
    accent: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "${(confidence * 100f).roundToInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = accent
            )
        }
        LinearProgressIndicator(
            progress = { confidence.coerceIn(0f, 1f) },
            color = accent,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
        )
    }
}
