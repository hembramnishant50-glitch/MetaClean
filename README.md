<div align="center">

<img src="docs/assets/banner.png" alt="MetaClean — Offline Forensic Photo & Video Metadata Remover for Android" width="100%" />

<br />

**Strip GPS coordinates, device fingerprints, C2PA credentials, AI prompts, social tracking tags, and hidden Motion Photo trailers — 100% locally on your device, with zero network permissions and zero quality loss.**

<p>
  <a href="https://github.com/hembramnishant50-glitch/MetaClean/releases/latest">
    <img src="https://img.shields.io/badge/Download-APK%20v2.0.0-A6F2DA?style=for-the-badge&logo=android&logoColor=0B1419" alt="Download APK v2.0.0" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-23332E?style=for-the-badge&logo=android&logoColor=A6F2DA" alt="Android 8.0+ (API 26–36)" />
  <img src="https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-22D3EE?style=for-the-badge&logo=jetpackcompose&logoColor=0B1419" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/INTERNET%20Permission-NONE-00E5A3?style=for-the-badge&logo=shield&logoColor=0B1419" alt="No INTERNET Permission" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-334155?style=for-the-badge" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#-app-preview">App Preview</a> ·
  <a href="#-app-icon">App Icon</a> ·
  <a href="#-key-features">Features</a> ·
  <a href="#-supported-formats">Formats</a> ·
  <a href="#-installation--build">Install</a> ·
  <a href="#-verification">Verification</a> ·
  <a href="#-architecture">Architecture</a>
</p>

</div>

---

## 📱 App Preview

<div align="center">
  <img src="docs/assets/app-preview.png" alt="MetaClean Obsidian Vault UI Preview" width="100%" />
</div>

> *Illustrative UI mockups matching MetaClean's real Jetpack Compose screens (`HomeScreen`, `MetadataPreviewScreen`, `CleaningScreen`, `ResultsScreen`) and verified 96-file / 212-tag batch metrics.*

| Screen | What It Does |
| :--- | :--- |
| **1. Home Vault** | Live dashboard of sanitized files, trackers removed, zero-network badge, protection pills, and 2×2 quick actions (*Clean Photos*, *Clean Videos*, *Bulk Vault*, *Folder Tree*). |
| **2. Forensic Scan** | Pre-clean local inspection with a radial **Privacy Risk Score (`0–100`)**, threat pills, and grouped metadata fields marked for removal. |
| **3. Live Shield Progress** | Animated circular progress ring powered by a foreground WorkManager worker (`BatchCleanWorker`) with per-file status and cancel support. |
| **4. Verification Report** | Re-opens and re-scans every output file to report honest `riskBefore → riskAfter`, removed tag counts, share actions, and `.txt` report export. |

---

## 🎨 App Icon

<div align="center">
  <img src="docs/assets/icon-showcase.png" alt="MetaClean Adaptive and Monochrome App Icon" width="100%" />
</div>

Minimal 108dp adaptive vector icon designed inside the 66dp safe zone, with a dedicated outline-only monochrome layer for Android 13+ Material You themed launchers.

- **Palette:** Sage Slate `#23332E` background + Soft Mint `#A6F2DA` glyph
- **Resources:** [`ic_launcher_background.xml`](app/src/main/res/drawable/ic_launcher_background.xml) · [`ic_launcher_foreground.xml`](app/src/main/res/drawable/ic_launcher_foreground.xml) · [`ic_launcher_monochrome.xml`](app/src/main/res/drawable/ic_launcher_monochrome.xml)

---

## ❓ Why MetaClean?

Photos and videos captured or downloaded on modern devices quietly carry hidden identifying data. MetaClean strips all of it **offline** and **losslessly** — no uploads, no accounts, and no pixel recompression.

| Hidden Data Found in Media | How MetaClean Handles It |
| :--- | :--- |
| 📍 **GPS coordinates & altitude** (`EXIF`, `©xyz`, `GeoTIFF`) | Completely stripped from image headers and video container atoms |
| 📱 **Camera / phone serials & OS fingerprints** (`Make`, `Model`, `com.android.*`, `com.apple.quicktime.*`) | Scrubbed at byte, chunk, IFD, and FFmpeg stream-copy level |
| 🤖 **AI provenance & generation prompts** (`C2PA / JUMBF`, `caBX`, `parameters`, `workflow`, `prompt`) | Dropped without touching image pixels or animations |
| 🏷️ **Social tracker IDs** (`FBMD`, IPTC, Photoshop, comments) | Removed via strict allowlist/blocklist container rewriting |
| 🎬 **Hidden trailing payloads** (Motion Photos / Live Photos after `EOI` or `IEND`) | Detected by `DeepTrailerScanner` and trimmed cleanly |
| 📝 **Leaky filenames** (`IMG_2026...`, `DSC_...`, usernames) | Optional Anonymous Filename Scrubber (`clean_0001.jpg`, `clean_0002.mp4`) |

---

## ✨ Key Features

### 🧹 Deep Anti-Tracking Engine
- **Lossless Image Stripping** *(byte/chunk/IFD-level — zero pixel decode or recompression)*:
  - **JPEG / JPG** — Strips `APP1` (EXIF/XMP/ExtendedXMP), non-ICC `APP2` (MPF / HDR GainMap), `APP3–APP12` (incl. **C2PA/JUMBF `APP11`**), `APP13` (IPTC / Photoshop / **`FBMD` social trackers**), `APP15`, `JFXX` thumbnails, `COM` comments, and **trailing Motion Photo / Live Photo payloads after `EOI (0xFF 0xD9)`**. Optionally retains `ICC_PROFILE` and a minimal single-tag orientation header.
  - **PNG** — Strips `eXIf`, `tEXt`, `iTXt`, `zTXt`, `tIME`, `dSIG`, **`caBX` (C2PA)**, **AI prompt chunks (`parameters`, `workflow`, `prompt`)**, `orNT`, `zxIf`, `oFFs`, `sTER`, `pCAL`, `sCAL`, `sPLT` (optionally `iCCP`), and **trailing bytes after `IEND`**, preserving `IHDR`, `PLTE`, `IDAT`, `IEND`, and APNG animations byte-for-byte.
  - **WebP** — Strict RIFF chunk allowlist (`VP8 `, `VP8L`, `VP8X`, `ALPH`, `ANIM`, `ANMF`, optional `ICCP`). Drops `EXIF`, `XMP `, `C2PA`, and unknown proprietary chunks; clears `VP8X` flags; recalculates exact RIFF size; trims trailing bytes.
  - **GIF** — Removes Comment (`0x21 0xFE`), Plain Text (`0x21 0x01`), XMP magic-trailer blocks, and non-looping Application Extensions while keeping `NETSCAPE2.0` / `ANIMEXTS1.0` animation looping intact; trims trailing bytes after `0x3B`.
  - **TIFF** — Scrubs EXIF, GPS, XMP, IPTC, Photoshop, **GeoTIFF coordinate tags** (`0x830E`, `0x8482`, `0x85D8`, `0x87AF`, `0x87B0`, `0x87B1`), `DNGPrivateData`, `XP*` tags, camera serials, and detaches thumbnail `IFD1`. Safely skips BigTIFF or malformed layouts.
  - **HEIC / HEIF** — Clears supported tags via AndroidX `ExifInterface` without re-encoding; reports any remaining ISOBMFF container tags honestly as `PARTIAL`.
- **Lossless Video Remuxing (FFmpegKit Stream-Copy)**:
  - Supports **MP4, MOV, MKV, AVI, WebM, 3GP, M4V**.
  - Runs `-c copy -dn -map_metadata -1 -map_metadata:s -1 -map_metadata:g -1 -map_chapters -1 -fflags +bitexact` with `-empty_hdlr_name 1` (plus safe fallback) to preserve original video quality, resolution, frame rate, audio tracks, compatible subtitles, sync, and duration.
  - Drops opaque telemetry/GPS/gyro/timecode data streams (`-dn`) and explicitly wipes Apple `com.apple.quicktime.*`, Android `com.android.*`, `location`, `location-eng`, `aigc_info`, `creation_time`, `comment`, `artist`, `author`, `copyright`, and `title`.

### 🔎 Forensic Scanner & Risk Score (`0–100`)
- Flags `CRITICAL` / `HIGH` / `MODERATE` / `LOW` / `CLEAN` risk scores with threat pills (`GPS Location`, `Device Serial / ID`, `Hidden File Trailer`, `C2PA / AI Provenance`, `Social Tracker Tag`, `Timestamps`, `Author / Owner`).
- Scans MP4/MOV/M4V/3GP `moov` atoms for hidden `©xyz` GPS, `com.android.*`, `com.apple.quicktime.location`, `c2pa`, and Adobe `XMP` UUID boxes **without reading video frames (`mdat`)**.

### ⚡ Bulk Workflow & Safety
- **Android Storage Access Framework (SAF)** — Fast `DocumentsContract` cursor-based recursive multi-folder scanning with per-subfolder exclusion toggles and live preview counts.
- **High-Performance Browser** — Grid & list views, thumbnails (incl. video frames via Coil), search, sort (*Name / Size / Date / Type*), type & format filters, and bulk selection (*All*, *Photos*, *Videos*, *By Format*, *By Folder*, *Invert*, *Deselect*).
- **Share-to-Clean** — Share single or multiple photos/videos directly from Gallery or any app (`ACTION_SEND` / `ACTION_SEND_MULTIPLE`).
- **Two Safety Modes:**
  - **Safe Mode *(Default)*** — Originals stay untouched; cleaned copies are saved to your chosen folder with duplicate filename handling.
  - **Replace Original Mode *(Optional)*** — Requires explicit confirmation, writes a verified local backup first, checks post-write readability, and rolls back automatically on any failure.
- **Background Processing** — WorkManager foreground service (`BatchCleanWorker`) with live notifications, cancel support, and app-private JSON job manifests (bypasses WorkManager's 10 KB `Data` limit).
- **Honest Verification & History** — Re-opens and re-scans every output file, verifies dimensions/duration/audio tracks, persists batch history in Room, and exports full `.txt` reports.

### 🔒 Privacy & Design
- **Obsidian Vault Material 3 UI** — Obsidian dark theme (default), alabaster light theme, system theme option, radial Risk Score Gauge, animated Circular Shield Progress Ring, and minimal adaptive + monochrome app icon.
- **Zero Cloud Backup** — `android:allowBackup="false"` and strict `data_extraction_rules.xml` excluding all files, databases, and preferences.
- **Zero `INTERNET` Permission** — Enforced at the OS level in the merged APK manifest.

---

## 📂 Supported Formats

| Media Type | Formats | Cleaning Method |
| :--- | :--- | :--- |
| **Images** | `JPG` / `JPEG`, `PNG`, `WebP`, `GIF`, `TIFF` | Lossless byte / chunk / IFD stripping + hidden trailer trim |
| **Images** | `HEIC` / `HEIF` | `ExifInterface` tag clearing *(residual boxes reported honestly)* |
| **Videos** | `MP4`, `MOV`, `MKV`, `AVI`, `WebM`, `3GP`, `M4V` | FFmpegKit lossless stream-copy remuxing (`-c copy -dn -empty_hdlr_name 1`) |

---

## 🚀 Installation & Build

### Option 1: Download Prebuilt APK
Grab the latest APK directly from [GitHub Releases](https://github.com/hembramnishant50-glitch/MetaClean/releases/latest) (`MetaClean-v2.0.0-debug.apk`).

> **Note:** Bundled FFmpeg native binaries target `arm64-v8a` and `armeabi-v7a` physical Android devices.

### Option 2: Build from Source

**Prerequisites:** JDK 21 (or JDK 17+) · Android SDK Platform 36 & Build-Tools 35/36

```bash
git clone https://github.com/hembramnishant50-glitch/MetaClean.git
cd MetaClean

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME="$HOME/Android/Sdk"

./gradlew testDebugUnitTest lintDebug assembleDebug
```

Output APK:

```text
app/build/outputs/apk/debug/app-debug.apk
```

---

## ✅ Verification

| Check | Result |
| :--- | :--- |
| **Unit Tests (`MetaCleanEngineTest`)** | **18 / 18 passing** — magic-byte detection across all 13 formats, JPEG EXIF/XMP/IPTC/COM/C2PA/FBMD/trailer stripping, minimal orientation preservation, corrupted JPEG handling, PNG `caBX`/AI prompt/EOF trailer stripping, WebP allowlist + `VP8X` + RIFF size, GIF comment stripping & `NETSCAPE2.0` preservation, TIFF GeoTIFF scrubbing & BigTIFF refusal, FFmpeg `-empty_hdlr_name 1` & tracking key wiping, `VideoHandler`/`SoundHandler` classification, Risk Score calculation, anonymous filename scrubber, duplicate filename resolution, and report formatting. |
| **Host FFmpeg Remux Test** | Verified across `mp4`, `mov`, `mkv`, `avi`, `webm`, `3gp`, and `m4v` — zero re-encoding, streams & duration preserved, `location`, `com.apple.quicktime.location.ISO6709`, `com.android.model`, `com.android.version`, `aigc_info`, and `handler_name` completely cleared. |
| **Real-Device Batch Test** | Tested on **96 real media files (~740 MB)** in Replace Original Mode on an ARM64 Android device — **96 / 96 succeeded, 0 failed, 0 skipped, 212 tracking tags removed** in ~1 minute. |
| **APK Permission Audit** | Verified via `aapt2 dump permissions` that the merged APK declares **no `INTERNET` permission**. |

---

## 🧱 Architecture

<details>
<summary><strong>Click to expand project structure</strong></summary>

```text
MetaClean/
├── docs/assets/             # README banner, icon showcase, and UI preview mockups
└── app/src/main/
    ├── res/
    │   ├── drawable/        # Adaptive & monochrome launcher icon vectors
    │   └── mipmap-anydpi-v26/
    └── java/com/metaclean/app/
        ├── AppContainer.kt      # Manual DI container
        ├── MainActivity.kt      # Compose host + Share-to-Clean intent handling
        ├── MetaCleanApp.kt      # WorkManager & Coil VideoFrameDecoder config
        ├── data/                # Room DB (batches & items) + DataStore SettingsRepository
        ├── domain/              # Models, enums, SupportedFormat magic-byte detection
        ├── metadata/            # DeepTrailerScanner, PrivacyRiskAnalyzer, MetadataInspector,
        │                        # MetadataClassifier, ImageLosslessStripper, HeicMetadataCleaner,
        │                        # VideoMetadataCleaner, MetadataCleanerEngine
        ├── navigation/          # Compose Navigation graph & SAF launchers
        ├── processing/          # BatchJobStore, BatchProcessor, ReportFormatter
        ├── storage/             # SafRepository (DocumentsContract scanner), BackupManager
        ├── ui/                  # Obsidian Vault theme, ViewModel, components, 8 screens + sheet
        ├── utils/               # FormatUtils (incl. Anonymous Filename Scrubber), SafeLog
        └── workers/             # BatchCleanWorker (foreground WorkManager CoroutineWorker)
```

</details>

---

## ⚠️ Known Limitations

- **FFmpeg Native ABIs:** `io.github.maitrungduc1410:ffmpeg-kit-full:9.0.2` (LGPL v3.0) bundles `arm64-v8a` and `armeabi-v7a` binaries for physical Android phones. It does not include `x86` / `x86_64` FFmpeg binaries, so video remuxing requires an ARM Android device (on an `x86_64` emulator, MetaClean reports FFmpeg unavailable cleanly instead of crashing).
- **HEIC / HEIF Containers:** Full ISOBMFF box rewriting is not performed; supported tags are cleared via `ExifInterface` without re-encoding and any remaining tags are reported honestly as `PARTIAL`.
- **WorkManager Merged Permissions:** AndroidX WorkManager's AAR manifest merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED`. MetaClean never requests `INTERNET` and performs zero network calls.

---

## 📄 License

Released under the [MIT License](LICENSE). Bundled FFmpegKit library is licensed under **LGPL v3.0**.

<div align="center">
  <sub>Built for privacy-first media sharing — 100% offline.</sub>
</div>
