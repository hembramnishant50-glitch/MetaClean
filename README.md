<div align="center">

<img src="docs/assets/banner.png" alt="MetaClean — Offline Forensic Privacy Vault for Android" width="100%" />

<br />

**Strip GPS coordinates, device fingerprints, C2PA credentials, AI prompts, social tracking tags, embedded cover art, PDF info dicts, and hidden Motion Photo trailers — 100% locally on your device, with zero `INTERNET` permission.**

<p>
  <a href="https://github.com/hembramnishant50-glitch/MetaClean/releases/latest">
    <img src="https://img.shields.io/badge/Releases-Latest%20APK-10E59B?style=for-the-badge&logo=android&logoColor=031C13" alt="Download Latest APK" />
  </a>
  <img src="https://img.shields.io/badge/Source-v3.0.0-0F1419?style=for-the-badge&logo=github&logoColor=10E59B" alt="MetaClean v3.0.0" />
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-141B22?style=for-the-badge&logo=android&logoColor=10E59B" alt="Android 8.0+ (API 26–36)" />
  <img src="https://img.shields.io/badge/Kotlin-2.1.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white" alt="Kotlin 2.1.21" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-38BDF8?style=for-the-badge&logo=jetpackcompose&logoColor=031C13" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/INTERNET%20Permission-NONE-10E59B?style=for-the-badge&logo=shield&logoColor=031C13" alt="No INTERNET Permission" />
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/License-MIT-334155?style=for-the-badge" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#-app-preview">App Preview</a> ·
  <a href="#-whats-new-in-v300">What's New</a> ·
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
  <img src="docs/assets/app-preview.png" alt="MetaClean Forensic Privacy Vault UI Preview" width="100%" />
</div>

> *Illustrative UI preview of MetaClean's Jetpack Compose screens. v3.0.0 introduces the refreshed Obsidian Dark (`#06090C` / `#10E59B`) and Crisp Alabaster Light (`#F4F7F6` / `#059669`) Forensic Privacy Vault design system across every screen and sheet.*

| Screen / Sheet | What It Does |
| :--- | :--- |
| **Home Vault** | Radial-glow hero card with pulsing `ZERO-NET` badge, live lifetime stats, interrupted-batch resume card, capability pills, 2×2 bento actions, and recent reports. |
| **Media Browser** | Fast SAF browser with grid/list views, inline search, **Scan Risks** badges (`GPS`, `C2PA`, `TRAILER`, `ID`), type/format filters (`All`, `Photos`, `Videos`, `Audio`, `PDF`), risk sorting, and bulk selection (*Select High-Risk Only*, *Invert*, *By Format/Folder*). |
| **Forensic Scan** | Pre-clean inspection with radial **Privacy Risk Score (`0–100`)**, **offline GPS precision radius warning** (`±0.1 m` to `±11 km+`), timezone leak warning, threat pills, and grouped metadata cards. |
| **One-Tap Clean & Share** | Lightweight modal sheet opened directly from Android `ACTION_SEND` / `ACTION_SEND_MULTIPLE` — scrubs into temp cache, opens the Share sheet immediately, and auto-cleans temp files. |
| **Sanitizing Progress** | Foreground WorkManager worker (`BatchCleanWorker`) with animated circular ring, live counters, cancel support, and resumable Room checkpointing. |
| **Verification Report** | Re-scans every output file to show honest `riskBefore → riskAfter`, removed vs remaining tags with *why kept* notes, optional SHA-256 hashes, and **TXT / JSON / CSV** export. |
| **Privacy & Self-Audit** | Live `PackageManager` permission readout proving `INTERNET` is absent, disk usage breakdown (cache, backups, DB, manifests), and **Wipe Temp Cache & Backups Now**. |
| **Recovery Backups** | Lists leftover Replace-mode `bak_*` files with one-tap export, delete, or clear all. |

---

## 🎨 App Icon

<div align="center">
  <img src="docs/assets/icon-showcase.png" alt="MetaClean Adaptive and Monochrome App Icon" width="100%" />
</div>

Minimal 108dp adaptive vector icon designed inside the 66dp safe zone, with a dedicated outline-only monochrome layer for Android 13+ Material You themed launchers.

- **Palette:** Sage Slate `#23332E` background + Soft Mint `#A6F2DA` glyph
- **Resources:** [`ic_launcher_background.xml`](app/src/main/res/drawable/ic_launcher_background.xml) · [`ic_launcher_foreground.xml`](app/src/main/res/drawable/ic_launcher_foreground.xml) · [`ic_launcher_monochrome.xml`](app/src/main/res/drawable/ic_launcher_monochrome.xml)

---

## 🚀 What's New in v3.0.0

- **Forensic Privacy Vault UI Redesign** — Full native Compose redesign across Obsidian Dark & Crisp Alabaster Light themes, custom shield+fingerprint `VaultBrandIcon`, radial-glow hero cards, animated `VaultSwitch` toggles, pill segmented controls, dashed empty-state folder sheet, and cold-start dark window background.
- **One-Tap "Clean & Share"** — Share images, videos, audio, or PDFs directly to MetaClean to scrub into temp cache (`cacheDir/quick_share/`) and immediately forward via the Android Share sheet without cluttering permanent storage.
- **Audio, PDF & AVIF Support (20 formats)** — Added offline cleaning for **AVIF**, **MP3, M4A, FLAC, OGG, WAV**, and **PDF** (`/Info` + XMP in-place byte-length-preserving scrubbing).
- **ISOBMFF HEIC / HEIF / AVIF Container Scrubber** — Walks `meta → iinf (infe) + iloc` to zero `Exif`, XMP `mime`, `c2pa`/`jumb`, `XMP_`, Adobe XMP `uuid`, and `udta` payloads in-place while preserving `mdat` and offsets, with safe `ExifInterface` fallback.
- **Presets & Granular Field Controls** — 1-tap **Social Share**, **Max Anonymity**, and **Photographer** presets plus individual toggles (`removeExif`, `removeGps`, `removeXmp`, `removeIptc`, `stripAiAndC2paMetadata`, `removeThumbnail`, `removeContainerTags`, `stripVideoCoverArt`, `keepArtistAndCopyright`, `splitMotionPhotoVideo`, `bakeJpegOrientation`).
- **Redacted History DB & Biometric Lock** — Sensitive values (GPS, serials, dates) are redacted as `[REDACTED]` in SQLite by default, plus optional `BiometricPrompt` (biometric or device PIN) lock for History & saved reports.
- **Pre-Clean Risk Badges & Offline GPS Precision** — Background **Scan Risks** badges in Media Browser, *Select High-Risk Only*, `Sort by Risk`, offline GPS exposure radius warnings (`±0.1 m` to `±11 km+`), and timezone offset leak alerts.
- **Verify-Only Certificate Mode & SHA-256 Hashes** — Audit files without modifying them and optionally record before/after SHA-256 digests in reports.
- **Motion Photo Split & Clean, Video Cover-Art Stripping & Spoofing** — Optionally extract & clean hidden MP4 trailers separately, drop `attached_pic` video thumbnail streams, apply optional JPEG spoofing (`Neutral Dummy` / `Rounded Month`), use **Random Hex filenames**, and export reports as **TXT / JSON / CSV**.
- **Resumable Batch Queue (Room v3)** — Checkpoints completed URIs to Room (`MIGRATION_2_3`) so an interrupted batch can resume cleanly from Home.
- **Live Self-Audit, Recovery Backups, Shortcuts & QS Tile** — Real `PackageManager` permission inspection, one-tap cache/backup wipe, Recovery Backups screen, long-press launcher shortcuts (`Clean Photos`, `Clean Videos`, `Bulk Vault`), and Quick Settings tile (`TileServiceCompat`).
- **R8 Release Optimization** — Enabled `isMinifyEnabled = true` and `isShrinkResources = true` (release APK shrunk to **30 MB**, **41% smaller** than the 51 MB debug APK).

### Bug Fixes Included
- Persisted `riskScoreBefore`, `riskScoreAfter`, and `trailingBytesStripped` in Room (`MIGRATION_1_2` + `MIGRATION_2_3`) so `ResultsScreen` and History reports keep accurate metrics.
- Replaced `lastIndexOf(0x3B)` in `DeepTrailerScanner.scanGif()` with a streaming GIF block parser (fixes false negatives when hidden trailers contain `0x3B` and removes the 20 MB cap).
- Tightened shared `skipGifXmpData()` to Adobe's XMP GIF magic trailer (`0x02 0x01 0x00`).
- Snapshotted destination folder filenames once per batch in `BatchProcessor` instead of running O(N) SAF cursor queries per file.
- Hardened Replace-mode free-space checks (`3.15×`), verified `restoreBackup()` return status honestly, made `BatchJobStore.saveJob()` atomic via `.tmp` rename, fixed `inspectVideoWithRetriever()` missing risk scoring, and fixed ViewModel settings overwrite + `WorkInfo` collector leak.
- Fixed `ResultsScreen` header to show `"Verification Complete"` instead of `"Zero-Trace Verified"` whenever partial/failed items exist, and prevented duplicate Compose `LazyColumn` keys with `itemsIndexed`.

---

## ✨ Key Features

### 🧹 Deep Anti-Tracking Engine
- **Images (Lossless byte/chunk/box-level):**
  - **JPEG / JPG** — Strips `APP1` (EXIF/XMP/ExtendedXMP), non-ICC `APP2`, `APP3–APP12` (incl. **C2PA/JUMBF `APP11`**), `APP13` (IPTC / Photoshop / **`FBMD`**), `APP15`, `JFXX`, `COM`, and **trailing Motion Photo / Live Photo payloads after `EOI (0xFF 0xD9)`**. Optional **Split & Clean** extracts and scrubs embedded MP4 trailers separately; optional `Q98` pixel rotation bake removes even the 26-byte orientation tag; Photographer mode preserves `Artist` & `Copyright`; optional spoofing inserts `Neutral Dummy` or `Rounded Month` tags.
  - **PNG** — Strips `eXIf`, `tEXt`, `iTXt`, `zTXt`, `tIME`, `dSIG`, **`caBX` (C2PA)**, **AI prompts (`parameters`, `workflow`, `prompt`)**, `orNT`, `zxIf`, `oFFs`, `sTER`, `pCAL`, `sCAL`, `sPLT` (optionally `iCCP`), and **trailing bytes after `IEND`**, preserving `IHDR`, `PLTE`, `IDAT`, `IEND`, and APNG.
  - **WebP** — Strict RIFF chunk allowlist (`VP8 `, `VP8L`, `VP8X`, `ALPH`, `ANIM`, `ANMF`, optional `ICCP`), clears `VP8X` flags, recalculates RIFF size, trims trailing bytes.
  - **GIF** — Removes Comment, Plain Text, XMP magic-trailer blocks, and non-looping App Extensions while preserving `NETSCAPE2.0` / `ANIMEXTS1.0` looping; trims trailing bytes after `0x3B`.
  - **TIFF** — Scrubs EXIF, GPS, XMP, IPTC, Photoshop, **GeoTIFF coordinates**, `DNGPrivateData`, `XP*` tags, serials, and detaches thumbnail `IFD1`. Safely skips BigTIFF.
  - **HEIC / HEIF / AVIF** — Pure-Kotlin ISOBMFF `meta → iinf/iloc` box scrubber zeroing `Exif`, XMP `mime`, `c2pa`/`jumb`, `XMP_`, Adobe XMP `uuid`, and `udta` in-place, with `ExifInterface` fallback.
- **Videos (FFmpegKit Stream-Copy):**
  - **MP4, MOV, MKV, AVI, WebM, 3GP, M4V** — Runs `-c copy -dn -map_metadata -1 -map_metadata:s -1 -map_metadata:g -1 -map_chapters -1 -fflags +bitexact` with `-empty_hdlr_name 1` and optional `-map -0:v:m:attached_pic?` to drop embedded cover-art thumbnails carrying EXIF/GPS.
- **Audio (FFmpegKit Stream-Copy):**
  - **MP3, M4A, FLAC, OGG, WAV** — Runs `-c:a copy -vn -sn -dn -map_metadata -1 -map_chapters -1 -fflags +bitexact` (plus `-id3v2_version 0 -write_id3v1 0` for MP3 and `+faststart` for M4A) to strip ID3/Vorbis tags, GPS, encoder info, and album art.
- **Documents (Pure-Kotlin Offline Scrubber):**
  - **PDF** — Overwrites `/Info` dictionary string/hex values (`/Author`, `/Creator`, `/Producer`, `/Title`, `/Subject`, `/Keywords`, `/CreationDate`, `/ModDate`, `/Trapped`) and `<x:xmpmeta>` packets **in-place with exact byte lengths** so PDF `xref` tables stay intact.

### 🔎 Security, Privacy & Reliability
- **Zero `INTERNET` Permission** — Verified on the merged release APK via `aapt2 dump permissions`.
- **No Cloud Backup** — `android:allowBackup="false"`, `fullBackupContent="false"`, and strict `data_extraction_rules.xml`.
- **Two Output Modes** — Safe Copy (default, originals untouched) or Replace Original (requires explicit confirmation, writes verified backup first, rolls back automatically on failure).
- **Redacted History + Biometric Lock** — Sensitive values stored as `[REDACTED]` by default; optional `BiometricPrompt` gate on History & saved reports.
- **Resumable Batch Queue** — Room v3 checkpoints completed URIs so interrupted jobs resume cleanly.
- **Exportable Audit Reports** — Export batch reports as `.txt`, `.json`, or `.csv` with optional SHA-256 digests.

---

## 📂 Supported Formats (20)

| Media Type | Formats | Cleaning Method |
| :--- | :--- | :--- |
| **Images** | `JPG` / `JPEG`, `PNG`, `WebP`, `GIF`, `TIFF` | Lossless byte / chunk / IFD stripping + hidden trailer trim |
| **Images** | `HEIC` / `HEIF`, `AVIF` | In-place ISOBMFF `meta`/`iinf`/`iloc` scrubber + `ExifInterface` fallback |
| **Videos** | `MP4`, `MOV`, `MKV`, `AVI`, `WebM`, `3GP`, `M4V` | FFmpegKit lossless stream-copy remux (`-c copy -dn -empty_hdlr_name 1`) |
| **Audio** | `MP3`, `M4A`, `FLAC`, `OGG`, `WAV` | FFmpegKit lossless audio stream-copy (`-c:a copy -vn`) |
| **Documents** | `PDF` | In-place length-preserving `/Info` & XMP scrubber |

---

## 🚀 Installation & Build

### Option 1: Download Prebuilt APK
Check [GitHub Releases](https://github.com/hembramnishant50-glitch/MetaClean/releases/latest) for prebuilt APKs.

> **Note:** Bundled FFmpeg native binaries target `arm64-v8a` and `armeabi-v7a` physical Android devices.

### Option 2: Build from Source

**Prerequisites:** JDK 21 (or JDK 17+) · Android SDK Platform 36 & Build-Tools 35/36

```bash
git clone https://github.com/hembramnishant50-glitch/MetaClean.git
cd MetaClean

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME="$HOME/Android/Sdk"

# Run debug tests, lint, and build debug APK
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon

# Build R8-minified, resource-shrunk release APK (run separately to avoid Room KSP schema write race)
./gradlew assembleRelease --no-daemon
```

Output APKs:

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release-unsigned.apk
```

---

## ✅ Verification

| Check | Result |
| :--- | :--- |
| **Unit Tests (`MetaCleanEngineTest`)** | **28 / 28 passing** (`0` failures, `0` errors, `0` skipped) — covers magic-byte detection across all 20 formats, JPEG/PNG/WebP/GIF/TIFF stripping, C2PA/FBMD/AI prompt/EOF trailers (incl. GIF trailers containing `0x3B`), ICC profile behavior, Motion Photo extractor ignoring embedded thumbnail EOIs, PDF `/Info` + XMP length-preserving scrubbing, ISOBMFF HEIC/AVIF `iinf`/`iloc` Exif zeroing, Audio/Video `attached_pic` FFmpeg args, Random Hex names, GPS precision estimation, SHA-256 hashing, Room risk/trailer persistence & redaction, and TXT/JSON/CSV report export. |
| **Android Lint (`lintDebug`)** | **0 errors, 24 warnings** (remaining warnings are dependency version updates and `mipmap-anydpi-v26`). |
| **Debug APK (`assembleDebug`)** | Built cleanly — **51 MB**. |
| **Release APK (`assembleRelease`)** | R8 minified + resource-shrunk + `lintVitalRelease` passed — **30 MB** (**41% smaller** than debug). |
| **Release Permission Audit (`aapt2`)** | Verified **no `INTERNET` permission** in the merged release APK (`POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `USE_BIOMETRIC`, `USE_FINGERPRINT`, plus WorkManager's `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`). |

---

## 🧱 Architecture

<details>
<summary><strong>Click to expand project structure</strong></summary>

```text
MetaClean/
├── docs/assets/                 # README banner, icon showcase, and UI preview
└── app/
    ├── schemas/                 # Exported Room schemas (1.json, 2.json, 3.json)
    └── src/main/
        ├── res/
        │   ├── drawable/        # Adaptive & monochrome launcher icon vectors
        │   ├── mipmap-anydpi-v26/
        │   ├── values/          # Strings, shortcuts labels, obsidian cold-start theme
        │   └── xml/             # data_extraction_rules, file_paths, shortcuts
        └── java/com/metaclean/app/
            ├── AppContainer.kt          # Manual DI container
            ├── MainActivity.kt          # FragmentActivity (BiometricPrompt, shortcuts, Share-to-Clean)
            ├── MetaCleanApp.kt          # WorkManager, Coil VideoFrameDecoder, temp cleanup
            ├── data/                    # Room v3 DB (batches, items, resumable batch_jobs) + DataStore
            ├── domain/                  # Models, presets, spoofing, 20 SupportedFormats
            ├── metadata/                # DeepTrailerScanner, PrivacyRiskAnalyzer, MetadataInspector,
            │                            # MetadataClassifier, ImageLosslessStripper, HeicMetadataCleaner,
            │                            # IsoBmffMetadataCleaner, VideoMetadataCleaner,
            │                            # AudioMetadataCleaner, PdfMetadataCleaner, MetadataCleanerEngine
            ├── navigation/              # Compose Navigation graph (9 routes), SAF & Biometric gates
            ├── processing/              # Atomic BatchJobStore, resumable BatchProcessor, ReportFormatter
            ├── services/                # MetaCleanTileService (Quick Settings tile)
            ├── storage/                 # SafRepository, BackupManager (listing/export/delete)
            ├── ui/                      # Obsidian/Alabaster VaultTheme, ViewModel, components,
            │                            # 9 screens + FolderManagerSheet + QuickShareSheet
            ├── utils/                   # FormatUtils (Hex, GPS precision, SHA-256), BiometricAuthHelper, SafeLog
            └── workers/                 # BatchCleanWorker (foreground WorkManager worker)
```

</details>

---

## ⚠️ Known Limitations

- **FFmpeg Native ABIs:** `io.github.maitrungduc1410:ffmpeg-kit-full:9.0.2` (LGPL v3.0) bundles `arm64-v8a` and `armeabi-v7a` binaries for physical Android devices (no `x86` / `x86_64` FFmpeg binaries).
- **JPEG Orientation Bake:** Optional orientation baking rotates pixels at JPEG **Q98** (not pure DCT-domain lossless `jpegtran`) and is clearly labeled `Q98` in the UI.
- **PDF Compressed Streams:** In-place PDF scrubbing blanks `/Info` and `<x:xmpmeta>` without decompressing `/ObjStm` streams; if compressed streams are present, MetaClean warns honestly.
- **ISOBMFF Indirect Items:** `IsoBmffMetadataCleaner` zeroes metadata item payloads stored with file-offset construction (`method = 0`); indirect layouts fall back to `ExifInterface` and report any remaining tags honestly as `PARTIAL`.
- **WorkManager Merged Permissions:** AndroidX WorkManager's AAR manifest merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED`. MetaClean never requests `INTERNET` and makes zero network calls.

---

## 📄 License

Released under the [MIT License](LICENSE). Bundled FFmpegKit library is licensed under **LGPL v3.0**.

<div align="center">
  <sub>Built for privacy-first media sharing — 100% offline.</sub>
</div>
