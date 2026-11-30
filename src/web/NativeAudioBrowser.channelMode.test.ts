import { describe, expect, it } from 'vitest'
import type { ChannelMode } from '../features'
import type { Track } from '../types'
import { NativeAudioBrowser } from './NativeAudioBrowser'

class TestBrowser extends NativeAudioBrowser {
  constructor() {
    super()
    // Minimal fakes so queue and transport calls run without setupPlayer/DOM.
    this.element = {
      play: () => Promise.resolve(),
      pause: () => {}
    } as unknown as HTMLMediaElement
    this.player = {
      load: () => Promise.resolve(),
      unload: () => Promise.resolve()
    } as unknown as typeof this.player
  }
}

const track = (n: number): Track => ({
  id: `t${n}`,
  src: `https://example.com/${n}.mp3`,
  title: `T${n}`
})

function makeBrowser(): { browser: TestBrowser; emitted: ChannelMode[] } {
  const browser = new TestBrowser()
  const emitted: ChannelMode[] = []
  browser.onChannelModeChanged = (event) => emitted.push(event.mode)
  return { browser, emitted }
}

describe('NativeAudioBrowser channel mode', () => {
  /** @canon spec-the-mode-starts-stereo-and-reports-each-change-once */
  it("starts in 'stereo'", () => {
    expect(new TestBrowser().getChannelMode()).toBe('stereo')
  })

  /** @canon spec-the-mode-starts-stereo-and-reports-each-change-once */
  it('reports and emits the mode it is set to', () => {
    const { browser, emitted } = makeBrowser()
    browser.setChannelMode('left')
    expect(browser.getChannelMode()).toBe('left')
    browser.setChannelMode('right')
    browser.setChannelMode('stereo')
    expect(emitted).toEqual(['left', 'right', 'stereo'])
  })

  /** @canon spec-the-mode-starts-stereo-and-reports-each-change-once */
  it('does not emit when the mode does not change', () => {
    const { browser, emitted } = makeBrowser()
    browser.setChannelMode('stereo')
    browser.setChannelMode('left')
    browser.setChannelMode('left')
    expect(emitted).toEqual(['left'])
  })

  /** @canon spec-a-mode-set-before-setup-applies-from-setup */
  it('is stored without setup, as on a browser that never loads audio', () => {
    const browser = new NativeAudioBrowser()
    browser.setChannelMode('right')
    expect(browser.getChannelMode()).toBe('right')
  })

  /** @canon spec-the-mode-stays-through-track-queue-stop-and-reset */
  it('keeps the mode through track, queue, stop and reset', () => {
    const { browser, emitted } = makeBrowser()
    browser.setChannelMode('left')

    browser.setQueue([track(1), track(2)])
    browser.skipToNext()
    browser.setQueue([track(3)])
    browser.stop()
    browser.reset()

    expect(browser.getChannelMode()).toBe('left')
    expect(emitted).toEqual(['left'])
  })
})
