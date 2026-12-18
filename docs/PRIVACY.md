# Privacy

EasyFileExplorer works entirely on your phone.

## What the app can access

- **All files access (`MANAGE_EXTERNAL_STORAGE`)**: to list, open, copy, move, compress, delete and measure
  files on internal storage, microSD cards and USB drives. Android 11+ keeps `Android/data` and
  `Android/obb` closed to every file manager, including this one.
- **Installed apps (`QUERY_ALL_PACKAGES`)**: to count apps for the cockpit, to list them in the app manager
  and to tell whether an APK file belongs to an app that is already installed (cleaner).
- **App sizes (`PACKAGE_USAGE_STATS`)**: the app manager shows each app's app, data and cache size. Android
  answers only after you turn on Usage access for EasyFileExplorer in Settings, and you can turn it off there
  at any time. The app reads storage sizes only, not which apps you use or for how long.
- **Uninstall (`REQUEST_DELETE_PACKAGES`)**: lets the app manager open Android's own uninstall dialog. Nothing
  is removed until you confirm in that dialog.
- **Foreground service and notifications (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_DATA_SYNC`,
  `POST_NOTIFICATIONS`)**: to keep a long copy, move or ZIP running with a progress notification. If you
  refuse notifications, operations still run; you just do not see their progress outside the app.
- **Android's media index (MediaStore)**: Live mode, "Recently added" and the search box read the index
  Android keeps of the files on shared storage (names, sizes, dates, photo and video thumbnails). It is read
  on the phone only and never copied elsewhere.
- **Background work (`WAKE_LOCK`, `RECEIVE_BOOT_COMPLETED`, `ACCESS_NETWORK_STATE`)**: added by Android's
  WorkManager library, which runs the background disk scan. The app makes no network requests:
  `ACCESS_NETWORK_STATE` only lets WorkManager read whether a network exists, and without the INTERNET
  permission nothing can be sent.

## What the app does not do

- It has **no INTERNET permission**, so it cannot send anything anywhere. The release pipeline rejects
  any build that requests it.
- No analytics, crash reporting, advertising, accounts or tracking.
- No cloud backup of its data (`allowBackup=false`).

## What it stores, and where

All in the app's private storage, removed when you uninstall the app:

- Settings (theme, view, trash retention), favorites and the names you give to volumes.
- The last disk scan of each volume (folder sizes and the 50 largest files).
- The last cleaner analysis (paths and sizes of its suggestions), reused for up to 24 hours.
- A thumbnail cache.

"Save APK" in the app manager copies the app's main APK to `Download/EasyFileExplorer` on internal storage.
Videos, audio, PDFs and text files you open are read in place; nothing is copied.

Deleted files go to a `.EasyTrash` folder at the root of the same volume, with an `index.json` that records
where each item came from. Items are purged after the retention period you choose (30 days by default) or
when you empty the trash.

## Sharing

When you share or open a file in another app, the app grants that app a one-time read permission for that
file through a non-exported `FileProvider`. Nothing else is exposed.
