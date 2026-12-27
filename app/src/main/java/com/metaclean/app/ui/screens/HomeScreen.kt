package com.metaclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.CleaningBatchSummary
import com.metaclean.app.domain.DashboardStats
import com.metaclean.app.domain.ResumableBatchInfo
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultBrandIcon
import com.metaclean.app.ui.components.VaultHeroCard
import com.metaclean.app.ui.components.VaultIconCircleButton
import com.metaclean.app.ui.components.VaultPulsingDot
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun HomeScreen(
    stats: DashboardStats,
    recentBatches: List<CleaningBatchSummary>,
    hasActiveBatch: Boolean,
    resumableBatch: ResumableBatchInfo?,
    onCleanPhotos: () -> Unit,
    onCleanVideos: () -> Unit,
    onBulkClean: () -> Unit,
    onSelectFolder: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenBatchReport: (String) -> Unit,
    onResumeActiveBatch: () -> Unit,
    onResumeInterruptedBatch: () -> Unit,
    onDiscardInterruptedBatch: () -> Unit
) {
    val p = VaultTheme.palette

    Scaffold(
        containerColor = p.bgCanvas
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgCanvas)
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Top Header matching redesign
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        VaultBrandIcon(size = 44.dp)
                        Column {
                            Text(
                                text = "MetaClean",
                                style = MaterialTheme.typography.titleLarge,
                                color = p.textPrimary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = "FORENSIC PRIVACY VAULT",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp,
                                    letterSpacing = 1.5.sp
                                ),
                                color = p.accent
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultIconCircleButton(
                            icon = Icons.Outlined.Lock,
                            contentDescription = "Privacy and Offline Guarantee",
                            onClick = onOpenPrivacy
                        )
                        VaultIconCircleButton(
                            icon = Icons.Outlined.Settings,
                            contentDescription = "Settings",
                            onClick = onOpenSettings
                        )
                    }
                }
            }

            // Active batch banner (shown only while a background job is running)
            if (hasActiveBatch) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable(onClick = onResumeActiveBatch),
                        shape = RoundedCornerShape(18.dp),
                        color = p.accentSoft,
                        border = BorderStroke(1.dp, p.accentBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            VaultAccentIconBox(
                                icon = Icons.Outlined.AutoAwesome,
                                accent = p.accent,
                                size = 36.dp,
                                iconSize = 18.dp,
                                cornerRadius = 11.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Sanitization in progress",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary
                                )
                                Text(
                                    "Tap to view live shield progress",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary
                                )
                            }
                            Icon(
                                Icons.Outlined.ChevronRight,
                                contentDescription = null,
                                tint = p.accent
                            )
                        }
                    }
                }
            } else if (resumableBatch != null) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = p.amber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, p.amber.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Column {
                                Text(
                                    "Interrupted batch found",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary
                                )
                                Text(
                                    "${resumableBatch.completedCount} / ${resumableBatch.totalCount} completed before stop. Resume from where it left off?",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = p.textSecondary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onDiscardInterruptedBatch),
                                    shape = CircleShape,
                                    color = p.bgSurface2,
                                    border = BorderStroke(1.dp, p.borderHairline)
                                ) {
                                    Text(
                                        "Discard",
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = p.textSecondary
                                    )
                                }
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable(onClick = onResumeInterruptedBatch),
                                    shape = CircleShape,
                                    color = p.accent
                                ) {
                                    Text(
                                        "Resume Batch",
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = p.accentInk
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Hero Stat Card
            item {
                VaultHeroCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "FILES SANITIZED",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                letterSpacing = 1.3.sp
                            ),
                            color = p.textSecondary
                        )
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(onClick = onOpenPrivacy),
                            shape = CircleShape,
                            color = p.accentSoft,
                            border = BorderStroke(1.dp, p.accentBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VaultPulsingDot(color = p.accent, size = 6.dp)
                                Text(
                                    text = "ZERO-NET",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        letterSpacing = 0.8.sp
                                    ),
                                    color = p.accent
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(10.dp))

                    Text(
                        text = "${stats.totalFilesCleaned}",
                        style = MaterialTheme.typography.displayLarge,
                        color = p.textPrimary
                    )

                    Spacer(Modifier.height(18.dp))
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HeroMetricCell(
                            value = "${stats.totalFieldsRemoved}",
                            label = "Trackers Killed",
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp)
                        )
                        VerticalDivider(
                            thickness = 1.dp,
                            color = p.borderHairline,
                            modifier = Modifier.fillMaxHeight()
                        )
                        HeroMetricCell(
                            value = FormatUtils.formatFileSize(stats.totalBytesSaved),
                            label = "Data Stripped",
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 12.dp)
                        )
                        VerticalDivider(
                            thickness = 1.dp,
                            color = p.borderHairline,
                            modifier = Modifier.fillMaxHeight()
                        )
                        HeroMetricCell(
                            value = "${stats.totalBatches}",
                            label = "Batches",
                            modifier = Modifier
                                .weight(0.8f)
                                .padding(start = 12.dp)
                        )
                    }
                }
            }

            // Capability Pills Strip
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CapabilityPill(Icons.Outlined.LocationOn, "GPS & Exif", p.accent)
                    CapabilityPill(Icons.Outlined.AutoAwesome, "C2PA & AI Prompts", p.violet)
                    CapabilityPill(Icons.Outlined.PlayCircle, "Motion Trailers", p.amber)
                    CapabilityPill(Icons.Outlined.Tag, "Random Hex Names", p.sky)
                    CapabilityPill(Icons.Outlined.Share, "One-Tap Share", p.emerald)
                }
            }

            // Sanitize Media 2×2 Bento Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Sanitize Media",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = p.textPrimary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BentoActionCard(
                                title = "Clean Photos",
                                subtitle = "JPG · PNG · WebP · HEIC · AVIF · TIFF",
                                monoSubtitle = true,
                                icon = Icons.Outlined.PhotoLibrary,
                                accent = p.emerald,
                                onClick = onCleanPhotos,
                                modifier = Modifier.weight(1f)
                            )
                            BentoActionCard(
                                title = "Clean Videos",
                                subtitle = "MP4 · MOV · MKV · AVI · WebM · 3GP",
                                monoSubtitle = true,
                                icon = Icons.Outlined.Videocam,
                                accent = p.sky,
                                onClick = onCleanVideos,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            BentoActionCard(
                                title = "Bulk Vault",
                                subtitle = "Photos, videos, audio & PDFs",
                                monoSubtitle = false,
                                icon = Icons.Outlined.Layers,
                                accent = p.violet,
                                onClick = onBulkClean,
                                modifier = Modifier.weight(1f)
                            )
                            BentoActionCard(
                                title = "Folder Tree",
                                subtitle = "Recursive SAF scan & exclusions",
                                monoSubtitle = false,
                                icon = Icons.Outlined.FolderOpen,
                                accent = p.amber,
                                onClick = onSelectFolder,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // Recent Activity Section
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Recent Activity",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                        color = p.textPrimary,
                        modifier = Modifier.padding(horizontal = 2.dp)
                    )
                    if (recentBatches.isNotEmpty()) {
                        TextButton(onClick = onOpenHistory) {
                            Icon(
                                Icons.Outlined.History,
                                contentDescription = null,
                                tint = p.accent,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                "All Reports",
                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                color = p.accent
                            )
                        }
                    }
                }
            }

            if (recentBatches.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = p.bgSurface,
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VaultAccentIconBox(
                                icon = Icons.Outlined.VerifiedUser,
                                accent = p.accent,
                                size = 48.dp,
                                iconSize = 24.dp,
                                cornerRadius = 16.dp
                            )
                            Text(
                                text = "Ready to scrub",
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                                color = p.textPrimary
                            )
                            Text(
                                text = "Pick files, folders, or share directly from your Gallery to MetaClean to eradicate tracking metadata offline.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textSecondary,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 8.dp)
                            )
                        }
                    }
                }
            } else {
                items(recentBatches, key = { it.batchId }) { batch ->
                    RecentBatchCard(
                        batch = batch,
                        onClick = { onOpenBatchReport(batch.batchId) }
                    )
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun HeroMetricCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    val p = VaultTheme.palette
    Column(modifier = modifier) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = p.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.SansSerif,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Normal,
                letterSpacing = 0.sp
            ),
            color = p.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun CapabilityPill(
    icon: ImageVector,
    label: String,
    accent: Color
) {
    val p = VaultTheme.palette
    Surface(
        shape = CircleShape,
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium
                ),
                color = p.textPrimary
            )
        }
    }
}

@Composable
private fun BentoActionCard(
    title: String,
    subtitle: String,
    monoSubtitle: Boolean,
    icon: ImageVector,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = VaultTheme.palette
    Surface(
        modifier = modifier
            .heightIn(min = 134.dp)
            .clip(RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(22.dp),
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            VaultAccentIconBox(
                icon = icon,
                accent = accent,
                size = 40.dp,
                iconSize = 20.dp,
                cornerRadius = 12.dp
            )
            Spacer(Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = p.textPrimary
                )
                Text(
                    text = subtitle,
                    style = if (monoSubtitle) {
                        MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            lineHeight = 13.5.sp
                        )
                    } else {
                        MaterialTheme.typography.bodySmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 14.5.sp
                        )
                    },
                    color = p.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun RecentBatchCard(
    batch: CleaningBatchSummary,
    onClick: () -> Unit
) {
    val p = VaultTheme.palette
    val cleaned = batch.successCount + batch.partialCount
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            VaultAccentIconBox(
                icon = Icons.Outlined.CheckCircle,
                accent = if (batch.failedCount > 0) p.amber else p.accent,
                size = 42.dp,
                iconSize = 20.dp,
                cornerRadius = 13.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "$cleaned / ${batch.totalCount} file(s) sanitized",
                    style = MaterialTheme.typography.titleSmall,
                    color = p.textPrimary
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${batch.totalFieldsRemoved} trackers removed · ${FormatUtils.formatDateTime(batch.finishedAtMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = p.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                Icons.Outlined.ChevronRight,
                contentDescription = null,
                tint = p.textMuted
            )
        }
    }
}
