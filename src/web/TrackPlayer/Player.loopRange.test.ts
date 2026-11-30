/** @vitest-environment happy-dom */

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { LoopRange } from '../../features/loopRange'
import type { RepeatMode } from '../../features/queue/repeatMode'
import type { Track } from '../../types'
import cases from '../../../spec/loop-range-cases.json'
import { FakeShakaPlayer } from '../__tests__/lifecycleHarness'
import { NativeAudioBrowser } from '../NativeAudioBrowser'

class TestPlayer extends NativeAudioBrowser {
  async setup(): Promise<void> {
    await this.setupPlayer({})
    const element = this.requireElement()
    Object.defineProperties(element, {
      currentTime: { value: 0, writable: true, configurable: true },
      duration: { value: 30, configurable: true },
      buffered: { value: { length: 0 }, configurable: true }
    })
    element.play = () => {
      element.dispatchEvent(new Event('playing'))
      return Promise.resolve()
    }
    element.pause = () => element.dispatchEvent(new Event('pause'))
    this.load(this.track('a'))
    await this.completeLoad()
  }

  track(id: string): Track {
    return { id, title: id, src: `https://example.com/${id}.mp3` }
  }

  async completeLoad(): Promise<void> {
    for (let i = 0; i < 20; i++) await Promise.resolve()
    const shaka = this.requirePlayer() as unknown as FakeShakaPlayer
    shaka.emit('loaded')
    shaka.finishLoad()
    for (let i = 0; i < 20; i++) await Promise.resolve()
  }

  configureTrack(
    track?: { live?: boolean } | null,
    durationKnown = true
  ): void {
    Object.defineProperty(this.requireElement(), 'duration', {
      value: durationKnown ? 30 : NaN,
      configurable: true
    })
    this.current =
      track === null ? undefined : ({ ...this.current, ...track } as Track)
  }

  prepare(): void {
    Object.defineProperty(this.requireElement(), 'duration', {
      value: 30,
      configurable: true
    })
    this.requireElement().dispatchEvent(new Event('durationchange'))
  }

  advance(seconds: number, event = 'timeupdate'): void {
    for (let elapsed = 0; elapsed < seconds - 0.00001; elapsed += 0.01) {
      if (this.playWhenReady)
        this.requireElement().currentTime = Math.min(
          this.requireElement().duration,
          this.requireElement().currentTime + 0.01
        )
      this.requireElement().dispatchEvent(new Event(event))
      vi.advanceTimersByTime(10)
      if (this.requireElement().currentTime >= this.requireElement().duration)
        this.requireElement().dispatchEvent(new Event('ended'))
    }
  }

  endTrack(): void {
    this.requireElement().dispatchEvent(new Event('ended'))
  }

  finishElementTrack(): HTMLAudioElement {
    const element = this.requireElement()
    let position = element.duration
    let ended = true
    let paused = true
    Object.defineProperties(element, {
      currentTime: {
        configurable: true,
        get: () => position,
        set: (value: number) => {
          position = value
          ended = false
        }
      },
      ended: { configurable: true, get: () => ended },
      paused: { configurable: true, get: () => paused }
    })
    element.play = () => {
      paused = false
      element.dispatchEvent(new Event('playing'))
      return Promise.resolve()
    }
    element.dispatchEvent(new Event('ended'))
    return element
  }

  advanceWithoutEvents(seconds: number): void {
    this.advance(seconds, 'unobserved')
  }
}

const webCases = cases.cases.filter(
  (scenario) =>
    !('platforms' in scenario) ||
    !scenario.platforms ||
    scenario.platforms.includes('web')
)

describe('Loop Range shared conformance', () => {
  let player: TestPlayer
  let changes: number
  let sleepChanges: number
  let remoteSeek: (details: { seekTime: number }) => void

  beforeEach(async () => {
    vi.useFakeTimers()
    vi.stubGlobal('MediaMetadata', class {})
    vi.stubGlobal('navigator', {
      onLine: true,
      mediaSession: {
        setActionHandler: (action: string, handler: typeof remoteSeek) => {
          if (action === 'seekto') remoteSeek = handler
        },
        setPositionState: () => {}
      }
    })
    ;(globalThis as unknown as { __DEV__: boolean }).__DEV__ = false
    player = new TestPlayer()
    await player.setup()
    changes = 0
    sleepChanges = 0
    player.onSleepTimerChanged = () => sleepChanges++
    player.onLoopRangeChanged = () => changes++
  })

  afterEach(() => {
    player.clearLoopRange()
    player.clearSleepTimer()
    document.body.replaceChildren()
    vi.useRealTimers()
    vi.unstubAllGlobals()
  })

  it('turns the loop between media position events', () => {
    player.setLoopRange({ start: 1, end: 2 })
    player.seekTo(1.95)
    player.play()

    player.advanceWithoutEvents(0.1)

    expect(player.getProgress().position).toBeLessThan(1.1)
  })

  it('resumes actual element playback after looping from the track end', () => {
    player.setLoopRange({ start: 20, end: 40 })
    player.play()

    const element = player.finishElementTrack()

    expect(player.getProgress().position).toBe(20)
    expect(element.paused).toBe(false)
    expect(player.playWhenReady).toBe(true)
    expect(player.getLoopRange()).toEqual({ start: 20, end: 40 })
  })

  /** @canon-cases spec/loop-range-cases.json */
  it.each(webCases)('$name', async (scenario) => {
    const setup = scenario as {
      track?: { live?: boolean } | null
      durationKnown?: boolean
    }
    player.configureTrack(setup.track, setup.durationKnown)
    for (const step of scenario.steps) {
      const action = step as {
        action: string
        range?: LoopRange
        position?: number
        offset?: number
        seconds?: number
        tracks?: string[]
        index?: number
        trackId?: string
        mode?: RepeatMode
        expect?: Record<string, unknown>
      }
      let cleared: boolean | undefined
      let error: unknown
      try {
        switch (action.action) {
          case 'sleepAfter':
            player.setSleepTimer(action.seconds!)
            break
          case 'repeat':
            player.setRepeatMode(action.mode!)
            break
          case 'sleepAtTrackEnd':
            player.setSleepTimerToEndOfTrack()
            break
          case 'advanceToPause':
            for (
              let elapsed = 0;
              elapsed < action.seconds! && player.playWhenReady;
              elapsed += 0.01
            )
              player.advance(0.01)
            expect(player.playWhenReady).toBe(false)
            break
          case 'queue':
            player.setQueue(
              action.tracks!.map((id) => player.track(id)),
              action.index ?? 0
            )
            break
          case 'next':
            player.skipToNext()
            break
          case 'previous':
            player.skipToPrevious()
            break
          case 'skip':
            player.skip(action.index!)
            break
          case 'loadTrack':
            player.load(player.track(action.trackId!))
            break
          case 'endTrack':
            player.endTrack()
            break
          case 'favorite':
            player.setActiveTrackFavorited(true)
            break
          case 'set':
            player.setLoopRange(action.range!)
            break
          case 'clear':
            cleared = player.clearLoopRange()
            break
          case 'seek':
            player.seekTo(action.position!)
            break
          case 'seekBy':
            player.seekBy(action.offset!)
            break
          case 'remoteSeek':
            remoteSeek({ seekTime: action.position! })
            break
          case 'play':
            player.play()
            break
          case 'advanceToLoop': {
            let previous = player.getProgress().position
            let looped = false
            for (let elapsed = 0; elapsed < action.seconds!; elapsed += 0.01) {
              player.advance(0.01)
              const position = player.getProgress().position
              if (position < previous - 0.001) {
                looped = true
                break
              }
              previous = position
            }
            expect(looped).toBe(true)
            break
          }
          case 'prepare':
            player.prepare()
            break
          case 'advance':
            player.advance(action.seconds!)
            break
          default:
            throw new Error(`Unknown Loop Range action: ${action.action}`)
        }
      } catch (caught) {
        error = caught
      }
      if (!action.expect?.error) expect(error).toBeUndefined()
      if (
        ['queue', 'next', 'previous', 'skip', 'loadTrack', 'endTrack'].includes(
          action.action
        )
      )
        await player.completeLoad()
      for (const [key, value] of Object.entries(action.expect ?? {})) {
        switch (key) {
          case 'repeatMode':
            expect(player.getRepeatMode()).toBe(value)
            break
          case 'sleepTimer':
            if (value === 'time')
              expect(player.getSleepTimer()).toHaveProperty('time')
            else
              expect(player.getSleepTimer()).toEqual(
                value === 'end' ? { sleepWhenPlayedToEnd: true } : null
              )
            break
          case 'sleepChanges':
            expect(sleepChanges).toBe(value)
            break
          case 'playWhenReady':
            expect(player.playWhenReady).toBe(value)
            break
          case 'activeTrack':
            expect(player.getActiveTrack()?.id).toBe(value ?? undefined)
            break
          case 'error':
            expect(error).toBeInstanceOf(Error)
            expect((error as Error).message).toContain(value)
            break
          case 'range':
            expect(player.getLoopRange()).toEqual(value ?? undefined)
            break
          case 'positionAtLeast':
            expect(player.getProgress().position).toBeGreaterThanOrEqual(
              Number(value)
            )
            break
          case 'positionAtMost':
            expect(player.getProgress().position).toBeLessThanOrEqual(
              Number(value)
            )
            break
          case 'position':
            expect(
              Math.abs(player.getProgress().position - Number(value))
            ).toBeLessThanOrEqual(0.25)
            break
          case 'changes':
            expect(changes).toBe(value)
            break
          case 'cleared':
            expect(cleared).toBe(value)
            break
          default:
            throw new Error(`Unknown Loop Range expectation: ${key}`)
        }
      }
    }
  })
})
