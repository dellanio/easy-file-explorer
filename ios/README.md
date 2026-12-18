# Llanio Files for iOS

SwiftUI port of the Android file explorer. It keeps the same five tabs (Cockpit, Files, Search, Clean, Settings), the same visual language, and the file actions that iOS allows inside the app sandbox.

## What maps from Android

- Cockpit with storage dial, RAM, and space by category for files the app can see
- Browse the app Documents folder (shown in the Files app as Llanio Files)
- Open a folder from the Files app document picker (security-scoped bookmark)
- Quick access folders, list/grid, sort, search, hidden files, favorites, multi-select
- Copy, move, rename, new folder, share, ZIP compress/extract, properties
- Trash with restore
- Viewers for images, PDF, text, audio and video; Quick Look for other types
- Cleaner for large files, duplicates, old downloads, empty folders and temporary files
- Theme, default view, trash retention

## What cannot map, and why

| Android feature | Why it stays off iOS |
|---|---|
| All files access / whole internal storage | iOS apps only see their sandbox and folders the user grants |
| microSD / USB volumes | No public API to mount arbitrary volumes; External uses the document picker |
| App manager, uninstall, Save APK | iOS does not expose other apps or APKs |
| WhatsApp media cleaner | WhatsApp folders are not readable by other apps |
| Live honeycomb of the whole gallery | Would need Photos permission and still would not see every disk path |
| Foreground copy service | iOS has no equivalent always-on file service |
| Installed APK cleanup | No APKs on iOS |

## Build and run

Requirements: Xcode 16 or later and an iOS Simulator.

```bash
cd ios
# optional if you edit project.yml
xcodegen generate

xcodebuild -project LlanioFiles.xcodeproj -scheme LlanioFiles \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' \
  -configuration Debug build

xcrun simctl install booted \
  ~/Library/Developer/Xcode/DerivedData/LlanioFiles-*/Build/Products/Debug-iphonesimulator/LlanioFiles.app
xcrun simctl launch booted com.dellanio.llaniofiles
```

Or open `ios/LlanioFiles.xcodeproj` in Xcode and run the LlanioFiles scheme.

Unit tests:

```bash
xcodebuild -project LlanioFiles.xcodeproj -scheme LlanioFiles \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' test
```

On first launch the app seeds sample files in Documents (Download, DCIM, Pictures, Documents, Music, Movies) so the simulator has something to browse.

## Demo

Screenshots and a simulator recording are in [`docs/`](docs/).
