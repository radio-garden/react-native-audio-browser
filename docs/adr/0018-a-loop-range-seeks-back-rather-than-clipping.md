# A Loop Range seeks back rather than clipping the media item

**Status:** accepted.

A **Loop Range** goes back to its start by seeking when playback reaches its end: a position message on Android, a boundary time observer on iOS, a position check on web. We do not clip the media item (Media3's `ClippingConfiguration` with repeat-one, iOS's `AVPlayerLooper` with a time range), although clipping is the obvious way to loop a section and is gapless.

Clipping replaces the Active Track's media item on every change to the range. That fights the **Queue** and repeat mode, makes the notification, lock screen and car show the clip's duration instead of the track's, and has no equivalent on web. A seek leaves the queue, the metadata and the media session alone, at the cost of a short gap at the loop point (tens of ms from a file, possibly a rebuffer while streaming). For practising a passage, a loop that turns at the exact end matters more than a seamless one. The JS loop it replaces turned up to ~0.9 s late (measured on an Android emulator with a 1 s progress interval).

## Consequences

- Only playback that reaches the end from inside the range loops, because that is when a position message or boundary observer fires. A seek outside the range is honoured and the range is kept; from beyond the end, playback runs on to the track end.
- On Android a **Remote Output** has no position messages, so a Loop Range is not supported there: setting one throws, and switching to one clears it.
- Gapless looping can come later behind the same API, if the gap turns out to be audible.
