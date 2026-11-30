// Written by scripts/canon-platforms.ts from the tagged Kotlin tests; edits are overwritten.
import { android } from './runners'

/**
 * android/src/test/java/com/audiobrowser/NavigateTrackTest.kt
 *
 * @canon spec-a-tapped-track-gone-from-the-page-plays-alone
 */
android('NavigateTrackTest › a track whose contextual path does not expand plays alone', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerBuildApiRequestTest.kt
 *
 * @canon spec-a-layers-static-path-keeps-the-base-path
 */
android('BrowserManagerBuildApiRequestTest › a layer\'s static path does not override the base path', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerBuildApiRequestTest.kt
 *
 * @canon spec-headers-and-query-merge-key-by-key
 */
android('BrowserManagerBuildApiRequestTest › headers merge across layers with later layers winning', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerBuildApiRequestTest.kt
 *
 * @canon spec-a-throwing-browse-transform-fails-the-browse-with-callback-error
 */
android('BrowserManagerBuildApiRequestTest › a route transform that throws fails with callback-error', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error
 */
android('BrowserManagerCallbackErrorTest › a request resolver that rejects fails with callback-error', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error
 */
android('BrowserManagerCallbackErrorTest › a browse resolver that throws fails with callback-error', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
android('BrowserManagerCallbackErrorTest › a browse callback whose JS promise never settles fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
android('BrowserManagerCallbackErrorTest › a browse callback whose bridge promise never settles fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
android('BrowserManagerCallbackErrorTest › a tabs browse callback that never settles fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
android('BrowserManagerCallbackErrorTest › a search callback whose JS promise never settles fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerCallbackErrorTest.kt
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
android('BrowserManagerCallbackErrorTest › a search callback whose bridge promise never settles fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerLayerResolutionTest.kt
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
android('BrowserManagerLayerResolutionTest › a requestResolver that never answers fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerLayerResolutionTest.kt
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
android('BrowserManagerLayerResolutionTest › a browseResolver that never answers fails with callback-error at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerLayerResolutionTest.kt
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
android('BrowserManagerLayerResolutionTest › resolveMediaUrl falls back to the media layer when requestResolver never answers', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerLayerResolutionTest.kt
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
android('BrowserManagerLayerResolutionTest › a timed-out layer resolver is not kept, so the next request retries', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerLayerResolutionTest.kt
 *
 * @canon bug-requests-during-a-run-each-start-one-on-android
 */
android.fails('BrowserManagerLayerResolutionTest › requests that arrive while a resolver runs share its run', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerSearchFailureTest.kt
 *
 * @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
 */
android('BrowserManagerSearchFailureTest › a browseResolver that never answers does not hold search', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerTest.kt
 *
 * @canon spec-a-tap-queues-the-playable-tracks-of-its-section
 */
android('BrowserManagerTest › expandQueueFromContextualPath scopes the queue to the tapped section', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserManagerTest.kt
 *
 * @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate
 */
android('BrowserManagerTest › expandQueueFromContextualPath pins the tapped copy of a duplicate identity', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-media-is-built-from-the-request-layer-then-the-media-layer-then-resolve
 */
android('BrowserUrlResolutionTest › resolveMediaUrl runs media resolve after the media transform, and its config wins', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-media-is-built-from-the-request-layer-then-the-media-layer-then-resolve
 */
android('BrowserUrlResolutionTest › resolveMediaUrl applies the request layer, then the media transform, then resolve', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
android('BrowserUrlResolutionTest › resolveMediaUrl falls back to the layered config when media resolveSync never answers', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-throwing-request-layer-leaves-the-media-layer-and-resolve
 */
android('BrowserUrlResolutionTest › resolveMediaUrl falls back to the layered config when the requestResolver throws', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-failed-resolve-is-not-kept
 */
android('BrowserUrlResolutionTest › resolveMediaUrl uses the requestResolver again once it recovers', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
 */
android('BrowserUrlResolutionTest › a throwing browseResolver leaves the request layer to a relative media src', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
 */
android('BrowserUrlResolutionTest › a throwing browseResolver leaves the request layer to artwork', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
 */
android('BrowserUrlResolutionTest › a browseResolver that never answers does not hold a relative media src', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
 */
android('BrowserUrlResolutionTest › a browseResolver that never answers does not hold now-playing artwork', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-throwing-request-layer-leaves-the-artwork-layer
 */
android('BrowserUrlResolutionTest › a throwing requestResolver leaves the artwork config\'s headers to unattributed artwork', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-throwing-request-layer-leaves-the-artwork-layer
 */
android('BrowserUrlResolutionTest › resolveArtworkUrl keeps the artwork config when the requestResolver throws', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
android('BrowserUrlResolutionTest › resolveArtworkUrl gives no artwork when artwork resolveSync never answers', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/BrowserUrlResolutionTest.kt
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
android('BrowserUrlResolutionTest › resolveArtworkUrl gives no artwork when the artwork transformSync never answers', () => {})

/**
 * android/src/test/java/com/audiobrowser/browser/SectionScopeTest.kt
 *
 * @canon spec-a-stale-position-starts-at-the-first-copy
 */
android('SectionScopeTest › stale index falls back to the first identity match', () => {})

/**
 * android/src/test/java/com/audiobrowser/extension/TappedTrackTest.kt
 *
 * @canon spec-a-stamped-tap-with-no-exact-match-queues-its-section-again
 */
android('TappedTrackTest › index-stamped path with no exact match misses instead of identity-skipping', () => {})

/**
 * android/src/test/java/com/audiobrowser/extension/TappedTrackTest.kt
 *
 * @canon spec-a-stamped-tap-on-the-playing-track-moves-to-it
 */
android('TappedTrackTest › index-stamped path with no exact match finds the playing track by identity', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-an-overrides-field-wins-and-a-missing-one-keeps-the-base
 */
android('RequestConfigBuilderTest › mergeConfig should override base with specific values', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-an-overrides-field-wins-and-a-missing-one-keeps-the-base
 */
android('RequestConfigBuilderTest › mergeConfig should preserve base values when override is null', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-headers-and-query-merge-key-by-key
 */
android('RequestConfigBuilderTest › mergeConfig should merge headers and query parameters', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-resolvesync-wins-over-resolve
 */
android('RequestConfigBuilderTest › resolveConfig merges resolveSync\'s config over resolve\'s', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
android('RequestConfigBuilderTest › a resolve that never answers fails at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-an-async-transform-runs-before-transformsync
 */
android('RequestConfigBuilderTest › applyTransforms hands transformSync the config transform returned', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
android('RequestConfigBuilderTest › a transform that never answers fails at FALLBACK_TIMEOUT', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-a-layers-static-path-keeps-the-base-path
 */
android('RequestConfigBuilderTest › mergeConfig TransformableRequestConfig carries the base path over a static layer path', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-a-throwing-media-transform-keeps-the-request-layer
 */
android('RequestConfigBuilderTest › mergeConfigOrBase MediaRequestConfig skips a layer whose transform throws', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-a-cancelled-transform-stays-a-cancellation
 */
android('RequestConfigBuilderTest › a transform cancelled while JS is silent hands back no config', () => {})

/**
 * android/src/test/java/com/audiobrowser/http/RequestConfigBuilderTest.kt
 *
 * @canon spec-a-cancelled-media-resolve-stays-a-cancellation
 */
android('RequestConfigBuilderTest › a media resolve cancelled while JS is silent hands back no config', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/ControllerPickHandBackTest.kt
 *
 * @canon spec-the-apps-queue-change-after-a-pick-stands
 */
android('ControllerPickHandBackTest › a new queue from the app after a car\'s pick completes stands', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/ControllerPickHandBackTest.kt
 *
 * @canon spec-the-apps-queue-change-after-a-pick-stands
 */
android('ControllerPickHandBackTest › a skip by the app after a car\'s pick completes stands', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/ControllerPickHandBackTest.kt
 *
 * @canon spec-the-apps-queue-change-after-a-pick-stands
 */
android('ControllerPickHandBackTest › an add by the app after a car\'s pick completes stands, and stays at the pick', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/ControllerPickHandBackTest.kt
 *
 * @canon spec-the-apps-queue-change-after-a-pick-stands
 */
android('ControllerPickHandBackTest › a remove by the app after a car\'s pick completes stands, and stays at the pick', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/ControllerPickHandBackTest.kt
 *
 * @canon spec-the-apps-queue-change-after-a-pick-stands
 */
android('ControllerPickHandBackTest › a move by the app after a car\'s pick completes stands, and stays at the pick', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/ControllerPickHandBackTest.kt
 *
 * @canon spec-the-apps-queue-change-after-a-pick-stands
 */
android('ControllerPickHandBackTest › a new queue from the app after a car\'s play from another list completes stands', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-playback-that-reaches-the-loop-range-end-goes-back-to-its-start
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › playback loops without progress events and keeps looping', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-setting-or-clearing-a-loop-range-never-seeks
 * @canon spec-each-change-of-the-loop-range-is-reported-once
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › setting and replacing a range never seeks and the new range loops', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-setting-or-clearing-a-loop-range-never-seeks
 * @canon spec-each-change-of-the-loop-range-is-reported-once
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › clearing stops the loop and reports whether a range existed', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-invalid-loop-range-throws-and-keeps-the-range-before-it
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › invalid positions throw without replacing an existing Loop Range', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-invalid-loop-range-throws-and-keeps-the-range-before-it
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › setting a Loop Range without an Active Track throws', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-invalid-loop-range-throws-and-keeps-the-range-before-it
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › setting a Loop Range on a live Active Track throws', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › an end of 40 seconds loops at the 30 second track end without clamping the range', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › an end of 30 seconds loops at the 30 second track end without clamping the range', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › an unknown duration resolves and an unclamped end loops at the track end', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a range starting beyond the duration never enters and does not loop at track end', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › moving to the next Active Track clears the Loop Range once', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › moving to the previous Active Track clears the Loop Range once', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › skipping to another index clears the Loop Range once', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › replacing the queue clears the Loop Range even with the same track', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › an empty replacement queue clears the Loop Range once', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › loading another Active Track clears the Loop Range once', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a natural advance after seeking beyond the Loop Range clears it once', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-restore-starts-without-a-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › Restore starts without a Loop Range and emits one clear', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-the-same-active-track-keeps-its-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › skipping to the same Active Track keeps its Loop Range', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-the-same-active-track-keeps-its-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a metadata restamp keeps the Loop Range and does not emit a clear', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › seeking beyond the range is honoured and returning inside resumes looping', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › seeking exactly to the range end plays on without looping', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › seeking before the range permits the lead-in and loops at the end', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-playback-that-reaches-the-loop-range-end-goes-back-to-its-start
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a seek within the range loops at the end', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › relative seeks outside and back inside keep the range', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a remote-control seek outside is honoured and a seek back inside loops', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-remote-output-clears-and-rejects-a-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a Loop Range cannot be set on a Remote Output', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-remote-output-clears-and-rejects-a-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › switching to Cast clears a Loop Range and a handback allows looping again', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-remote-output-clears-and-rejects-a-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › switching to Sonos clears a Loop Range and rejects another until handback', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-remote-output-clears-and-rejects-a-loop-range
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › cancelling a pending Remote Output handover preserves local looping', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-of-track-sleep-timer-pauses-at-the-loop-range-end
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › the end-of-track sleep timer pauses at an interior Loop Range end', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-loop-range-wins-over-repeat-mode-and-queue-advance
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a Loop Range to the track end wins over repeat mode off', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-loop-range-wins-over-repeat-mode-and-queue-advance
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a Loop Range to the track end wins over repeat mode track', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-loop-range-wins-over-repeat-mode-and-queue-advance
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a Loop Range to the track end wins over repeat mode queue', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-of-track-sleep-timer-pauses-at-the-loop-range-end
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › end-of-track sleep pauses at a Loop Range track end before queue repeat', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/LoopRangeCaseTest.kt (spec/loop-range-cases.json)
 *
 * @canon spec-a-time-based-sleep-timer-keeps-its-deadline-while-the-range-loops
 */
android('LoopRangeCaseTest › the real Player satisfies the shared Loop Range contract › a time-based sleep timer stays armed while the Loop Range turns', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/MediaUrlReloadTest.kt
 *
 * @canon spec-a-recovery-asks-for-a-fresh-url
 */
android('MediaUrlReloadTest › a reload after an error resolves the url afresh', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/NowPlayingPlayWhenReadyTest.kt
 *
 * @canon spec-the-formatter-reruns-when-play-when-ready-changes
 */
android('NowPlayingPlayWhenReadyTest › playing during a paused load re-runs the formatter with playWhenReady true', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/NowPlayingPlayWhenReadyTest.kt
 *
 * @canon spec-the-formatter-reruns-when-play-when-ready-changes
 */
android('NowPlayingPlayWhenReadyTest › pausing in error re-runs the formatter with playWhenReady false', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/NowPlayingUpdaterTest.kt
 *
 * @canon spec-an-empty-formatter-result-restores-the-tracks-own-lines
 */
android('NowPlayingUpdaterTest › a formatter that stops customizing restores the default', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/NowPlayingUpdaterTest.kt
 *
 * @canon spec-a-throwing-formatter-restores-the-tracks-own-lines
 */
android('NowPlayingUpdaterTest › a throwing formatter after a result restores the default', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/NowPlayingUpdaterTest.kt
 *
 * @canon spec-the-formatter-receives-the-playback-state-with-stall-and-error
 */
android('NowPlayingUpdaterTest › formatter params carry surface state', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-paused-restore-reports-paused-at-once
 */
android('PlayerRestoreTest › a paused restore reports paused', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-setup-with-a-session-to-restore-starts-paused
 */
android('PlayerRestoreTest › a setup asking to play restores paused, with no intent raised on the way', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-disabled-persisted-track-is-not-restored
 */
android('PlayerRestoreTest › a disabled persisted track is not restored and keeps the setup intent', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
android('PlayerRestoreTest › a repeat mode changed during the expansion is kept', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
android('PlayerRestoreTest › a repeat mode set to off during the expansion is kept', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
android('PlayerRestoreTest › a shuffle change during the expansion is kept', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
android('PlayerRestoreTest › shuffle turned off during the expansion is kept', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRestoreTest.kt
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
android('PlayerRestoreTest › a controller repeat or shuffle change during the expansion is kept', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRetryTest.kt
 *
 * @canon spec-a-player-that-gave-up-stays-in-error-when-the-network-returns
 */
android('PlayerRetryTest › a player that gave up stays stopped when the network returns', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/PlayerRetryTest.kt
 *
 * @canon spec-an-error-that-cannot-be-retried-is-final-at-once
 */
android('PlayerRetryTest › with retry off, a stuck engine ends in the stalled error', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/QueueItemPickTest.kt
 *
 * @canon spec-a-pick-moves-to-the-item
 */
android('QueueItemPickTest › a pick of another item moves the queue by default', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/QueueItemPickTest.kt
 *
 * @canon spec-a-pick-is-refused-while-its-capability-is-off
 */
android('QueueItemPickTest › a pick past the end of the queue leaves it where it was', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/QueueItemPickTest.kt
 *
 * @canon spec-the-apps-skip-works-while-the-capability-is-off
 */
android('QueueItemPickTest › the app\'s own skip moves the queue while the capability is off', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-load-that-never-played-gives-up-12-s-after-its-first-failure
 */
android('RetryCaseTest › runs › a dead address that never played gives up 12 s after its first failure', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-load-that-played-gives-up-120-s-after-its-audio-stops
 * @canon spec-the-wait-after-silent-connections-grows-to-5-s
 */
android('RetryCaseTest › runs › a stream that played and whose server is gone gives up after 120 s of silence, the backoff capped at 5 s', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-connection-that-delivered-audio-reconnects-with-no-backoff
 */
android('RetryCaseTest › runs › a stream that closes every 10 s reconnects at once and keeps playing past 120 s', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-stall-gives-up-at-its-deadline-without-another-failure
 */
android('RetryCaseTest › runs › a stall that no connection end follows still gives up 120 s into its silence', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-silence-ends-only-after-5-s-of-unbroken-audio
 */
android('RetryCaseTest › runs › 4.9 s of audio leaves a silence\'s deadline where it was, and 5 s ends the silence', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-the-wait-after-silent-connections-grows-to-5-s
 */
android('RetryCaseTest › runs › the backoff grows with each connection that delivers nothing and starts over after one that delivers audio', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-time-offline-counts-toward-the-silence
 */
android('RetryCaseTest › runs › offline during the silence of a played stream: the time counts, and the connect goes out when the network returns', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-time-offline-does-not-spend-the-first-connect-budget
 */
android('RetryCaseTest › runs › offline before a load ever played: the first-connect clock restarts at the next online failure, and the silence still counts', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-dropped-play-intent-clears-the-deadline
 */
android('RetryCaseTest › runs › a play intent that goes down clears the deadline, and one that comes up starts a new silence', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-new-load-starts-the-budgets-over
 */
android('RetryCaseTest › runs › a new load starts over: the short budget again, and the first backoff', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 */
android('RetryCaseTest › runs › maxRetries 2 gives up on the third connection in a row that delivers nothing', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 * @canon spec-connects-start-at-least-1-s-apart
 */
android('RetryCaseTest › runs › maxRetries counts in a row: a connection that delivers audio starts the count over, one that ends offline leaves it', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-new-load-starts-the-budgets-over
 */
android('RetryCaseTest › runs › a restart after giving up is a new load: the waits and the deadline start over', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-the-network-returning-drops-the-wait
 */
android('RetryCaseTest › runs › back online, the next connect goes out at once: what remains of the backoff is dropped', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-silence-ends-only-after-5-s-of-unbroken-audio
 */
android('RetryCaseTest › runs › a stream that closes every 5 s, audible 4.2 s of each, gives up 120 s after its load: no run reaches 5 s', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 */
android('RetryCaseTest › runs › maxRetries 0 on a stream that played: a drop reconnects once, and that connection delivering nothing gives up', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-time-offline-does-not-spend-the-first-connect-budget
 */
android('RetryCaseTest › runs › before a load ever played, a blip offline drops the 12 s deadline until the next online failure', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-load-that-never-played-gives-up-12-s-after-its-first-failure
 */
android('RetryLoopCaseTest › runs › a dead address that never played gives up 12 s after its first failure', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-load-that-played-gives-up-120-s-after-its-audio-stops
 * @canon spec-the-wait-after-silent-connections-grows-to-5-s
 */
android('RetryLoopCaseTest › runs › a stream that played and whose server is gone gives up after 120 s of silence, the backoff capped at 5 s', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-connection-that-delivered-audio-reconnects-with-no-backoff
 */
android('RetryLoopCaseTest › runs › a stream that closes every 10 s reconnects at once and keeps playing past 120 s', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-stall-gives-up-at-its-deadline-without-another-failure
 */
android('RetryLoopCaseTest › runs › a stall that no connection end follows still gives up 120 s into its silence', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-silence-ends-only-after-5-s-of-unbroken-audio
 */
android('RetryLoopCaseTest › runs › 4.9 s of audio leaves a silence\'s deadline where it was, and 5 s ends the silence', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-the-wait-after-silent-connections-grows-to-5-s
 */
android('RetryLoopCaseTest › runs › the backoff grows with each connection that delivers nothing and starts over after one that delivers audio', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-time-offline-counts-toward-the-silence
 */
android('RetryLoopCaseTest › runs › offline during the silence of a played stream: the time counts, and the connect goes out when the network returns', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-time-offline-does-not-spend-the-first-connect-budget
 */
android('RetryLoopCaseTest › runs › offline before a load ever played: the first-connect clock restarts at the next online failure, and the silence still counts', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-dropped-play-intent-clears-the-deadline
 */
android('RetryLoopCaseTest › runs › a play intent that goes down clears the deadline, and one that comes up starts a new silence', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-new-load-starts-the-budgets-over
 */
android('RetryLoopCaseTest › runs › a new load starts over: the short budget again, and the first backoff', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 */
android('RetryLoopCaseTest › runs › maxRetries 2 gives up on the third connection in a row that delivers nothing', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 * @canon spec-connects-start-at-least-1-s-apart
 */
android('RetryLoopCaseTest › runs › maxRetries counts in a row: a connection that delivers audio starts the count over, one that ends offline leaves it', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-new-load-starts-the-budgets-over
 */
android('RetryLoopCaseTest › runs › a restart after giving up is a new load: the waits and the deadline start over', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-the-network-returning-drops-the-wait
 */
android('RetryLoopCaseTest › runs › back online, the next connect goes out at once: what remains of the backoff is dropped', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-a-silence-ends-only-after-5-s-of-unbroken-audio
 */
android('RetryLoopCaseTest › runs › a stream that closes every 5 s, audible 4.2 s of each, gives up 120 s after its load: no run reaches 5 s', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 */
android('RetryLoopCaseTest › runs › maxRetries 0 on a stream that played: a drop reconnects once, and that connection delivering nothing gives up', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryLoopCaseTest.kt (spec/retry-cases.json)
 *
 * @canon spec-time-offline-does-not-spend-the-first-connect-budget
 */
android('RetryLoopCaseTest › runs › before a load ever played, a blip offline drops the 12 s deadline until the next online failure', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/RetryMaskingTest.kt
 *
 * @canon spec-a-reconnect-shows-an-advisory-error-and-no-final-one
 */
android('RetryMaskingTest › the loop reconnects, and its idle engine and error reach no surface', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/SessionPlayTest.kt
 *
 * @canon spec-an-apps-handler-replaces-the-default-action
 */
android('SessionPlayTest › an app\'s play handler takes a session play once and nothing plays', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/SkipInPlaceTest.kt
 *
 * @canon spec-a-pick-in-error-loads-the-picked-item
 */
android('SkipInPlaceTest › a controller\'s pick of a queue item after a failed load loads it', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/SkipInPlaceTest.kt
 *
 * @canon spec-a-controllers-next-after-a-failed-load-loads-the-next-item
 */
android('SkipInPlaceTest › a controller\'s skip to the next item after a failed load loads it, the session not kept alive', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/TappedListQueueTest.kt
 *
 * @canon spec-a-tap-queues-the-list-it-was-tapped-in
 */
android('TappedListQueueTest › a tap on a row queues that row\'s list after another list re-keyed the track', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/TappedListQueueTest.kt
 *
 * @canon spec-a-tap-queues-the-list-it-was-tapped-in
 */
android('TappedListQueueTest › a tap on an already-subscribed list queues its own list after playing the same track from another list', () => {})

/**
 * android/src/test/java/com/audiobrowser/player/TappedListQueueTest.kt
 *
 * @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate
 */
android('TappedListQueueTest › tapping the second copy of a duplicate track with an id queues that copy\'s section and index', () => {})
