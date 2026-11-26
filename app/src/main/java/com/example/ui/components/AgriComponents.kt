package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AirplanemodeActive
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.model.AppLanguage
import com.example.data.model.SeverityLevel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalDiagnosticColors
import kotlin.math.roundToInt

fun t(lang: AppLanguage, en: String, hi: String): String =
    if (lang == AppLanguage.HINDI) hi else en

@Composable
fun OfflineStatusPill(
    isAirplaneMode: Boolean,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val diag = LocalDiagnosticColors.current
    val bgColor = if (isAirplaneMode) diag.healthyBg else MaterialTheme.colorScheme.primaryContainer
    val fgColor = if (isAirplaneMode) diag.healthy else MaterialTheme.colorScheme.onPrimaryContainer
    val label = if (isAirplaneMode) {
        t(language, "Airplane Mode Verified", "एयरप्लेन मोड सत्यापित")
    } else {
        t(language, "100% On-Device", "100% ऑफ़लाइन")
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = if (isAirplaneMode) Icons.Filled.AirplanemodeActive else Icons.Filled.Memory,
                contentDescription = label,
                tint = fgColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = fgColor
            )
        }
    }
}

@Composable
fun SeverityBadge(
    severity: SeverityLevel,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiagnosticColors.current
    val (fg, bg) = when (severity) {
        SeverityLevel.HEALTHY -> colors.healthy to colors.healthyBg
        SeverityLevel.LOW -> colors.low to colors.lowBg
        SeverityLevel.MODERATE -> colors.moderate to colors.moderateBg
        SeverityLevel.HIGH -> colors.high to colors.highBg
        SeverityLevel.CRITICAL -> colors.critical to colors.criticalBg
    }
    val text = if (language == AppLanguage.HINDI) severity.labelHi else severity.labelEn

    Surface(
        color = bg,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (severity == SeverityLevel.HEALTHY) Icons.Filled.CheckCircle else Icons.Filled.Warning,
                contentDescription = text,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = fg
            )
        }
    }
}

@Composable
fun AnimatedConfidenceRing(
    confidence: Float,
    severity: SeverityLevel,
    size: Dp = 88.dp,
    modifier: Modifier = Modifier
) {
    val colors = LocalDiagnosticColors.current
    val accent = when (severity) {
        SeverityLevel.HEALTHY -> colors.healthy
        SeverityLevel.LOW -> colors.low
        SeverityLevel.MODERATE -> colors.moderate
        SeverityLevel.HIGH -> colors.high
        SeverityLevel.CRITICAL -> colors.critical
    }
    val trackColor = MaterialTheme.colorScheme.outlineVariant
    val animatedProgress by animateFloatAsState(
        targetValue = confidence.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "confidence_ring"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        Canvas(modifier = Modifier.size(size)) {
            val strokePx = 8.dp.toPx()
            drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
            drawArc(
                color = accent,
                startAngle = -90f,
                sweepAngle = 360f * animatedProgress,
                useCenter = false,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${(animatedProgress * 100f).roundToInt()}%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "CONF",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun LeafTelemetryPanel(
    chlorophyllPct: Int,
    chlorosisPct: Int,
    necrosisPct: Int,
    rustPct: Int,
    affectedPct: Int,
    language: AppLanguage,
    modifier: Modifier = Modifier
) {
    val diag = LocalDiagnosticColors.current
    val total = (chlorophyllPct + chlorosisPct + necrosisPct + rustPct).coerceAtLeast(1)

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.medium,
        tonalElevation = 1.dp,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = t(language, "Leaf Spectral Breakdown", "पत्ती का स्पेक्ट्रल विश्लेषण"),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "${affectedPct}% ${t(language, "affected", "प्रभावित")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (affectedPct < 12) diag.healthy else diag.high
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
            ) {
                if (chlorophyllPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(chlorophyllPct.toFloat() / total)
                            .height(10.dp)
                            .background(diag.healthy)
                    )
                }
                if (chlorosisPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(chlorosisPct.toFloat() / total)
                            .height(10.dp)
                            .background(diag.moderate)
                    )
                }
                if (rustPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(rustPct.toFloat() / total)
                            .height(10.dp)
                            .background(diag.high)
                    )
                }
                if (necrosisPct > 0) {
                    Box(
                        modifier = Modifier
                            .weight(necrosisPct.toFloat() / total)
                            .height(10.dp)
                            .background(diag.critical)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                TelemetryDotLabel(diag.healthy, t(language, "Healthy", "हरा"), "$chlorophyllPct%")
                TelemetryDotLabel(diag.moderate, t(language, "Yellowing", "पीलापन"), "$chlorosisPct%")
                TelemetryDotLabel(diag.high, t(language, "Rust", "गेरुई"), "$rustPct%")
                TelemetryDotLabel(diag.critical, t(language, "Necrosis", "धब्बे"), "$necrosisPct%")
            }
        }
    }
}

@Composable
private fun TelemetryDotLabel(color: Color, label: String, value: String) {
    Column(horizontalAlignment = Alignment.Start) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(start = 12.dp)
        )
    }
}

@Composable
fun CropFilterChipRow(
    crops: List<String>,
    selectedCrop: String,
    onSelectCrop: (String) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp)
) {
    LazyRow(
        modifier = modifier,
        contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(crops, key = { it }) { crop ->
            val selected = crop.equals(selectedCrop, ignoreCase = true)
            FilterChip(
                selected = selected,
                onClick = { onSelectCrop(crop) },
                label = {
                    Text(
                        text = crop,
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                )
            )
        }
    }
}
