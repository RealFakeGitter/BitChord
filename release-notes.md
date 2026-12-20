# BitChord Majic 1.11.8

Two new ways to sort a playlist: by how often you play each song, and in
whatever order you drag the songs into.

## Most played

- New "Most played" sort in the sort menu of playlists, albums, downloads and
  local music pages.
- Songs are ranked by all-time play count from your listening history on this
  device (including synced peer history), highest first.
- Songs you haven't played yet, and songs tied on plays, keep their original
  order, so the list only reorders when the counts differ.

## Custom order

- New "Custom order" sort on playlists. While it is active, every song row
  shows a drag handle on the right: hold the handle and drag a song up or down
  to put it where you want. Lists scroll automatically when you drag near the
  top or bottom edge.
- Your order is saved per playlist and restored when you open the page again
  or restart the app.
- Songs added to the playlist later appear at the bottom until you drag them
  into place. The custom order only changes how the list is displayed; the
  playlist itself and its playback queue are untouched unless you start
  playing from the sorted list.

## Carries over from 1.11.7

- Bluetooth auto-resume starts playback with the app closed.
- Home-screen widget play/pause state.
- Changeable download folder, separate `com.majic.bitchord` app id and its own
  signing key, keeping the existing library, playlists and download folder.

## Build

- AGP 8.13.2, Gradle 8.14.3, compileSdk 37, R8 8.13.23.
- `versionCode` 52, `versionName` 1.11.8-majic.

## Downloads

- `app-prod-arm64-v8a-release.apk` — most phones (recommended).
- `app-prod-universal-release.apk` — any architecture.

Install over an existing BitChord Majic build; library, playlists and download
folder are kept.
