package com.metaclean.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.ui.components.StatusBadge
import com.metaclean.app.ui.theme.VaultColors
import com.metaclean.app.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ResultsScreen(
    summary: CleaningBatchSummary?,
    onBackHome: () -> Unit,
    onCleanAnother: () -> Unit,
    onOpenFolder: () -> Unit,
    onShareCleaned: () -> Unit,
    onExportReport: () -> Unit
) {
    var statusFilter by remember { mutableStateOf<ItemResultStatus?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBackHome) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Home")
                    }
                },
                title = { Text("Verification Report", style = MaterialTheme.typography.titleMedium) },
                actions = {
                    if (summary != null) {
                        IconButton(onClick = onExportReport) {
                            Icon(Icons.Outlined.Description, contentDescription = "Export Report")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (summary == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No batch report loaded.")
            }
            return@Scaffold
        }

        val filteredItems = remember(summary, statusFilter) {
            if (statusFilter == null) summary.items else summary.items.filter { it.status == statusFilter }
        }
        val avgRiskBefore = remember(summary) {
            val scored = summary.items.filter { it.riskScoreBefore > 0 }
            if (scored.isEmpty()) 0 else scored.sumOf { it.riskScoreBefore } / scored.size
        }
        val avgRiskAfter = remember(summary) {
            val scored = summary.items.filter { it.verificationPassed }
            if (scored.isEmpty()) 0 else scored.sumOf { it.riskScoreAfter } / scored.size
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Verification Summary Card
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF072E24), Color(0xFF081B22), Color(0xFF0B1419))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(VaultColors.EmeraldGlow.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = VaultColors.EmeraldGlow,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    if (summary.cancelled) "Batch Cancelled" else "Zero-Trace Verified",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = Color.White
                                )
                                Text(
                                    "${summary.totalFieldsRemoved} trackers stripped • ${FormatUtils.formatDateTime(summary.finishedAtMs)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFA7BFC6)
                                )
                            }
                        }

                        if (avgRiskBefore > 0) {
                            Surface(
                                color = VaultColors.EmeraldGlow.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(0.5.dp, VaultColors.EmeraldGlow.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Average Privacy Risk", style = MaterialTheme.typography.labelMedium, color = Color.White)
                                    Text(
                                        "$avgRiskBefore → $avgRiskAfter / 100",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = VaultColors.EmeraldGlow,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResultStatBox("Clean", "${summary.successCount}", VaultColors.EmeraldGlow, Modifier.weight(1f))
                            ResultStatBox("Partial", "${summary.partialCount}", VaultColors.SignalAmber, Modifier.weight(1f))
                            ResultStatBox("Skipped", "${summary.skippedCount}", VaultColors.CyanAccent, Modifier.weight(1f))
                            ResultStatBox("Failed", "${summary.failedCount}", VaultColors.CrimsonAlert, Modifier.weight(1f))
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.12f))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Original", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7BFC6))
                                Text(FormatUtils.formatFileSize(summary.originalTotalBytes), style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Cleaned", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7BFC6))
                                Text(FormatUtils.formatFileSize(summary.cleanedTotalBytes), style = MaterialTheme.typography.titleSmall, color = Color.White)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Removed", style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7BFC6))
                                val saved = (summary.originalTotalBytes - summary.cleanedTotalBytes).coerceAtLeast(0L)
                                Text(FormatUtils.formatFileSize(saved), style = MaterialTheme.typography.titleSmall, color = VaultColors.EmeraldGlow)
                            }
                        }
                    }
                }
            }

            // Action grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onOpenFolder,
                            enabled = !summary.destinationTreeUri.isNullOrBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Open Folder")
                        }
                        OutlinedButton(
                            onClick = onShareCleaned,
                            enabled = summary.items.any { it.outputUri != null },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Share Clean")
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onExportReport,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Description, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Export Report")
                        }
                        Button(
                            onClick = onCleanAnother,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clean More")
                        }
                    }
                }
            }

            // Filter chips
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                        label = { Text("All (${summary.items.size})") }
                    )
                    ItemResultStatus.entries.forEach { st ->
                        val count = summary.items.count { it.status == st }
                        if (count > 0) {
                            FilterChip(
                                selected = statusFilter == st,
                                onClick = { statusFilter = if (statusFilter == st) null else st },
                                label = { Text("${st.name.lowercase().replaceFirstChar { it.uppercase() }} ($count)") }
                            )
                        }
                    }
                }
            }

            items(filteredItems, key = { it.sourceUri + it.fileName + it.processingTimeMs }) { item ->
                ResultItemCard(item = item)
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ResultStatBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(0.5.dp, accent.copy(alpha = 0.25f))
    ) {
        Column(modifier = Modifier.padding(vertical = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = accent, fontWeight = FontWeight.ExtraBold)
            Text(label, style = MaterialTheme.typography.labelSmall, color = Color(0xFFA7BFC6))
        }
    }
}

@Composable
private fun ResultItemCard(item: CleaningItemResult) {
    var expanded by remember { mutableStateOf(item.status == ItemResultStatus.FAILED || item.status == ItemResultStatus.PARTIAL) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.fileName, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        buildString {
                            append(item.formatName)
                            append(" • ")
                            append(FormatUtils.formatFileSize(item.originalSizeBytes))
                            if (item.cleanedSizeBytes > 0) append(" → ${FormatUtils.formatFileSize(item.cleanedSizeBytes)}")
                            if (item.riskScoreBefore > 0) append(" • Risk ${item.riskScoreBefore}→${item.riskScoreAfter}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusBadge(status = item.status)
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                    Text(item.verificationMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    if (item.trailingBytesStripped > 0L) {
                        Text(
                            "Hidden trailer removed: ${FormatUtils.formatFileSize(item.trailingBytesStripped)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (item.removedFields.isNotEmpty()) {
                        Text(
                            "Removed (${item.removedFields.size}): ${item.removedFields.joinToString(", ") { it.tag }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultColors.EmeraldGlow
                        )
                    }
                    if (item.remainingFields.isNotEmpty()) {
                        Text(
                            "Remaining (${item.remainingFields.size}): ${item.remainingFields.joinToString(", ") { "${it.source}:${it.tag}" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VaultColors.SignalAmber
                        )
                    }
                    if (!item.errorMessage.isNullOrBlank() && item.status != ItemResultStatus.SUCCESS) {
                        Text(item.errorMessage, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    if (!item.outputFileName.isNullOrBlank()) {
                        Text("Output: ${item.outputFileName}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}
