package com.metaclean.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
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
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.domain.AnonymizeStyle
import com.metaclean.app.domain.CleaningMode
import com.metaclean.app.domain.CleaningOptions
import com.metaclean.app.domain.CleaningPreset
import com.metaclean.app.domain.ItemResultStatus
import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.RiskLevel
import com.metaclean.app.domain.SpoofMode
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

// =========================================================================
// DESIGN SYSTEM PRIMITIVES (Forensic Privacy Vault)
// =========================================================================

/**
 * Custom shield + fingerprint squircle brand icon from the redesign header.
 */
@Composable
fun VaultBrandIcon(
    modifier: Modifier = Modifier,
    size: Dp = 44.dp
) {
    val p = VaultTheme.palette
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(14.dp))
            .background(p.accentSoft)
            .border(1.dp, p.accentBorder, RoundedCornerShape(14.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(size * 0.56f)) {
            val sx = this.size.width / 24f
            val sy = this.size.height / 24f
            val stroke = Stroke(
                width = 1.9f * sx,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
            val shield = Path().apply {
                moveTo(12f * sx, 2.5f * sy)
                lineTo(4.5f * sx, 5.5f * sy)
                lineTo(4.5f * sx, 11.5f * sy)
                cubicTo(4.5f * sx, 16.6f * sy, 7.7f * sx, 20.9f * sy, 12f * sx, 22.4f * sy)
                cubicTo(16.3f * sx, 20.9f * sy, 19.5f * sx, 16.6f * sy, 19.5f * sx, 11.5f * sy)
                lineTo(19.5f * sx, 5.5f * sy)
                close()
            }
            drawPath(shield, color = p.accent.copy(alpha = 0.14f))
            drawPath(shield, color = p.accent, style = stroke)

            // Inner fingerprint arch
            drawArc(
                color = p.accent,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(9.5f * sx, 9.5f * sy),
                size = androidx.compose.ui.geometry.Size(5f * sx, 5f * sy),
                style = stroke
            )
            drawLine(
                color = p.accent,
                start = Offset(9.5f * sx, 12f * sy),
                end = Offset(9.5f * sx, 14f * sy),
                strokeWidth = 1.9f * sx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = p.accent,
                start = Offset(14.5f * sx, 12f * sy),
                end = Offset(14.5f * sx, 14f * sy),
                strokeWidth = 1.9f * sx,
                cap = StrokeCap.Round
            )
            drawLine(
                color = p.accent,
                start = Offset(12f * sx, 10.5f * sy),
                end = Offset(12f * sx, 16f * sy),
                strokeWidth = 1.9f * sx,
                cap = StrokeCap.Round
            )
            drawArc(
                color = p.accent,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = Offset(7.5f * sx, 7.7f * sy),
                size = androidx.compose.ui.geometry.Size(9f * sx, 9f * sy),
                style = stroke
            )
        }
    }
}

/**
 * Circular surface button with hairline border used in top bars.
 */
@Composable
fun VaultIconCircleButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = VaultTheme.palette.textSecondary,
    size: Dp = 40.dp
) {
    val p = VaultTheme.palette
    Surface(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        shape = CircleShape,
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = tint,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

/**
 * Crisp 56dp top app bar matching the HTML redesign with optional bottom hairline divider.
 */
@Composable
fun VaultTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    showDivider: Boolean = true,
    actions: @Composable RowScope.() -> Unit = {}
) {
    val p = VaultTheme.palette
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(p.bgCanvas)
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "Back",
                        tint = p.textPrimary,
                        modifier = Modifier.size(21.dp)
                    )
                }
            } else {
                Spacer(Modifier.width(8.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = p.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            letterSpacing = 0.2.sp,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                content = actions
            )
        }
        if (showDivider) {
            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
        }
    }
}

/**
 * Radial-glow emerald hero card matching `.mc-hero-card` in the redesign.
 */
@Composable
fun VaultHeroCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 24.dp,
    contentPadding: PaddingValues = PaddingValues(20.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = VaultTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(p.heroBase)
            .border(1.dp, p.accentBorder, shape)
            .then(
                if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
            )
    ) {
        // Top-left radial emerald glow matching CSS radial-gradient
        Canvas(modifier = Modifier.matchParentSize()) {
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(p.heroGlow, p.heroMid.copy(alpha = 0.35f), Color.Transparent),
                    center = Offset(size.width * 0.08f, 0f),
                    radius = size.maxDimension * 0.85f
                )
            )
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(contentPadding),
            content = content
        )
    }
}

/**
 * Subtle pulsing emerald status dot for the ZERO-NET pill.
 */
@Composable
fun VaultPulsingDot(
    color: Color = VaultTheme.palette.accent,
    size: Dp = 6.dp
) {
    val transition = rememberInfiniteTransition(label = "pulseDot")
    val alpha by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.45f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "pulseAlpha"
    )
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(1000), RepeatMode.Reverse),
        label = "pulseScale"
    )
    Box(
        modifier = Modifier
            .size(size)
            .scale(scale)
            .alpha(alpha)
            .clip(CircleShape)
            .background(color)
    )
}

/**
 * Tinted rounded icon container (12% fill, 25% border) matching bento & privacy cards.
 */
@Composable
fun VaultAccentIconBox(
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 12.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(accent.copy(alpha = 0.12f))
            .border(1.dp, accent.copy(alpha = 0.25f), shape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Monospace uppercase section eyebrow (`APPEARANCE`, `OUTPUT & FOLDERS`, etc.).
 */
@Composable
fun VaultSectionEyebrow(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = VaultTheme.palette.accent
) {
    Text(
        text = text.uppercase(),
        modifier = modifier.padding(horizontal = 4.dp),
        style = MaterialTheme.typography.labelSmall.copy(
            fontFamily = FontFamily.Monospace,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 1.4.sp
        ),
        color = color
    )
}

/**
 * Material 3 spring-animated switch matching `.m3-switch` from the redesign.
 */
@Composable
fun VaultSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val p = VaultTheme.palette
    val trackColor by animateColorAsState(
        targetValue = if (checked) p.accent else p.bgSurface3,
        animationSpec = tween(220),
        label = "switchTrack"
    )
    val borderColor by animateColorAsState(
        targetValue = if (checked) p.accent else p.borderStrong,
        animationSpec = tween(220),
        label = "switchBorder"
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) p.accentInk else p.textSecondary,
        animationSpec = tween(220),
        label = "switchThumb"
    )
    val thumbSize by animateDpAsState(
        targetValue = if (checked) 20.dp else 16.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "switchThumbSize"
    )
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 23.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "switchThumbOffset"
    )

    Box(
        modifier = modifier
            .size(width = 48.dp, height = 28.dp)
            .clip(CircleShape)
            .background(trackColor)
            .border(1.5.dp, borderColor, CircleShape)
            .clickable(
                enabled = enabled,
                role = Role.Switch,
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onCheckedChange(!checked) }
            .alpha(if (enabled) 1f else 0.5f),
        contentAlignment = Alignment.CenterStart
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(x = thumbOffset.roundToPx(), y = 0) }
                .size(thumbSize)
                .then(
                    if (checked) Modifier.shadow(2.dp, CircleShape) else Modifier
                )
                .clip(CircleShape)
                .background(thumbColor)
        )
    }
}

/**
 * Pill segmented control matching `#theme-segment` and `#safety-segment` in Settings.
 */
@Composable
fun <T> VaultSegmentedControl(
    options: List<T>,
    selected: T,
    labelProvider: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    containerColor: Color = VaultTheme.palette.bgSurface,
    outerCorner: Dp = 20.dp,
    innerCorner: Dp = 14.dp,
    bordered: Boolean = true
) {
    val p = VaultTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(outerCorner))
            .background(containerColor)
            .then(
                if (bordered) Modifier.border(1.dp, p.borderHairline, RoundedCornerShape(outerCorner))
                else Modifier
            )
            .padding(5.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val bg by animateColorAsState(
                targetValue = if (isSelected) p.accent else Color.Transparent,
                animationSpec = tween(200),
                label = "segBg"
            )
            val fg by animateColorAsState(
                targetValue = if (isSelected) p.accentInk else p.textSecondary,
                animationSpec = tween(200),
                label = "segFg"
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(innerCorner))
                    .background(bg)
                    .clickable(role = Role.Tab) { onSelect(option) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = labelProvider(option),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    color = fg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

// =========================================================================
// METADATA & STATUS COMPONENTS
// =========================================================================

fun categoryIcon(category: MetadataCategory): ImageVector = when (category) {
    MetadataCategory.LOCATION -> Icons.Outlined.LocationOn
    MetadataCategory.CAMERA -> Icons.Outlined.CameraAlt
    MetadataCategory.DATE_TIME -> Icons.Outlined.Schedule
    MetadataCategory.DEVICE -> Icons.Outlined.PhoneAndroid
    MetadataCategory.SOFTWARE -> Icons.Outlined.Code
    MetadataCategory.OTHER -> Icons.Outlined.Info
}

@Composable
fun riskColor(level: RiskLevel): Color {
    val p = VaultTheme.palette
    return when (level) {
        RiskLevel.CLEAN -> p.accent
        RiskLevel.LOW -> p.sky
        RiskLevel.MODERATE -> p.amber
        RiskLevel.HIGH -> Color(0xFFFF7849)
        RiskLevel.CRITICAL -> p.rose
    }
}

@Composable
fun RiskScoreGauge(
    score: Int,
    level: RiskLevel,
    modifier: Modifier = Modifier,
    size: Dp = 84.dp
) {
    val p = VaultTheme.palette
    val animatedProgress by animateFloatAsState(
        targetValue = (score.coerceIn(0, 100) / 100f),
        animationSpec = tween(durationMillis = 650),
        label = "riskSweep"
    )
    val accent = riskColor(level)
    val trackColor = p.borderStrong

    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = Stroke(width = 7.5.dp.toPx(), cap = StrokeCap.Round)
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
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFeatureSettings = "tnum"
                ),
                fontWeight = FontWeight.ExtraBold,
                color = accent
            )
            Text(
                text = "RISK",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
                color = p.textSecondary
            )
        }
    }
}

@Composable
fun StatusBadge(status: ItemResultStatus, modifier: Modifier = Modifier) {
    val p = VaultTheme.palette
    val (label, bg, fg, icon) = when (status) {
        ItemResultStatus.SUCCESS -> Quad(
            "Clean",
            p.accent.copy(alpha = 0.14f),
            p.accent,
            Icons.Outlined.CheckCircle
        )
        ItemResultStatus.PARTIAL -> Quad(
            "Partial",
            p.amber.copy(alpha = 0.14f),
            p.amber,
            Icons.Outlined.WarningAmber
        )
        ItemResultStatus.SKIPPED -> Quad(
            "Skipped",
            p.sky.copy(alpha = 0.14f),
            p.sky,
            Icons.Outlined.Info
        )
        ItemResultStatus.FAILED -> Quad(
            "Failed",
            p.rose.copy(alpha = 0.14f),
            p.rose,
            Icons.Outlined.ErrorOutline
        )
    }

    Surface(
        modifier = modifier,
        color = bg,
        shape = RoundedCornerShape(999.dp),
        border = BorderStroke(0.75.dp, fg.copy(alpha = 0.30f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(12.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp
                ),
                color = fg,
                fontWeight = FontWeight.Bold
            )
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
    val p = VaultTheme.palette
    val accentColor = when (category) {
        MetadataCategory.LOCATION -> p.rose
        MetadataCategory.DEVICE -> Color(0xFFFF7849)
        MetadataCategory.SOFTWARE -> p.violet
        MetadataCategory.DATE_TIME -> p.amber
        MetadataCategory.CAMERA -> p.sky
        MetadataCategory.OTHER -> p.accent
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                VaultAccentIconBox(
                    icon = categoryIcon(category),
                    accent = accentColor,
                    size = 38.dp,
                    iconSize = 19.dp,
                    cornerRadius = 11.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = category.title,
                        style = MaterialTheme.typography.titleSmall,
                        color = p.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${fields.size} detected tag(s)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.textSecondary
                    )
                }
                if (category == MetadataCategory.LOCATION) {
                    Surface(
                        color = p.rose.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(999.dp),
                        border = BorderStroke(1.dp, p.rose.copy(alpha = 0.28f))
                    ) {
                        Text(
                            "CRITICAL",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                            color = p.rose,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

            fields.forEachIndexed { idx, field ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(0.42f)) {
                        Text(
                            text = field.tag,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = p.textSecondary
                        )
                        Text(
                            text = field.source,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = FontFamily.Monospace,
                                fontSize = 9.5.sp
                            ),
                            color = p.textMuted
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = field.value,
                        modifier = Modifier.weight(0.58f),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFamily = if (category == MetadataCategory.LOCATION) FontFamily.Monospace else FontFamily.SansSerif
                        ),
                        fontWeight = if (field.isSensitive) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (category == MetadataCategory.LOCATION) p.rose else p.textPrimary,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (idx < fields.lastIndex) {
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                }
            }
        }
    }
}

// =========================================================================
// CLEANING OPTIONS BOTTOM SHEET
// =========================================================================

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
    val p = VaultTheme.palette
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var confirmReplace by remember { mutableStateOf(false) }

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
                .verticalScroll(rememberScrollState())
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
                Column {
                    Text(
                        "Sanitize Media",
                        style = MaterialTheme.typography.titleLarge,
                        color = p.textPrimary
                    )
                    Text(
                        "$selectedCount file(s) · ${FormatUtils.formatFileSize(selectedTotalBytes)}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = FontFamily.Monospace,
                            fontFeatureSettings = "tnum"
                        ),
                        color = p.textSecondary
                    )
                }
            }

            // 1-Tap Cleaning Presets
            VaultSectionEyebrow("Quick Presets")
            VaultSegmentedControl(
                options = listOf(
                    CleaningPreset.SOCIAL_SHARE,
                    CleaningPreset.MAX_ANONYMITY,
                    CleaningPreset.PHOTOGRAPHER
                ),
                selected = options.preset,
                labelProvider = {
                    when (it) {
                        CleaningPreset.SOCIAL_SHARE -> "Social"
                        CleaningPreset.MAX_ANONYMITY -> "Max Anon"
                        CleaningPreset.PHOTOGRAPHER -> "Photo"
                        CleaningPreset.CUSTOM -> "Custom"
                    }
                },
                onSelect = { preset -> onUpdateOptions { it.applyPreset(preset) } },
                containerColor = p.bgSurface,
                outerCorner = 16.dp,
                innerCorner = 12.dp,
                bordered = true
            )
            Text(
                options.preset.description,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                color = p.textSecondary
            )

            // Deep Anti-Tracking Engine
            VaultSectionEyebrow("Deep Anti-Tracking Engine")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.bgSurface,
                border = BorderStroke(1.dp, p.borderHairline)
            ) {
                Column {
                    SheetToggleRow(
                        title = "Verify-Only (Check Certificate)",
                        subtitle = "Audits files without modifying or copying them. Zero changes.",
                        checked = options.verifyOnlyMode,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(verifyOnlyMode = v) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Deep Forensic Scrub",
                        subtitle = "Wipes C2PA/JUMBF, AI prompts, FBMD social IDs, GeoTIFF & unknown chunks.",
                        checked = options.deepScrubMode,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(deepScrubMode = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Strip Motion Photo Trailers",
                        subtitle = "Removes hidden video/data appended after JPEG EOI, PNG IEND & GIF end.",
                        checked = options.stripMotionPhotoTrailer,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(stripMotionPhotoTrailer = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Split & Save Motion Photo Video",
                        subtitle = "Extracts & cleans hidden MP4 trailers separately in Safe Copy mode.",
                        checked = options.splitMotionPhotoVideo,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(splitMotionPhotoVideo = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Strip Video Cover Art",
                        subtitle = "Drops embedded attached_pic thumbnails inside MP4/MKV/MOV videos.",
                        checked = options.stripVideoCoverArt,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(stripVideoCoverArt = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Keep Photo Orientation",
                        subtitle = "Retains only the single rotation tag for sideways camera photos.",
                        checked = options.keepOrientation,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(keepOrientation = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Bake JPEG Orientation (Q98)",
                        subtitle = "Rotates pixels so even the 26-byte orientation tag is removed.",
                        checked = options.bakeJpegOrientation,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(bakeJpegOrientation = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Preserve Color Profile (ICC)",
                        subtitle = "Disable for strict anonymity; enable for exact wide-gamut colors.",
                        checked = options.preserveColorProfile,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(preserveColorProfile = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Keep Artist & Copyright",
                        subtitle = "Photographer mode: preserves Artist/Copyright on JPEG while wiping GPS.",
                        checked = options.keepArtistAndCopyright,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(keepArtistAndCopyright = v, preset = CleaningPreset.CUSTOM) } }
                    )
                    HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                    SheetToggleRow(
                        title = "Compute SHA-256 Hashes",
                        subtitle = "Records before/after SHA-256 digests in reports for integrity proof.",
                        checked = options.includeIntegrityHashes,
                        onCheckedChange = { v -> onUpdateOptions { it.copy(includeIntegrityHashes = v) } }
                    )
                }
            }

            // Granular Field Controls (expandable)
            var showGranular by remember { mutableStateOf(false) }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { showGranular = !showGranular },
                shape = RoundedCornerShape(16.dp),
                color = p.bgSurface2,
                border = BorderStroke(1.dp, p.borderHairline)
            ) {
                Text(
                    text = if (showGranular) "Hide Granular Field Toggles ▲" else "Granular Field Toggles & Spoofing ▼",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 12.5.sp),
                    color = p.accent
                )
            }
            if (showGranular) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = p.bgSurface,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Column {
                        SheetToggleRow("Remove EXIF", "Camera, lens, exposure & shooting metadata.", options.removeExif) { v ->
                            onUpdateOptions { it.copy(removeExif = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        SheetToggleRow("Remove GPS", "Coordinates, altitude, direction & location atoms.", options.removeGps) { v ->
                            onUpdateOptions { it.copy(removeGps = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        SheetToggleRow("Remove XMP", "Adobe edit history & ExtendedXMP packets.", options.removeXmp) { v ->
                            onUpdateOptions { it.copy(removeXmp = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        SheetToggleRow("Remove IPTC & Social IDs", "Photoshop IRB, captions & FBMD tracking tags.", options.removeIptc) { v ->
                            onUpdateOptions { it.copy(removeIptc = v, stripSocialTrackingTags = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        SheetToggleRow("Remove C2PA / AI Provenance", "APP11 JUMBF, caBX & AI workflow prompts.", options.stripAiAndC2paMetadata) { v ->
                            onUpdateOptions { it.copy(stripAiAndC2paMetadata = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        SheetToggleRow("Remove Thumbnails", "Embedded EXIF/JFXX preview images.", options.removeThumbnail) { v ->
                            onUpdateOptions { it.copy(removeThumbnail = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        SheetToggleRow("Remove Container Tags", "UDTA, ISOBMFF & chapter tags.", options.removeContainerTags) { v ->
                            onUpdateOptions { it.copy(removeContainerTags = v, preset = CleaningPreset.CUSTOM) }
                        }
                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Metadata Spoof Mode (JPEG)", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                            VaultSegmentedControl(
                                options = SpoofMode.entries,
                                selected = options.spoofMode,
                                labelProvider = {
                                    when (it) {
                                        SpoofMode.NONE -> "Off"
                                        SpoofMode.NEUTRAL_DUMMY -> "Dummy"
                                        SpoofMode.ROUNDED_MONTH -> "Month"
                                    }
                                },
                                onSelect = { m -> onUpdateOptions { it.copy(spoofMode = m, preset = CleaningPreset.CUSTOM) } },
                                containerColor = p.bgSurface2,
                                outerCorner = 14.dp,
                                innerCorner = 10.dp,
                                bordered = false
                            )
                            Text(options.spoofMode.description, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
                        }
                    }
                }
            }

            // Output mode selector
            VaultSectionEyebrow("Output Mode")
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = p.bgSurface,
                border = BorderStroke(1.dp, p.borderHairline)
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onUpdateOptions { it.copy(mode = CleaningMode.SAFE_COPY) } }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = options.mode == CleaningMode.SAFE_COPY,
                            onClick = { onUpdateOptions { it.copy(mode = CleaningMode.SAFE_COPY) } },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = p.accent,
                                unselectedColor = p.textSecondary
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Safe Mode (Recommended)",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.textPrimary
                            )
                            Text(
                                "Originals untouched. Cleaned copies saved to your chosen folder.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textSecondary
                            )
                        }
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        thickness = 1.dp,
                        color = p.borderHairline
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onUpdateOptions { it.copy(mode = CleaningMode.REPLACE_ORIGINAL) } }
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = options.mode == CleaningMode.REPLACE_ORIGINAL,
                            onClick = { onUpdateOptions { it.copy(mode = CleaningMode.REPLACE_ORIGINAL) } },
                            colors = RadioButtonDefaults.colors(
                                selectedColor = p.rose,
                                unselectedColor = p.textSecondary
                            )
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Replace Original Mode",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.textPrimary
                            )
                            Text(
                                "Creates a safety backup first; verifies output before replacing.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textSecondary
                            )
                        }
                    }
                }
            }

            if (options.mode == CleaningMode.SAFE_COPY) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = p.bgSurface,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Column {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Destination Folder", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                                Text(
                                    options.destinationLabel,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (options.destinationTreeUri == null) p.rose else p.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable(onClick = onPickDestination),
                                shape = CircleShape,
                                color = p.accentSoft,
                                border = BorderStroke(1.dp, p.accentBorder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(Icons.Outlined.FolderOpen, contentDescription = null, tint = p.accent, modifier = Modifier.size(15.dp))
                                    Text("Choose", style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp), color = p.accent)
                                }
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                        SheetToggleRow(
                            title = "Anonymous Filenames",
                            subtitle = "Renames copies to clean_0001.jpg to hide dates & camera IDs.",
                            checked = options.anonymizeFilenames,
                            onCheckedChange = { v -> onUpdateOptions { it.copy(anonymizeFilenames = v) } }
                        )

                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (!options.anonymizeFilenames) {
                                Text("Filename suffix (optional)", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                                OutlinedTextField(
                                    value = options.filenameSuffix,
                                    onValueChange = { v -> onUpdateOptions { it.copy(filenameSuffix = FormatUtils.sanitizeSuffix(v)) } },
                                    supportingText = {
                                        Text(
                                            "Preview: ${FormatUtils.buildCleanedFileName("IMG_20261223.jpg", options.filenameSuffix)}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                            color = p.textSecondary
                                        )
                                    },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedContainerColor = p.bgSurface2,
                                        unfocusedContainerColor = p.bgSurface2,
                                        focusedBorderColor = p.accent,
                                        unfocusedBorderColor = p.borderHairline,
                                        focusedTextColor = p.textPrimary,
                                        unfocusedTextColor = p.textPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                Text("Anonymize Naming Style", style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
                                VaultSegmentedControl(
                                    options = AnonymizeStyle.entries,
                                    selected = options.anonymizeStyle,
                                    labelProvider = {
                                        if (it == AnonymizeStyle.RANDOM_HEX) "Random Hex" else "Sequential"
                                    },
                                    onSelect = { st -> onUpdateOptions { it.copy(anonymizeStyle = st, preset = CleaningPreset.CUSTOM) } },
                                    containerColor = p.bgSurface2,
                                    outerCorner = 14.dp,
                                    innerCorner = 10.dp,
                                    bordered = false
                                )
                                if (options.anonymizeStyle == AnonymizeStyle.SEQUENTIAL) {
                                    OutlinedTextField(
                                        value = options.anonymizePrefix,
                                        onValueChange = { v -> onUpdateOptions { it.copy(anonymizePrefix = FormatUtils.sanitizeSuffix(v)) } },
                                        supportingText = {
                                            Text(
                                                "Preview: ${FormatUtils.buildAnonymousFileName(0, selectedCount.coerceAtLeast(1), "IMG_20261223.jpg", options.anonymizePrefix)}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                                color = p.textSecondary
                                            )
                                        },
                                        singleLine = true,
                                        shape = RoundedCornerShape(14.dp),
                                        textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = FontFamily.Monospace),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = p.bgSurface2,
                                            unfocusedContainerColor = p.bgSurface2,
                                            focusedBorderColor = p.accent,
                                            unfocusedBorderColor = p.borderHairline,
                                            focusedTextColor = p.textPrimary,
                                            unfocusedTextColor = p.textPrimary
                                        ),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                } else {
                                    Text(
                                        "Preview: a9f31c8e42b0.jpg (hides batch order & count)",
                                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = FontFamily.Monospace),
                                        color = p.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = p.rose.copy(alpha = 0.10f),
                    border = BorderStroke(1.dp, p.rose.copy(alpha = 0.30f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = p.rose, modifier = Modifier.size(18.dp))
                            Text(
                                "Explicit Confirmation Required",
                                style = MaterialTheme.typography.titleSmall,
                                color = p.rose
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { confirmReplace = !confirmReplace }
                        ) {
                            Checkbox(
                                checked = confirmReplace,
                                onCheckedChange = { confirmReplace = it },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = p.rose,
                                    uncheckedColor = p.textSecondary
                                )
                            )
                            Text(
                                "I confirm original files will be replaced after backup and verification.",
                                style = MaterialTheme.typography.bodySmall,
                                color = p.textPrimary
                            )
                        }
                    }
                }
            }

            val canStart = options.verifyOnlyMode || when (options.mode) {
                CleaningMode.SAFE_COPY -> !options.destinationTreeUri.isNullOrBlank()
                CleaningMode.REPLACE_ORIGINAL -> confirmReplace
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onDismiss),
                    shape = CircleShape,
                    color = p.bgSurface2,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("Cancel", style = MaterialTheme.typography.labelLarge, color = p.textPrimary)
                    }
                }
                Button(
                    onClick = onStartCleaning,
                    enabled = canStart,
                    modifier = Modifier
                        .weight(1.7f)
                        .height(46.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (options.mode == CleaningMode.REPLACE_ORIGINAL) p.rose else p.accent,
                        contentColor = if (options.mode == CleaningMode.REPLACE_ORIGINAL) Color.White else p.accentInk,
                        disabledContainerColor = p.bgSurface3,
                        disabledContentColor = p.textMuted
                    )
                ) {
                    Icon(Icons.Outlined.Shield, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (options.verifyOnlyMode) "Verify Only" else "Scrub Now",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }
}

@Composable
private fun SheetToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val p = VaultTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 13.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = p.textPrimary)
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        }
        Spacer(Modifier.width(12.dp))
        VaultSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
