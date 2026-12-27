<div align="center">

<img src="docs/assets/banner.png" alt="MetaClean — Offline Forensic Privacy Vault for Android" width="100%" />

<br />

### **Your media never leaves your phone.**
<sub>Strip GPS coordinates, device serials, C2PA credentials, AI prompts, social tracking IDs, cover art, PDF info dicts, and hidden Motion Photo trailers — <strong>100% offline</strong> with zero <code>INTERNET</code> permission.</sub>

<br />

<p>
  <a href="https://github.com/hembramnishant50-glitch/MetaClean/releases/latest">
    <img src="https://img.shields.io/badge/DOWNLOAD-v3.0.0%20APK-10E59B?style=for-the-badge&logo=android&logoColor=031C13" alt="Download MetaClean v3.0.0 APK" />
  </a>
  <a href="#-verification">
    <img src="https://img.shields.io/badge/INTERNET-NONE-059669?style=for-the-badge&logo=adguard&logoColor=white" alt="Zero INTERNET Permission" />
  </a>
  <a href="#-supported-formats">
    <img src="https://img.shields.io/badge/FORMATS-20%20SUPPORTED-0F1419?style=for-the-badge&logo=files&logoColor=10E59B" alt="20 Supported Formats" />
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/LICENSE-MIT-1B242E?style=for-the-badge&logo=opensourceinitiative&logoColor=10E59B" alt="MIT License" />
  </a>
</p>

<p>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026–36)-141B22?style=flat-square&logo=android&logoColor=10E59B" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.1.21-141B22?style=flat-square&logo=kotlin&logoColor=A78BFA" alt="Kotlin 2.1.21" />
  <img src="https://img.shields.io/badge/Compose-Material%203-141B22?style=flat-square&logo=jetpackcompose&logoColor=38BDF8" alt="Jetpack Compose Material 3" />
  <img src="https://img.shields.io/badge/FFmpegKit-Stream%20Copy-141B22?style=flat-square&logo=ffmpeg&logoColor=10E59B" alt="FFmpegKit Stream Copy" />
  <img src="https://img.shields.io/badge/Room-v3%20SQLite-141B22?style=flat-square&logo=sqlite&logoColor=38BDF8" alt="Room v3 SQLite" />
  <img src="https://img.shields.io/badge/Tests-28%2F28%20PASS-141B22?style=flat-square&logo=checkmarx&logoColor=10E59B" alt="28 of 28 unit tests passing" />
  <img src="https://img.shields.io/badge/Release%20APK-30%20MB%20(R8)-141B22?style=flat-square&logo=gradle&logoColor=FBBF24" alt="30 MB Release APK" />
</p>

<p>
  <a href="#-at-a-glance"><strong>◈ Overview</strong></a> &nbsp;·&nbsp;
  <a href="#-app-preview"><strong>◈ Preview</strong></a> &nbsp;·&nbsp;
  <a href="#-whats-new-in-v300"><strong>◈ v3.0.0</strong></a> &nbsp;·&nbsp;
  <a href="#-pipeline"><strong>◈ Pipeline</strong></a> &nbsp;·&nbsp;
  <a href="#-capabilities"><strong>◈ Features</strong></a> &nbsp;·&nbsp;
  <a href="#-supported-formats"><strong>◈ Formats</strong></a> &nbsp;·&nbsp;
  <a href="#-installation--build"><strong>◈ Build</strong></a> &nbsp;·&nbsp;
  <a href="#-verification"><strong>◈ Verification</strong></a>
</p>

</div>

---

## ◈ At a Glance

<table>
  <tr>
    <td align="center" width="25%">
      <img src="https://img.shields.io/badge/-%20-0F1419?style=for-the-badge&logo=shield&logoColor=10E59B" alt="Offline" /><br />
      <strong>100% Offline</strong><br />
      <sub>OS-enforced zero <code>INTERNET</code> permission &amp; no cloud backup</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://img.shields.io/badge/-%20-0F1419?style=for-the-badge&logo=ffmpeg&logoColor=38BDF8" alt="Lossless" /><br />
      <strong>20 Media Formats</strong><br />
      <sub>Images, HEIC/AVIF, videos, audio &amp; PDFs scrubbed locally</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://img.shields.io/badge/-%20-0F1419?style=for-the-badge&logo=fingerprint&logoColor=A78BFA" alt="Forensic" /><br />
      <strong>Honest Verification</strong><br />
      <sub>Re-scans every output file &amp; reports exact residual tags</sub>
    </td>
    <td align="center" width="25%">
      <img src="https://img.shields.io/badge/-%20-0F1419?style=for-the-badge&logo=rocket&logoColor=FBBF24" alt="Optimized" /><br />
      <strong>30 MB Release APK</strong><br />
      <sub>R8 minified &amp; resource-shrunk (41% smaller than debug)</sub>
    </td>
  </tr>
</table>

---

## ◈ App Preview

<div align="center">
  <img src="docs/assets/app-preview.png" alt="MetaClean Forensic Privacy Vault UI Preview" width="100%" />
</div>

<sub><em>Illustrative UI preview. v3.0.0 upgrades every screen and sheet to the native <strong>Obsidian Dark</strong> (<code>#06090C</code> / <code>#10E59B</code>) and <strong>Crisp Alabaster Light</strong> (<code>#F4F7F6</code> / <code>#059669</code>) Forensic Privacy Vault design system.</em></sub>

<table>
  <thead>
    <tr>
      <th align="left" width="24%">Screen / Sheet</th>
      <th align="left">Purpose</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>▸ Home Vault</strong></td>
      <td>Radial-glow hero card with pulsing <code>ZERO-NET</code> badge, lifetime counters, interrupted-batch resume card, capability pills, 2×2 bento actions &amp; recent reports.</td>
    </tr>
    <tr>
      <td><strong>▸ Media Browser</strong></td>
      <td>Fast SAF browser with grid/list toggle, inline search, <strong>Scan Risks</strong> badges (<code>GPS</code>, <code>C2PA</code>, <code>TRAILER</code>, <code>ID</code>), filters (<code>All</code>, <code>Photos</code>, <code>Videos</code>, <code>Audio</code>, <code>PDF</code>), risk sorting &amp; <em>Select High-Risk Only</em>.</td>
    </tr>
    <tr>
      <td><strong>▸ Forensic Scan</strong></td>
      <td>Pre-clean inspection featuring a radial <strong>Risk Score (0–100)</strong>, <strong>offline GPS precision radius warning</strong> (<code>±0.1 m</code> to <code>±11 km+</code>), timezone leak alerts &amp; grouped category cards.</td>
    </tr>
    <tr>
      <td><strong>▸ Clean &amp; Share Sheet</strong></td>
      <td>Lightweight modal launched directly from Android <code>ACTION_SEND</code> / <code>ACTION_SEND_MULTIPLE</code> — scrubs to temp cache, opens the Share sheet &amp; auto-cleans temp files.</td>
    </tr>
    <tr>
      <td><strong>▸ Sanitizing Progress</strong></td>
      <td>Foreground WorkManager worker (<code>BatchCleanWorker</code>) with animated progress ring, live counters, cancel support &amp; resumable Room checkpoints.</td>
    </tr>
    <tr>
      <td><strong>▸ Verification Report</strong></td>
      <td>Re-scans every output file to show honest <code>riskBefore → riskAfter</code>, removed vs remaining tags (with <em>why kept</em> notes), optional SHA-256 digests &amp; <strong>TXT / JSON / CSV</strong> export.</td>
    </tr>
    <tr>
      <td><strong>▸ Privacy &amp; Self-Audit</strong></td>
      <td>Live <code>PackageManager</code> permission readout confirming <code>INTERNET</code> is absent, disk usage breakdown (cache, backups, DB, manifests) &amp; one-tap cache/backup wipe.</td>
    </tr>
    <tr>
      <td><strong>▸ Recovery Backups</strong></td>
      <td>Lists leftover Replace-mode <code>bak_*</code> files with one-tap export, delete &amp; clear all.</td>
    </tr>
  </tbody>
</table>

---

## ◈ App Icon & Palette

<div align="center">
  <img src="docs/assets/icon-showcase.png" alt="MetaClean Adaptive and Monochrome App Icon" width="100%" />
</div>

<p align="center">
  <img src="https://img.shields.io/badge/Obsidian%20Canvas-%2306090C-06090C?style=flat-square" alt="Obsidian Canvas" />
  <img src="https://img.shields.io/badge/Vault%20Surface-%230F1419-0F1419?style=flat-square" alt="Vault Surface" />
  <img src="https://img.shields.io/badge/Cyber%20Emerald-%2310E59B-10E59B?style=flat-square&labelColor=0F1419" alt="Cyber Emerald" />
  <img src="https://img.shields.io/badge/Sage%20Slate-%2323332E-23332E?style=flat-square" alt="Sage Slate" />
  <img src="https://img.shields.io/badge/Soft%20Mint-%23A6F2DA-A6F2DA?style=flat-square&labelColor=23332E" alt="Soft Mint" />
  <img src="https://img.shields.io/badge/Alabaster%20Light-%23F4F7F6-F4F7F6?style=flat-square&labelColor=0D1412" alt="Alabaster Light" />
</p>

<p align="center">
  <sub>Minimal 108dp adaptive vector icon inside the 66dp safe zone + outline-only monochrome layer for Android 13+ themed launchers:
  <a href="app/src/main/res/drawable/ic_launcher_background.xml"><code>background</code></a> ·
  <a href="app/src/main/res/drawable/ic_launcher_foreground.xml"><code>foreground</code></a> ·
  <a href="app/src/main/res/drawable/ic_launcher_monochrome.xml"><code>monochrome</code></a></sub>
</p>

---

## ◈ Pipeline

```mermaid
flowchart LR
    A["▸ SAF Picker\nor Share Intent"] --> B["▸ Magic-Byte\nFormat Detect"]
    B --> C["▸ Forensic Scan\n+ Deep Trailer"]
    C --> D["▸ Format Engine\nLossless / In-Place"]
    D --> E["▸ Re-Scan Verify\n+ SHA-256 Diff"]
    E --> F{"Output Mode"}
    F -->|Default| G["✓ Safe Copy\n(Original Untouched)"]
    F -->|Share| H["✓ Quick Share\n(Temp Cache)"]
    F -->|Opt-In| I["✓ Replace Original\n(Backup + Rollback)"]
```

---

## ◈ What's New in v3.0.0

<table>
  <tr>
    <td width="50%" valign="top">
      <p><img src="https://img.shields.io/badge/UI%20REDESIGN-VAULT%20v3-10E59B?style=flat-square&logo=materialdesign&logoColor=031C13" alt="UI Redesign" /></p>
      <ul>
        <li>Full <strong>Forensic Privacy Vault</strong> Compose redesign (Dark &amp; Light themes)</li>
        <li>Custom Canvas shield+fingerprint brand glyph, radial-glow hero cards &amp; spring <code>VaultSwitch</code> toggles</li>
        <li>Pill segmented controls, dashed empty-state folder sheet &amp; dark cold-start window</li>
        <li>Long-press <strong>App Shortcuts</strong> (<em>Clean Photos</em>, <em>Clean Videos</em>, <em>Bulk Vault</em>) &amp; <strong>Quick Settings Tile</strong></li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><img src="https://img.shields.io/badge/NEW%20ENGINES-20%20FORMATS-38BDF8?style=flat-square&logo=ffmpeg&logoColor=031C13" alt="New Engines" /></p>
      <ul>
        <li><strong>Audio</strong> scrubber: <code>MP3</code>, <code>M4A</code>, <code>FLAC</code>, <code>OGG</code>, <code>WAV</code> (strips ID3, Vorbis &amp; album art)</li>
        <li><strong>PDF</strong> in-place scrubber: blanks <code>/Info</code> &amp; XMP preserving exact <code>xref</code> byte offsets</li>
        <li><strong>HEIC / HEIF / AVIF</strong> ISOBMFF <code>meta → iinf/iloc</code> container scrubber</li>
        <li>Video <code>attached_pic</code> cover-art stripping &amp; Motion Photo <strong>Split &amp; Clean</strong></li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <p><img src="https://img.shields.io/badge/PRIVACY-HARDENED-A78BFA?style=flat-square&logo=adguard&logoColor=031C13" alt="Privacy Hardened" /></p>
      <ul>
        <li><strong>Redacted History DB</strong> — stores <code>[REDACTED]</code> for GPS, serials &amp; dates by default</li>
        <li>Optional <strong>Biometric / Device PIN lock</strong> (<code>BiometricPrompt</code>) for History &amp; reports</li>
        <li><strong>Live Self-Audit</strong> (<code>PackageManager</code> permissions + disk breakdown + cache wipe)</li>
        <li><strong>Offline GPS precision radius</strong> (<code>±0.1 m</code> to <code>±11 km+</code>) &amp; timezone leak warnings</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><img src="https://img.shields.io/badge/WORKFLOW-%26%20R8-FBBF24?style=flat-square&logo=gradle&logoColor=031C13" alt="Workflow and R8" /></p>
      <ul>
        <li><strong>One-Tap Clean &amp; Share</strong> directly from <code>ACTION_SEND</code> / <code>ACTION_SEND_MULTIPLE</code></li>
        <li><strong>1-tap Presets</strong> (<em>Social Share</em>, <em>Max Anonymity</em>, <em>Photographer</em>) + granular field toggles</li>
        <li><strong>Verify-Only Certificate Mode</strong>, SHA-256 digests &amp; <strong>TXT / JSON / CSV</strong> export</li>
        <li><strong>Resumable Batch Queue</strong> (Room v3), Recovery Backups UI &amp; <strong>30 MB R8 Release APK</strong></li>
      </ul>
    </td>
  </tr>
</table>

<details>
<summary><strong>▸ Bug Fixes Shipped in v3.0.0</strong></summary>

<br />

- **Room Persistence (`MIGRATION_1_2` + `MIGRATION_2_3`):** Persisted `riskScoreBefore`, `riskScoreAfter`, `trailingBytesStripped`, `sha256Before`, `sha256After`, `remainingReason`, and `extractedVideoUri` so `ResultsScreen` and History reports never lose metrics.
- **Streaming GIF Trailer Scanner:** Replaced `lastIndexOf(0x3B)` with a streaming GIF block parser — fixes false negatives when appended trailers contain `0x3B` and removes the 20 MB cap.
- **GIF XMP Termination:** Tightened shared `skipGifXmpData()` to Adobe's XMP magic trailer (`0x02 0x01 0x00`).
- **O(1) SAF Destination Snapshot:** Snapshots destination folder names once per batch in `BatchProcessor` instead of querying SAF per file.
- **Replace-Mode & Job Hardening:** Free-space check raised to `3.15×` for backups, honest `restoreBackup()` error reporting, atomic `.tmp` rename in `BatchJobStore.saveJob()`, and `PrivacyRiskAnalyzer` wired into `inspectVideoWithRetriever()`.
- **UI & Lifecycle Fixes:** Eliminated ViewModel settings overwrite + `WorkInfo` collector leak, fixed `ResultsScreen` status headline when partial/failed items exist, switched `LazyColumn` keys to `itemsIndexed`, and resolved all code-level Android Lint issues (incl. `TileServiceCompat`).

</details>

---

## ◈ Capabilities

| Category | Highlights |
| :--- | :--- |
| **Image Scrubbing** | Lossless byte/chunk/IFD stripping for **JPEG, PNG, WebP, GIF, TIFF** + in-place ISOBMFF scrubbing for **HEIC / HEIF / AVIF**. Removes EXIF, GPS, MakerNotes, XMP/ExtendedXMP, IPTC, Photoshop IRB, `FBMD` social trackers, **C2PA / JUMBF (`APP11`, `caBX`)**, AI prompts (`parameters`, `workflow`, `prompt`), GeoTIFF coords, thumbnails, and trailing Motion/Live Photo payloads. |
| **Optional Image Controls** | Keep Orientation (26-byte header) or **Bake Orientation (`Q98`)** · Preserve/strip ICC · **Photographer mode** (keep `Artist` & `Copyright`) · **Spoof Mode** (`Neutral Dummy` / `Rounded Month`) · **Split & Clean** hidden Motion Photo MP4s. |
| **Video & Audio** | FFmpegKit lossless stream-copy remuxing (`-c copy -dn -map_metadata -1 -map_chapters -1 -fflags +bitexact`) with `-empty_hdlr_name 1`, wiping `com.apple.quicktime.*`, `com.android.*`, `aigc_info`, `location`, timestamps, and optional embedded cover-art thumbnails (`-map -0:v:m:attached_pic?`). |
| **PDF Documents** | Pure-Kotlin offline scrubber blanking `/Info` string/hex keys (`/Author`, `/Creator`, `/Producer`, `/Title`, `/Subject`, `/Keywords`, `/CreationDate`, `/ModDate`, `/Trapped`) and `<x:xmpmeta>` packets **preserving exact byte lengths**. |
| **Privacy & Anonymity** | Zero `INTERNET` permission · `allowBackup="false"` · Redacted History SQLite values · Optional Biometric/PIN History lock · Sequential (`clean_0001.jpg`) or **Random Hex** (`a9f31c8e42b0.jpg`) filenames · Verify-Only audit mode · SHA-256 digests. |
| **Bulk & Safety** | Multi-folder recursive SAF scanning with subfolder exclusions · Pre-clean Risk Badges · Background foreground WorkManager service · Resumable batch queue · Verified backups with automatic rollback · Exportable `.txt`, `.json`, and `.csv` reports. |

---

## ◈ Supported Formats

<table>
  <thead>
    <tr>
      <th align="left">Type</th>
      <th align="left">Formats</th>
      <th align="left">Engine</th>
      <th align="center">Mode</th>
    </tr>
  </thead>
  <tbody>
    <tr>
      <td><strong>Images</strong></td>
      <td><code>JPG</code> <code>JPEG</code> <code>PNG</code> <code>WebP</code> <code>GIF</code> <code>TIFF</code></td>
      <td>Lossless byte / chunk / IFD stripper + EOF trailer trim</td>
      <td align="center"><img src="https://img.shields.io/badge/LOSSLESS-10E59B?style=flat-square&labelColor=0F1419" alt="Lossless" /></td>
    </tr>
    <tr>
      <td><strong>Images</strong></td>
      <td><code>HEIC</code> <code>HEIF</code> <code>AVIF</code></td>
      <td>ISOBMFF <code>meta → iinf/iloc</code> scrubber + <code>ExifInterface</code> fallback</td>
      <td align="center"><img src="https://img.shields.io/badge/IN--PLACE-38BDF8?style=flat-square&labelColor=0F1419" alt="In-Place" /></td>
    </tr>
    <tr>
      <td><strong>Videos</strong></td>
      <td><code>MP4</code> <code>MOV</code> <code>MKV</code> <code>AVI</code> <code>WebM</code> <code>3GP</code> <code>M4V</code></td>
      <td>FFmpegKit stream-copy (<code>-c copy -dn -empty_hdlr_name 1</code>)</td>
      <td align="center"><img src="https://img.shields.io/badge/STREAM--COPY-A78BFA?style=flat-square&labelColor=0F1419" alt="Stream-Copy" /></td>
    </tr>
    <tr>
      <td><strong>Audio</strong></td>
      <td><code>MP3</code> <code>M4A</code> <code>FLAC</code> <code>OGG</code> <code>WAV</code></td>
      <td>FFmpegKit audio stream-copy (<code>-c:a copy -vn</code>)</td>
      <td align="center"><img src="https://img.shields.io/badge/STREAM--COPY-A78BFA?style=flat-square&labelColor=0F1419" alt="Stream-Copy" /></td>
    </tr>
    <tr>
      <td><strong>Docs</strong></td>
      <td><code>PDF</code></td>
      <td>Pure-Kotlin length-preserving <code>/Info</code> &amp; XMP scrubber</td>
      <td align="center"><img src="https://img.shields.io/badge/IN--PLACE-38BDF8?style=flat-square&labelColor=0F1419" alt="In-Place" /></td>
    </tr>
  </tbody>
</table>

---

## ◈ Installation & Build

### ▸ Prebuilt APK
Download the latest release binary from **[GitHub Releases](https://github.com/hembramnishant50-glitch/MetaClean/releases/latest)**.

> **Hardware note:** Bundled FFmpeg native libraries target `arm64-v8a` and `armeabi-v7a` physical Android devices.

### ▸ Build from Source

**Requirements:** JDK 21 (or 17+) · Android SDK Platform 36 · Build-Tools 35/36

```bash
git clone https://github.com/hembramnishant50-glitch/MetaClean.git
cd MetaClean

export JAVA_HOME=/usr/lib/jvm/java-21-openjdk
export ANDROID_HOME="$HOME/Android/Sdk"

# Unit tests, Android Lint, and Debug APK
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon

# R8-minified, resource-shrunk Release APK
# (run separately to avoid Room KSP schema write race across variants)
./gradlew assembleRelease --no-daemon
```

```text
app/build/outputs/apk/debug/app-debug.apk
app/build/outputs/apk/release/app-release-unsigned.apk
```

---

## ◈ Verification

| Check | Status | Verified Result |
| :--- | :---: | :--- |
| **Unit Tests (`MetaCleanEngineTest`)** | <img src="https://img.shields.io/badge/PASS-10E59B?style=flat-square" alt="Pass" /> | **28 / 28 passing** (`0` failures, `0` errors, `0` skipped) — magic-byte detection across all 20 formats, JPEG/PNG/WebP/GIF/TIFF stripping, GIF trailers containing `0x3B`, ICC behavior, Motion Photo extraction, PDF `/Info` + XMP length preservation, ISOBMFF `iinf`/`iloc` Exif zeroing, Audio/Video `attached_pic` FFmpeg args, Random Hex names, GPS precision, SHA-256, Room persistence & redaction, and TXT/JSON/CSV exports. |
| **Android Lint (`lintDebug`)** | <img src="https://img.shields.io/badge/0%20ERRORS-10E59B?style=flat-square" alt="0 Errors" /> | **0 errors, 24 warnings** (remaining warnings are dependency update notices and `mipmap-anydpi-v26`). |
| **Debug APK (`assembleDebug`)** | <img src="https://img.shields.io/badge/51%20MB-38BDF8?style=flat-square" alt="51 MB" /> | Built cleanly with full debug symbols. |
| **Release APK (`assembleRelease`)** | <img src="https://img.shields.io/badge/30%20MB-A78BFA?style=flat-square" alt="30 MB" /> | R8 minified + resource-shrunk + `lintVitalRelease` passed (**41% smaller** than debug). |
| **Permission Audit (`aapt2`)** | <img src="https://img.shields.io/badge/ZERO%20NET-10E59B?style=flat-square" alt="Zero Net" /> | Confirmed **no `INTERNET` permission** in merged release APK (`POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `USE_BIOMETRIC`, `USE_FINGERPRINT`, plus WorkManager's `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`). |

---

## ◈ Architecture

<details>
<summary><strong>▸ Expand project structure</strong></summary>

```text
MetaClean/
├── docs/assets/                 # Banner, icon showcase, and UI preview artwork
└── app/
    ├── schemas/                 # Exported Room schemas (1.json, 2.json, 3.json)
    └── src/main/
        ├── res/
        │   ├── drawable/        # Adaptive & monochrome launcher icon vectors
        │   ├── mipmap-anydpi-v26/
        │   ├── values/          # Strings, shortcut labels & obsidian cold-start theme
        │   └── xml/             # data_extraction_rules, file_paths, shortcuts
        └── java/com/metaclean/app/
            ├── AppContainer.kt          # Manual DI container
            ├── MainActivity.kt          # FragmentActivity (BiometricPrompt, shortcuts, Share-to-Clean)
            ├── MetaCleanApp.kt          # WorkManager, Coil VideoFrameDecoder & temp cleanup
            ├── data/                    # Room v3 DB (batches, items, resumable batch_jobs) + DataStore
            ├── domain/                  # Models, presets, spoofing & 20 SupportedFormats
            ├── metadata/                # DeepTrailerScanner, PrivacyRiskAnalyzer, MetadataInspector,
            │                            # MetadataClassifier, ImageLosslessStripper, HeicMetadataCleaner,
            │                            # IsoBmffMetadataCleaner, VideoMetadataCleaner,
            │                            # AudioMetadataCleaner, PdfMetadataCleaner, MetadataCleanerEngine
            ├── navigation/              # Compose Navigation graph (9 routes), SAF & Biometric gates
            ├── processing/              # Atomic BatchJobStore, resumable BatchProcessor, ReportFormatter
            ├── services/                # MetaCleanTileService (Quick Settings tile)
            ├── storage/                 # SafRepository, BackupManager (list / export / delete)
            ├── ui/                      # Obsidian/Alabaster VaultTheme, ViewModel, components,
            │                            # 9 screens + FolderManagerSheet + QuickShareSheet
            ├── utils/                   # FormatUtils (Hex, GPS precision, SHA-256), BiometricAuthHelper, SafeLog
            └── workers/                 # BatchCleanWorker (foreground WorkManager worker)
```

</details>

<details>
<summary><strong>▸ Known Limitations</strong></summary>

<br />

- **FFmpeg Native ABIs:** `io.github.maitrungduc1410:ffmpeg-kit-full:9.0.2` (LGPL v3.0) bundles `arm64-v8a` and `armeabi-v7a` binaries for physical Android phones (no `x86` / `x86_64` FFmpeg binaries).
- **JPEG Orientation Bake:** Optional orientation baking rotates pixels at JPEG **Q98** (not DCT-domain `jpegtran`) and is clearly labeled `Q98` in the UI.
- **PDF Compressed Streams:** In-place scrubbing blanks `/Info` and `<x:xmpmeta>` without decompressing `/ObjStm` streams; MetaClean warns honestly when `/ObjStm` is detected.
- **ISOBMFF Indirect Items:** `IsoBmffMetadataCleaner` zeroes metadata item payloads stored with file-offset construction (`method = 0`); indirect layouts fall back to `ExifInterface` and report residual tags honestly as `PARTIAL`.
- **WorkManager Merged Permissions:** AndroidX WorkManager merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED`. MetaClean never requests `INTERNET` and makes zero network calls.

</details>

---

<div align="center">

**MetaClean** is released under the [MIT License](LICENSE). Bundled FFmpegKit is licensed under **LGPL v3.0**.

<sub><a href="https://github.com/hembramnishant50-glitch/MetaClean">GitHub</a> · <a href="https://github.com/hembramnishant50-glitch/MetaClean/releases/latest">Releases</a> · Built for privacy-first sharing — <strong>100% offline</strong>.</sub>

</div>
