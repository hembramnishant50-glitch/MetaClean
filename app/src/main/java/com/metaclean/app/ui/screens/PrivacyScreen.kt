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
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CleaningServices
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metaclean.app.ui.StorageAuditStats
import com.metaclean.app.ui.components.VaultAccentIconBox
import com.metaclean.app.ui.components.VaultHeroCard
import com.metaclean.app.ui.components.VaultSectionEyebrow
import com.metaclean.app.ui.components.VaultTopBar
import com.metaclean.app.ui.theme.VaultTheme
import com.metaclean.app.utils.FormatUtils

@Composable
fun PrivacyScreen(
    audit: StorageAuditStats,
    onRefreshAudit: () -> Unit,
    onWipeCacheAndBackups: () -> Unit,
    onBack: () -> Unit
) {
    val p = VaultTheme.palette
    val hasInternet = audit.declaredPermissions.any { it.endsWith(".INTERNET") }

    LaunchedEffect(Unit) {
        onRefreshAudit()
    }

    Scaffold(
        containerColor = p.bgCanvas,
        topBar = {
            VaultTopBar(
                title = "Privacy & Offline Guarantee",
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
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                VaultHeroCard(
                    cornerRadius = 24.dp,
                    contentPadding = PaddingValues(20.dp)
                ) {
                    VaultAccentIconBox(
                        icon = Icons.Outlined.Lock,
                        accent = p.accent,
                        size = 48.dp,
                        iconSize = 24.dp,
                        cornerRadius = 16.dp
                    )
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Your media never leaves your phone.",
                        style = MaterialTheme.typography.headlineMedium,
                        color = p.textPrimary
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = buildAnnotatedString {
                            append("MetaClean is built offline-first from the ground up and does not declare the ")
                            withStyle(
                                SpanStyle(
                                    color = p.accent,
                                    fontFamily = FontFamily.Monospace,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 11.5.sp
                                )
                            ) {
                                append("INTERNET")
                            }
                            append(" permission — Android itself enforces zero network connections or uploads.")
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp
                        ),
                        color = p.textSecondary
                    )
                }
            }

            // Live Self-Audit Card (real PackageManager + disk usage)
            item {
                Spacer(Modifier.height(6.dp))
                VaultSectionEyebrow("Live Device Self-Audit")
                Spacer(Modifier.height(6.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = p.bgSurface,
                    border = BorderStroke(1.dp, p.borderHairline)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.VerifiedUser,
                                    contentDescription = null,
                                    tint = if (hasInternet) p.rose else p.accent,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    "INTERNET permission",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = p.textPrimary
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = if (hasInternet) p.rose.copy(alpha = 0.14f) else p.accentSoft,
                                border = BorderStroke(1.dp, if (hasInternet) p.rose.copy(alpha = 0.3f) else p.accentBorder)
                            ) {
                                Text(
                                    if (hasInternet) "PRESENT" else "NOT DECLARED",
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = if (hasInternet) p.rose else p.accent
                                )
                            }
                        }

                        HorizontalDivider(thickness = 1.dp, color = p.borderHairline)

                        AuditRow("Temp Cache", FormatUtils.formatFileSize(audit.cacheBytes))
                        AuditRow("Safety Backups", FormatUtils.formatFileSize(audit.backupBytes))
                        AuditRow("Local History DB", FormatUtils.formatFileSize(audit.dbBytes))
                        AuditRow("Batch Manifests", FormatUtils.formatFileSize(audit.jobManifestBytes))

                        if (audit.declaredPermissions.isNotEmpty()) {
                            HorizontalDivider(thickness = 1.dp, color = p.borderHairline)
                            Text(
                                "MERGED APK PERMISSIONS (${audit.declaredPermissions.size})",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 9.5.sp
                                ),
                                color = p.textSecondary
                            )
                            Text(
                                audit.declaredPermissions.joinToString("\n") { it.substringAfterLast('.') },
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 10.sp,
                                    lineHeight = 15.sp,
                                    letterSpacing = 0.sp
                                ),
                                color = p.textMuted
                            )
                        }

                        Spacer(Modifier.height(4.dp))
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onWipeCacheAndBackups),
                            shape = CircleShape,
                            color = p.bgSurface2,
                            border = BorderStroke(1.dp, p.borderHairline)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Outlined.CleaningServices, contentDescription = null, tint = p.accent, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Wipe Temp Cache & Backups Now",
                                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.5.sp),
                                    color = p.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(4.dp))
                PrivacyPillarCard(
                    icon = Icons.Outlined.Memory,
                    accent = p.emerald,
                    title = "100% On-Device Processing",
                    description = "Image, HEIC/AVIF, video, audio, and PDF metadata scrubbing run locally using your device CPU and private cache."
                )
            }
            item {
                PrivacyPillarCard(
                    icon = Icons.Outlined.VisibilityOff,
                    accent = p.sky,
                    title = "No Analytics, Ads, or Tracking",
                    description = "No third-party SDKs collect telemetry, filenames, GPS coordinates, device IDs, or usage metrics. Zero ads and no accounts required."
                )
            }
            item {
                PrivacyPillarCard(
                    icon = Icons.Outlined.Check,
                    accent = p.violet,
                    title = "Safe Mode, Redacted History & Verified Backups",
                    description = "By default, originals are never touched and sensitive values (GPS, serials, dates) are redacted from local History logs."
                )
            }
            item {
                PrivacyPillarCard(
                    icon = Icons.Outlined.Shield,
                    accent = p.amber,
                    title = "Honest Verification",
                    description = "After cleaning, every output file is re-opened and re-scanned. Any residual box is marked Partial with an explanation of why it remained."
                )
            }
        }
    }
}

@Composable
private fun AuditRow(label: String, value: String) {
    val p = VaultTheme.palette
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = p.textSecondary)
        Text(
            value,
            style = MaterialTheme.typography.labelSmall.copy(
                fontFamily = FontFamily.Monospace,
                fontSize = 11.sp,
                fontFeatureSettings = "tnum"
            ),
            color = p.textPrimary
        )
    }
}

@Composable
private fun PrivacyPillarCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    description: String
) {
    val p = VaultTheme.palette
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = p.bgSurface,
        border = BorderStroke(1.dp, p.borderHairline)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top
        ) {
            VaultAccentIconBox(
                icon = icon,
                accent = accent,
                size = 40.dp,
                iconSize = 20.dp,
                cornerRadius = 12.dp
            )
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontSize = 13.5.sp),
                    color = p.textPrimary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall.copy(lineHeight = 18.sp),
                    color = p.textSecondary
                )
            }
        }
    }
}
