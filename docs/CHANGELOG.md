# Changelog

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
