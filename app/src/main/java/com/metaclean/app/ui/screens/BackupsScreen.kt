package com.metaclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.BackupEntry
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun BackupsScreen(
    backups: List<BackupEntry>,
    onBack: () -> Unit,
    onShareBackup: (BackupEntry) -> Unit,
    onDeleteBackup: (BackupEntry) -> Unit,
    onClearAll: () -> Unit
) {
    val p = VaultTheme.palette

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Recovery Backups",
                subtitle = "${backups.size} file(s) · ${FormatUtils.formatFileSize(backups.sumOf { it.sizeBytes })}",
                onBack = onBack,
                showDivider = true
            ) {
                if (backups.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text(
                            "Clear All",
                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                            color = p.rose
                        )
                    }
                }
            }
        }
    ) { padding ->
        if (backups.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.bgCanvas)
                    .padding(padding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VaultAccentIconBox(
                        icon = Icons.Outlined.Restore,
                        accent = p.accent,
                        size = 52.dp,
                        iconSize = 26.dp,
                        cornerRadius = 16.dp
                    )
                    Text("No leftover backups", style = MaterialTheme.typography.titleMedium, color = p.textPrimary)
                    Text(
                        "Safety backups from failed Replace Original runs appear here for 24 hours so you can recover them manually.",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.textSecondary
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(p.bgCanvas)
                    .padding(padding)
                    .navigationBarsPadding(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(backups, key = { it.absolutePath }) { entry ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = p.bgSurface,
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VaultAccentIconBox(
                                icon = Icons.Outlined.Restore,
                                accent = p.amber,
                                size = 40.dp,
                                iconSize = 19.dp,
                                cornerRadius = 12.dp
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    entry.fileName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${FormatUtils.formatFileSize(entry.sizeBytes)} · ${FormatUtils.formatDateTime(entry.createdAtMs)}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = FontFamily.Monospace,
                                        fontSize = 10.sp,
                                        fontFeatureSettings = "tnum"
                                    ),
                                    color = p.textSecondary
                                )
                            }
                            IconButton(onClick = { onShareBackup(entry) }) {
                                Icon(Icons.Outlined.Share, contentDescription = "Export backup", tint = p.accent, modifier = Modifier.size(18.dp))
                            }
                            IconButton(onClick = { onDeleteBackup(entry) }) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete backup", tint = p.rose, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}
