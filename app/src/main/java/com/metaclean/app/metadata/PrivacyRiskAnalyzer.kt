package com.metaclean.app.metadata

import com.metaclean.app.domain.MetadataCategory
import com.metaclean.app.domain.MetadataField
import com.metaclean.app.domain.RiskLevel

data class PrivacyRiskResult(
    val score: Int,
    val level: RiskLevel,
    val threatTags: List<String>
)

/**
 * Computes a 0-100 privacy tracking risk score from detected metadata fields
 * and hidden container/trailer artifacts.
 */
object PrivacyRiskAnalyzer {

    fun analyze(
        fields: List<MetadataField>,
        hasHiddenTrailer: Boolean = false
    ): PrivacyRiskResult {
        val actionable = fields.filterNot { MetadataClassifier.isEncoderArtifactOnly(it) }
        if (actionable.isEmpty() && !hasHiddenTrailer) {
            return PrivacyRiskResult(score = 0, level = RiskLevel.CLEAN, threatTags = emptyList())
        }

        var score = 0
        val threats = LinkedHashSet<String>()

        var hasGps = false
        var hasDevice = false
        var hasSerial = false
        var hasTimestamp = false
        var hasCamera = false
        var hasAuthorOrOwner = false
        var hasC2paOrAi = false
        var hasSocialTag = false
        var hasThumbnail = false
        var hasXmpOrIptc = false

        for (field in actionable) {
            val combined = "${field.source} ${field.tag} ${field.value}".lowercase()
            if (field.category == MetadataCategory.LOCATION ||
                combined.contains("gps") || combined.contains("©xyz") ||
                combined.contains("latitude") || combined.contains("longitude") ||
                combined.contains("geokey")
            ) {
                hasGps = true
            }
            if (combined.contains("serial") || combined.contains("unique id") || combined.contains("image unique id")) {
                hasSerial = true
            }
            if (field.category == MetadataCategory.DEVICE ||
                combined.contains("android.model") || combined.contains("android.manufacturer") ||
                combined.contains("host computer")
            ) {
                hasDevice = true
            }
            if (field.category == MetadataCategory.DATE_TIME) {
                hasTimestamp = true
            }
            if (field.category == MetadataCategory.CAMERA) {
                hasCamera = true
            }
            if (combined.contains("artist") || combined.contains("author") ||
                combined.contains("owner") || combined.contains("copyright") ||
                combined.contains("creator") || combined.contains("xpauthor")
            ) {
                hasAuthorOrOwner = true
            }
            if (combined.contains("c2pa") || combined.contains("jumb") || combined.contains("cabx") ||
                combined.contains("aigc") || combined.contains("parameters") ||
                combined.contains("comfyui") || combined.contains("workflow") || combined.contains("prompt")
            ) {
                hasC2paOrAi = true
            }
            if (combined.contains("fbmd") || combined.contains("instagram") ||
                combined.contains("tiktok") || combined.contains("facebook") ||
                combined.contains("special instructions") || combined.contains("twitter")
            ) {
                hasSocialTag = true
            }
            if (combined.contains("thumbnail")) {
                hasThumbnail = true
            }
            if (combined.contains("xmp") || combined.contains("iptc") || combined.contains("photoshop")) {
                hasXmpOrIptc = true
            }
        }

        if (hasGps) {
            score += 45
            threats.add("GPS Location")
        }
        if (hasSerial) {
            score += 25
            threats.add("Device Serial / ID")
        }
        if (hasDevice) {
            score += 18
            threats.add("Device Fingerprint")
        }
        if (hasHiddenTrailer) {
            score += 22
            threats.add("Hidden File Trailer")
        }
        if (hasC2paOrAi) {
            score += 20
            threats.add("C2PA / AI Provenance")
        }
        if (hasSocialTag) {
            score += 16
            threats.add("Social Tracker Tag")
        }
        if (hasAuthorOrOwner) {
            score += 14
            threats.add("Author / Owner")
        }
        if (hasTimestamp) {
            score += 12
            threats.add("Timestamps")
        }
        if (hasThumbnail) {
            score += 10
            threats.add("Embedded Thumbnail")
        }
        if (hasCamera) {
            score += 8
            threats.add("Camera / Lens")
        }
        if (hasXmpOrIptc) {
            score += 8
            threats.add("XMP / IPTC")
        }

        // Small baseline for remaining miscellaneous tags
        if (score == 0 && actionable.isNotEmpty()) {
            score = (actionable.size * 4).coerceAtMost(20)
            threats.add("Embedded Tags")
        }

        val finalScore = score.coerceIn(0, 100)
        val level = when {
            finalScore == 0 -> RiskLevel.CLEAN
            finalScore < 20 -> RiskLevel.LOW
            finalScore < 45 -> RiskLevel.MODERATE
            finalScore < 70 -> RiskLevel.HIGH
            else -> RiskLevel.CRITICAL
        }

        return PrivacyRiskResult(
            score = finalScore,
            level = level,
            threatTags = threats.toList()
        )
    }
}
