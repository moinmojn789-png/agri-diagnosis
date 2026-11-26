package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ScanRecordEntity
import com.example.data.model.AppLanguage
import com.example.ui.components.t
import com.example.ui.theme.LocalDiagnosticColors

private enum class HistoryFilter { ALL, DISEASED, HEALTHY, TREATED }

@Composable
fun HistoryScreen(
    scans: List<ScanRecordEntity>,
    language: AppLanguage,
    onOpenScanDetail: (Long) -> Unit,
    onOpenScanner: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf(HistoryFilter.ALL) }
    val diag = LocalDiagnosticColors.current

    val filtered = remember(scans, activeFilter) {
        when (activeFilter) {
            HistoryFilter.ALL -> scans
            HistoryFilter.DISEASED -> scans.filter { !it.isHealthy }
            HistoryFilter.HEALTHY -> scans.filter { it.isHealthy }
            HistoryFilter.TREATED -> scans.filter { it.isTreated }
        }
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
                modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 10.dp)
            ) {
                Text(
                    text = t(language, "Local Field History", "स्थानीय स्कैन इतिहास"),
                    style = MaterialTheme.typography.headlineMedium
                )
                Text(
                    text = t(
                        language,
                        "Stored privately in on-device SQLite (Room)",
                        "आपके फ़ोन के स्थानीय SQLite डेटाबेस में सुरक्षित"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            val filterOptions = listOf(
                HistoryFilter.ALL to t(language, "All (${scans.size})", "सभी (${scans.size})"),
                HistoryFilter.DISEASED to t(language, "Diseased (${scans.count { !it.isHealthy }})", "रोगग्रस्त (${scans.count { !it.isHealthy }})"),
                HistoryFilter.HEALTHY to t(language, "Healthy (${scans.count { it.isHealthy }})", "स्वस्थ (${scans.count { it.isHealthy }})"),
                HistoryFilter.TREATED to t(language, "Treated (${scans.count { it.isTreated }})", "उपचारित (${scans.count { it.isTreated }})")
            )

            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(filterOptions) { (filter, label) ->
                    FilterChip(
                        selected = activeFilter == filter,
                        onClick = { activeFilter = filter },
                        label = { Text(label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = t(language, "No scans match this filter", "इस फ़िल्टर में कोई स्कैन नहीं है"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        FilledTonalButton(
                            onClick = onOpenScanner,
                            modifier = Modifier.testTag("history_scan_button")
                        ) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(t(language, "Scan a Leaf", "नई पत्ती स्कैन करें"))
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.id }) { scan ->
                        Column {
                            RecentScanRowCard(
                                scan = scan,
                                language = language,
                                onClick = { onOpenScanDetail(scan.id) }
                            )
                            if (scan.isTreated || scan.fieldNotes.isNotBlank()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, top = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (scan.isTreated) {
                                        Surface(
                                            color = diag.healthyBg,
                                            shape = RoundedCornerShape(50)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.CheckCircle,
                                                    contentDescription = null,
                                                    tint = diag.healthy,
                                                    modifier = Modifier.size(12.dp)
                                                )
                                                Text(
                                                    text = t(language, "Treated", "उपचारित"),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = diag.healthy
                                                )
                                            }
                                        }
                                    }
                                    if (scan.fieldNotes.isNotBlank()) {
                                        Text(
                                            text = scan.fieldNotes,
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
}
