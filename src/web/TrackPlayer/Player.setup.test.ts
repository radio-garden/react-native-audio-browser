/** @vitest-environment happy-dom */

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import { Player } from './Player'

const attachResults: Array<() => Promise<void>> = []
let playerCreations = 0

class SetupTestShakaPlayer {
  constructor() {
    playerCreations++
  }

  static isBrowserSupported(): boolean {
    return true
  }

  attach(): Promise<void> {
    const next = attachResults.shift()
    return next ? next() : Promise.resolve()
  }

  getNetworkingEngine(): { registerRequestFilter: () => void } {
    return { registerRequestFilter: () => {} }
  }

  addEventListener(): void {}
}

vi.mock('shaka-player/dist/shaka-player.compiled', () => ({
  default: {
    polyfill: { installAll: () => {} },
    Player: SetupTestShakaPlayer
  }
}))

describe('Player.setupPlayer', () => {
  beforeEach(() => {
    ;(globalThis as unknown as { __DEV__: boolean }).__DEV__ = false
    document.body.innerHTML = ''
    attachResults.length = 0
    playerCreations = 0
  })

  afterEach(() => {
    document.body.innerHTML = ''
  })

  it('does not leak an <audio> element when attach() rejects, and appends one on retry', async () => {
    const player = new Player()
    attachResults.push(() => Promise.reject(new Error('attach failed')))

    await expect(player.setupPlayer()).rejects.toThrow('attach failed')
    expect(document.querySelectorAll('audio')).toHaveLength(0)

    attachResults.push(() => Promise.resolve())
    await player.setupPlayer()
    expect(document.querySelectorAll('audio')).toHaveLength(1)
  })

  it('is a no-op on a second call after initialization succeeds', async () => {
    const player = new Player()
    attachResults.push(() => Promise.resolve())

    await player.setupPlayer()
    await player.setupPlayer()

    expect(playerCreations).toBe(1)
    expect(document.querySelectorAll('audio')).toHaveLength(1)
  })
})
