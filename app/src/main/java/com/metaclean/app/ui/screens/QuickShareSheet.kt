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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.CleaningPreset
import com.metaclean.app.ui.QuickShareState
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultSectionEyebrow
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

/**
 * Lightweight One-Tap "Clean & Share" modal sheet triggered directly by Android
 * ACTION_SEND / ACTION_SEND_MULTIPLE intents. Scrubs into temp cache and opens
 * the Android share sheet immediately with zero permanent storage clutter.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickShareSheet(
    state: QuickShareState,
    onSelectPreset: (CleaningPreset) -> Unit,
    onScrubAndShare: () -> Unit,
    onOpenFullBrowser: () -> Unit,
    onDismiss: () -> Unit
) {
    val p = VaultTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val totalBytes = state.items.sumOf { it.sizeBytes }

    ModalBottomSheet(
        onDismissRequest = { if (!state.isProcessing) onDismiss() },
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VaultAccentIconBox(
                    icon = Icons.Outlined.Shield,
                    accent = p.accent,
                    size = 44.dp,
                    iconSize = 22.dp,
                    cornerRadius = 14.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        "One-Tap Clean & Share",
                        style = MaterialTheme.typography.titleLarge,
                        color = p.textPrimary
                    )
                    Text(
                        "${state.items.size} file(s) · ${FormatUtils.formatFileSize(totalBytes)} · zero storage clutter",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Normal,
                            letterSpacing = 0.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.textSecondary
                    )
                }
            }

            VaultSectionEyebrow("Preset")
            val presets = listOf(
                CleaningPreset.SOCIAL_SHARE,
                CleaningPreset.MAX_ANONYMITY,
                CleaningPreset.PHOTOGRAPHER
            )
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                presets.forEach { preset ->
                    val selected = state.preset == preset
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = !state.isProcessing) { onSelectPreset(preset) },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) p.accentSoft else p.bgSurface,
                        border = BorderStroke(1.dp, if (selected) p.accentBorder else p.borderHairline)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp)) {
                            Text(
                                preset.label,
                                style = MaterialTheme.typography.titleSmall,
                                color = if (selected) p.accent else p.textPrimary
                            )
                            Text(
                                preset.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                                color = p.textSecondary
                            )
                        }
                    }
                }
            }

            if (state.isProcessing) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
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
                            state.progressText.ifBlank { "Scrubbing locally…" },
                            style = MaterialTheme.typography.bodySmall,
                            color = p.textPrimary
                        )
                    }
                }
            }

            Button(
                onClick = onScrubAndShare,
                enabled = !state.isProcessing,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = p.accent,
                    contentColor = p.accentInk
                )
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Scrub & Share Now", style = MaterialTheme.typography.labelLarge)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !state.isProcessing, onClick = onDismiss),
                    shape = CircleShape,
                    color = p.bgSurface2,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp), color = p.textPrimary)
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1.4f)
                        .height(42.dp)
                        .clip(CircleShape)
                        .clickable(enabled = !state.isProcessing, onClick = onOpenFullBrowser),
                    shape = CircleShape,
                    color = p.bgSurface,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = p.textSecondary, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Open Full Browser", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp), color = p.textPrimary)
                    }
                }
            }
        }
    }
}
