<div align="center">

<img src="docs/assets/banner.png" alt="MetaClean — Offline Forensic Privacy Vault for Android" width="100%" />

<h3>Your media never leaves your phone.</h3>

<p><sub>Strip GPS coordinates, device serials, C2PA credentials, AI prompts, social tracking IDs, cover art, PDF info dicts, and hidden Motion Photo trailers — <strong>100% offline</strong> with zero <code>INTERNET</code> permission.</sub></p>

<p>
  <a href="https://github.com/hembramnishant50-glitch/MetaClean/releases/latest">
    <img src="docs/assets/badges/download.svg" alt="Download MetaClean v3.0.0 APK" />
  </a>
  <a href="#verification">
    <img src="docs/assets/badges/zero-net.svg" alt="Zero INTERNET Permission" />
  </a>
  <a href="#supported-formats">
    <img src="docs/assets/badges/formats.svg" alt="20 Supported Formats" />
  </a>
  <a href="LICENSE">
    <img src="docs/assets/badges/license.svg" alt="MIT License" />
  </a>
</p>

<p>
  <img src="docs/assets/badges/android.svg" alt="Android 8.0+ (API 26-36)" />
  <img src="docs/assets/badges/kotlin.svg" alt="Kotlin 2.1.21" />
  <img src="docs/assets/badges/compose.svg" alt="Jetpack Compose Material 3" />
  <img src="docs/assets/badges/ffmpeg.svg" alt="FFmpegKit Stream Copy" />
  <img src="docs/assets/badges/room.svg" alt="Room v3 SQLite" />
  <img src="docs/assets/badges/tests.svg" alt="28 of 28 unit tests passing" />
  <img src="docs/assets/badges/release.svg" alt="30 MB Release APK" />
</p>

<p>
  <a href="#at-a-glance"><strong>Overview</strong></a> &nbsp;|&nbsp;
  <a href="#app-preview"><strong>Preview</strong></a> &nbsp;|&nbsp;
  <a href="#whats-new-in-v300"><strong>v3.0.0</strong></a> &nbsp;|&nbsp;
  <a href="#pipeline"><strong>Pipeline</strong></a> &nbsp;|&nbsp;
  <a href="#capabilities"><strong>Features</strong></a> &nbsp;|&nbsp;
  <a href="#supported-formats"><strong>Formats</strong></a> &nbsp;|&nbsp;
  <a href="#installation--build"><strong>Build</strong></a> &nbsp;|&nbsp;
  <a href="#verification"><strong>Verification</strong></a>
</p>

</div>

---

## At a Glance

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/assets/icons/icon-shield.svg" width="44" height="44" alt="Offline" /><br /><br />
      <strong>100% Offline</strong><br />
      <sub>OS-enforced zero <code>INTERNET</code> permission &amp; no cloud backup</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/icons/icon-ffmpeg.svg" width="44" height="44" alt="20 Formats" /><br /><br />
      <strong>20 Media Formats</strong><br />
      <sub>Images, HEIC/AVIF, videos, audio &amp; PDFs scrubbed locally</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/icons/icon-lock.svg" width="44" height="44" alt="Forensic" /><br /><br />
      <strong>Honest Verification</strong><br />
      <sub>Re-scans every output file &amp; reports exact residual tags</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/assets/icons/icon-rocket.svg" width="44" height="44" alt="Optimized" /><br /><br />
      <strong>30 MB Release APK</strong><br />
      <sub>R8 minified &amp; resource-shrunk (41% smaller than debug)</sub>
    </td>
  </tr>
</table>

---

## App Preview

<div align="center">
  <img src="docs/assets/app-preview.png" alt="MetaClean Forensic Privacy Vault UI Preview" width="100%" />
</div>

<p align="center"><sub><em>Illustrative UI preview. v3.0.0 upgrades every screen and sheet to the native <strong>Obsidian Dark</strong> (<code>#06090C</code> / <code>#10E59B</code>) and <strong>Crisp Alabaster Light</strong> (<code>#F4F7F6</code> / <code>#059669</code>) Forensic Privacy Vault design system.</em></sub></p>

| Screen / Sheet | Purpose |
| :--- | :--- |
| **Home Vault** | Radial-glow hero card with pulsing `ZERO-NET` badge, lifetime counters, interrupted-batch resume card, capability pills, 2x2 bento actions, and recent reports. |
| **Media Browser** | Fast SAF browser with grid/list toggle, inline search, **Scan Risks** badges (`GPS`, `C2PA`, `TRAILER`, `ID`), filters (`All`, `Photos`, `Videos`, `Audio`, `PDF`), risk sorting, and *Select High-Risk Only*. |
| **Forensic Scan** | Pre-clean inspection featuring a radial **Risk Score (0-100)**, **offline GPS precision radius warning** (`±0.1 m` to `±11 km+`), timezone leak alerts, and grouped category cards. |
| **Clean & Share Sheet** | Lightweight modal launched directly from Android `ACTION_SEND` / `ACTION_SEND_MULTIPLE` — scrubs to temp cache, opens the Share sheet, and auto-cleans temp files. |
| **Sanitizing Progress** | Foreground WorkManager worker (`BatchCleanWorker`) with animated progress ring, live counters, cancel support, and resumable Room checkpoints. |
| **Verification Report** | Re-scans every output file to show honest `riskBefore -> riskAfter`, removed vs remaining tags (with *why kept* notes), optional SHA-256 digests, and **TXT / JSON / CSV** export. |
| **Privacy & Self-Audit** | Live `PackageManager` permission readout confirming `INTERNET` is absent, disk usage breakdown (cache, backups, DB, manifests), and one-tap cache/backup wipe. |
| **Recovery Backups** | Lists leftover Replace-mode `bak_*` files with one-tap export, delete, and clear all. |

---

## App Icon & Palette

<div align="center">
  <img src="docs/assets/icon-showcase.png" alt="MetaClean Adaptive and Monochrome App Icon" width="100%" />
</div>

<p align="center">
  <img src="docs/assets/badges/swatch-obsidian.svg" alt="Obsidian Canvas #06090C" />
  <img src="docs/assets/badges/swatch-surface.svg" alt="Vault Surface #0F1419" />
  <img src="docs/assets/badges/swatch-emerald.svg" alt="Cyber Emerald #10E59B" />
  <img src="docs/assets/badges/swatch-sage.svg" alt="Sage Slate #23332E" />
  <img src="docs/assets/badges/swatch-mint.svg" alt="Soft Mint #A6F2DA" />
  <img src="docs/assets/badges/swatch-alabaster.svg" alt="Alabaster Light #F4F7F6" />
</p>

<p align="center">
  <sub>Minimal 108dp adaptive vector icon inside the 66dp safe zone + outline-only monochrome layer for Android 13+ themed launchers:
  <a href="app/src/main/res/drawable/ic_launcher_background.xml"><code>background</code></a> ·
  <a href="app/src/main/res/drawable/ic_launcher_foreground.xml"><code>foreground</code></a> ·
  <a href="app/src/main/res/drawable/ic_launcher_monochrome.xml"><code>monochrome</code></a></sub>
</p>

---

## Pipeline

```mermaid
flowchart LR
    A["SAF Picker<br/>or Share Intent"] --> B["Magic-Byte<br/>Format Detect"]
    B --> C["Forensic Scan<br/>+ Deep Trailer"]
    C --> D["Format Engine<br/>Lossless / In-Place"]
    D --> E["Re-Scan Verify<br/>+ SHA-256 Diff"]
    E --> F{"Output Mode"}
    F -->|Default| G["Safe Copy<br/>(Original Untouched)"]
    F -->|Share| H["Quick Share<br/>(Temp Cache)"]
    F -->|Opt-In| I["Replace Original<br/>(Backup + Rollback)"]
```

---

## What's New in v3.0.0

<table>
  <tr>
    <td width="50%" valign="top">
      <p><img src="docs/assets/badges/wn-ui.svg" alt="UI Redesign" /></p>
      <ul>
        <li>Full <strong>Forensic Privacy Vault</strong> Compose redesign (Dark &amp; Light themes)</li>
        <li>Custom Canvas shield+fingerprint brand glyph, radial-glow hero cards &amp; spring <code>VaultSwitch</code> toggles</li>
        <li>Pill segmented controls, dashed empty-state folder sheet &amp; dark cold-start window</li>
        <li>Long-press <strong>App Shortcuts</strong> (<em>Clean Photos</em>, <em>Clean Videos</em>, <em>Bulk Vault</em>) &amp; <strong>Quick Settings Tile</strong></li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><img src="docs/assets/badges/wn-engines.svg" alt="New Engines" /></p>
      <ul>
        <li><strong>Audio</strong> scrubber: <code>MP3</code>, <code>M4A</code>, <code>FLAC</code>, <code>OGG</code>, <code>WAV</code> (strips ID3, Vorbis &amp; album art)</li>
        <li><strong>PDF</strong> in-place scrubber: blanks <code>/Info</code> &amp; XMP preserving exact <code>xref</code> byte offsets</li>
        <li><strong>HEIC / HEIF / AVIF</strong> ISOBMFF <code>meta -&gt; iinf/iloc</code> container scrubber</li>
        <li>Video <code>attached_pic</code> cover-art stripping &amp; Motion Photo <strong>Split &amp; Clean</strong></li>
      </ul>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <p><img src="docs/assets/badges/wn-privacy.svg" alt="Privacy Hardened" /></p>
      <ul>
        <li><strong>Redacted History DB</strong> — stores <code>[REDACTED]</code> for GPS, serials &amp; dates by default</li>
        <li>Optional <strong>Biometric / Device PIN lock</strong> (<code>BiometricPrompt</code>) for History &amp; reports</li>
        <li><strong>Live Self-Audit</strong> (<code>PackageManager</code> permissions + disk breakdown + cache wipe)</li>
        <li><strong>Offline GPS precision radius</strong> (<code>±0.1 m</code> to <code>±11 km+</code>) &amp; timezone leak warnings</li>
      </ul>
    </td>
    <td width="50%" valign="top">
      <p><img src="docs/assets/badges/wn-workflow.svg" alt="Workflow and R8" /></p>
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
<summary><strong>Bug Fixes Shipped in v3.0.0</strong></summary>

- **Room Persistence (`MIGRATION_1_2` + `MIGRATION_2_3`):** Persisted `riskScoreBefore`, `riskScoreAfter`, `trailingBytesStripped`, `sha256Before`, `sha256After`, `remainingReason`, and `extractedVideoUri` so `ResultsScreen` and History reports never lose metrics.
- **Streaming GIF Trailer Scanner:** Replaced `lastIndexOf(0x3B)` with a streaming GIF block parser — fixes false negatives when appended trailers contain `0x3B` and removes the 20 MB cap.
- **GIF XMP Termination:** Tightened shared `skipGifXmpData()` to Adobe's XMP magic trailer (`0x02 0x01 0x00`).
- **O(1) SAF Destination Snapshot:** Snapshots destination folder names once per batch in `BatchProcessor` instead of querying SAF per file.
- **Replace-Mode & Job Hardening:** Free-space check raised to `3.15x` for backups, honest `restoreBackup()` error reporting, atomic `.tmp` rename in `BatchJobStore.saveJob()`, and `PrivacyRiskAnalyzer` wired into `inspectVideoWithRetriever()`.
- **UI & Lifecycle Fixes:** Eliminated ViewModel settings overwrite + `WorkInfo` collector leak, fixed `ResultsScreen` status headline when partial/failed items exist, switched `LazyColumn` keys to `itemsIndexed`, and resolved all code-level Android Lint issues (incl. `TileServiceCompat`).

</details>

---

## Capabilities

| Category | Highlights |
| :--- | :--- |
| **Image Scrubbing** | Lossless byte/chunk/IFD stripping for **JPEG, PNG, WebP, GIF, TIFF** + in-place ISOBMFF scrubbing for **HEIC / HEIF / AVIF**. Removes EXIF, GPS, MakerNotes, XMP/ExtendedXMP, IPTC, Photoshop IRB, `FBMD` social trackers, **C2PA / JUMBF (`APP11`, `caBX`)**, AI prompts (`parameters`, `workflow`, `prompt`), GeoTIFF coords, thumbnails, and trailing Motion/Live Photo payloads. |
| **Optional Image Controls** | Keep Orientation (26-byte header) or **Bake Orientation (`Q98`)** · Preserve/strip ICC · **Photographer mode** (keep `Artist` & `Copyright`) · **Spoof Mode** (`Neutral Dummy` / `Rounded Month`) · **Split & Clean** hidden Motion Photo MP4s. |
| **Video & Audio** | FFmpegKit lossless stream-copy remuxing (`-c copy -dn -map_metadata -1 -map_chapters -1 -fflags +bitexact`) with `-empty_hdlr_name 1`, wiping `com.apple.quicktime.*`, `com.android.*`, `aigc_info`, `location`, timestamps, and optional embedded cover-art thumbnails (`-map -0:v:m:attached_pic?`). |
| **PDF Documents** | Pure-Kotlin offline scrubber blanking `/Info` string/hex keys (`/Author`, `/Creator`, `/Producer`, `/Title`, `/Subject`, `/Keywords`, `/CreationDate`, `/ModDate`, `/Trapped`) and `<x:xmpmeta>` packets **preserving exact byte lengths**. |
| **Privacy & Anonymity** | Zero `INTERNET` permission · `allowBackup="false"` · Redacted History SQLite values · Optional Biometric/PIN History lock · Sequential (`clean_0001.jpg`) or **Random Hex** (`a9f31c8e42b0.jpg`) filenames · Verify-Only audit mode · SHA-256 digests. |
| **Bulk & Safety** | Multi-folder recursive SAF scanning with subfolder exclusions · Pre-clean Risk Badges · Background foreground WorkManager service · Resumable batch queue · Verified backups with automatic rollback · Exportable `.txt`, `.json`, and `.csv` reports. |

---

## Supported Formats

| Type | Formats | Engine | Mode |
| :--- | :--- | :--- | :---: |
| **Images** | `JPG` `JPEG` `PNG` `WebP` `GIF` `TIFF` | Lossless byte / chunk / IFD stripper + EOF trailer trim | ![Lossless](docs/assets/badges/mode-lossless.svg) |
| **Images** | `HEIC` `HEIF` `AVIF` | ISOBMFF `meta -> iinf/iloc` scrubber + `ExifInterface` fallback | ![In-Place](docs/assets/badges/mode-inplace.svg) |
| **Videos** | `MP4` `MOV` `MKV` `AVI` `WebM` `3GP` `M4V` | FFmpegKit stream-copy (`-c copy -dn -empty_hdlr_name 1`) | ![Stream-Copy](docs/assets/badges/mode-streamcopy.svg) |
| **Audio** | `MP3` `M4A` `FLAC` `OGG` `WAV` | FFmpegKit audio stream-copy (`-c:a copy -vn`) | ![Stream-Copy](docs/assets/badges/mode-streamcopy.svg) |
| **Docs** | `PDF` | Pure-Kotlin length-preserving `/Info` & XMP scrubber | ![In-Place](docs/assets/badges/mode-inplace.svg) |

---

## Installation & Build

### Prebuilt APK

Download the latest release binary from **[GitHub Releases](https://github.com/hembramnishant50-glitch/MetaClean/releases/latest)**.

> **Hardware note:** Bundled FFmpeg native libraries target `arm64-v8a` and `armeabi-v7a` physical Android devices.

### Build from Source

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

## Verification

| Check | Status | Verified Result |
| :--- | :---: | :--- |
| **Unit Tests (`MetaCleanEngineTest`)** | ![Pass](docs/assets/badges/status-pass.svg) | **28 / 28 passing** (`0` failures, `0` errors, `0` skipped) — magic-byte detection across all 20 formats, JPEG/PNG/WebP/GIF/TIFF stripping, GIF trailers containing `0x3B`, ICC behavior, Motion Photo extraction, PDF `/Info` + XMP length preservation, ISOBMFF `iinf`/`iloc` Exif zeroing, Audio/Video `attached_pic` FFmpeg args, Random Hex names, GPS precision, SHA-256, Room persistence & redaction, and TXT/JSON/CSV exports. |
| **Android Lint (`lintDebug`)** | ![0 Errors](docs/assets/badges/status-lint.svg) | **0 errors, 24 warnings** (remaining warnings are dependency update notices and `mipmap-anydpi-v26`). |
| **Debug APK (`assembleDebug`)** | ![51 MB](docs/assets/badges/status-debug.svg) | Built cleanly with full debug symbols. |
| **Release APK (`assembleRelease`)** | ![30 MB](docs/assets/badges/status-release.svg) | R8 minified + resource-shrunk + `lintVitalRelease` passed (**41% smaller** than debug). |
| **Permission Audit (`aapt2`)** | ![Zero Net](docs/assets/badges/status-zeronet.svg) | Confirmed **no `INTERNET` permission** in merged release APK (`POST_NOTIFICATIONS`, `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`, `USE_BIOMETRIC`, `USE_FINGERPRINT`, plus WorkManager's `WAKE_LOCK`, `ACCESS_NETWORK_STATE`, `RECEIVE_BOOT_COMPLETED`). |

---

## Architecture

<details>
<summary><strong>Expand project structure</strong></summary>

```text
MetaClean/
├── docs/assets/                 # Banner, icon showcase, UI preview & local SVG badges/icons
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
<summary><strong>Known Limitations</strong></summary>

- **FFmpeg Native ABIs:** `io.github.maitrungduc1410:ffmpeg-kit-full:9.0.2` (LGPL v3.0) bundles `arm64-v8a` and `armeabi-v7a` binaries for physical Android phones (no `x86` / `x86_64` FFmpeg binaries).
- **JPEG Orientation Bake:** Optional orientation baking rotates pixels at JPEG **Q98** (not DCT-domain `jpegtran`) and is clearly labeled `Q98` in the UI.
- **PDF Compressed Streams:** In-place scrubbing blanks `/Info` and `<x:xmpmeta>` without decompressing `/ObjStm` streams; MetaClean warns honestly when `/ObjStm` is detected.
- **ISOBMFF Indirect Items:** `IsoBmffMetadataCleaner` zeroes metadata item payloads stored with file-offset construction (`method = 0`); indirect layouts fall back to `ExifInterface` and report residual tags honestly as `PARTIAL`.
- **WorkManager Merged Permissions:** AndroidX WorkManager merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED`. MetaClean never requests `INTERNET` and makes zero network calls.

</details>

---

<div align="center">

<p><strong>MetaClean</strong> is released under the <a href="LICENSE">MIT License</a>. Bundled FFmpegKit is licensed under <strong>LGPL v3.0</strong>.</p>

<p><sub><a href="https://github.com/hembramnishant50-glitch/MetaClean">GitHub</a> · <a href="https://github.com/hembramnishant50-glitch/MetaClean/releases/latest">Releases</a> · Built for privacy-first sharing — <strong>100% offline</strong>.</sub></p>

</div>
