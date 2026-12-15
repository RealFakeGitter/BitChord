# BitChord Majic 1.11.5

The widget fix, properly this time.

## Home-screen widget: play/pause now matches playback

The widget could sit on the wrong glyph — paused in the app while the widget
still offered "pause", or the reverse. Two things were wrong:

- The state was derived from `playWhenReady`, which can stay `true` while the
  player is paused (audio-focus loss, suppression), so the saved state said
  "playing" while nothing was audible.
- The state was only published from player callbacks. Publish at the wrong
  instant (a callback that fires before the player has transitioned) and
  nothing asked again, so the wrong glyph stayed up indefinitely.

Now:

- Play/pause is read from the player that is actually driving playback
  (`isPlaying`, or buffering *with* intent to play).
- The service samples that state every 750 ms and republishes whenever what the
  widget draws would differ, so a missed or mistimed callback self-corrects.
- A heartbeat republish re-sends the current views periodically, so a push the
  launcher dropped also heals itself.
- Slow cover-art rendering can no longer overwrite a newer play/pause state.

## Carries over from 1.11.2–1.11.4

- Bluetooth auto-resume: with "Auto-play on Bluetooth connection" on, a connect
  now nudges the playback service and prepares an idle restored queue, so it can
  resume without the app having been opened first (the app-open part can still be
  blocked by Android's background-launch limits).
- Widget refreshes are cancellable, so an older in-flight refresh can't repaint
  stale state last.

## Downloads

- `app-prod-arm64-v8a-release.apk` — most phones (recommended).
- `app-prod-universal-release.apk` — any architecture.

Install over an existing BitChord Majic build; library, playlists and download
folder are kept.
