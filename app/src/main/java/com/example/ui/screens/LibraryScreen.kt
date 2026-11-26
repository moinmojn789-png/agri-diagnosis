package com.example.ui.screens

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.LocalFlorist
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.DiseaseKnowledgeBase
import com.example.data.model.AppLanguage
import com.example.data.model.DiseaseInfo
import com.example.ui.components.CropFilterChipRow
import com.example.ui.components.SeverityBadge
import com.example.ui.components.t
import com.example.ui.theme.LocalDiagnosticColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(
    knowledgeBase: DiseaseKnowledgeBase,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCrop by remember { mutableStateOf("All") }
    var activeDisease by remember { mutableStateOf<DiseaseInfo?>(null) }

    val cropList = remember(knowledgeBase) { listOf("All") + knowledgeBase.supportedCrops }
    val filteredDiseases = remember(searchQuery, selectedCrop, knowledgeBase) {
        knowledgeBase.search(query = searchQuery, cropFilter = selectedCrop)
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
        ) {
            Column(
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = t(language, "Offline Crop Library", "ऑफ़लाइन रोग ज्ञानकोश"),
                            style = MaterialTheme.typography.headlineMedium
                        )
                        Text(
                            text = "${knowledgeBase.allDiseases.size} ${t(language, "embedded disease profiles • Zero internet", "रोग प्रोफ़ाइल • बिना इंटरनेट")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(t(language, "Search blight, rust, tomato, rice...", "झुलसा, रस्ट, टमाटर, धान खोजें..."))
                    },
                    leadingIcon = {
                        Icon(Icons.Filled.Search, contentDescription = null)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("library_search_input")
                )
            }

            CropFilterChipRow(
                crops = cropList,
                selectedCrop = selectedCrop,
                onSelectCrop = { selectedCrop = it },
                contentPadding = PaddingValues(horizontal = 20.dp)
            )

            Spacer(modifier = Modifier.height(8.dp))

            if (filteredDiseases.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = t(language, "No matching crop diseases found offline.", "कोई मेल खाने वाला रोग नहीं मिला।"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filteredDiseases, key = { it.id }) { disease ->
                        LibraryDiseaseCard(
                            disease = disease,
                            language = language,
                            onClick = { activeDisease = disease }
                        )
                    }
                }
            }
        }
    }

    activeDisease?.let { selected ->
        ModalBottomSheet(
            onDismissRequest = { activeDisease = null },
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            DiseaseGuideSheetContent(
                disease = selected,
                language = language,
                onClose = { activeDisease = null }
            )
        }
    }
}

@Composable
private fun LibraryDiseaseCard(
    disease: DiseaseInfo,
    language: AppLanguage,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick)
            .testTag("library_item_${disease.id}"),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.LocalFlorist,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = disease.localizedCrop(language),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                SeverityBadge(severity = disease.severity, language = language)
            }
            Text(
                text = disease.localizedDiseaseName(language),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (disease.scientificName.isNotBlank()) {
                Text(
                    text = disease.scientificName,
                    style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = disease.localizedSymptoms(language),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiseaseGuideSheetContent(
    disease: DiseaseInfo,
    language: AppLanguage,
    onClose: () -> Unit
) {
    val diag = LocalDiagnosticColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = disease.localizedCrop(language),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = disease.localizedDiseaseName(language),
                    style = MaterialTheme.typography.headlineSmall
                )
                if (disease.scientificName.isNotBlank()) {
                    Text(
                        text = disease.scientificName,
                        style = MaterialTheme.typography.bodySmall.copy(fontStyle = FontStyle.Italic),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Filled.Close, contentDescription = "Close")
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SeverityBadge(severity = disease.severity, language = language)
            Text(
                text = disease.affectedParts,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        HorizontalDivider()

        GuideSectionBlock(
            icon = Icons.Filled.LocalFlorist,
            title = t(language, "Field Symptoms", "लक्षण"),
            body = disease.localizedSymptoms(language),
            tint = MaterialTheme.colorScheme.primary
        )
        GuideSectionBlock(
            icon = Icons.Filled.Eco,
            title = t(language, "Organic / Low-Cost Treatment", "जैविक उपचार"),
            body = disease.organicTreatment,
            tint = diag.healthy
        )
        GuideSectionBlock(
            icon = Icons.Filled.Science,
            title = t(language, "Chemical Control", "रासायनिक उपचार"),
            body = disease.chemicalTreatment,
            tint = MaterialTheme.colorScheme.secondary
        )
        GuideSectionBlock(
            icon = Icons.Filled.Shield,
            title = t(language, "Prevention & Hygiene", "रोकथाम"),
            body = disease.prevention,
            tint = MaterialTheme.colorScheme.tertiary
        )
    }
}

@Composable
private fun GuideSectionBlock(
    icon: ImageVector,
    title: String,
    body: String,
    tint: androidx.compose.ui.graphics.Color
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = tint
                )
            }
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
