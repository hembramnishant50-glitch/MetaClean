# Keep Room entities, DAOs & Gson DTOs
-keep class com.metaclean.app.data.** { *; }
-keep class com.metaclean.app.domain.** { *; }
-keep class com.metaclean.app.processing.BatchJobPayload { *; }

# Keep WorkManager worker & Quick Settings TileService
-keep class com.metaclean.app.workers.** { *; }
-keep class com.metaclean.app.services.** { *; }

# Keep metadata-extractor classes (reflection-heavy directory registry)
-keep class com.drew.** { *; }
-dontwarn com.drew.**

# Keep FFmpegKit native JNI bridge
-keep class com.arthenica.ffmpegkit.** { *; }
-dontwarn com.arthenica.ffmpegkit.**

# Keep Gson generic type signatures
-keepattributes Signature
-keepattributes *Annotation*
-dontwarn com.google.errorprone.annotations.**
-dontwarn org.slf4j.**
