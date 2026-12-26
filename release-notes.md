# BitChord Majic 1.12

Merges upstream BitChord v1.12 into Majic, keeping every Majic feature.

## New from upstream v1.12

- Lock screen player: cover art, scrubber, controls and lyrics over the lock
  screen (Settings > Lock Screen; needs "Display over other apps").
- Smart track buffering (off by default): keeps the whole track on the phone
  as it plays, so seeking and short network drops no longer interrupt the song,
  including on DASH streams.
- Automix: mixes planned the same way as BitChord for PC, ten mix styles, lined
  up on phrases; the loop mix is gone and no mix starts before the last quarter.
- Karaoke: vocals-only fallback on phones without the memory or speed for the
  full stem model, faster SCNet timing and a second timing attempt.
- Library: search and list view (default, with grid toggle) on Playlists and
  Albums "Show all" pages, sort and count in one row, Playlists / Albums /
  Artists chips on Library.
- Home category chips as pills; full-screen cover art on tablets and in
  landscape; live animated cover backdrop.
- Holidays: Santa cap on Home's BitChord logo (snowfall and Christmas
  playlist) until 6 January.
- Lyrics: YouTube Music's "♪" lines show as instrumental breaks.
- Connect: songs tapped while the PC is the speaker play on the PC; PC app
  download on the Connect page.
- Discord Rich Presence sign-out fix (older sign-ins need signing in once).
- Addons: rate-limited addon no longer holds up track start or search.
- Lock screen player, Library search and Christmas playlist translations.

## Kept from Majic

- Separate package `com.majic.bitchord` and its own release signing key, so it
  installs over the existing Majic app and keeps the library, playlists, tags
  and download folder.
- Update checks come from this fork's releases (`RealFakeGitter/BitChord`) and
  pick Majic's `app-prod-<abi>-release.apk` / `app-prod-universal-release.apk`,
  never upstream/official BitChord (whose v1.12 notice previously showed on
  Majic builds).
- "Most played" sort, ranked by all-time play count from this device's
  listening history, on playlists and local folders.
- Custom drag-to-order sorting on playlists and every device folder's Songs
  list (downloads included), saved per page/folder; picking Custom order in
  grid view switches to list view so drag handles are available.
- Changeable download folder anywhere on shared storage, written as plain files.
- Bluetooth auto-resume when a headset/speaker connects (prepares a restored
  idle queue so play actually starts).
- Widget watchdog, heartbeat republish and real play/pause state tracking so
  the home-screen widgets never stick on the wrong glyph.

## Build

- AGP 8.13.2, Gradle 8.14.3, Kotlin 2.4.21, compileSdk 37, R8 8.13.23.
- `versionCode` 54, `versionName` 1.12-majic.

## Downloads

- `app-prod-arm64-v8a-release.apk` — most phones (recommended).
- `app-prod-universal-release.apk` — any architecture.

Install over an existing BitChord Majic build; library, playlists and download
folder are kept.
