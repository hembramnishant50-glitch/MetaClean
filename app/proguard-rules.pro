# Keep Room entities & Gson DTOs
-keep class com.metaclean.app.data.** { *; }
-keep class com.metaclean.app.domain.** { *; }

# Keep metadata-extractor classes
-keep class com.drew.** { *; }
-dontwarn com.drew.**

# Keep FFmpegKit native bridge
-keep class com.arthenica.ffmpegkit.** { *; }
-dontwarn com.arthenica.ffmpegkit.**
