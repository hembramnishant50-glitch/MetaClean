package com.metaclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.metaclean.app.domain.MediaType
import com.metaclean.app.ui.PreviewUiState
import com.metaclean.app.ui.components.MetadataCategoryCard
import com.metaclean.app.ui.components.RiskScoreGauge
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.components.riskColor
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun MetadataPreviewScreen(
    state: PreviewUiState,
    onBack: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onCleanNow: () -> Unit
) {
    val p = VaultTheme.palette
    val activeItem = state.activeItem
    val report = state.activeReport

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Forensic Scan",
                subtitle = if (state.items.size > 1) "File ${state.activeIndex + 1} of ${state.items.size}"
                else activeItem?.name ?: "",
                onBack = onBack,
                showDivider = true
            )
        },
        bottomBar = {
            Surface(color = p.bgSurface) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                        Button(
                            onClick = onCleanNow,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accent,
                                contentColor = p.accentInk
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Scrub Tracking Metadata", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgCanvas)
                .padding(padding)
        ) {
            if (state.items.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    state.items.forEachIndexed { idx, item ->
                        val selected = idx == state.activeIndex
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onSelectIndex(idx) },
                            shape = CircleShape,
                            color = if (selected) p.accent else p.bgSurface,
                            border = BorderStroke(1.dp, if (selected) p.accent else p.borderHairline)
                        ) {
                            Text(
                                item.name,
                                modifier = Modifier
                                    .padding(horizontal = 13.dp, vertical = 7.dp)
                                    .widthIn(max = 120.dp),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = 11.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) p.accentInk else p.textSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
            }

            when {
                state.isLoading && report == null -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(color = p.accent)
                            Text(
                                "Running deep forensic scan locally…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = p.textSecondary
                            )
                        }
                    }
                }
                report != null && activeItem != null -> {
                    val grouped = report.groupedFields
                    val rColor = riskColor(report.riskLevel)

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Risk Score Gauge Card
                        item {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(22.dp),
                                color = p.bgSurface,
                                border = BorderStroke(1.dp, rColor.copy(alpha = 0.35f))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                                    ) {
                                        RiskScoreGauge(
                                            score = report.riskScore,
                                            level = report.riskLevel,
                                            size = 84.dp
                                        )
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Surface(
                                                color = rColor.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(999.dp),
                                                border = BorderStroke(0.75.dp, rColor.copy(alpha = 0.30f))
                                            ) {
                                                Text(
                                                    report.riskLevel.label.uppercase(),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontFamily = FontFamily.Monospace,
                                                        fontSize = 9.5.sp
                                                    ),
                                                    color = rColor,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                            Text(
                                                report.fileName,
                                                style = MaterialTheme.typography.titleSmall,
                                                color = p.textPrimary,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                buildString {
                                                    append(report.detectedFormat?.displayName ?: "Unsupported")
                                                    append(" · ")
                                                    append(FormatUtils.formatFileSize(report.fileSizeBytes))
                                                    if (report.width != null && report.height != null) {
                                                        append(" · ${report.width}×${report.height}")
                                                    }
                                                    if (report.detectedFormat?.mediaType == MediaType.VIDEO && report.durationMs != null) {
                                                        append(" · ${FormatUtils.formatDuration(report.durationMs)}")
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = FontFamily.Monospace,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Normal,
                                                    letterSpacing = 0.sp,
                                                    fontFeatureSettings = "tnum"
                                                ),
                                                color = p.textSecondary
                                            )
                                        }
                                        AsyncImage(
                                            model = activeItem.uriString,
                                            contentDescription = activeItem.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(RoundedCornerShape(14.dp))
                                        )
                                    }

                                    if (report.threatTags.isNotEmpty()) {
                                        Row(
                                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            report.threatTags.forEach { threat ->
                                                Surface(
                                                    color = rColor.copy(alpha = 0.12f),
                                                    shape = CircleShape,
                                                    border = BorderStroke(0.75.dp, rColor.copy(alpha = 0.28f))
                                                ) {
                                                    Text(
                                                        threat,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                        style = MaterialTheme.typography.labelSmall.copy(
                                                            fontFamily = FontFamily.Monospace,
                                                            fontSize = 10.sp,
                                                            letterSpacing = 0.sp
                                                        ),
                                                        color = rColor
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (report.gpsPrecision != null || report.hasTimezoneLeak) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = p.rose.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, p.rose.copy(alpha = 0.30f))
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (report.gpsPrecision != null) {
                                            Text(
                                                "Offline GPS Exposure: ${report.gpsPrecision.estimatedRadiusLabel} (${report.gpsPrecision.severityHint})",
                                                style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                                                color = p.rose
                                            )
                                        }
                                        if (report.hasTimezoneLeak) {
                                            Text(
                                                "Timezone offset tag detected — can narrow down travel region even without GPS.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = p.textPrimary
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (report.warnings.isNotEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = p.amber.copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, p.amber.copy(alpha = 0.28f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                        verticalAlignment = Alignment.Top
                                    ) {
                                        Icon(
                                            Icons.Outlined.WarningAmber,
                                            contentDescription = null,
                                            tint = p.amber,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            report.warnings.joinToString("\n"),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = p.textPrimary
                                        )
                                    }
                                }
                            }
                        }

                        if (grouped.isEmpty()) {
                            item {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = p.accentSoft,
                                    border = BorderStroke(1.dp, p.accentBorder)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(18.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(
                                            Icons.Outlined.CheckCircle,
                                            contentDescription = null,
                                            tint = p.accent,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Column {
                                            Text(
                                                "Zero tracking metadata detected",
                                                style = MaterialTheme.typography.titleSmall,
                                                color = p.textPrimary
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                "You can still run Deep Scrub to guarantee no hidden containers or trailers exist.",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = p.textSecondary
                                            )
                                        }
                                    }
                                }
                            }
                        } else {
                            items(grouped.entries.toList(), key = { it.key.name }) { (category, fields) ->
                                MetadataCategoryCard(category = category, fields = fields)
                            }
                        }

                        item { Spacer(Modifier.height(12.dp)) }
                    }
                }
            }
        }
    }
}
