package com.metaclean.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.metaclean.app.domain.MediaItem
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.QuickRiskBadge
import com.metaclean.app.domain.SelectionFilter
import com.metaclean.app.domain.SortDirection
import com.metaclean.app.domain.SortOption
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.ui.BrowserUiState
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.components.riskColor
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun FileBrowserScreen(
    state: BrowserUiState,
    onBack: () -> Unit,
    onPickFiles: () -> Unit,
    onOpenFolders: () -> Unit,
    onToggleSelection: (String) -> Unit,
    onSelectAll: () -> Unit,
    onSelectAllPhotos: () -> Unit,
    onSelectAllVideos: () -> Unit,
    onSelectByFormat: (SupportedFormat) -> Unit,
    onSelectByFolder: (String) -> Unit,
    onSelectHighRisk: () -> Unit,
    onScanRisks: () -> Unit,
    onDeselectAll: () -> Unit,
    onInvertSelection: () -> Unit,
    onSearchChange: (String) -> Unit,
    onFilterChange: (SelectionFilter) -> Unit,
    onFormatFilterChange: (SupportedFormat?) -> Unit,
    onSortChange: (SortOption) -> Unit,
    onToggleGridView: () -> Unit,
    onPreviewSelected: () -> Unit,
    onPreviewSingle: (MediaItem) -> Unit,
    onCleanSelected: () -> Unit
) {
    val p = VaultTheme.palette
    var showSortMenu by remember { mutableStateOf(false) }
    var showSelectMenu by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(state.searchQuery.isNotEmpty()) }

    val filtered = remember(
        state.allItems,
        state.searchQuery,
        state.activeFilter,
        state.selectedFormatFilter,
        state.sortOption,
        state.sortDirection
    ) { state.filteredItems }

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Media Browser",
                subtitle = "${filtered.size} shown · ${state.allItems.size} loaded",
                onBack = onBack,
                showDivider = false
            ) {
                IconButton(onClick = { showSearch = !showSearch }) {
                    Icon(
                        Icons.Outlined.Search,
                        contentDescription = "Search",
                        tint = if (showSearch) p.accent else p.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onToggleGridView) {
                    Icon(
                        if (state.isGridView) Icons.Outlined.GridView else Icons.AutoMirrored.Outlined.ViewList,
                        contentDescription = "Toggle View",
                        tint = p.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Box {
                    IconButton(onClick = { showSortMenu = true }) {
                        Icon(
                            Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = "Sort",
                            tint = p.textSecondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    DropdownMenu(
                        expanded = showSortMenu,
                        onDismissRequest = { showSortMenu = false },
                        containerColor = p.sheetBg
                    ) {
                        SortOption.entries.forEach { opt ->
                            val isCurrent = state.sortOption == opt
                            val arrow = if (isCurrent) {
                                if (state.sortDirection == SortDirection.ASC) " ↑" else " ↓"
                            } else ""
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        "${opt.label}$arrow",
                                        color = if (isCurrent) p.accent else p.textPrimary,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                onClick = {
                                    onSortChange(opt)
                                    showSortMenu = false
                                }
                            )
                        }
                    }
                }
                if (state.allItems.isNotEmpty()) {
                    Box {
                        IconButton(onClick = { showSelectMenu = true }) {
                            Icon(
                                Icons.Outlined.Checklist,
                                contentDescription = "Bulk Select",
                                tint = p.textSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        DropdownMenu(
                            expanded = showSelectMenu,
                            onDismissRequest = { showSelectMenu = false },
                            containerColor = p.sheetBg
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select all files (${state.allItems.size})", color = p.textPrimary) },
                                onClick = { onSelectAll(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Select all photos", color = p.textPrimary) },
                                onClick = { onSelectAllPhotos(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Select all videos", color = p.textPrimary) },
                                onClick = { onSelectAllVideos(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Select high-risk only", color = p.rose) },
                                onClick = { onSelectHighRisk(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Invert selection", color = p.textPrimary) },
                                onClick = { onInvertSelection(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Deselect all", color = p.textPrimary) },
                                onClick = { onDeselectAll(); showSelectMenu = false }
                            )
                            if (state.availableFormats.isNotEmpty()) {
                                HorizontalDivider(color = p.borderHairline)
                                state.availableFormats.forEach { fmt ->
                                    DropdownMenuItem(
                                        text = { Text("Select format: ${fmt.displayName}", color = p.textPrimary) },
                                        onClick = { onSelectByFormat(fmt); showSelectMenu = false }
                                    )
                                }
                            }
                            if (state.availableFolders.size > 1) {
                                HorizontalDivider(color = p.borderHairline)
                                state.availableFolders.take(8).forEach { folder ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                "Select folder: $folder",
                                                color = p.textPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        onClick = { onSelectByFolder(folder); showSelectMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (state.allItems.isNotEmpty()) {
                Surface(
                    color = p.bgSurface,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.navigationBarsPadding()) {
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        "${state.selectedCount} selected",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = p.textPrimary
                                    )
                                    Text(
                                        FormatUtils.formatFileSize(state.selectedTotalBytes),
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = FontFamily.Monospace,
                                            fontFeatureSettings = "tnum"
                                        ),
                                        color = p.textSecondary
                                    )
                                }
                                if (state.selectedCount > 0) {
                                    TextButton(onClick = onDeselectAll) {
                                        Text(
                                            "Clear",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                            color = p.textSecondary
                                        )
                                    }
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clip(CircleShape)
                                        .clickable(enabled = state.selectedCount > 0, onClick = onPreviewSelected),
                                    shape = CircleShape,
                                    color = p.bgSurface2,
                                    border = BorderStroke(1.dp, p.borderHairline)
                                ) {
                                    Row(
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Outlined.Info,
                                            contentDescription = null,
                                            tint = if (state.selectedCount > 0) p.textPrimary else p.textMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            "Preview",
                                            style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp),
                                            color = if (state.selectedCount > 0) p.textPrimary else p.textMuted
                                        )
                                    }
                                }
                                Button(
                                    onClick = onCleanSelected,
                                    enabled = state.selectedCount > 0,
                                    modifier = Modifier
                                        .weight(1.35f)
                                        .height(44.dp),
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = p.accent,
                                        contentColor = p.accentInk,
                                        disabledContainerColor = p.bgSurface3,
                                        disabledContentColor = p.textMuted
                                    )
                                ) {
                                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        "Clean (${state.selectedCount})",
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp)
                                    )
                                }
                            }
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
            // Animated Inline Search Bar
            AnimatedVisibility(
                visible = showSearch,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = {
                        Text(
                            "Search by filename, format, or folder…",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textMuted
                        )
                    },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Search,
                            contentDescription = null,
                            tint = p.textMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(
                                    Icons.Outlined.Close,
                                    contentDescription = "Clear search",
                                    tint = p.textSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = CircleShape,
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontSize = 12.5.sp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = p.bgSurface2,
                        unfocusedContainerColor = p.bgSurface2,
                        focusedBorderColor = p.accent,
                        unfocusedBorderColor = p.borderHairline,
                        focusedTextColor = p.textPrimary,
                        unfocusedTextColor = p.textPrimary,
                        cursorColor = p.accent
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            // Horizontal Action + Filter Chip Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // + Files pill
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onPickFiles),
                    shape = CircleShape,
                    color = p.accentSoft,
                    border = BorderStroke(1.dp, p.accentBorder)
                ) {
                    Text(
                        text = "+ Files",
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = p.accent
                    )
                }

                // + Folder pill
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onOpenFolders),
                    shape = CircleShape,
                    color = if (state.folders.isNotEmpty()) p.accentSoft else p.bgSurface,
                    border = BorderStroke(
                        1.dp,
                        if (state.folders.isNotEmpty()) p.accentBorder else p.borderHairline
                    )
                ) {
                    Text(
                        text = if (state.folders.isEmpty()) "+ Folder" else "Folders (${state.folders.size})",
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = if (state.folders.isNotEmpty()) p.accent else p.textPrimary
                    )
                }

                // Scan Risks pill
                if (state.allItems.isNotEmpty()) {
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(enabled = !state.isRiskScanning, onClick = onScanRisks),
                        shape = CircleShape,
                        color = if (state.isRiskScanning) p.amber.copy(alpha = 0.14f) else p.bgSurface,
                        border = BorderStroke(
                            1.dp,
                            if (state.isRiskScanning) p.amber.copy(alpha = 0.35f) else p.borderHairline
                        )
                    ) {
                        Text(
                            text = if (state.isRiskScanning) "Scanning…" else "Scan Risks",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            ),
                            color = if (state.isRiskScanning) p.amber else p.textPrimary
                        )
                    }
                }

                // Vertical hairline separator
                Box(
                    modifier = Modifier
                        .padding(horizontal = 2.dp)
                        .size(width = 1.dp, height = 16.dp)
                        .background(p.borderStrong)
                )

                // All / Photos / Videos filter pills
                SelectionFilter.entries.forEach { f ->
                    val selected = state.activeFilter == f && state.selectedFormatFilter == null
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onFilterChange(f) },
                        shape = CircleShape,
                        color = if (selected) p.accent else p.bgSurface,
                        border = BorderStroke(1.dp, if (selected) p.accent else p.borderHairline)
                    ) {
                        Text(
                            text = f.label,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontSize = 12.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) p.accentInk else p.textSecondary
                        )
                    }
                }

                // Format filter pills (shown once items are loaded)
                state.availableFormats.forEach { fmt ->
                    val selected = state.selectedFormatFilter == fmt
                    Surface(
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable {
                                onFormatFilterChange(if (selected) null else fmt)
                            },
                        shape = CircleShape,
                        color = if (selected) p.accentSoft else p.bgSurface,
                        border = BorderStroke(1.dp, if (selected) p.accentBorder else p.borderHairline)
                    ) {
                        Text(
                            text = fmt.displayName,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp
                            ),
                            color = if (selected) p.accent else p.textSecondary
                        )
                    }
                }
            }

            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

            if (state.isScanning) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = p.accentSoft,
                    border = BorderStroke(1.dp, p.accentBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = p.accent
                        )
                        Text(
                            state.scanMessage.ifBlank { "Scanning media…" },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textPrimary
                        )
                    }
                }
            }

            if (state.allItems.isEmpty() && !state.isScanning) {
                // Empty state matching HTML redesign
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(bottom = 32.dp)
                    ) {
                        // Double-bordered squircle folder-plus icon
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(p.accentSoft)
                                .border(1.dp, p.accentBorder, RoundedCornerShape(26.dp))
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(18.dp))
                                    .border(1.dp, p.accentBorder, RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CreateNewFolder,
                                    contentDescription = null,
                                    tint = p.accent,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        Text(
                            text = "Add Photos, Videos, or Folders",
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp),
                            color = p.textPrimary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = "MetaClean uses Android's Storage Access Framework so your files stay strictly private and offline.",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp
                            ),
                            color = p.textSecondary,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.widthIn(max = 270.dp)
                        )

                        Spacer(Modifier.height(24.dp))

                        Column(
                            modifier = Modifier.widthIn(max = 250.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onPickFiles,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = p.accent,
                                    contentColor = p.accentInk
                                )
                            ) {
                                Text("Pick Files", style = MaterialTheme.typography.labelLarge)
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onOpenFolders),
                                shape = CircleShape,
                                color = p.bgSurface,
                                border = BorderStroke(1.dp, p.borderHairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        "Select Folder",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = p.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            } else if (state.isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 132.dp),
                    contentPadding = PaddingValues(14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.uriString }) { item ->
                        MediaGridTile(
                            item = item,
                            selected = item.uriString in state.selectedUris,
                            riskBadge = state.quickRiskMap[item.uriString],
                            onToggle = { onToggleSelection(item.uriString) },
                            onInspect = { onPreviewSingle(item) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.uriString }) { item ->
                        MediaListRow(
                            item = item,
                            selected = item.uriString in state.selectedUris,
                            riskBadge = state.quickRiskMap[item.uriString],
                            onToggle = { onToggleSelection(item.uriString) },
                            onInspect = { onPreviewSingle(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaGridTile(
    item: MediaItem,
    selected: Boolean,
    riskBadge: QuickRiskBadge?,
    onToggle: () -> Unit,
    onInspect: () -> Unit
) {
    val p = VaultTheme.palette
    val context = LocalContext.current
    val req = remember(item.uriString) {
        ImageRequest.Builder(context)
            .data(item.uriString)
            .crossfade(false)
            .size(256)
            .build()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(18.dp),
        color = p.bgSurface,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) p.accent else p.borderHairline
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.25f)
                    .background(p.bgSurface2)
            ) {
                AsyncImage(
                    model = req,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Format pill badge bottom-left
                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(7.dp),
                    color = Color.Black.copy(alpha = 0.62f),
                    shape = CircleShape,
                    border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.16f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (item.mediaType == MediaType.VIDEO) {
                            Icon(
                                Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                        Text(
                            item.format?.displayName ?: "FILE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp
                            ),
                            color = Color.White
                        )
                    }
                }

                // Inspect info button bottom-right
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.56f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.16f), CircleShape)
                        .clickable(onClick = onInspect),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Info,
                        contentDescription = "Inspect",
                        tint = Color.White,
                        modifier = Modifier.size(13.dp)
                    )
                }

                // Quick Risk Badge top-left (once scanned)
                if (riskBadge != null) {
                    val badgeColor = riskColor(riskBadge.level)
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(7.dp),
                        color = badgeColor.copy(alpha = 0.88f),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (riskBadge.pills.isNotEmpty()) riskBadge.pills.joinToString("·")
                            else "${riskBadge.score}",
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color.Black
                        )
                    }
                }

                // Selection checkmark top-right
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(7.dp)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(
                            if (selected) p.accent else Color.Black.copy(alpha = 0.42f)
                        )
                        .border(
                            1.5.dp,
                            if (selected) p.accent else Color.White.copy(alpha = 0.85f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            Icons.Outlined.Check,
                            contentDescription = "Selected",
                            tint = p.accentInk,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = item.name,
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    color = p.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${FormatUtils.formatFileSize(item.sizeBytes)} · ${FormatUtils.formatDate(item.dateModifiedMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = p.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun MediaListRow(
    item: MediaItem,
    selected: Boolean,
    riskBadge: QuickRiskBadge?,
    onToggle: () -> Unit,
    onInspect: () -> Unit
) {
    val p = VaultTheme.palette
    val context = LocalContext.current
    val req = remember(item.uriString) {
        ImageRequest.Builder(context)
            .data(item.uriString)
            .crossfade(false)
            .size(144)
            .build()
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(16.dp),
        color = if (selected) p.accentSoft else p.bgSurface,
        border = BorderStroke(1.dp, if (selected) p.accentBorder else p.borderHairline)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(
                checked = selected,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(
                    checkedColor = p.accent,
                    checkmarkColor = p.accentInk,
                    uncheckedColor = p.textMuted
                )
            )
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(p.bgSurface2)
            ) {
                AsyncImage(
                    model = req,
                    contentDescription = item.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                if (item.mediaType == MediaType.VIDEO) {
                    Icon(
                        Icons.Outlined.PlayArrow,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(18.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        item.name,
                        modifier = Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (riskBadge != null && riskBadge.score > 0) {
                        val badgeColor = riskColor(riskBadge.level)
                        Surface(
                            color = badgeColor.copy(alpha = 0.16f),
                            shape = CircleShape,
                            border = BorderStroke(0.5.dp, badgeColor.copy(alpha = 0.4f))
                        ) {
                            Text(
                                text = riskBadge.pills.firstOrNull() ?: "${riskBadge.score}",
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.5.sp),
                                color = badgeColor
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    "${item.format?.displayName ?: "FILE"} · ${FormatUtils.formatFileSize(item.sizeBytes)} · ${FormatUtils.formatDate(item.dateModifiedMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = FontFamily.Monospace,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.sp,
                        fontFeatureSettings = "tnum"
                    ),
                    color = p.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onInspect) {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = "Inspect Metadata",
                    tint = p.textSecondary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
