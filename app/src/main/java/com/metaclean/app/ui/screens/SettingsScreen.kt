package com.metaclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.metaclean.app.domain.AppSettings
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.ThemePreference
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultSectionEyebrow
import com.metaclean.app.ui.components.VaultSegmentedControl
import com.metaclean.app.ui.components.VaultSwitch
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun SettingsScreen(
    settings: AppSettings,
    onBack: () -> Unit,
    onThemeChange: (ThemePreference) -> Unit,
    onDefaultModeChange: (CleaningMode) -> Unit,
    onPickDefaultDestination: () -> Unit,
    onClearDefaultDestination: () -> Unit,
    onSuffixChange: (String) -> Unit,
    onToggleIncludeSubfolders: (Boolean) -> Unit,
    onToggleKeepOrientation: (Boolean) -> Unit,
    onTogglePreserveColor: (Boolean) -> Unit,
    onToggleDeepScrub: (Boolean) -> Unit,
    onToggleAnonymizeFilenames: (Boolean) -> Unit,
    onToggleStripTrailers: (Boolean) -> Unit,
    onToggleRedactHistory: (Boolean) -> Unit,
    onToggleBiometricLock: (Boolean) -> Unit,
    onToggleIncludeHashes: (Boolean) -> Unit,
    onToggleStripVideoCoverArt: (Boolean) -> Unit,
    onOpenBackups: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onClearHistory: () -> Unit
) {
    val p = VaultTheme.palette
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Settings",
                onBack = onBack,
                showDivider = true
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .background(p.bgCanvas)
                .padding(padding)
                .navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Group 1: Appearance
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultSectionEyebrow("Appearance")
                    VaultSegmentedControl(
                        options = ThemePreference.entries,
                        selected = settings.themePreference,
                        labelProvider = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                        onSelect = onThemeChange,
                        containerColor = p.bgSurface,
                        outerCorner = 20.dp,
                        innerCorner = 14.dp,
                        bordered = true
                    )
                }
            }

            // Group 2: Anti-Tracking Engine Defaults
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultSectionEyebrow("Anti-Tracking Engine Defaults")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = p.bgSurface,
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Column {
                            SettingsToggleItem(
                                title = "Deep Forensic Scrub",
                                subtitle = AnnotatedString("Strip C2PA/JUMBF, AI prompts, FBMD trackers, GeoTIFF & unknown chunks."),
                                checked = settings.deepScrubDefault,
                                onCheckedChange = onToggleDeepScrub
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Strip Motion Photo Trailers",
                                subtitle = AnnotatedString("Trim hidden video/data appended after JPEG EOI, PNG IEND & GIF end."),
                                checked = settings.stripMotionTrailersDefault,
                                onCheckedChange = onToggleStripTrailers
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Anonymous Filenames",
                                subtitle = buildAnnotatedString {
                                    append("Rename Safe Mode copies to ")
                                    withStyle(
                                        SpanStyle(
                                            color = p.textPrimary,
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 11.sp
                                        )
                                    ) {
                                        append("clean_0001.jpg")
                                    }
                                    append(" to hide dates & camera IDs.")
                                },
                                checked = settings.anonymizeFilenamesDefault,
                                onCheckedChange = onToggleAnonymizeFilenames
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Keep photo orientation tag",
                                subtitle = AnnotatedString("Preserves only rotation so vertical photos stay upright."),
                                checked = settings.keepOrientationDefault,
                                onCheckedChange = onToggleKeepOrientation
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Preserve ICC color profile",
                                subtitle = AnnotatedString("Turn off for strict anonymity; on for exact wide-gamut colors."),
                                checked = settings.preserveColorProfileDefault,
                                onCheckedChange = onTogglePreserveColor
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Strip embedded video cover art",
                                subtitle = AnnotatedString("Drops attached_pic thumbnail streams inside MP4/MKV/MOV videos."),
                                checked = settings.stripVideoCoverArtDefault,
                                onCheckedChange = onToggleStripVideoCoverArt
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Compute SHA-256 integrity hashes",
                                subtitle = AnnotatedString("Adds before/after file hashes to reports for audit proof."),
                                checked = settings.includeIntegrityHashesDefault,
                                onCheckedChange = onToggleIncludeHashes
                            )
                        }
                    }
                }
            }

            // Group 3: Output & Folders
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultSectionEyebrow("Output & Folders")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = p.bgSurface,
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Column {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    "Default Safety Mode",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                    color = p.textPrimary
                                )
                                VaultSegmentedControl(
                                    options = listOf(CleaningMode.SAFE_COPY, CleaningMode.REPLACE_ORIGINAL),
                                    selected = settings.defaultMode,
                                    labelProvider = {
                                        if (it == CleaningMode.SAFE_COPY) "Safe Copy" else "Replace"
                                    },
                                    onSelect = onDefaultModeChange,
                                    containerColor = p.bgSurface2,
                                    outerCorner = 14.dp,
                                    innerCorner = 10.dp,
                                    bordered = false
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Default Output Folder",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                        color = p.textPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        settings.defaultDestinationLabel,
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = if (settings.defaultDestinationTreeUri != null) p.accent else p.textSecondary
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (settings.defaultDestinationTreeUri != null) {
                                        Surface(
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable(onClick = onClearDefaultDestination),
                                            shape = CircleShape,
                                            color = p.bgSurface2,
                                            border = BorderStroke(1.dp, p.borderHairline)
                                        ) {
                                            Text(
                                                "Reset",
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                                color = p.textSecondary
                                            )
                                        }
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable(onClick = onPickDefaultDestination),
                                        shape = CircleShape,
                                        color = p.accentSoft,
                                        border = BorderStroke(1.dp, p.accentBorder)
                                    ) {
                                        Text(
                                            "Set",
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                            color = p.accent
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "Default cleaned filename suffix",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                    color = p.textPrimary
                                )
                                OutlinedTextField(
                                    value = settings.filenameSuffix,
                                    onValueChange = { onSuffixChange(FormatUtils.sanitizeSuffix(it)) },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 13.sp
                                    ),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = p.bgSurface2,
                                        unfocusedContainerColor = p.bgSurface2,
                                        focusedBorderColor = p.accent,
                                        unfocusedBorderColor = p.borderHairline,
                                        focusedTextColor = p.textPrimary,
                                        unfocusedTextColor = p.textPrimary,
                                        cursorColor = p.accent
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onToggleIncludeSubfolders(!settings.includeSubfoldersDefault) }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Include subfolders by default",
                                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                    color = p.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(Modifier.width(12.dp))
                                VaultSwitch(
                                    checked = settings.includeSubfoldersDefault,
                                    onCheckedChange = onToggleIncludeSubfolders
                                )
                            }
                        }
                    }
                }
            }

            // Group 4: Privacy & Data
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    VaultSectionEyebrow("Privacy & Data")
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(22.dp),
                        color = p.bgSurface,
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Column {
                            SettingsToggleItem(
                                title = "Redact sensitive History values",
                                subtitle = AnnotatedString("Stores tag names only (hides exact GPS, serials & dates) in local SQLite."),
                                checked = settings.redactHistoryValues,
                                onCheckedChange = onToggleRedactHistory
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            SettingsToggleItem(
                                title = "Biometric / PIN lock for History",
                                subtitle = AnnotatedString("Require authentication before viewing saved batch reports."),
                                checked = settings.biometricLockHistory,
                                onCheckedChange = onToggleBiometricLock
                            )
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenBackups)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Recovery Backups",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                        color = p.textPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Inspect, export, or delete leftover Replace-mode backups.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = p.textSecondary
                                    )
                                }
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = p.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenPrivacy)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Zero-Network Privacy Audit",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                        color = p.textPrimary
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "No INTERNET permission, zero tracking, 100% local.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = p.textSecondary
                                    )
                                }
                                Icon(
                                    Icons.Outlined.ChevronRight,
                                    contentDescription = null,
                                    tint = p.textMuted,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showClearDialog = true }
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Clear Cleaning History",
                                        style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                                        color = p.rose
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        "Deletes local batch reports from this device only.",
                                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                        color = p.textSecondary
                                    )
                                }
                                Icon(
                                    Icons.Outlined.DeleteOutline,
                                    contentDescription = null,
                                    tint = p.rose,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showClearDialog) {
        Dialog(
            onDismissRequest = { showClearDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp),
                shape = RoundedCornerShape(28.dp),
                color = p.sheetBg,
                border = BorderStroke(1.dp, p.borderStrong)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    VaultAccentIconBox(
                        icon = Icons.Outlined.DeleteOutline,
                        accent = p.rose,
                        size = 44.dp,
                        iconSize = 20.dp,
                        cornerRadius = 14.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Clear cleaning history?",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = p.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "This only removes local batch logs stored in MetaClean. Your photos and videos will not be affected.",
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp
                        ),
                        color = p.textSecondary
                    )
                    Spacer(Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        Surface(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .clickable { showClearDialog = false },
                            shape = CircleShape,
                            color = p.bgSurface2,
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 18.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Cancel",
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    ),
                                    color = p.textPrimary
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .height(40.dp)
                                .clip(CircleShape)
                                .clickable {
                                    onClearHistory()
                                    showClearDialog = false
                                },
                            shape = CircleShape,
                            color = p.rose
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 22.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "Clear",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                    color = Color.White
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleItem(
    title: String,
    subtitle: AnnotatedString,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = VaultTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                color = p.textPrimary
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                ),
                color = p.textSecondary
            )
        }
        Spacer(Modifier.width(12.dp))
        VaultSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
