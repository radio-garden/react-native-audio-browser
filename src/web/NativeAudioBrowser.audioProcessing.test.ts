/** @vitest-environment happy-dom */

import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest'
import type { ChannelMode } from '../features'
import type { Track } from '../types'
import { NativeAudioBrowser } from './NativeAudioBrowser'

/**
 * The web `web.audioProcessing` opt-in, through the real `setupPlayer`, a fake
 * Shaka and a fake Web Audio API. happy-dom has no Web Audio, so the fake
 * records the graph and works out its channel mixing as the Web Audio spec
 * defines it, and the tests read which source channel reaches each ear.
 */

const loads: { uri: string; crossOrigin: string | null }[] = []

class FakeShakaPlayer {
  private element?: HTMLMediaElement
  static isBrowserSupported(): boolean {
    return true
  }
  attach(element: HTMLMediaElement): Promise<void> {
    this.element = element
    return Promise.resolve()
  }
  getNetworkingEngine(): { registerRequestFilter: () => void } {
    return { registerRequestFilter: () => {} }
  }
  addEventListener(): void {}
  load(uri: string): Promise<void> {
    loads.push({ uri, crossOrigin: this.element?.crossOrigin ?? null })
    return Promise.resolve()
  }
  unload(): Promise<void> {
    return Promise.resolve()
  }
  retryStreaming(): void {}
}

vi.mock('shaka-player/dist/shaka-player.compiled', () => ({
  default: {
    polyfill: { installAll: () => {} },
    Player: FakeShakaPlayer
  }
}))

interface Edge {
  to: FakeNode
  output: number
  input: number
}

/**
 * One channel of a signal: the source channels summed into it. Gains are
 * left out; only which source channel reaches which ear matters here.
 */
type Channel = string[]

const sourceChannelNames: Record<number, string[]> = {
  1: ['M'],
  2: ['L', 'R'],
  4: ['L', 'R', 'SL', 'SR'],
  6: ['L', 'R', 'C', 'LFE', 'SL', 'SR']
}

const sum = (...channels: Channel[]): Channel =>
  [...new Set(channels.flat())].sort()

/**
 * The Web Audio spec's channel up-mixing and down-mixing of `input` to
 * `count` channels. Only the speaker layouts this graph can meet are
 * modelled; any other throws, so an unexpected mix fails the test.
 */
function mix(
  input: Channel[],
  count: number,
  interpretation: string
): Channel[] {
  if (input.length === count) return input
  if (interpretation === 'discrete') {
    return Array.from({ length: count }, (_, i) => input[i] ?? [])
  }
  const [l, r, c, , sl, sr] = input
  if (count === 2 && input.length === 1) return [input[0]!, input[0]!]
  if (count === 1 && input.length === 2) return [sum(l!, r!)]
  if (count === 2 && input.length === 4) {
    return [sum(l!, input[2]!), sum(r!, input[3]!)]
  }
  if (count === 2 && input.length === 6) {
    return [sum(l!, c!, sl!), sum(r!, c!, sr!)]
  }
  throw new Error(`no speaker mix from ${input.length} to ${count}`)
}

class FakeNode {
  edges: Edge[] = []
  channelCount = 2
  channelCountMode = 'max'
  channelInterpretation = 'speakers'
  constructor(
    readonly kind: string,
    readonly context: FakeAudioContext,
    readonly ports = 1
  ) {
    context.nodes.push(this)
    if (kind === 'splitter') {
      this.channelCount = ports
      this.channelCountMode = 'explicit'
      this.channelInterpretation = 'discrete'
    } else if (kind === 'merger') {
      this.channelCount = 1
      this.channelCountMode = 'explicit'
    } else if (kind === 'destination') {
      this.channelCountMode = 'explicit'
    }
  }
  connect(to: FakeNode, output = 0, input = 0): FakeNode {
    this.edges.push({ to, output, input })
    return to
  }
  disconnect(): void {
    this.edges = []
  }

  /** The node's input `input`, mixed as its channel properties say. */
  private input(input: number): Channel[] {
    const sources = this.context.nodes.flatMap((node) =>
      node.edges
        .filter((e) => e.to === this && e.input === input)
        .map((e) => node.output(e.output))
    )
    if (sources.length === 0) return []
    const widest = Math.max(...sources.map((s) => s.length))
    const count =
      this.channelCountMode === 'explicit'
        ? this.channelCount
        : this.channelCountMode === 'clamped-max'
          ? Math.min(widest, this.channelCount)
          : widest
    const mixed = sources.map((s) => mix(s, count, this.channelInterpretation))
    return Array.from({ length: count }, (_, i) =>
      sum(...mixed.map((s) => s[i]!))
    )
  }

  /** What leaves output `output`. */
  output(output: number): Channel[] {
    switch (this.kind) {
      case 'source':
        return sourceChannelNames[this.context.sourceChannels]!.map((n) => [n])
      case 'splitter':
        return [this.input(0)[output]!]
      case 'merger':
        return Array.from(
          { length: this.ports },
          (_, i) => this.input(i)[0] ?? []
        )
      default:
        return this.input(0)
    }
  }

  /** What the node plays, for the destination. */
  heard(): Channel[] {
    return this.input(0)
  }
}

class FakeAudioContext {
  static instances: FakeAudioContext[] = []
  state = 'suspended'
  readonly nodes: FakeNode[] = []
  readonly destination = new FakeNode('destination', this)
  source?: FakeNode
  sourceElement?: HTMLMediaElement
  /** How many channels the element's current source has. */
  sourceChannels = 2
  resumes = 0
  constructor() {
    FakeAudioContext.instances.push(this)
  }
  createMediaElementSource(element: HTMLMediaElement): FakeNode {
    if (this.source) throw new Error('InvalidStateError')
    this.sourceElement = element
    this.source = new FakeNode('source', this)
    return this.source
  }
  createGain(): FakeNode {
    return new FakeNode('gain', this)
  }
  createChannelSplitter(outputs: number): FakeNode {
    return new FakeNode('splitter', this, outputs)
  }
  createChannelMerger(inputs: number): FakeNode {
    return new FakeNode('merger', this, inputs)
  }
  resume(): Promise<void> {
    this.resumes++
    this.state = 'running'
    return Promise.resolve()
  }
}

/**
 * Which source channels each ear hears, for a source of `channels` channels:
 * the graph's mixing worked out as the Web Audio spec defines it.
 */
function ears(
  ctx: FakeAudioContext,
  channels = 2
): { left: string[]; right: string[] } {
  ctx.sourceChannels = channels
  const [left, right, ...rest] = ctx.destination.heard()
  expect(rest).toEqual([])
  return { left: left!, right: right! }
}

const track = (n: number): Track => ({
  id: `t${n}`,
  src: `https://cdn.example.com/${n}.mp3`,
  title: `T${n}`
})

const tick = () => new Promise((resolve) => setTimeout(resolve, 0))

async function setup(web?: {
  audioProcessing?: boolean
}): Promise<{ browser: NativeAudioBrowser; element: HTMLMediaElement }> {
  const browser = new NativeAudioBrowser()
  await browser.setupPlayer(web ? { web } : {})
  const element = (browser as unknown as { element: HTMLMediaElement }).element
  // happy-dom's play() never settles; the player only needs a promise.
  element.play = () => Promise.resolve()
  return { browser, element }
}

beforeEach(() => {
  ;(globalThis as unknown as { __DEV__: boolean }).__DEV__ = false
  loads.length = 0
  FakeAudioContext.instances = []
  vi.stubGlobal('AudioContext', FakeAudioContext)
  document.body.innerHTML = ''
})

afterEach(() => {
  vi.unstubAllGlobals()
})

describe('web audioProcessing off (the default)', () => {
  /** @canon spec-web-applies-channel-mode-only-with-audio-processing */
  it('builds no audio graph and requests no CORS', async () => {
    const { browser } = await setup()
    browser.load(track(1))
    await tick()
    browser.play()

    expect(FakeAudioContext.instances).toHaveLength(0)
    expect(loads).toEqual([
      { uri: 'https://cdn.example.com/1.mp3', crossOrigin: null }
    ])
  })

  it('treats an explicit false like the default', async () => {
    const { element } = await setup({ audioProcessing: false })

    expect(FakeAudioContext.instances).toHaveLength(0)
    expect(element.crossOrigin).toBeNull()
  })

  /** @canon spec-web-applies-channel-mode-only-with-audio-processing */
  it('still stores, reports and emits the mode', async () => {
    const { browser } = await setup()
    const emitted: ChannelMode[] = []
    browser.onChannelModeChanged = ({ mode }) => emitted.push(mode)

    browser.setChannelMode('left')

    expect(browser.getChannelMode()).toBe('left')
    expect(emitted).toEqual(['left'])
  })
})

describe('web audioProcessing on', () => {
  /** @canon spec-web-applies-channel-mode-only-with-audio-processing */
  it('requests CORS before the first load', async () => {
    const { browser } = await setup({ audioProcessing: true })
    browser.load(track(1))
    await tick()

    expect(loads).toEqual([
      { uri: 'https://cdn.example.com/1.mp3', crossOrigin: 'anonymous' }
    ])
  })

  it("routes the player's own element through one audio graph", async () => {
    const { element } = await setup({ audioProcessing: true })

    expect(FakeAudioContext.instances).toHaveLength(1)
    expect(FakeAudioContext.instances[0]!.sourceElement).toBe(element)
  })

  /** @canon spec-stereo-plays-the-source-unchanged */
  it("plays 'stereo' unchanged", async () => {
    await setup({ audioProcessing: true })

    expect(ears(FakeAudioContext.instances[0]!)).toEqual({
      left: ['L'],
      right: ['R']
    })
  })

  /** @canon spec-left-and-right-play-one-channel-in-both-ears */
  it("plays 'left' and 'right' as centred mono", async () => {
    const { browser } = await setup({ audioProcessing: true })
    const ctx = FakeAudioContext.instances[0]!

    browser.setChannelMode('left')
    expect(ears(ctx)).toEqual({ left: ['L'], right: ['L'] })

    browser.setChannelMode('right')
    expect(ears(ctx)).toEqual({ left: ['R'], right: ['R'] })

    browser.setChannelMode('stereo')
    expect(ears(ctx)).toEqual({ left: ['L'], right: ['R'] })
  })

  /** @canon spec-a-mode-set-before-setup-applies-from-setup */
  it('applies a mode set before setup', async () => {
    const browser = new NativeAudioBrowser()
    browser.setChannelMode('right')
    await browser.setupPlayer({ web: { audioProcessing: true } })

    expect(ears(FakeAudioContext.instances[0]!)).toEqual({
      left: ['R'],
      right: ['R']
    })
  })

  /** @canon spec-a-mono-source-plays-the-same-in-every-mode */
  it('plays a mono source in both ears in every mode', async () => {
    const { browser } = await setup({ audioProcessing: true })
    const ctx = FakeAudioContext.instances[0]!

    for (const mode of ['stereo', 'left', 'right'] as const) {
      browser.setChannelMode(mode)
      expect(ears(ctx, 1)).toEqual({ left: ['M'], right: ['M'] })
    }
  })

  /** @canon spec-a-wider-source-plays-its-first-two-channels */
  it.each([4, 6])(
    'plays only the first two channels of a %i-channel source',
    async (channels) => {
      const { browser } = await setup({ audioProcessing: true })
      const ctx = FakeAudioContext.instances[0]!

      expect(ears(ctx, channels)).toEqual({ left: ['L'], right: ['R'] })
      browser.setChannelMode('left')
      expect(ears(ctx, channels)).toEqual({ left: ['L'], right: ['L'] })
      browser.setChannelMode('right')
      expect(ears(ctx, channels)).toEqual({ left: ['R'], right: ['R'] })
    }
  )

  it('resumes the audio context on play', async () => {
    const { browser } = await setup({ audioProcessing: true })
    const ctx = FakeAudioContext.instances[0]!
    browser.load(track(1))
    await tick()

    browser.play()

    expect(ctx.resumes).toBeGreaterThan(0)
    expect(ctx.state).toBe('running')
  })

  /** @canon spec-web-applies-channel-mode-only-with-audio-processing */
  it('keeps the first setup on a re-setup', async () => {
    const { browser, element } = await setup({ audioProcessing: true })
    await browser.setupPlayer({ web: { audioProcessing: false } })

    expect(FakeAudioContext.instances).toHaveLength(1)
    expect(element.crossOrigin).toBe('anonymous')
  })
})
