package com.metaclean.app.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.BatchProgress
import com.metaclean.app.ui.components.StatusBadge
import com.metaclean.app.ui.components.VaultHeroCard
import com.metaclean.app.ui.components.VaultSectionEyebrow
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.theme.VaultTheme
import kotlin.math.roundToInt

@Composable
fun CleaningScreen(
    progress: BatchProgress?,
    onCancel: () -> Unit,
    onDoneNavigateHome: () -> Unit
) {
    val p = VaultTheme.palette
    val targetFraction = progress?.fraction ?: 0f
    val animatedFraction by animateFloatAsState(
        targetValue = targetFraction,
        animationSpec = tween(durationMillis = 320),
        label = "cleanProgress"
    )
    val pct = (targetFraction * 100f).roundToInt()

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Sanitizing Media",
                subtitle = if (progress?.isRunning == false) "Finalizing report…" else "100% offline on-device",
                showDivider = true
            )
        },
        bottomBar = {
            Surface(color = p.bgSurface) {
                Column(modifier = Modifier.navigationBarsPadding()) {
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        if (progress == null || progress.isRunning) {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onCancel),
                                shape = CircleShape,
                                color = p.rose.copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, p.rose.copy(alpha = 0.35f))
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Outlined.Close, contentDescription = null, tint = p.rose, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Cancel Batch", style = MaterialTheme.typography.labelLarge, color = p.rose)
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onDoneNavigateHome),
                                shape = CircleShape,
                                color = p.bgSurface2,
                                border = BorderStroke(1.dp, p.borderHairline)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text("Back to Vault", style = MaterialTheme.typography.labelLarge, color = p.textPrimary)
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
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Spacer(Modifier.height(2.dp))

            // Animated Circular Shield Progress Ring
            VaultHeroCard(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(22.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Box(modifier = Modifier.size(148.dp), contentAlignment = Alignment.Center) {
                        val track = p.borderStrong
                        Canvas(modifier = Modifier.size(148.dp)) {
                            val stroke = Stroke(width = 11.dp.toPx(), cap = StrokeCap.Round)
                            drawArc(
                                color = track,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                style = stroke
                            )
                            drawArc(
                                brush = Brush.sweepGradient(
                                    listOf(p.accent, p.sky, p.accent)
                                ),
                                startAngle = -90f,
                                sweepAngle = 360f * animatedFraction.coerceAtLeast(0.02f),
                                useCenter = false,
                                style = stroke
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                "$pct%",
                                style = MaterialTheme.typography.headlineLarge,
                                color = p.accent,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                "${progress?.completedCount ?: 0} / ${progress?.totalCount ?: 0}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = p.textSecondary
                            )
                        }
                    }

                    Text(
                        progress?.currentFileName?.ifBlank { "Preparing files…" } ?: "Preparing files…",
                        style = MaterialTheme.typography.titleSmall,
                        color = p.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        if (progress?.isRunning == false) "Finalizing verification report…"
                        else "Remaining: ${progress?.remainingCount ?: 0} · 100% offline on-device",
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ProgressCounterTile("Clean", "${progress?.successCount ?: 0}", p.accent, Modifier.weight(1f))
                ProgressCounterTile("Partial", "${progress?.partialCount ?: 0}", p.amber, Modifier.weight(1f))
                ProgressCounterTile("Skipped", "${progress?.skippedCount ?: 0}", p.sky, Modifier.weight(1f))
                ProgressCounterTile("Failed", "${progress?.failedCount ?: 0}", p.rose, Modifier.weight(1f))
            }

            VaultSectionEyebrow("Live Log")

            LazyColumn(
                modifier = Modifier.weight(1f),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(
                    progress?.recentResults.orEmpty(),
                    key = { idx, item -> "${idx}_${item.sourceUri}_${item.fileName}" }
                ) { _, item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = p.bgSurface,
                        border = BorderStroke(1.dp, p.borderHairline)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    item.fileName,
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = p.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    "${item.removedFields.size} stripped · ${item.formatName}" +
                                        if (item.riskScoreBefore > 0) " · risk ${item.riskScoreBefore}→${item.riskScoreAfter}" else "",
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
                            Spacer(Modifier.width(8.dp))
                            StatusBadge(status = item.status)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProgressCounterTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val p = VaultTheme.palette
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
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
            Spacer(Modifier.height(2.dp))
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
