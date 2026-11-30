// Written by scripts/canon-platforms.ts from the tagged Swift tests; edits are overwritten.
import { ios } from './runners'

/**
 * ios/Tests/AVPlayerAudioTapTests.swift
 *
 * @canon spec-a-consumer-sees-prepare-before-buffers-and-reset-on-stream-change
 */
ios('AVPlayerAudioTapTests › playerDerivesTapTransitionsOnSeekStopEndSwitchReloadAndErrorNotPause', () => {})

/**
 * ios/Tests/AVPlayerAudioTapTests.swift
 *
 * @canon spec-a-tap-attaches-only-while-a-consumer-is-subscribed
 */
ios('AVPlayerAudioTapTests › avPlayerAudioTapAttachesThroughSeamOnlyWhileSubscribedAndDestroysCleanly', () => {})

/**
 * ios/Tests/AVPlayerAudioTapTests.swift
 *
 * @canon spec-tapped-pcm-is-independent-of-player-volume
 */
ios('AVPlayerAudioTapTests › processAudioCapturesFullScalePCMIntoRingBeforeApplyingOutputGain', () => {})

/**
 * ios/Tests/AudioTapHubTests.swift
 *
 * @canon spec-a-tap-attaches-only-while-a-consumer-is-subscribed
 */
ios('AudioTapHubTests › tapAttachesOnlyWhileAConsumerIsSubscribed', () => {})

/**
 * ios/Tests/AudioTapHubTests.swift
 *
 * @canon spec-a-consumer-sees-prepare-before-buffers-and-reset-on-stream-change
 */
ios('AudioTapHubTests › consumerSeesPrepareBeforeBuffersAndResetOnStreamChange', () => {})

/**
 * ios/Tests/AudioTapHubTests.swift
 *
 * @canon spec-a-superseded-stream-cannot-deliver-to-its-successor
 */
ios('AudioTapHubTests › supersededStreamCannotDeliverToItsSuccessor', () => {})

/**
 * ios/Tests/AudioTapHubTests.swift
 *
 * @canon spec-multiple-consumers-share-one-tap
 */
ios('AudioTapHubTests › multipleConsumersShareOneTap', () => {})

/**
 * ios/Tests/AudioTapHubTests.swift
 *
 * @canon spec-an-unsupported-os-reports-unavailable-and-never-attaches
 */
ios('AudioTapHubTests › anUnsupportedOSReportsUnavailableAndNeverAttaches', () => {})

/**
 * ios/Tests/AudioTapHubTests.swift
 *
 * @canon spec-buffers-deliver-off-the-audio-thread-in-order
 */
ios('AudioTapHubTests › buffersDeliverOffTheAudioThreadInOrder', () => {})

/**
 * ios/Tests/AudioTapRingBufferTests.swift
 *
 * @canon spec-a-slow-consumer-drops-overflow-frames-without-blocking-writes
 */
ios('AudioTapRingBufferTests › slowConsumerDropsOverflowFramesWithoutBlockingWrites', () => {})

/**
 * ios/Tests/GenerationMemoTests.swift
 *
 * @canon spec-requests-during-a-run-share-it
 */
ios('GenerationMemoTests › concurrentCallersShareOneComputation', () => {})

/**
 * ios/Tests/GenerationMemoTests.swift
 *
 * @canon spec-a-resolver-is-reused-within-a-generation
 */
ios('GenerationMemoTests › keepsTheValueWithinAGeneration', () => {})

/**
 * ios/Tests/GenerationMemoTests.swift
 *
 * @canon spec-a-new-generation-runs-the-resolver-again
 */
ios('GenerationMemoTests › invalidateComputesAgain', () => {})

/**
 * ios/Tests/GenerationMemoTests.swift
 *
 * @canon spec-a-failed-resolve-is-not-kept
 */
ios('GenerationMemoTests › aFailureIsNotKept', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-playback-that-reaches-the-loop-range-end-goes-back-to-its-start
 */
ios('LoopRangeCaseTests › sharedPlayerCases › playback loops without progress events and keeps looping', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-setting-or-clearing-a-loop-range-never-seeks
 * @canon spec-each-change-of-the-loop-range-is-reported-once
 */
ios('LoopRangeCaseTests › sharedPlayerCases › setting and replacing a range never seeks and the new range loops', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-setting-or-clearing-a-loop-range-never-seeks
 * @canon spec-each-change-of-the-loop-range-is-reported-once
 */
ios('LoopRangeCaseTests › sharedPlayerCases › clearing stops the loop and reports whether a range existed', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-invalid-loop-range-throws-and-keeps-the-range-before-it
 */
ios('LoopRangeCaseTests › sharedPlayerCases › invalid positions throw without replacing an existing Loop Range', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-invalid-loop-range-throws-and-keeps-the-range-before-it
 */
ios('LoopRangeCaseTests › sharedPlayerCases › setting a Loop Range without an Active Track throws', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-invalid-loop-range-throws-and-keeps-the-range-before-it
 */
ios('LoopRangeCaseTests › sharedPlayerCases › setting a Loop Range on a live Active Track throws', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
ios('LoopRangeCaseTests › sharedPlayerCases › an end of 40 seconds loops at the 30 second track end without clamping the range', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
ios('LoopRangeCaseTests › sharedPlayerCases › an end of 30 seconds loops at the 30 second track end without clamping the range', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
ios('LoopRangeCaseTests › sharedPlayerCases › an unknown duration resolves and an unclamped end loops at the track end', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-at-or-past-the-track-end-loops-at-the-track-end
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a range starting beyond the duration never enters and does not loop at track end', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › moving to the next Active Track clears the Loop Range once', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › moving to the previous Active Track clears the Loop Range once', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › skipping to another index clears the Loop Range once', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › replacing the queue clears the Loop Range even with the same track', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › an empty replacement queue clears the Loop Range once', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › loading another Active Track clears the Loop Range once', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-change-of-active-track-clears-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a natural advance after seeking beyond the Loop Range clears it once', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-restore-starts-without-a-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › Restore starts without a Loop Range and emits one clear', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-the-same-active-track-keeps-its-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › skipping to the same Active Track keeps its Loop Range', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-the-same-active-track-keeps-its-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a metadata restamp keeps the Loop Range and does not emit a clear', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › seeking beyond the range is honoured and returning inside resumes looping', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › seeking exactly to the range end plays on without looping', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › seeking before the range permits the lead-in and loops at the end', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-playback-that-reaches-the-loop-range-end-goes-back-to-its-start
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a seek within the range loops at the end', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › relative seeks outside and back inside keep the range', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-seek-is-honoured-and-keeps-the-loop-range
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a remote-control seek outside is honoured and a seek back inside loops', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-of-track-sleep-timer-pauses-at-the-loop-range-end
 */
ios('LoopRangeCaseTests › sharedPlayerCases › the end-of-track sleep timer pauses at an interior Loop Range end', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-loop-range-wins-over-repeat-mode-and-queue-advance
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a Loop Range to the track end wins over repeat mode off', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-loop-range-wins-over-repeat-mode-and-queue-advance
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a Loop Range to the track end wins over repeat mode track', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-loop-range-wins-over-repeat-mode-and-queue-advance
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a Loop Range to the track end wins over repeat mode queue', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-an-end-of-track-sleep-timer-pauses-at-the-loop-range-end
 */
ios('LoopRangeCaseTests › sharedPlayerCases › end-of-track sleep pauses at a Loop Range track end before queue repeat', () => {})

/**
 * ios/Tests/LoopRangeCaseTests.swift (spec/loop-range-cases.json)
 *
 * @canon spec-a-time-based-sleep-timer-keeps-its-deadline-while-the-range-loops
 */
ios('LoopRangeCaseTests › sharedPlayerCases › a time-based sleep timer stays armed while the Loop Range turns', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-pick-moves-to-the-item
 */
ios('NowPlayingButtonRulesTests › queueItemPick_skipsOnTheQueueTheRowWasBuiltFor', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-pick-is-refused-while-its-capability-is-off
 */
ios('NowPlayingButtonRulesTests › queueItemPick_refusedWithTheCapabilityOffOrNoPlayer', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-shuffle-and-repeat-changes-do-not-rebuild-the-now-playing-row
 */
ios('NowPlayingButtonRowTests › sync_returnsNilWhenButtonSetAndFavoriteAreUnchanged', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-favorite-change-replaces-only-the-favorite-button
 */
ios('NowPlayingButtonRowTests › sync_favoriteChangeReplacesOnlyFavoriteButton', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-favorite-change-replaces-only-the-favorite-button
 */
ios('NowPlayingButtonRowTests › sync_favoriteChangeWithoutFavoriteButtonDoesNothing', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-button-set-change-rebuilds-the-now-playing-row
 */
ios('NowPlayingButtonRowTests › sync_rebuildsWhenButtonSetChangesOrReorders', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-button-set-change-rebuilds-the-now-playing-row
 */
ios('NowPlayingButtonRowTests › sync_gateHideClearsOnceAndRestoreRebuildsWithCurrentFavorite', () => {})

/**
 * ios/Tests/NowPlayingButtonRulesTests.swift
 *
 * @canon spec-a-button-set-change-rebuilds-the-now-playing-row
 */
ios('NowPlayingButtonRowTests › reset_forcesNextSyncToRebuild', () => {})

/**
 * ios/Tests/NowPlayingUpdaterTests.swift
 *
 * @canon spec-the-formatter-receives-the-playback-state-with-stall-and-error
 */
ios('NowPlayingUpdaterTests › formatterParamsCarryPlaybackStateStallAndErrorSnapshot', () => {})

/**
 * ios/Tests/NowPlayingUpdaterTests.swift
 *
 * @canon spec-an-empty-formatter-result-restores-the-tracks-own-lines
 */
ios('NowPlayingUpdaterTests › emptyFormatterResultRestoresTrackAndOverrideLines', () => {})

/**
 * ios/Tests/NowPlayingUpdaterTests.swift
 *
 * @canon spec-a-throwing-formatter-restores-the-tracks-own-lines
 */
ios('NowPlayingUpdaterTests › rejectedFormatterPromiseRestoresDefaultLines', () => {})

/**
 * ios/Tests/PageResolverCallbackTests.swift
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
ios('PageResolverCallbackTests › aBrowseCallbackWhoseJSPromiseNeverSettlesFailsWithCallbackError', () => {})

/**
 * ios/Tests/PageResolverCallbackTests.swift
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
ios('PageResolverCallbackTests › aBrowseCallbackWhoseBridgePromiseNeverSettlesFailsWithCallbackError', () => {})

/**
 * ios/Tests/PageResolverCallbackTests.swift
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
ios('PageResolverCallbackTests › aTabsBrowseCallbackThatNeverSettlesFailsWithCallbackError', () => {})

/**
 * ios/Tests/PageResolverCallbackTests.swift
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
ios('PageResolverCallbackTests › aSearchCallbackThatNeverSettlesFailsWithCallbackError', () => {})

/**
 * ios/Tests/PageResolverCallbackTests.swift
 *
 * @canon spec-a-browse-or-search-callback-that-never-answers-fails-after-10-s
 */
ios('PageResolverCallbackTests › aSearchCallbackWhoseBridgePromiseNeverSettlesFailsWithCallbackError', () => {})

/**
 * ios/Tests/PageResolverCallbackTests.swift
 *
 * @canon spec-siris-voice-search-callback-has-no-timeout-of-its-own
 */
ios('PageResolverCallbackTests › sirisVoiceSearchCallbackDoesNotTimeOutBeforeItsIntentDeadline', () => {})

/**
 * ios/Tests/PlayerProgressTests.swift
 *
 * @canon spec-a-recovery-of-on-demand-audio-resumes-where-it-failed
 */
ios('PlayerProgressTests › aReloadOfTheTrackKeepsItsDurationAndReportsWhereItResumes', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-paused-restore-reports-paused-at-once
 */
ios('PlayerRestoreTests › aPausedRestoreOfALiveTrackReportsPausedAtOnceWithoutLoading', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-paused-restore-reports-paused-at-once
 */
ios('PlayerRestoreTests › aPausedRestoreOfAnOnDemandTrackLoadsNothingUntilPlay', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-setup-with-a-session-to-restore-starts-paused
 */
ios('PlaybackRestoreTests › aSetupWithASessionToRestoreNeverRaisesThePlayIntent', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-disabled-persisted-track-is-not-restored
 */
ios('PlaybackRestoreTests › aDisabledPersistedTrackIsNotRestoredAndKeepsTheSetupIntent', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
ios('PlaybackRestoreTests › aRepeatModeChangedDuringExpansionIsKept', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
ios('PlaybackRestoreTests › aRepeatModeSetToOffDuringExpansionIsKept', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
ios('PlaybackRestoreTests › aShuffleChangedDuringExpansionIsKept', () => {})

/**
 * ios/Tests/PlayerRestoreTests.swift
 *
 * @canon spec-a-repeat-mode-or-shuffle-change-during-restore-stands
 */
ios('PlaybackRestoreTests › aShuffleSetToFalseDuringExpansionIsKept', () => {})

/**
 * ios/Tests/PlayerTests.swift
 *
 * @canon spec-a-reconnect-shows-an-advisory-error-and-no-final-one
 */
ios('RetryingErrorTests › retryingError_attachesToCurrentState', () => {})

/**
 * ios/Tests/PlayerTests.swift
 *
 * @canon spec-a-recovery-asks-for-a-fresh-url
 */
ios('PlayWhenReadyTests › true_fromError_triggersReload', () => {})

/**
 * ios/Tests/PlayerTests.swift
 *
 * @canon spec-the-formatter-reruns-when-play-when-ready-changes
 */
ios('MediaStackEffectTests › playDuringPausedLoad_rendersNowPlayingWithPlayWhenReadyTrue', () => {})

/**
 * ios/Tests/PlayerTests.swift
 *
 * @canon spec-the-formatter-reruns-when-play-when-ready-changes
 */
ios('MediaStackEffectTests › pauseInError_rendersNowPlayingWithPlayWhenReadyFalse', () => {})

/**
 * ios/Tests/PlayerTests.swift
 *
 * @canon spec-shuffle-and-repeat-changes-do-not-rebuild-the-now-playing-row
 */
ios('RemoteModeUpdateTests › shuffleAndRepeatChangesPushToRemoteCommandCenter', () => {})

/**
 * ios/Tests/QueueManagerTests.swift
 *
 * @canon spec-next-and-previous-stop-at-the-ends-with-repeat-off
 */
ios('NextTests › sequential_atEnd_repeatOff_returnsNoChange', () => {})

/**
 * ios/Tests/QueueManagerTests.swift
 *
 * @canon spec-next-and-previous-wrap-with-repeat-on-the-queue
 */
ios('NextTests › sequential_atEnd_repeatQueue_wrapsToZero', () => {})

/**
 * ios/Tests/QueueManagerTests.swift
 *
 * @canon spec-next-and-previous-stop-at-the-ends-with-repeat-off
 */
ios('PreviousTests › atBeginning_repeatOff_returnsNoChange', () => {})

/**
 * ios/Tests/QueueManagerTests.swift
 *
 * @canon spec-next-and-previous-wrap-with-repeat-on-the-queue
 */
ios('PreviousTests › atBeginning_repeatQueue_wrapsToLast', () => {})

/**
 * ios/Tests/RemoteCommandControllerTests.swift
 *
 * @canon spec-shuffle-and-repeat-changes-do-not-rebuild-the-now-playing-row
 */
ios('RemoteCommandControllerTests › updateShuffleAndRepeatModesPushToCommandCenter', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-an-overrides-field-wins-and-a-missing-one-keeps-the-base
 */
ios('RequestLayerTests › mergeLetsTheOverrideWinFieldByField', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-headers-and-query-merge-key-by-key
 */
ios('RequestLayerTests › mergeCombinesHeadersAndQueryByKey', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-an-overrides-field-wins-and-a-missing-one-keeps-the-base
 */
ios('RequestLayerTests › anEmptyOverrideChangesNothing', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-layers-static-path-keeps-the-base-path
 */
ios('RequestLayerTests › applyStaticKeepsTheBasePath', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-transform-replaces-its-layers-static-fields
 */
ios('RequestLayerTests › transformsWinCompletelyInOrder', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-cancelled-transform-stays-a-cancellation
 */
ios('RequestLayerTests › aCancelledTransformStaysACancellation', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-resolvesync-wins-over-resolve
 */
ios('RequestLayerTests › mergeResolvedLetsSyncWin', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-media-is-built-from-the-request-layer-then-the-media-layer-then-resolve
 */
ios('RequestLayerTests › theMediaLayerAppliesOverTheRequestLayerAndTheResolvedConfigOverBoth', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-throwing-request-layer-leaves-the-media-layer-and-resolve
 */
ios('RequestLayerTests › aThrowingRequestLayerStillAppliesTheMediaLayerAndTheResolvedConfigToTheBase', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-cancelled-transform-stays-a-cancellation
 */
ios('RequestLayerTests › aCancelledRequestLayerStaysACancellationAndRunsNoLaterLayer', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-throwing-media-transform-keeps-the-request-layer
 */
ios('RequestLayerTests › aThrowingMediaLayerFallsBackToTheRequestLayerAndStillAppliesTheResolvedConfig', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-cancelled-transform-stays-a-cancellation
 */
ios('RequestLayerTests › aCancelledMediaLayerStaysACancellationAndRunsNoResolve', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-throwing-media-resolve-keeps-the-layers
 */
ios('RequestLayerTests › aThrowingResolveFallsBackToTheMediaLayer', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-cancelled-media-resolve-stays-a-cancellation
 */
ios('RequestLayerTests › aCancelledResolveStaysACancellation', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-a-throwing-request-layer-leaves-the-artwork-layer
 */
ios('RequestLayerTests › aThrowingRequestLayerLeavesTheArtworkConfigOverTheBase', () => {})

/**
 * ios/Tests/RequestLayerTests.swift
 *
 * @canon spec-an-artwork-layers-static-path-replaces-the-artworks-path
 */
ios('RequestLayerTests › artworkStaticFieldsMergeOverTheBasePathIncluded', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
ios('RequestPipelineCallbackTests › aMediaTransformThatNeverSettlesFallsBackToTheRequestLayer', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
ios('RequestPipelineCallbackTests › aSyncMediaTransformThatNeverSettlesFallsBackToTheRequestLayer', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
ios('RequestPipelineCallbackTests › aMediaResolveThatNeverSettlesFallsBackToTheLayeredConfig', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
ios('RequestPipelineCallbackTests › aBrowseTransformThatNeverSettlesFailsTheBrowse', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-throwing-browse-transform-fails-the-browse-with-callback-error
 */
ios('RequestPipelineCallbackTests › aThrowingBrowseTransformFailsTheBrowse', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
ios('RequestPipelineCallbackTests › aSearchTransformThatNeverSettlesFailsTheSearch', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-transform-or-resolve-that-never-answers-falls-back-after-10-s
 */
ios('RequestPipelineCallbackTests › anArtworkTransformThatNeverSettlesLeavesNoArtwork', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
ios('RequestPipelineCallbackTests › aRequestResolverThatNeverSettlesFailsTheBrowse', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
ios('RequestPipelineCallbackTests › aBrowseResolverThatNeverSettlesFailsTheBrowse', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
ios('RequestPipelineCallbackTests › aRequestResolverThatNeverSettlesLeavesMediaToTheMediaLayer', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-layer-resolver-that-never-answers-fails-its-request-after-10-s
 */
ios('RequestPipelineCallbackTests › aTimedOutLayerResolverIsNotKeptSoTheNextRequestRetries', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-throwing-request-layer-leaves-the-artwork-layer
 */
ios('RequestPipelineCallbackTests › artworkKeepsTheArtworkConfigWhenTheRequestResolverThrows', () => {})

/**
 * ios/Tests/RequestPipelineCallbackTests.swift
 *
 * @canon spec-a-cancelled-media-resolve-stays-a-cancellation
 */
ios('RequestPipelineCallbackTests › aLoadCancelledDuringMediaResolveSkipsTheLayers', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
 */
ios('RequestPipelineLayerTests › aThrowingBrowseResolverLeavesTheRequestLayerToARelativeMediaSrc', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
 */
ios('RequestPipelineLayerTests › aThrowingBrowseResolverLeavesTheRequestLayerToArtwork', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-throwing-browse-resolver-leaves-the-request-layer-to-media-and-search
 */
ios('RequestPipelineLayerTests › aThrowingBrowseResolverLeavesTheRequestLayerToSearch', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
 */
ios('RequestPipelineLayerTests › aSilentBrowseResolverDoesNotHoldARelativeMediaSrc', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
 */
ios('RequestPipelineLayerTests › aSilentBrowseResolverDoesNotHoldNowPlayingArtwork', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-browse-resolver-that-never-answers-does-not-hold-media-and-search
 */
ios('RequestPipelineLayerTests › aSilentBrowseResolverDoesNotHoldSearch', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error
 */
ios('RequestPipelineLayerTests › aThrowingBrowseResolverStillFailsABrowse', () => {})

/**
 * ios/Tests/RequestPipelineLayerTests.swift
 *
 * @canon spec-a-throwing-layer-resolver-fails-the-browse-with-callback-error
 */
ios('RequestPipelineLayerTests › theRequestResolversErrorWinsWhenBothFail', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-load-that-never-played-gives-up-12-s-after-its-first-failure
 */
ios('RetryCaseTests › runs › a dead address that never played gives up 12 s after its first failure', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-load-that-played-gives-up-120-s-after-its-audio-stops
 * @canon spec-the-wait-after-silent-connections-grows-to-5-s
 */
ios('RetryCaseTests › runs › a stream that played and whose server is gone gives up after 120 s of silence, the backoff capped at 5 s', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-connection-that-delivered-audio-reconnects-with-no-backoff
 */
ios('RetryCaseTests › runs › a stream that closes every 10 s reconnects at once and keeps playing past 120 s', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-stall-gives-up-at-its-deadline-without-another-failure
 */
ios('RetryCaseTests › runs › a stall that no connection end follows still gives up 120 s into its silence', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-silence-ends-only-after-5-s-of-unbroken-audio
 */
ios('RetryCaseTests › runs › 4.9 s of audio leaves a silence\'s deadline where it was, and 5 s ends the silence', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-the-wait-after-silent-connections-grows-to-5-s
 */
ios('RetryCaseTests › runs › the backoff grows with each connection that delivers nothing and starts over after one that delivers audio', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-time-offline-counts-toward-the-silence
 */
ios('RetryCaseTests › runs › offline during the silence of a played stream: the time counts, and the connect goes out when the network returns', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-time-offline-does-not-spend-the-first-connect-budget
 */
ios('RetryCaseTests › runs › offline before a load ever played: the first-connect clock restarts at the next online failure, and the silence still counts', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-dropped-play-intent-clears-the-deadline
 */
ios('RetryCaseTests › runs › a play intent that goes down clears the deadline, and one that comes up starts a new silence', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-new-load-starts-the-budgets-over
 */
ios('RetryCaseTests › runs › a new load starts over: the short budget again, and the first backoff', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 */
ios('RetryCaseTests › runs › maxRetries 2 gives up on the third connection in a row that delivers nothing', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 * @canon spec-connects-start-at-least-1-s-apart
 */
ios('RetryCaseTests › runs › maxRetries counts in a row: a connection that delivers audio starts the count over, one that ends offline leaves it', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-new-load-starts-the-budgets-over
 */
ios('RetryCaseTests › runs › a restart after giving up is a new load: the waits and the deadline start over', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-the-network-returning-drops-the-wait
 */
ios('RetryCaseTests › runs › back online, the next connect goes out at once: what remains of the backoff is dropped', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-a-silence-ends-only-after-5-s-of-unbroken-audio
 */
ios('RetryCaseTests › runs › a stream that closes every 5 s, audible 4.2 s of each, gives up 120 s after its load: no run reaches 5 s', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-max-retries-counts-connections-in-a-row-that-delivered-nothing
 */
ios('RetryCaseTests › runs › maxRetries 0 on a stream that played: a drop reconnects once, and that connection delivering nothing gives up', () => {})

/**
 * ios/Tests/RetryCaseTests.swift (spec/retry-cases.json)
 *
 * @canon spec-time-offline-does-not-spend-the-first-connect-budget
 */
ios('RetryCaseTests › runs › before a load ever played, a blip offline drops the 12 s deadline until the next online failure', () => {})

/**
 * ios/Tests/RetryLoopTests.swift
 *
 * @canon spec-an-error-that-cannot-be-retried-is-final-at-once
 */
ios('RetryLoopHandleErrorTests › aNonRetryableErrorSurfacesAtOnce', () => {})

/**
 * ios/Tests/RetryLoopTests.swift
 *
 * @canon spec-an-error-that-cannot-be-retried-is-final-at-once
 */
ios('RetryLoopHandleErrorTests › aDisabledPolicySurfacesAtOnce', () => {})

/**
 * ios/Tests/SectionScopeTests.swift
 *
 * @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate
 */
ios('SectionScopeTests › flatIndexPinsTheTappedSection', () => {})

/**
 * ios/Tests/SectionScopeTests.swift
 *
 * @canon spec-a-stale-position-starts-at-the-first-copy
 */
ios('SectionScopeTests › staleIndexFallsBackToTheFirstIdentityMatch', () => {})

/**
 * ios/Tests/SectionScopeTests.swift
 *
 * @canon spec-a-tap-queues-the-playable-tracks-of-its-section
 */
ios('SectionScopeTests › queuesThePlayableTracksOfTheTappedSection', () => {})

/**
 * ios/Tests/SectionScopeTests.swift
 *
 * @canon spec-the-tapped-position-picks-the-copy-of-a-duplicate
 */
ios('SectionScopeTests › thePinnedCopyIsTheSelectedOne', () => {})

/**
 * ios/Tests/TrackSelectorTests.swift
 *
 * @canon spec-a-stamped-tap-with-no-exact-match-queues-its-section-again
 */
ios('ContextualPathQueueReuseTests › indexStampedPathNotInQueue_reExpandsInsteadOfIdentitySkip', () => {})

/**
 * ios/Tests/TrackSelectorTests.swift
 *
 * @canon spec-a-stamped-tap-on-the-playing-track-moves-to-it
 */
ios('ContextualPathQueueReuseTests › indexStampedPathOfThePlayingTrack_skipsToItAfterThePageMovedIt', () => {})

/**
 * ios/Tests/TrackSelectorTests.swift
 *
 * @canon spec-a-tapped-track-gone-from-the-page-plays-alone
 */
ios('ContextualPathExpansionTests › expansionReturnsNil_fallsBackToLoadTrack', () => {})
