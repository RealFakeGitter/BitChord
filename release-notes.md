# BitChord Majic 1.11.9

Custom drag order now also works on Downloads and the other device folders,
not only on playlists.

## Downloads and device folders

- The sort menu of Downloads, Local music and every other device folder now
  offers "Custom order", alongside the existing title, date and most-played
  orders.
- On the Songs tab in list view, every row carries a drag handle: hold it and
  drag the track up or down to rearrange the folder's Song list. Dragging near
  the top or bottom edge auto-scrolls the list.
- Your folder order is saved per folder and restored when you reopen the page
  or restart the app. Newly added files appear at the bottom until you drag
  them into place.
- Choosing "Custom order" while a folder is in grid view switches it back to
  the list view so the drag handles are available.
- The folder's own files and other tabs (Artists, Albums, Playlists, Folders)
  are left untouched; only the order the Songs tab lists and plays them in
  changes.

## Also in this release

- "Most played" sort ranks a page's songs by all-time play count from the
  listening history on this device.
- "Custom order" on playlists, with drag handles and per-playlist saved order
  (from 1.11.8).
- Carries over Bluetooth auto-resume, widget play/pause state, changeable
  download folder and the separate `com.majic.bitchord` app id and signing
  key, keeping the existing library, playlists and download folder.

## Build

- AGP 8.13.2, Gradle 8.14.3, compileSdk 37, R8 8.13.23.
- `versionCode` 53, `versionName` 1.11.9-majic.

## Downloads

- `app-prod-arm64-v8a-release.apk` — most phones (recommended).
- `app-prod-universal-release.apk` — any architecture.

Install over an existing BitChord Majic build; library, playlists and download
folder are kept.
