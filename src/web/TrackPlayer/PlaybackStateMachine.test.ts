import { describe, expect, it } from 'vitest'
import type { PlaybackState } from '../../features'
import { nextPlaybackState } from './PlaybackStateMachine'

// Ported from the native truth tables (ios/Tests/PlaybackStateMachineTests.swift,
// android/.../PlaybackStateMachineTest.kt) so web stays behaviourally in sync.
const ALL_STATES: PlaybackState[] = [
  'none',
  'ready',
  'playing',
  'paused',
  'stopped',
  'loading',
  'buffering',
  'error',
  'ended'
]

describe('nextPlaybackState', () => {
  describe('unconditional events — always produce their target state', () => {
    it('trackLoading → loading from any state', () => {
      for (const state of ALL_STATES) {
        expect(nextPlaybackState(state, { type: 'trackLoading' })).toBe(
          'loading'
        )
      }
    })

    it('trackEndedNaturally → ended from any state', () => {
      for (const state of ALL_STATES) {
        expect(nextPlaybackState(state, { type: 'trackEndedNaturally' })).toBe(
          'ended'
        )
      }
    })

    it('waiting → buffering from any state', () => {
      for (const state of ALL_STATES) {
        expect(nextPlaybackState(state, { type: 'waiting' })).toBe('buffering')
      }
    })

    it('playing → playing from any state', () => {
      for (const state of ALL_STATES) {
        expect(nextPlaybackState(state, { type: 'playing' })).toBe('playing')
      }
    })
  })

  describe('loadSeekCompleted — the settle after a load', () => {
    it('from loading → ready', () => {
      expect(
        nextPlaybackState('loading', {
          type: 'loadSeekCompleted',
          playWhenReady: false
        })
      ).toBe('ready')
    })

    it('from buffering → ready', () => {
      // every load now passes through buffering, so that is where the settle
      // usually arrives
      expect(
        nextPlaybackState('buffering', {
          type: 'loadSeekCompleted',
          playWhenReady: false
        })
      ).toBe('ready')
    })

    it('from any other state → suppressed', () => {
      for (const state of ALL_STATES.filter(
        (s) => s !== 'loading' && s !== 'buffering'
      )) {
        expect(
          nextPlaybackState(state, {
            type: 'loadSeekCompleted',
            playWhenReady: false
          })
        ).toBeNull()
      }
    })

    it('suppressed while playWhenReady — ready is a transient before playing', () => {
      // Android suppresses STATE_READY the same way; emitting it flashes a
      // settled, non-loading state mid-startup
      for (const state of ['loading', 'buffering'] as const) {
        expect(
          nextPlaybackState(state, {
            type: 'loadSeekCompleted',
            playWhenReady: true
          })
        ).toBeNull()
      }
    })
  })

  describe('paused — conditional on current state and hasAsset', () => {
    it('from stopped → suppressed', () => {
      expect(
        nextPlaybackState('stopped', { type: 'paused', hasAsset: true })
      ).toBeNull()
      expect(
        nextPlaybackState('stopped', { type: 'paused', hasAsset: false })
      ).toBeNull()
    })

    it('from error → suppressed (preserves the error)', () => {
      expect(
        nextPlaybackState('error', { type: 'paused', hasAsset: true })
      ).toBeNull()
      expect(
        nextPlaybackState('error', { type: 'paused', hasAsset: false })
      ).toBeNull()
    })

    it('without an asset → none from states other than stopped/error', () => {
      for (const state of ALL_STATES.filter(
        (s) => s !== 'stopped' && s !== 'error'
      )) {
        expect(
          nextPlaybackState(state, { type: 'paused', hasAsset: false })
        ).toBe('none')
      }
    })

    it('with an asset → paused from states other than stopped/error', () => {
      for (const state of ALL_STATES.filter(
        (s) => s !== 'stopped' && s !== 'error'
      )) {
        expect(
          nextPlaybackState(state, { type: 'paused', hasAsset: true })
        ).toBe('paused')
      }
    })
  })

  describe('bufferingSufficient — suppressed from terminal states and playing', () => {
    const suppressed: PlaybackState[] = ['playing', 'ended', 'stopped', 'error']

    it('from playing → suppressed', () => {
      expect(
        nextPlaybackState('playing', {
          type: 'bufferingSufficient',
          playWhenReady: false
        })
      ).toBeNull()
    })

    // Shaka's post-error unload emits buffering events without the stopped
    // dispatch gate; drifting error → ready would silently clear the error
    // the UI is rendering with nothing recovered. Same guard as iOS/Android.
    it('from error → suppressed (preserves the error)', () => {
      expect(
        nextPlaybackState('error', {
          type: 'bufferingSufficient',
          playWhenReady: false
        })
      ).toBeNull()
    })

    it('from ended → suppressed', () => {
      expect(
        nextPlaybackState('ended', {
          type: 'bufferingSufficient',
          playWhenReady: false
        })
      ).toBeNull()
    })

    it('from stopped → suppressed', () => {
      expect(
        nextPlaybackState('stopped', {
          type: 'bufferingSufficient',
          playWhenReady: false
        })
      ).toBeNull()
    })

    it('from any other state → ready', () => {
      for (const state of ALL_STATES.filter((s) => !suppressed.includes(s))) {
        expect(
          nextPlaybackState(state, {
            type: 'bufferingSufficient',
            playWhenReady: false
          })
        ).toBe('ready')
      }
    })
  })
})
