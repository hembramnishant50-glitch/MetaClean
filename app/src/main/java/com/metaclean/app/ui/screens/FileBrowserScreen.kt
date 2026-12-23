package com.metaclean.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.metaclean.app.domain.MediaItem
import com.metaclean.app.domain.MediaType
import com.metaclean.app.domain.SelectionFilter
import com.metaclean.app.domain.SortDirection
import com.metaclean.app.domain.SortOption
import com.metaclean.app.domain.SupportedFormat
import com.metaclean.app.ui.BrowserUiState
import com.metaclean.app.utils.FormatUtils

@OptIn(ExperimentalMaterial3Api::class)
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
        topBar = {
            TopAppBar(
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                title = {
                    Column {
                        Text("Media Browser", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${filtered.size} shown • ${state.allItems.size} loaded",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSearch = !showSearch }) {
                        Icon(Icons.Outlined.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = onToggleGridView) {
                        Icon(
                            if (state.isGridView) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                            contentDescription = "Toggle View"
                        )
                    }
                    Box {
                        IconButton(onClick = { showSortMenu = true }) {
                            Icon(Icons.AutoMirrored.Outlined.Sort, contentDescription = "Sort")
                        }
                        DropdownMenu(
                            expanded = showSortMenu,
                            onDismissRequest = { showSortMenu = false }
                        ) {
                            SortOption.entries.forEach { opt ->
                                val isCurrent = state.sortOption == opt
                                val arrow = if (isCurrent) {
                                    if (state.sortDirection == SortDirection.ASC) " ↑" else " ↓"
                                } else ""
                                DropdownMenuItem(
                                    text = { Text("${opt.label}$arrow", fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal) },
                                    onClick = {
                                        onSortChange(opt)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                    Box {
                        IconButton(onClick = { showSelectMenu = true }) {
                            Icon(Icons.Outlined.Checklist, contentDescription = "Bulk Select")
                        }
                        DropdownMenu(
                            expanded = showSelectMenu,
                            onDismissRequest = { showSelectMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Select all files (${state.allItems.size})") },
                                onClick = { onSelectAll(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Select all photos") },
                                onClick = { onSelectAllPhotos(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Select all videos") },
                                onClick = { onSelectAllVideos(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Invert selection") },
                                onClick = { onInvertSelection(); showSelectMenu = false }
                            )
                            DropdownMenuItem(
                                text = { Text("Deselect all") },
                                onClick = { onDeselectAll(); showSelectMenu = false }
                            )
                            if (state.availableFormats.isNotEmpty()) {
                                HorizontalDivider()
                                state.availableFormats.forEach { fmt ->
                                    DropdownMenuItem(
                                        text = { Text("Select format: ${fmt.displayName}") },
                                        onClick = { onSelectByFormat(fmt); showSelectMenu = false }
                                    )
                                }
                            }
                            if (state.availableFolders.size > 1) {
                                HorizontalDivider()
                                state.availableFolders.take(8).forEach { folder ->
                                    DropdownMenuItem(
                                        text = { Text("Select folder: $folder", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                        onClick = { onSelectByFolder(folder); showSelectMenu = false }
                                    )
                                }
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (state.allItems.isNotEmpty()) {
                Surface(
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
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
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    FormatUtils.formatFileSize(state.selectedTotalBytes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (state.selectedCount > 0) {
                                TextButton(onClick = onDeselectAll) {
                                    Text("Clear")
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onPreviewSelected,
                                enabled = state.selectedCount > 0,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Outlined.Info, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Preview")
                            }
                            Button(
                                onClick = onCleanSelected,
                                enabled = state.selectedCount > 0,
                                modifier = Modifier.weight(1.3f)
                            ) {
                                Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Clean (${state.selectedCount})")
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
                .padding(padding)
        ) {
            // Search bar
            AnimatedVisibility(visible = showSearch) {
                OutlinedTextField(
                    value = state.searchQuery,
                    onValueChange = onSearchChange,
                    placeholder = { Text("Search by filename, format, or folder…") },
                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                    trailingIcon = {
                        if (state.searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchChange("") }) {
                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(14.dp)
                )
            }

            // Source buttons row + filter chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = false,
                    onClick = onPickFiles,
                    label = { Text("+ Files") },
                    leadingIcon = { Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                FilterChip(
                    selected = state.folders.isNotEmpty(),
                    onClick = onOpenFolders,
                    label = { Text(if (state.folders.isEmpty()) "+ Folder" else "Folders (${state.folders.size})") },
                    leadingIcon = { Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp)) }
                )
                Spacer(Modifier.width(2.dp))
                SelectionFilter.entries.forEach { f ->
                    FilterChip(
                        selected = state.activeFilter == f && state.selectedFormatFilter == null,
                        onClick = { onFilterChange(f) },
                        label = { Text(f.label) }
                    )
                }
                state.availableFormats.forEach { fmt ->
                    FilterChip(
                        selected = state.selectedFormatFilter == fmt,
                        onClick = {
                            onFormatFilterChange(if (state.selectedFormatFilter == fmt) null else fmt)
                        },
                        label = { Text(fmt.displayName) }
                    )
                }
            }

            if (state.isScanning) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                        Text(state.scanMessage.ifBlank { "Scanning media…" }, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            if (state.allItems.isEmpty() && !state.isScanning) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.FolderOpen,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Text("Add Photos, Videos, or Folders", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "MetaClean uses Android's Storage Access Framework so your files stay strictly private and offline.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(onClick = onPickFiles) {
                                Icon(Icons.Outlined.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Pick Files")
                            }
                            OutlinedButton(onClick = onOpenFolders) {
                                Icon(Icons.Outlined.FolderOpen, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Select Folder")
                            }
                        }
                    }
                }
            } else if (state.isGridView) {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 110.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.uriString }) { item ->
                        MediaGridTile(
                            item = item,
                            selected = item.uriString in state.selectedUris,
                            onToggle = { onToggleSelection(item.uriString) },
                            onInspect = { onPreviewSingle(item) }
                        )
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.uriString }) { item ->
                        MediaListRow(
                            item = item,
                            selected = item.uriString in state.selectedUris,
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
    onToggle: () -> Unit,
    onInspect: () -> Unit
) {
    val context = LocalContext.current
    val req = remember(item.uriString) {
        ImageRequest.Builder(context)
            .data(item.uriString)
            .crossfade(false)
            .size(256)
            .build()
    }

    Box(
        modifier = Modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(
                width = if (selected) 2.5.dp else 0.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onToggle)
    ) {
        AsyncImage(
            model = req,
            contentDescription = item.name,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Format badge bottom-left
        Surface(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(6.dp),
            color = Color.Black.copy(alpha = 0.65f),
            shape = RoundedCornerShape(6.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                if (item.mediaType == MediaType.VIDEO) {
                    Icon(Icons.Outlined.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(11.dp))
                }
                Text(
                    item.format?.displayName ?: "FILE",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White
                )
            }
        }

        // Info button bottom-right
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(5.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(onClick = onInspect),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Outlined.Info, contentDescription = "Inspect", tint = Color.White, modifier = Modifier.size(14.dp))
        }

        // Selection checkmark top-right
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(6.dp)
                .size(22.dp)
                .clip(CircleShape)
                .background(
                    if (selected) MaterialTheme.colorScheme.primary
                    else Color.Black.copy(alpha = 0.4f)
                )
                .border(1.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (selected) {
                Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
    }
}

@Composable
private fun MediaListRow(
    item: MediaItem,
    selected: Boolean,
    onToggle: () -> Unit,
    onInspect: () -> Unit
) {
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
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onToggle),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Checkbox(checked = selected, onCheckedChange = { onToggle() })
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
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
                            .size(20.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    item.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${item.format?.displayName ?: "Unknown"} • ${FormatUtils.formatFileSize(item.sizeBytes)} • ${FormatUtils.formatDate(item.dateModifiedMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    item.folderName,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.outline,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onInspect) {
                Icon(Icons.Outlined.Info, contentDescription = "Inspect Metadata")
            }
        }
    }
}
