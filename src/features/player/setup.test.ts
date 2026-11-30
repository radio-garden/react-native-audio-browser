import { beforeEach, describe, expect, it, vi } from 'vitest'

vi.mock('../../native', () => ({
  nativeBrowser: {
    setupPlayer: vi.fn().mockResolvedValue(undefined)
  }
}))

import { nativeBrowser } from '../../native'
import { setupPlayer } from './setup'

const native = vi.mocked(nativeBrowser)

beforeEach(() => {
  vi.clearAllMocks()
  native.setupPlayer.mockResolvedValue(undefined)
})

function payload() {
  expect(native.setupPlayer).toHaveBeenCalledTimes(1)
  return native.setupPlayer.mock.calls[0]![0]
}

describe('setupPlayer wire regrouping', () => {
  it('sends the full launch description in a single native call', async () => {
    await setupPlayer({
      retry: true,
      playWhenReady: true,
      repeatMode: 'queue',
      capabilities: { favorite: true }
    })

    expect(payload()).toEqual({
      retry: true,
      playWhenReady: true,
      repeatMode: 'queue',
      autoUpdateNowPlayingMetadata: true,
      nowPlayingMetadataFormatter: undefined,
      options: { capabilities: { favorite: true } }
    })
  })

  it('omits the options bag when no runtime options are given', async () => {
    await setupPlayer({ retry: true })

    expect(payload()).not.toHaveProperty('options')
  })

  it('splits the merged android bag into construction and runtime fields', async () => {
    await setupPlayer({
      android: {
        minBuffer: 50_000,
        wakeMode: 'network',
        skipSilence: true,
        remoteButtonLayout: {
          back: 'jump-backward',
          forward: 'jump-forward',
          overflow: ['favorite']
        }
      }
    })

    const sent = payload()
    expect(sent.android).toEqual({ minBuffer: 50_000, wakeMode: 'network' })
    expect(sent.options).toEqual({
      android: {
        skipSilence: true,
        remoteButtonLayout: {
          back: 'jump-backward',
          forward: 'jump-forward',
          overflow: ['favorite']
        }
      }
    })
  })

  it('moves ios runtime fields into the runtime options', async () => {
    await setupPlayer({
      ios: {
        category: 'playback',
        playbackRates: [0.5, 1, 2],
        carPlayPlayingIndicatorLocation: 'trailing'
      }
    })

    const sent = payload()
    expect(sent.ios).toEqual({ category: 'playback' })
    expect(sent.options).toEqual({
      ios: {
        playbackRates: [0.5, 1, 2],
        carPlayPlayingIndicatorLocation: 'trailing'
      }
    })
  })

  it('forwards the web bag as given', async () => {
    await setupPlayer({ web: { audioProcessing: true } })

    expect(payload()).toMatchObject({ web: { audioProcessing: true } })
  })

  it('omits an empty web bag', async () => {
    await setupPlayer({ web: { audioProcessing: undefined } })

    expect(payload()).not.toHaveProperty('web')
  })

  it('omits a platform bag that only carried runtime fields', async () => {
    await setupPlayer({ android: { skipSilence: true } })

    expect(payload()).not.toHaveProperty('android')
  })

  it('forwards meaningful nulls (progress disabled, empty button layout)', async () => {
    await setupPlayer({
      progressUpdateEventInterval: null,
      android: { remoteButtonLayout: null }
    })

    expect(payload().options).toEqual({
      progressUpdateEventInterval: null,
      android: { remoteButtonLayout: null }
    })
  })

  it('normalizes a formatter callback and coalesces its undefined to {}', async () => {
    const formatter = vi.fn(() => undefined)
    await setupPlayer({ nowPlaying: formatter })

    const sent = payload()
    expect(sent.autoUpdateNowPlayingMetadata).toBe(true)
    // The wrapper never lets `undefined` cross the Nitro boundary.
    expect(
      sent.nowPlayingMetadataFormatter!({
        track: { title: 'Station' },
        playWhenReady: true,
        state: 'playing'
      })
    ).toEqual({})
  })

  it('maps nowPlaying: false to disabled metadata publishing', async () => {
    await setupPlayer({ nowPlaying: false })

    expect(payload().autoUpdateNowPlayingMetadata).toBe(false)
  })
})
