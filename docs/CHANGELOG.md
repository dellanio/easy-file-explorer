# Changelog

## v1.2.0

- The app is now called **Llanio Files**, because the old name was already taken on Google Play. The package
  name (`com.dellanio.easyfileexplorer`) is unchanged, so this version updates the installed app.
- "Save APK" now writes to `Download/Llanio Files`.

## v1.1.1

- Search leaves out other apps' trash and recycle bins (Gallery's `Android/.Trash`, `.trashed-` files,
  `.Trash-*`, `.recycle`).
- When a search has more than 200 matches it shows the full count and says only the first 200 are listed.
- Moving many WhatsApp files to the trash shows progress, and the button cannot start a second move.
  The trash index is written in batches instead of once per file, and a file moved just before a crash
  is still listed, under "Recovered from trash".
- PDF pages are drawn again at the zoom level once a pinch settles, so zoomed text stays sharp.

## v1.1.0

- WhatsApp cleanup by type: photos, videos, audio, voice messages, documents, stickers and GIFs from
  WhatsApp and WhatsApp Business, with size and count, an age filter (3 months, 6 months, 1 year) and a
  review where nothing starts selected. Backups, databases and statuses are never listed. Opens from Clean
  and from the WhatsApp place in Search.
- Search filters: type, size and date chips, which also work with nothing typed (for example, videos over
  100 MB from the last year).
- App manager: tap Apps on the cockpit to see installed apps, largest first, with app, data and cache sizes
  (after granting Usage access), app info, uninstall and "Save APK".
- Built-in viewers: video and audio player (Media3), PDF pages with zoom, and text files up to 1 MB. Files,
  Search and Live open them in the app; "Open with" is in the selection menu.

## v1.0.2

- `Android/data` and `Android/obb` show as locked by Android instead of as empty folders.
- Tapping a ZIP asks before extracting it (the menu's Extract still extracts at once).
- "Old downloads" starts with nothing selected, like "Large files".
- Temporary files (`.part`, `.crdownload`, `.tmp`) are suggested only after a day untouched, so a
  download still in progress is never offered for removal.
- Privacy notes cover Live, Search and the background-work permissions.

## v1.0.1

- Cleaner: WhatsApp and WhatsApp Business chat backups in "Large files" are labelled as such, and the
  newest one of each app is kept and cannot be selected, since it is the copy that restores the chats.
- Paths read as "Internal › WhatsApp › Media" instead of "/storage/emulated/0/Android/media/…".
- "Recently added" leaves out the files apps write for themselves (chat backups, sticker thumbnails,
  hidden folders).
- A trash restore that fails now says so, in the trash and after "Undo".

## v1.0.0 — first release

- 3D folder app icon, also shown as the logo on the first screen.
- Cockpit with the EasyFileExplorer logo, a ruler dial per storage volume, memory, apps and space by category.
- Files opens on two big blocks, Internal and External.
- Live mode: photos and videos as bubbles with endless scrolling.
- Search tab: where downloads land (listed at once, counted in the background), recently added files, and search by name across the disk as you type.
- File browser for internal storage, microSD and USB drives: list and grid, breadcrumb, quick access,
  favorites, sort, hidden files, search, multi-select.
- Copy, move, rename, new folder, share, ZIP and unzip, properties; long operations in the background
  with progress, cancel and conflict choices.
- Photo grid and full-screen viewer with zoom.
- Disk usage per folder with a cached background scan and the 50 largest files.
- Cleaner: large files, duplicates, installed APKs, old downloads, empty folders, thumbnail caches,
  temporary files, each reviewed before removal.
- Trash per volume with restore, undo and automatic purge.
- Light and dark themes; English, Portuguese (Brazil), Spanish, French and Simplified Chinese.
- No internet permission.
