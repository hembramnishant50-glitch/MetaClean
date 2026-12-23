<div align="center">

# MetaClean

**Offline Forensic Photo & Video Metadata Remover for Android**

Strip GPS coordinates, device fingerprints, C2PA credentials, AI prompts, social tracking tags, and hidden Motion Photo trailers — **100% locally on your device, with zero network permissions and zero quality loss.**

![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B%20(API%2026–36)-00E5A3?style=flat-square&logo=android&logoColor=000)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-22D3EE?style=flat-square)
![Privacy](https://img.shields.io/badge/Network-Zero%20INTERNET%20Permission-008A63?style=flat-square)
![License](https://img.shields.io/badge/License-MIT-slate?style=flat-square)

</div>

---

## Why MetaClean?

Every photo and video you take or download quietly embeds hidden tracking data: exact GPS coordinates, camera/phone serial numbers, timestamps, OS version, AI provenance manifests (C2PA/JUMBF), Stable Diffusion / ComfyUI prompts, Facebook/Instagram `FBMD` tracker IDs, and even hidden video trailers appended after the end of a JPEG file.

**MetaClean** eradicates all of it without uploading a single byte and without re-encoding your media.

---

## Key Features

### Deep Anti-Tracking Engine
- **Lossless Image Stripping** (byte/chunk/IFD-level — zero pixel decode or recompression):
  - **JPEG / JPG** — Strips `APP1` (EXIF/XMP/ExtendedXMP), non-ICC `APP2` (MPF / HDR GainMap), `APP3–APP12` (incl. **C2PA/JUMBF `APP11`**), `APP13` (IPTC / Photoshop / **`FBMD` social trackers**), `APP15`, `JFXX` thumbnails, `COM` comments, and **Motion Photo / Live Photo trailing payloads after `EOI (0xFF 0xD9)`**. Optionally retains `ICC_PROFILE` and a minimal single-tag orientation header.
  - **PNG** — Strips `eXIf`, `tEXt`, `iTXt`, `zTXt`, `tIME`, `dSIG`, **`caBX` (C2PA)**, **AI generation prompt chunks (`parameters`, `workflow`, `prompt`)**, `orNT`, `zxIf`, `oFFs`, `sTER`, `pCAL`, `sCAL`, `sPLT` (optionally `iCCP`), and **trailing bytes after `IEND`**, preserving `IHDR`, `PLTE`, `IDAT`, `IEND`, and APNG animations byte-for-byte.
  - **WebP** — Strict RIFF chunk allowlist (`VP8 `, `VP8L`, `VP8X`, `ALPH`, `ANIM`, `ANMF`, optional `ICCP`). Drops `EXIF`, `XMP `, `C2PA`, and unknown proprietary chunks; clears `VP8X` flags; recalculates exact RIFF size; trims trailing bytes.
  - **GIF** — Removes Comment (`0x21 0xFE`), Plain Text (`0x21 0x01`), XMP magic-trailer blocks, and non-looping Application Extensions while keeping `NETSCAPE2.0` / `ANIMEXTS1.0` animation looping intact; trims trailing bytes after `0x3B`.
  - **TIFF** — Scrubs EXIF, GPS, XMP, IPTC, Photoshop, **GeoTIFF coordinate tags** (`0x830E`, `0x8482`, `0x85D8`, `0x87AF`, `0x87B0`, `0x87B1`), `DNGPrivateData`, `XP*` tags, camera serials, and detaches thumbnail `IFD1`. Safely skips BigTIFF or malformed layouts.
  - **HEIC / HEIF** — Clears supported tags via AndroidX `ExifInterface` without re-encoding; reports any remaining ISOBMFF container tags honestly as `PARTIAL`.
- **Lossless Video Remuxing (FFmpegKit Stream-Copy)**:
  - Supports **MP4, MOV, MKV, AVI, WebM, 3GP, M4V**.
  - Runs `-c copy -dn -map_metadata -1 -map_metadata:s -1 -map_metadata:g -1 -map_chapters -1 -fflags +bitexact` with `-empty_hdlr_name 1` (plus safe fallback) to preserve original video quality, resolution, frame rate, audio tracks, compatible subtitles, sync, and duration.
  - Drops opaque telemetry/GPS/gyro/timecode data streams (`-dn`) and explicitly wipes Apple `com.apple.quicktime.*`, Android `com.android.*`, `location`, `location-eng`, `aigc_info`, `creation_time`, `comment`, `artist`, `author`, `copyright`, and `title`.
- **Deep Container Scanner & Privacy Risk Score (`0–100`)**:
  - Pre-clean forensic scan flags `CRITICAL` / `HIGH` / `MODERATE` / `LOW` / `CLEAN` risk scores with threat pills (`GPS Location`, `Device Serial / ID`, `Hidden File Trailer`, `C2PA / AI Provenance`, `Social Tracker Tag`, `Timestamps`, `Author / Owner`).
  - Scans MP4/MOV/M4V/3GP `moov` atoms for hidden `©xyz` GPS, `com.android.*`, `com.apple.quicktime.location`, `c2pa`, and Adobe `XMP` UUID boxes without reading video frames (`mdat`).
- **Anonymous Filename Scrubber** *(optional)*:
  - Renames Safe Mode outputs to `clean_0001.jpg`, `clean_0002.mp4`, etc. to strip dates, camera prefixes (`IMG_`, `DSC_`, `PXL_`), and social usernames embedded in filenames.
- **Share-to-Clean**:
  - Share single or multiple photos/videos straight from Gallery or any app directly into MetaClean (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`).

### Bulk Selection & Safety
- **Android Storage Access Framework (SAF)** — Fast `DocumentsContract` cursor-based recursive multi-folder scanning with per-subfolder exclusion toggles and live preview counts.
- **High-Performance Browser** — Grid & list views, thumbnails (incl. video frames via Coil), search, sort (Name/Size/Date/Type), type & format filters, and bulk selection actions (*All*, *Photos*, *Videos*, *By Format*, *By Folder*, *Invert*, *Deselect*).
- **Two Safety Modes**:
  - **Safe Mode (Default)**: Originals stay untouched; cleaned copies are saved to your chosen folder with automatic duplicate filename handling.
  - **Replace Original Mode (Optional)**: Requires explicit confirmation, writes a verified local backup first, verifies post-write readability, and rolls back automatically on any failure.
- **Background Processing** — Uses WorkManager (`BatchCleanWorker`) with foreground notifications, cancellation support, and app-private JSON job manifests (bypasses WorkManager's 10 KB `Data` limit for huge batches).
- **Honest Verification & Reporting** — Re-opens and re-scans every output file, checks dimensions/duration/audio tracks, tracks `riskScoreBefore → riskScoreAfter` and `trailingBytesStripped`, persists history in Room, and exports full `.txt` reports.

### Privacy & UI
- **Obsidian Vault Material 3 UI** — Deep obsidian dark theme (default), crisp alabaster light theme, system theme option, radial Risk Score Gauge, animated Circular Shield Progress Ring, and custom adaptive + monochrome Android 13+ app icon.
- **Zero Cloud Backup** — `android:allowBackup="false"` and strict `data_extraction_rules.xml` excluding all files, databases, and preferences from cloud backup and device transfer.
- **Zero `INTERNET` Permission** — Enforced at the OS level in the merged APK manifest.

---

## Supported Formats

| Media Type | Formats | Method |
|---|---|---|
| **Images** | JPG/JPEG, PNG, WebP, GIF, TIFF | Lossless byte / chunk / IFD stripping + hidden trailer trim |
| **Images** | HEIC / HEIF | `ExifInterface` tag clearing (residual boxes reported honestly) |
| **Videos** | MP4, MOV, MKV, AVI, WebM, 3GP, M4V | FFmpegKit lossless stream-copy remuxing (`-c copy -dn -empty_hdlr_name 1`) |

---

## Project Structure

```text
app/src/main/java/com/metaclean/app/
├── AppContainer.kt          # Manual DI container
├── MainActivity.kt          # Compose host + Share-to-Clean intent handling
├── MetaCleanApp.kt          # WorkManager & Coil VideoFrameDecoder config
├── data/                    # Room DB (batches & items) + DataStore SettingsRepository
├── domain/                  # Models, enums, SupportedFormat magic-byte detection
├── metadata/                # DeepTrailerScanner, PrivacyRiskAnalyzer, MetadataInspector,
│                            # MetadataClassifier, ImageLosslessStripper, HeicMetadataCleaner,
│                            # VideoMetadataCleaner, MetadataCleanerEngine
├── navigation/              # Compose Navigation graph & SAF launchers
├── processing/              # BatchJobStore, BatchProcessor, ReportFormatter
├── storage/                 # SafRepository (DocumentsContract scanner), BackupManager
├── ui/                      # Obsidian Vault theme, ViewModel, RiskScoreGauge, 8 screens
├── utils/                   # FormatUtils (incl. Anonymous Filename Scrubber), SafeLog
└── workers/                 # BatchCleanWorker (foreground WorkManager CoroutineWorker)
```

---

## Building from Source

### Prerequisites
- JDK 21 (or JDK 17+)
- Android SDK Platform 36 & Build-Tools 35/36
- Android Studio (optional)

### Build & Test (Linux / Omarchy)

```bash
git clone https://github.com/hembramnishant50-glitch/MetaClean.git
cd MetaClean

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME="$HOME/Android/Sdk"

./gradlew testDebugUnitTest lintDebug assembleDebug
```

The generated debug APK will be at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## Verification

- **Unit Tests (`MetaCleanEngineTest`)**: 18/18 passing — covers magic-byte detection across all 13 formats, JPEG EXIF/XMP/IPTC/COM/C2PA/FBMD/Motion Photo trailer stripping, minimal orientation preservation, corrupted JPEG handling, PNG `caBX`/AI prompt/EOF trailer stripping, WebP allowlist + `VP8X` + RIFF size + trailer stripping, GIF comment stripping & `NETSCAPE2.0` preservation, TIFF GeoTIFF scrubbing & BigTIFF safety refusal, FFmpeg `-empty_hdlr_name 1` & mobile tracking key wiping, `VideoHandler`/`SoundHandler` artifact classification, Privacy Risk Score calculation, anonymous filename scrubber, duplicate filename resolution, and report formatting.
- **Host FFmpeg Verification**: Verified stream-copy remuxing across `mp4`, `mov`, `mkv`, `avi`, `webm`, `3gp`, and `m4v` — zero re-encoding, streams & duration preserved, `location`/`com.apple.quicktime.location.ISO6709`/`com.android.model`/`com.android.version`/`aigc_info`/`handler_name` completely cleared.
- **Real-Device Batch Test**: Tested on **96 real media files (~740 MB)** in Replace Original Mode on an ARM64 Android device — **96/96 succeeded, 0 failed, 0 skipped, 212 tracking tags removed** in ~1 minute.
- **APK Permission Audit**: Verified via `aapt2 dump permissions` that the merged APK declares **no `INTERNET` permission**.

---

## Known Limitations

- **FFmpeg Native ABIs**: `io.github.maitrungduc1410:ffmpeg-kit-full:9.0.2` (LGPL v3.0) bundles `arm64-v8a` and `armeabi-v7a` binaries for physical Android phones. It does not include `x86`/`x86_64` FFmpeg binaries, so video remuxing requires an ARM Android device (on an `x86_64` emulator, MetaClean reports FFmpeg unavailable cleanly instead of crashing).
- **HEIC / HEIF Containers**: Full ISOBMFF box rewriting is not performed; supported tags are cleared via `ExifInterface` without re-encoding and any remaining tags are reported honestly as `PARTIAL`.
- **WorkManager Merged Permissions**: AndroidX WorkManager's AAR manifest merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED`. MetaClean never requests `INTERNET` and performs zero network calls.

---

## License

MIT License — see [LICENSE](LICENSE). Bundled FFmpegKit library is licensed under LGPL v3.0.
