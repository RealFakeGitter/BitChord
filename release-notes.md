# BitChord Majic 1.11.7

Bluetooth auto-resume now really starts the music, with the app closed.

## Bluetooth connect: playback actually starts

The 1.11.x receiver tried to start the service and resume. In the car that
either crashed the receiver with `ForegroundServiceDidNotStartInTimeException`
or left the queue empty, so nothing played until the app was opened.

Now:

- The receiver no longer starts the service itself. It binds a
  `MediaController` to the running session, which lets Android bring the
  playback service up without a foreground-service deadline.
- It polls instead of assuming. A Bluetooth ACL link comes up before audio is
  routed, and a freshly bound controller sees an empty queue until the service
  has restored it, so the receiver waits (300 ms steps, up to ~10 s) for a
  controller, for output routed to Bluetooth, and for a non-empty queue.
- It holds the controller until `isPlaying` is actually observed. Releasing it
  while the player was still buffering tore down the bound-only service and
  killed the playback it had just started.
- Every step is appended to `files/bluetooth-trace.log`, so a car that still
  refuses to play can be diagnosed from the phone.

Verified on a cold start — process killed, phone in the car, Bluetooth
connected: 51 queue items restored, `PlaybackState` `PLAYING`, audio track
started and unmuted on the Bluetooth output, no crash.

## Carries over from 1.11.5

- Home-screen widget play/pause matches what is really playing: state is read
  from the driving player, sampled every 750 ms and republished when it differs,
  with a heartbeat republish for pushes the launcher drops.
- Changeable download folder (plain file I/O plus `MANAGE_EXTERNAL_STORAGE`),
  separate application id `com.majic.bitchord` and its own signing key, so it
  installs next to the original BitChord.
- Existing library, playlists and download folder are kept across the update.

## Build

- AGP 8.13.2, Gradle 8.14.3, compileSdk 37, R8 8.13.23.
- `versionCode` 51, `versionName` 1.11.7-majic.

## Downloads

- `app-prod-arm64-v8a-release.apk` — most phones (recommended).
- `app-prod-universal-release.apk` — any architecture.

Install over an existing BitChord Majic build; library, playlists and download
folder are kept.
