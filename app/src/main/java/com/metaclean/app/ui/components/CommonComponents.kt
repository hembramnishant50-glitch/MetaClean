package com.metaclean.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.RiskLevel
import com.metaclean.app.ui.theme.VaultColors
import com.metaclean.app.utils.FormatUtils

fun categoryIcon(category: MetadataCategory): ImageVector = when (category) {
    MetadataCategory.LOCATION -> Icons.Outlined.LocationOn
    MetadataCategory.CAMERA -> Icons.Outlined.CameraAlt
    MetadataCategory.DATE_TIME -> Icons.Outlined.Schedule
    MetadataCategory.DEVICE -> Icons.Outlined.PhoneAndroid
    MetadataCategory.SOFTWARE -> Icons.Outlined.Code
    MetadataCategory.OTHER -> Icons.Outlined.Info
}

fun riskColor(level: RiskLevel): Color = when (level) {
    RiskLevel.CLEAN -> VaultColors.EmeraldGlow
    RiskLevel.LOW -> VaultColors.CyanAccent
    RiskLevel.MODERATE -> VaultColors.SignalAmber
    RiskLevel.HIGH -> Color(0xFFFF7849)
    RiskLevel.CRITICAL -> VaultColors.CrimsonAlert
}

@Composable
fun RiskScoreGauge(
    score: Int,
    level: RiskLevel,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val animatedProgress by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 650),
        label = "riskSweep"
    )
    val accent = riskColor(level)
    val trackColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round)
            drawArc(
                color = trackColor,
                startAngle = 135f,
                sweepAngle = 270f,
                useCenter = false,
                style = stroke
            )
            drawArc(
                brush = Brush.sweepGradient(listOf(accent.copy(alpha = 0.7f), accent)),
                startAngle = 135f,
                sweepAngle = 270f * animatedProgress.coerceAtLeast(if (score == 0) 0f else 0.04f),
                useCenter = false,
                style = stroke
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "$score",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = "RISK",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun StatusBadge(status: ItemResultStatus, modifier: Modifier = Modifier) {
    val (label, bg, fg, icon) = when (status) {
        ItemResultStatus.SUCCESS -> Quad(
            "Clean",
            VaultColors.EmeraldGlow.copy(alpha = 0.16f),
            MaterialTheme.colorScheme.primary,
            Icons.Outlined.CheckCircle
        )
        ItemResultStatus.PARTIAL -> Quad(
            "Partial",
            VaultColors.SignalAmber.copy(alpha = 0.18f),
            VaultColors.SignalAmber,
            Icons.Outlined.WarningAmber
        )
        ItemResultStatus.SKIPPED -> Quad(
            "Skipped",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
            Icons.Outlined.Info
        )
        ItemResultStatus.FAILED -> Quad(
            "Failed",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            Icons.Outlined.ErrorOutline
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.5.dp, fg.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(13.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = fg, fontWeight = FontWeight.Bold)
        }
    }
}

private data class Quad<A, B, C, D>(val a: A, val b: B, val c: C, val d: D)

@Composable
fun MetadataCategoryCard(
    category: MetadataCategory,
    fields: List<MetadataField>,
    modifier: Modifier = Modifier
) {
    val accentColor = when (category) {
        MetadataCategory.LOCATION -> VaultColors.CrimsonAlert
        MetadataCategory.DEVICE -> Color(0xFFFF7849)
        MetadataCategory.SOFTWARE -> VaultColors.VioletAi
        MetadataCategory.DATE_TIME -> VaultColors.SignalAmber
        MetadataCategory.CAMERA -> VaultColors.CyanAccent
        MetadataCategory.OTHER -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
    ) {
        Row(modifier = Modifier.fillMaxWidth()) {
            // Color-coded severity left bar
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(64.dp)
                    .padding(vertical = 14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(accentColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(start = 12.dp, end = 16.dp, top = 14.dp, bottom = 14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accentColor.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = categoryIcon(category),
                            contentDescription = null,
                            tint = accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = category.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${fields.size} detected tag(s)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (category == MetadataCategory.LOCATION) {
                        Surface(
                            color = VaultColors.CrimsonAlert.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                "CRITICAL",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = VaultColors.CrimsonAlert,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                fields.forEachIndexed { idx, field ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(0.42f)) {
                            Text(
                                text = field.tag,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = field.source,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = field.value,
                            modifier = Modifier.weight(0.58f),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (field.isSensitive) FontWeight.SemiBold else FontWeight.Normal,
                            color = if (category == MetadataCategory.LOCATION) VaultColors.CrimsonAlert
                            else MaterialTheme.colorScheme.onSurface,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (idx < fields.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.22f))
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CleaningOptionsBottomSheet(
    selectedCount: Int,
    selectedTotalBytes: Long,
    options: CleaningOptions,
    onDismiss: () -> Unit,
    onPickDestination: () -> Unit,
    onUpdateOptions: ((CleaningOptions) -> CleaningOptions) -> Unit,
    onStartCleaning: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmReplace by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
                Column {
                    Text("Sanitize Media", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "$selectedCount file(s) • ${FormatUtils.formatFileSize(selectedTotalBytes)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Deep Tracking Protection toggles
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                        Text("Deep Anti-Tracking Engine", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    SheetToggle(
                        title = "Deep Forensic Scrub",
                        subtitle = "Wipes C2PA/JUMBF, AI prompts, FBMD social IDs, GeoTIFF & unknown chunks.",
                        checked = options.deepScrubMode,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(deepScrubMode = v) } }
                    )
                    SheetToggle(
                        title = "Strip Motion Photo Trailers",
                        subtitle = "Removes hidden video/data appended after JPEG EOI, PNG IEND & GIF end.",
                        checked = options.stripMotionPhotoTrailer,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(stripMotionPhotoTrailer = v) } }
                    )
                    SheetToggle(
                        title = "Keep Photo Orientation",
                        subtitle = "Retains only the single rotation tag for sideways camera photos.",
                        checked = options.keepOrientation,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(keepOrientation = v) } }
                    )
                    SheetToggle(
                        title = "Preserve Color Profile (ICC)",
                        subtitle = "Disable for maximum anonymity; enable for exact wide-gamut colors.",
                        checked = options.preserveColorProfile,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(preserveColorProfile = v) } }
                    )
                }
            }

            // Safety mode selector
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text(
                        "Output Mode",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateOptions { it.copy(mode = CleaningMode.SAFE_COPY) } }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = options.mode == CleaningMode.SAFE_COPY,
                            onClick = { onUpdateOptions { it.copy(mode = CleaningMode.SAFE_COPY) } }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Safe Mode (Recommended)", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Originals untouched. Cleaned copies saved to your chosen folder.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onUpdateOptions { it.copy(mode = CleaningMode.REPLACE_ORIGINAL) } }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = options.mode == CleaningMode.REPLACE_ORIGINAL,
                            onClick = { onUpdateOptions { it.copy(mode = CleaningMode.REPLACE_ORIGINAL) } }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Replace Original Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text("Creates a safety backup first; verifies output before replacing.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (options.mode == CleaningMode.SAFE_COPY) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Destination Folder", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    options.destinationLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (options.destinationTreeUri == null) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            OutlinedButton(onClick = onPickDestination) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Choose")
                            }
                        }

                        SheetToggle(
                            title = "Anonymous Filenames",
                            subtitle = "Renames files to clean_0001.jpg to hide dates, usernames & camera IDs.",
                            checked = options.anonymizeFilenames,
                            onCheckedChange = { v -> onUpdateOptions { it.copy(anonymizeFilenames = v) } }
                        )

                        if (!options.anonymizeFilenames) {
                            OutlinedTextField(
                                value = options.filenameSuffix,
                                onValueChange = { v -> onUpdateOptions { it.copy(filenameSuffix = FormatUtils.sanitizeSuffix(v)) } },
                                label = { Text("Filename suffix (optional)") },
                                supportingText = {
                                    Text("Preview: ${FormatUtils.buildCleanedFileName("IMG_20261223.jpg", options.filenameSuffix)}")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            OutlinedTextField(
                                value = options.anonymizePrefix,
                                onValueChange = { v -> onUpdateOptions { it.copy(anonymizePrefix = FormatUtils.sanitizeSuffix(v)) } },
                                label = { Text("Anonymous filename prefix") },
                                supportingText = {
                                    Text("Preview: ${FormatUtils.buildAnonymousFileName(0, selectedCount.coerceAtLeast(1), "IMG_20261223.jpg", options.anonymizePrefix)}")
                                },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                            Text("Explicit Confirmation Required", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        Spacer(Modifier.height(4.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { confirmReplace = !confirmReplace }
                        ) {
                            Checkbox(checked = confirmReplace, onCheckedChange = { confirmReplace = it })
                            Text(
                                "I confirm original files will be replaced after backup and verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }
            }

            val canStart = when (options.mode) {
                CleaningMode.SAFE_COPY -> !options.destinationTreeUri.isNullOrBlank()
                CleaningMode.REPLACE_ORIGINAL -> confirmReplace
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TextButton(onClick = onDismiss, modifier = Modifier.weight(1f)) {
                    Text("Cancel")
                }
                Button(
                    onClick = onStartCleaning,
                    enabled = canStart,
                    modifier = Modifier.weight(2f),
                    shape = RoundedCornerShape(14.dp),
                    colors = if (options.mode == CleaningMode.REPLACE_ORIGINAL) {
                        ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    } else ButtonDefaults.buttonColors()
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Scrub Now")
                }
            }
        }
    }
}

@Composable
private fun SheetToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
