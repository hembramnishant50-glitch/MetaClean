package com.metaclean.app.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.SubdirectoryArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.FolderSelection
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultSwitch
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FolderManagerSheet(
    folders: List<FolderSelection>,
    onDismiss: () -> Unit,
    onAddFolder: () -> Unit,
    onRemoveFolder: (String) -> Unit,
    onToggleRecursive: (String) -> Unit,
    onToggleExcludeSubfolder: (String, String) -> Unit,
    onRescan: () -> Unit
) {
    val p = VaultTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = p.sheetBg,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(p.textMuted.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Selected Folders",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                        color = p.textPrimary
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "${folders.sumOf { it.previewFileCount }} supported file(s) ready",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.textSecondary
                    )
                }
                Surface(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onRescan),
                    shape = CircleShape,
                    color = p.bgSurface2,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.Refresh,
                            contentDescription = "Rescan Folders",
                            tint = p.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (folders.isEmpty()) {
                // Dashed empty state card matching redesign
                val dashColor = p.borderStrong
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(p.bgSurface2)
                        .drawBehind {
                            drawRoundRect(
                                color = dashColor,
                                style = Stroke(
                                    width = 1.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f))
                                ),
                                cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx())
                            )
                        }
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        VaultAccentIconBox(
                            icon = Icons.Outlined.Folder,
                            accent = p.accent,
                            size = 44.dp,
                            iconSize = 20.dp,
                            cornerRadius = 14.dp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "No folders added yet",
                            style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                            color = p.textPrimary
                        )
                        Text(
                            text = "Add one or more folders via Android Storage Access Framework to scan photos and videos recursively.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 11.5.sp,
                                lineHeight = 16.5.sp
                            ),
                            color = p.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((folders.size * 155).coerceAtMost(380).dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(folders, key = { it.treeUriString }) { folder ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = p.bgSurface2,
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    VaultAccentIconBox(
                                        icon = Icons.Outlined.Folder,
                                        accent = p.accent,
                                        size = 38.dp,
                                        iconSize = 18.dp,
                                        cornerRadius = 11.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            folder.displayName,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = p.textPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            "${folder.previewImageCount} photo(s) · ${folder.previewVideoCount} video(s) · ${FormatUtils.formatFileSize(folder.previewTotalBytes)}",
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
                                    IconButton(onClick = { onRemoveFolder(folder.treeUriString) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Remove Folder",
                                            tint = p.rose,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(Modifier.height(10.dp))
                                HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onToggleRecursive(folder.treeUriString) }
                                        .padding(top = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        "Include subfolders recursively",
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        color = p.textPrimary
                                    )
                                    VaultSwitch(
                                        checked = folder.includeSubfolders,
                                        onCheckedChange = { onToggleRecursive(folder.treeUriString) }
                                    )
                                }

                                if (folder.includeSubfolders && folder.discoveredSubfolders.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        "SUBFOLDERS (UNCHECK TO EXCLUDE)",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontSize = 9.5.sp
                                        ),
                                        color = p.textSecondary
                                    )
                                    folder.discoveredSubfolders.forEach { sub ->
                                        val included = sub !in folder.excludedSubfolders
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { onToggleExcludeSubfolder(folder.treeUriString, sub) }
                                                .padding(vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                Icons.Outlined.SubdirectoryArrowRight,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                                tint = p.textMuted
                                            )
                                            Checkbox(
                                                checked = included,
                                                onCheckedChange = { onToggleExcludeSubfolder(folder.treeUriString, sub) },
                                                colors = CheckboxDefaults.colors(
                                                    checkedColor = p.accent,
                                                    checkmarkColor = p.accentInk,
                                                    uncheckedColor = p.textMuted
                                                )
                                            )
                                            Text(
                                                sub,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = p.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Bottom pill buttons matching HTML redesign
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    shape = CircleShape,
                    color = p.bgSurface2,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "Done",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = p.textPrimary
                        )
                    }
                }
                Button(
                    onClick = onAddFolder,
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = p.accent,
                        contentColor = p.accentInk
                    )
                ) {
                    Text(
                        "Add Folder",
                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.5.sp)
                    )
                }
            }
        }
    }
}
