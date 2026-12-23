package com.metaclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.metaclean.app.domain.AppSettings
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.ThemePreference
import com.metaclean.app.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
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
    onOpenPrivacy: () -> Unit,
    onClearHistory: () -> Unit
) {
    var showClearDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                title = { Text("Settings", style = MaterialTheme.typography.titleMedium) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                SettingsSection("Appearance") {
                    Text("Theme", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        ThemePreference.entries.forEachIndexed { index, pref ->
                            SegmentedButton(
                                selected = settings.themePreference == pref,
                                onClick = { onThemeChange(pref) },
                                shape = SegmentedButtonDefaults.itemShape(index, ThemePreference.entries.size)
                            ) {
                                Text(pref.name.lowercase().replaceFirstChar { it.uppercase() })
                            }
                        }
                    }
                }
            }

            item {
                SettingsSection("Anti-Tracking Engine Defaults") {
                    SettingsToggleRow(
                        title = "Deep Forensic Scrub",
                        subtitle = "Strip C2PA/JUMBF, AI prompts, FBMD trackers, GeoTIFF & unknown chunks.",
                        checked = settings.deepScrubDefault,
                        onCheckedChange = onToggleDeepScrub
                    )
                    SettingsToggleRow(
                        title = "Strip Motion Photo Trailers",
                        subtitle = "Trim hidden video/data appended after JPEG EOI, PNG IEND & GIF end.",
                        checked = settings.stripMotionTrailersDefault,
                        onCheckedChange = onToggleStripTrailers
                    )
                    SettingsToggleRow(
                        title = "Anonymous Filenames",
                        subtitle = "Rename Safe Mode copies to clean_0001.jpg to hide dates & camera IDs.",
                        checked = settings.anonymizeFilenamesDefault,
                        onCheckedChange = onToggleAnonymizeFilenames
                    )
                    SettingsToggleRow(
                        title = "Keep photo orientation tag",
                        subtitle = "Preserves only rotation so vertical photos stay upright.",
                        checked = settings.keepOrientationDefault,
                        onCheckedChange = onToggleKeepOrientation
                    )
                    SettingsToggleRow(
                        title = "Preserve ICC color profile",
                        subtitle = "Turn off for strict anonymity; on for exact wide-gamut colors.",
                        checked = settings.preserveColorProfileDefault,
                        onCheckedChange = onTogglePreserveColor
                    )
                }
            }

            item {
                SettingsSection("Output & Folders") {
                    Text("Default Safety Mode", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    Spacer(Modifier.height(8.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        SegmentedButton(
                            selected = settings.defaultMode == CleaningMode.SAFE_COPY,
                            onClick = { onDefaultModeChange(CleaningMode.SAFE_COPY) },
                            shape = SegmentedButtonDefaults.itemShape(0, 2)
                        ) { Text("Safe Copy") }
                        SegmentedButton(
                            selected = settings.defaultMode == CleaningMode.REPLACE_ORIGINAL,
                            onClick = { onDefaultModeChange(CleaningMode.REPLACE_ORIGINAL) },
                            shape = SegmentedButtonDefaults.itemShape(1, 2)
                        ) { Text("Replace") }
                    }

                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Default Output Folder", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text(
                                settings.defaultDestinationLabel,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row {
                            if (settings.defaultDestinationTreeUri != null) {
                                TextButton(onClick = onClearDefaultDestination) { Text("Reset") }
                            }
                            OutlinedButton(onClick = onPickDefaultDestination) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Set")
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = settings.filenameSuffix,
                        onValueChange = { onSuffixChange(FormatUtils.sanitizeSuffix(it)) },
                        label = { Text("Default cleaned filename suffix") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(Modifier.height(8.dp))
                    SettingsToggleRow(
                        title = "Include subfolders by default",
                        subtitle = "Recursively scan nested directories when adding a folder.",
                        checked = settings.includeSubfoldersDefault,
                        onCheckedChange = onToggleIncludeSubfolders
                    )
                }
            }

            item {
                SettingsSection("Privacy & Data") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(onClick = onOpenPrivacy)
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Zero-Network Privacy Audit", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            Text("No INTERNET permission, zero tracking, 100% local.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Icon(Icons.Outlined.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showClearDialog = true }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Clear Cleaning History", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                            Text("Deletes local batch reports from this device only.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text("Clear cleaning history?") },
            text = { Text("This only removes local batch logs stored in MetaClean. Your photos and videos will not be affected.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onClearHistory()
                        showClearDialog = false
                    }
                ) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun SettingsSection(title: String, content: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(10.dp))
            content()
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(12.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
