<div align="center">

<img src="docs/icon.png" width="96" alt="Llanio Files logo">

# Llanio Files

_Formerly EasyFileExplorer: renamed for Google Play, where that name was taken._

**A calm, fast file manager for Android: see what fills your phone, browse internal storage and the microSD card, and clean up with a review step before anything is removed.**

![Android 11+](https://img.shields.io/badge/Android-11%2B-111111?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-2.5-111111?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-111111)
![No internet permission](https://img.shields.io/badge/network-none-E5322D)
![License MIT](https://img.shields.io/badge/license-MIT-111111)

[Português (Brasil)](README.pt-BR.md)

</div>

## Screenshots

| Cockpit | Files | Clean | Dark theme |
|---|---|---|---|
| ![Cockpit](docs/screenshots/cockpit.png) | ![Files](docs/screenshots/files.png) | ![Clean](docs/screenshots/clean.png) | ![Dark](docs/screenshots/dark.png) |
| Storage dial per volume, memory, apps and space by category | Volumes, quick access, favorites, breadcrumb, list or grid | Groups of candidates, each reviewed before removal | Follows the system, or pick light or dark |

## Why

Most file managers on Android are either bare (two progress bars and a list) or cluttered with features
few people use: PC transfer, network shares, root, process killers. I wanted one screen that tells me how
full each storage is and how much I can free, and one or two taps from there to any folder or photo.

## Features

- **Cockpit:** a ruler dial per volume (internal, microSD, USB drive), RAM, app count, space by
  category, last folder scan and an estimate of what can be freed.
- **Browse:** two big blocks, Internal and External (microSD or USB drive), then list and grid, tappable breadcrumb, quick access (Download, Camera, Pictures, Documents,
  Music, Movies), favorites, sort by name, size, date or type, hidden files, multi-select, search by name
  (case- and accent-insensitive).
- **File operations:** copy, move, rename, new folder, share, compress to ZIP, extract ZIP, properties.
  Long operations run in a foreground service with progress, cancel, and a Replace / Keep both / Skip
  choice on conflicts. A cancelled copy never leaves a half-written file.
- **Photos:** thumbnail grid (video frames too) and a full-screen viewer with pinch and double-tap zoom,
  swiping through the folder in its sort order.
- **Live mode:** every photo and video as bubbles in a honeycomb that shrink toward the screen's edges,
  with endless scrolling; tap to open. Filter by Internal or External.
- **Search:** where downloads usually land (browsers, WhatsApp, Telegram, Bluetooth, screenshots and
  more) with file counts, the files added most recently, and a search box that finds any file on the
  disk by name as you type, narrowed by type, size and date chips (which also work with nothing typed).
- **Viewers:** video and audio (Media3), PDF pages with zoom, and text files up to 1 MB open inside the
  app; "Open with" hands any file to another app.
- **App manager:** installed apps, largest first, with app, data and cache sizes, app info, uninstall and
  "Save APK".
- **Disk usage:** a background scan ranks folders by size with drill-down and the 50 largest files.
  Results are cached; a scan older than 24 hours is refreshed automatically.
- **Cleaner:** large files (100 MB or more), duplicates (oldest copy kept), APKs of apps already installed,
  downloads older than 90 days, empty folders, thumbnail caches and leftover temporary files, plus
  WhatsApp media by type (photos, videos, voice messages, stickers and more) with an age filter.
- **Trash:** deleting moves items to a `.EasyTrash` folder on the same volume (instant, even for huge
  files), with restore, undo and automatic purge after 7, 30 or 90 days.
- **Languages:** English, Português (Brasil), Español, Français, 简体中文, with Android's per-app language.

## How it works

```
Compose UI ── ViewModels ── data layer (plain Kotlin, unit-tested)
                             ├─ FileLister / FileOps / ZipOps   java.io on any mounted volume
                             ├─ TrashStore                       .EasyTrash/<id> + index.json per volume
                             ├─ VolumeScanner + ScanCache        iterative walk, JSON cache in app storage
                             ├─ Cleaner + DuplicateFinder        size → 64 KB SHA-256 → full SHA-256
                             └─ CategoryUsage / DeviceStats      MediaStore, ActivityManager, battery
```

Volumes come from `StorageManager`, so a microSD card in a USB-C reader or a pen drive shows up as soon as
it is mounted. You can rename each volume; the name is stored by the volume's UUID.

## Install

1. Download `EasyFileExplorer-vX.Y.Z.apk` from [Releases](https://github.com/dellanio/easy-file-explorer/releases).
2. Open it on the phone and allow installing from that source when Android asks.
3. On first launch, grant **All files access**. The app needs it to read and organize every folder on
   internal storage and the card.

The APK is signed with my personal key. Its certificate SHA-256 is
`d42ed3e536163af285077eaf12fccfbb0acf72732c41c5b37a533917375ee134`; you can check it with
`apksigner verify --print-certs`.

## Honest limitations

- **Not on Google Play.** Play restricts "All files access" to a few app types; this app is distributed as
  an APK.
- **`Android/data` and `Android/obb` are closed.** Since Android 11 no file manager can open them; the
  app shows them as protected and the disk scan reports how many folders it could not read.
- **App caches cannot be cleared by another app.** The "App caches" card opens Android's storage settings.
- **App sizes need Usage access.** Android shares them only after you allow it in Settings; without it the
  app manager lists apps without sizes. "Save APK" saves only the main APK of split apps.
- **Numbers are measured, not guessed.** Volume totals come from the same API as Settings › Storage.
  Category sizes come from MediaStore, so files Android has not indexed count as "Apps and system".
  Sizes use decimal units (1 GB = 1,000,000,000 bytes), like Android.
- **Duplicates need identical content.** Edited copies of a photo are different files.

## Security and privacy

The app has **no INTERNET permission**: nothing leaves the phone, and CI rejects any build that asks for
it. No analytics, no ads, no accounts. Shared files go through a non-exported `FileProvider` with
one-time read grants, and ZIP extraction refuses entries that would escape the target folder.
Details in [docs/PRIVACY.md](docs/PRIVACY.md).

## iOS

A SwiftUI version lives in [`ios/`](ios/). It reproduces the cockpit, folder browsing, viewers, search, cleaner and trash inside the iOS sandbox. Details and limits: [ios/README.md](ios/README.md).

```bash
cd ios
xcodebuild -project LlanioFiles.xcodeproj -scheme LlanioFiles \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' build
```

Open `ios/LlanioFiles.xcodeproj` in Xcode to run on a simulator or device.

## Build and test

Requirements: JDK 21 and the Android SDK (platform 37.1, build-tools 37.0.0).

```bash
./gradlew :app:testDebugUnitTest     # unit tests (file operations, trash, scanner, cleaner, search)
./gradlew :app:lintRelease           # lint, fails on errors
./gradlew :app:assembleDebug         # debug APK
```

Release builds are signed from `local.properties` (`efe.storeFile`, `efe.storePassword`, `efe.keyAlias`,
`efe.keyPassword`) or the `EFE_*` environment variables; nothing about the key lives in the repository.
CI runs tests and lint on every pull request and publishes a signed release for each `v*` tag.

## Changelog

See [docs/CHANGELOG.md](docs/CHANGELOG.md).

## License

[MIT](LICENSE). Third-party assets (Inter typeface, SIL OFL 1.1) are listed in [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
