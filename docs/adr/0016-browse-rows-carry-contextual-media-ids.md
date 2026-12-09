# Browse rows carry contextual media IDs

**Status:** accepted

Playable browse rows on Android (`TrackFactory.toBrowseMediaItem`) carry their **Contextual Path** (`{parentPath}?__trackId={identity}&__index={position}`) as `mediaId`, while queue items (`TrackFactory.toMedia3`) keep the stable `id` (ADR 0008).

Previously, both browse rows and queue items carried the bare stable `id`, and `BrowserManager.contextualPathFor` relied on the track cache to remember whichever list had last been visited. Android Auto subscribes to every root tab at connect and re-opens already-subscribed levels without sending `onGetChildren`, so the library never saw the level open. Tapping a row on such a level sent back the bare `id` and queued the list that had last listed the track instead of the list shown on screen.

Carrying the contextual path on the browse row makes every tap self-describing. It also lets Android Auto browse rows with duplicate **Identity** on the same page round-trip their exact `__index` stamp (ADR 0009). Queue items still keep the stable `id`, so `Player.playingMediaId`, `onSetRating`, `InterceptingPlayer`, `RemoteQueue`, and `PlaybackStateStore` keep comparing and persisting stable identities. Bare `mediaId`s from a legacy controller or older session still fall back through the track cache, while contextual `mediaId`s extract `__trackId` on cache misses for `findTrack`, `requestMetadata.mediaUri` rebuilds, and `onSetRating`, and never fall through to `BrowserManager.resolve` (which would strip `__trackId` and return the parent container).

## Why

- **Subscribed browse levels are opened locally by Android Auto.** No `onGetChildren` arrives when the listener returns to an already-subscribed tab or opens a "view more" row pointing at one, so cache re-keying on browse visits cannot know which list is on screen.
- **Duplicate rows on one page need their own `mediaId`.** Without contextual browse `mediaId`s, tapping an `id`-bearing duplicate on Android Auto queued whichever copy the track cache held last.
- **Cross-tab row matching cannot hold alongside exact list queueing.** ADR 0009 kept browse-row `mediaId`s context-free so Android Auto's exact-equality check could highlight the playing track across every tab that showed it. Because Android Auto sends back only `mediaId` on a tap and opens subscribed tabs without telling the library, one context-free `mediaId` cannot name which tab or section was tapped. Queueing the right list is chosen over cross-tab browse highlighting — and contextual `mediaId`s on queue items would not keep cross-tab matching either, because a contextual queue item could match only the single list it was expanded from (missing other tabs, `'path'`-queued preview shelves, reordered recency lists, and playback started outside the browse tree).

## Considered options

- **Keep stable `id` on browse rows (status quo)** — rejected. Re-opening a subscribed list queues the wrong list whenever another list has cached the same track since connect, and duplicate copies on one page cannot be told apart.
- **Put the contextual path on queue items too** — rejected. Android Auto marks a browse row as now-playing only by exact `mediaId` equality with the current queue item. Even with contextual queue items, the mark would appear only in the expanded list — missing `'path'`-queued preview sections (ADR 0015, whose rows carry `__from`), recency lists that reorder on play, and playback started from the app outside the browse tree — while forcing every queue-item `mediaId` reader (`playingMediaId`, `InterceptingPlayer`, `RemoteQueue`, `PlaybackStateStore`, `onSetRating`) to strip contextual parameters.
- **Split browse-row and queue-item `mediaId`s (chosen)** — browse rows carry their contextual path; queue items keep the stable `id`. Every tap queues the list it came from, queue-item readers stay unchanged, and Android Auto's exact-match browse-row now-playing mark is accepted as absent (CarPlay is unaffected).

## Consequences

- **Tapping a playable browse row always queues the list it was served in**, including levels opened without `onGetChildren` and duplicate copies on one page (lifting ADR 0009's Android Auto caveat).
- **Android Auto no longer shows a now-playing mark on browse rows** whose `mediaId` is contextual, because queue items keep the bare `id`.
- **Track-cache favorite restamping walks `trackCache.snapshot()`** so every list's cached contextual copy updates when `setFavorites` or `updateFavorite` runs.
- **Bare `id`s still work** through the track cache for legacy callers, search hits (whose rows have no contextual path), and `findTrack` lookups (which strip `__trackId` when a contextual `mediaId` misses the cache).
