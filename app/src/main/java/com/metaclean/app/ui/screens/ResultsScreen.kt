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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.CleaningItemResult
import com.metaclean.app.domain.ExportFormat
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.ui.components.StatusBadge
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultHeroCard
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun ResultsScreen(
    summary: CleaningBatchSummary?,
    onBackHome: () -> Unit,
    onCleanAnother: () -> Unit,
    onOpenFolder: () -> Unit,
    onShareCleaned: () -> Unit,
    onExportReport: (ExportFormat) -> Unit
) {
    val p = VaultTheme.palette
    var statusFilter by remember { mutableStateOf<ItemResultStatus?>(null) }
    var showExportMenu by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Verification Report",
                onBack = onBackHome,
                showDivider = true
            ) {
                if (summary != null) {
                    Box {
                        IconButton(onClick = { showExportMenu = true }) {
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = "Export Report",
                                tint = p.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showExportMenu,
                            onDismissRequest = { showExportMenu = false },
                            containerColor = p.sheetBg
                        ) {
                            ExportFormat.entries.forEach { fmt ->
                                DropdownMenuItem(
                                    text = { Text("Export as .${fmt.extension} (${fmt.label})", color = p.textPrimary) },
                                    onClick = {
                                        showExportMenu = false
                                        onExportReport(fmt)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        if (summary == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(p.bgCanvas)
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("No batch report loaded.", color = p.textSecondary)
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

        val headlineText = when {
            summary.cancelled -> "Batch Cancelled"
            summary.failedCount > 0 || summary.partialCount > 0 -> "Verification Complete"
            else -> "Zero-Trace Verified"
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgCanvas)
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Hero Verification Summary Card
            item {
                VaultHeroCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VaultAccentIconBox(
                                icon = Icons.Outlined.VerifiedUser,
                                accent = if (summary.failedCount > 0) p.amber else p.accent,
                                size = 46.dp,
                                iconSize = 24.dp,
                                cornerRadius = 14.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    headlineText,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = p.textPrimary
                                )
                                Text(
                                    "${summary.totalFieldsRemoved} trackers stripped · ${FormatUtils.formatDateTime(summary.finishedAtMs)}",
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
                        }

                        if (avgRiskBefore > 0) {
                            Surface(
                                color = p.accentSoft,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, p.accentBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Average Privacy Risk",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.textPrimary
                                    )
                                    Text(
                                        "$avgRiskBefore → $avgRiskAfter / 100",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 12.sp,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = p.accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ResultStatBox("Clean", "${summary.successCount}", p.accent, Modifier.weight(1f))
                            ResultStatBox("Partial", "${summary.partialCount}", p.amber, Modifier.weight(1f))
                            ResultStatBox("Skipped", "${summary.skippedCount}", p.sky, Modifier.weight(1f))
                            ResultStatBox("Failed", "${summary.failedCount}", p.rose, Modifier.weight(1f))
                        }

                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text("Original", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp), color = p.textSecondary)
                                Text(
                                    FormatUtils.formatFileSize(summary.originalTotalBytes),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
                                    color = p.textPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Cleaned", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp), color = p.textSecondary)
                                Text(
                                    FormatUtils.formatFileSize(summary.cleanedTotalBytes),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
                                    color = p.textPrimary
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Removed", style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.SansSerif, letterSpacing = 0.sp), color = p.textSecondary)
                                val saved = (summary.originalTotalBytes - summary.cleanedTotalBytes).coerceAtLeast(0L)
                                Text(
                                    FormatUtils.formatFileSize(saved),
                                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = FontFamily.Monospace, fontFeatureSettings = "tnum"),
                                    color = p.accent
                                )
                            }
                        }
                    }
                }
            }

            // Pill Action Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ResultActionPill(
                            label = "Open Folder",
                            icon = Icons.Outlined.FolderOpen,
                            enabled = !summary.destinationTreeUri.isNullOrBlank(),
                            onClick = onOpenFolder,
                            modifier = Modifier.weight(1f)
                        )
                        ResultActionPill(
                            label = "Share Clean",
                            icon = Icons.Outlined.Share,
                            enabled = summary.items.any { it.outputUri != null },
                            onClick = onShareCleaned,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ResultActionPill(
                            label = "Export TXT/JSON",
                            icon = Icons.Outlined.Description,
                            enabled = true,
                            onClick = { showExportMenu = true },
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = onCleanAnother,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = p.accent,
                                contentColor = p.accentInk
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                        ) {
                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Clean More", style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp))
                        }
                    }
                }
            }

            // Filter Pills
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ResultFilterPill(
                        label = "All (${summary.items.size})",
                        selected = statusFilter == null,
                        onClick = { statusFilter = null }
                    )
                    ItemResultStatus.entries.forEach { st ->
                        val count = summary.items.count { it.status == st }
                        if (count > 0) {
                            ResultFilterPill(
                                label = "${st.name.lowercase().replaceFirstChar { it.uppercase() }} ($count)",
                                selected = statusFilter == st,
                                onClick = { statusFilter = if (statusFilter == st) null else st }
                            )
                        }
                    }
                }
            }

            itemsIndexed(
                filteredItems,
                key = { idx, item -> "${idx}_${item.sourceUri}_${item.fileName}" }
            ) { _, item ->
                ResultItemCard(item = item)
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ResultActionPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = VaultTheme.palette
    Surface(
        modifier = modifier
            .height(44.dp)
            .clip(CircleShape)
            .clickable(enabled = enabled, onClick = onClick),
        shape = CircleShape,
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (enabled) p.textPrimary else p.textMuted,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                color = if (enabled) p.textPrimary else p.textMuted
            )
        }
    }
}

@Composable
private fun ResultFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val p = VaultTheme.palette
    Surface(
        modifier = Modifier
            .clip(CircleShape)
            .clickable(onClick = onClick),
        shape = CircleShape,
        color = if (selected) p.accent else p.bgSurface,
        border = BorderStroke(1.dp, if (selected) p.accent else p.borderHairline)
    ) {
        Text(
            label,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
            style = MaterialTheme.typography.labelLarge.copy(
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) p.accentInk else p.textSecondary
        )
    }
}

@Composable
private fun ResultStatBox(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    val p = VaultTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = p.bgSurface.copy(alpha = 0.65f),
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = FontFamily.Monospace,
                    fontFeatureSettings = "tnum"
                ),
                color = accent,
                fontWeight = FontWeight.Bold
            )
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.SansSerif,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Normal,
                    letterSpacing = 0.sp
                ),
                color = p.textSecondary
            )
        }
    }
}

@Composable
private fun ResultItemCard(item: CleaningItemResult) {
    val p = VaultTheme.palette
    var expanded by remember {
        mutableStateOf(item.status == ItemResultStatus.FAILED || item.status == ItemResultStatus.PARTIAL)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(18.dp),
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        item.fileName,
                        style = MaterialTheme.typography.titleSmall,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        buildString {
                            append(item.formatName)
                            append(" · ")
                            append(FormatUtils.formatFileSize(item.originalSizeBytes))
                            if (item.cleanedSizeBytes > 0) append(" → ${FormatUtils.formatFileSize(item.cleanedSizeBytes)}")
                            if (item.riskScoreBefore > 0) append(" · Risk ${item.riskScoreBefore}→${item.riskScoreAfter}")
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
                StatusBadge(status = item.status)
                Icon(
                    if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = null,
                    tint = p.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    Text(item.verificationMessage, style = MaterialTheme.typography.bodySmall, color = p.textPrimary)
                    if (item.trailingBytesStripped > 0L) {
                        Text(
                            "Hidden trailer removed: ${FormatUtils.formatFileSize(item.trailingBytesStripped)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.accent
                        )
                    }
                    if (item.removedFields.isNotEmpty()) {
                        Text(
                            "Removed (${item.removedFields.size}): ${item.removedFields.joinToString(", ") { it.tag }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.accent
                        )
                    }
                    if (item.remainingFields.isNotEmpty()) {
                        Text(
                            "Remaining (${item.remainingFields.size}): ${item.remainingFields.joinToString(", ") { "${it.source}:${it.tag}" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.amber
                        )
                    }
                    if (!item.remainingReason.isNullOrBlank()) {
                        Text(
                            "Why kept: ${item.remainingReason}",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textSecondary
                        )
                    }
                    if (!item.sha256Before.isNullOrBlank() || !item.sha256After.isNullOrBlank()) {
                        Text(
                            "SHA-256 before: ${item.sha256Before?.take(16) ?: "—"}…  after: ${item.sha256After?.take(16) ?: "—"}…",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp
                            ),
                            color = p.textMuted
                        )
                    }
                    if (!item.errorMessage.isNullOrBlank() && item.status != ItemResultStatus.SUCCESS) {
                        Text(item.errorMessage, style = MaterialTheme.typography.bodySmall, color = p.rose)
                    }
                    if (!item.outputFileName.isNullOrBlank()) {
                        Text(
                            "Output: ${item.outputFileName}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 10.sp
                            ),
                            color = p.textSecondary
                        )
                    }
                }
            }
        }
    }
}
