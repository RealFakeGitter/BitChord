# BitChord Majic 1.11.10

Update notifications stay inside the Majic release line again.

## Updates no longer offer official BitChord

- Majic's in-app updater still pointed at the upstream
  `kushagrasinghx/BitChord` repository. Once official BitChord shipped v1.12 on
  December 24, every Majic build saw an "update available" notice for a
  release that was not Majic's and whose APK is a different app
  (`com.music.bitchord`), not this one (`com.majic.bitchord`).
- The updater now reads the latest release from
  `RealFakeGitter/BitChord`, the Majic fork, and picks its
  `app-prod-<abi>-release.apk` / `app-prod-universal-release.apk` assets.
- The installed-package check before installing an update is unchanged, so
  an APK for any other package is refused rather than replacing Majic.

## Carries over from 1.11.9

- Custom drag order on Downloads and every device folder's Songs list (list
  view), saved per folder; choosing Custom order in grid view switches to
  list view so the handles are available.
- "Most played" sort ranked by all-time play count from listening history on
  this device.
- Custom order with drag handles on playlists, saved per playlist.
- Bluetooth auto-resume, widget play/pause state, changeable download folder,
  separate `com.majic.bitchord` app id and signing key, keeping the library,
  playlists and download folder.

## Build

- AGP 8.13.2, Gradle 8.14.3, compileSdk 37, R8 8.13.23.
- `versionCode` 54, `versionName` 1.11.10-majic.

## Downloads

- `app-prod-arm64-v8a-release.apk` — most phones (recommended).
- `app-prod-universal-release.apk` — any architecture.

Install over an existing BitChord Majic build; library, playlists and download
folder are kept.
