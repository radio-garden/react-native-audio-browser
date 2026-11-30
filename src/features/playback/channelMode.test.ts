/** @vitest-environment happy-dom */

import { renderHook, act, cleanup } from '@testing-library/react'
import { describe, it, expect, beforeEach, afterEach, vi } from 'vitest'
import type { ChannelMode, ChannelModeChangedEvent } from './channelMode'

const native = vi.hoisted(() => ({
  getChannelMode: vi.fn<() => ChannelMode>(() => 'stereo'),
  setChannelMode: vi.fn<(mode: ChannelMode) => void>(),
  // The single callback slot `NativeUpdatedValue` claims at module load.
  onChannelModeChanged: undefined as
    | ((event: ChannelModeChangedEvent) => void)
    | undefined
}))

vi.mock('../../native', () => ({ nativeBrowser: native }))

const { getChannelMode, setChannelMode, onChannelModeChanged, useChannelMode } =
  await import('./channelMode')

/** Push a change the way native would. */
const fire = (mode: ChannelMode) =>
  act(() => native.onChannelModeChanged?.({ mode }))

beforeEach(() => {
  native.getChannelMode.mockReset().mockReturnValue('stereo')
  native.setChannelMode.mockReset()
})
afterEach(cleanup)

describe('setChannelMode', () => {
  it('hands the mode to native', () => {
    setChannelMode('left')
    expect(native.setChannelMode).toHaveBeenCalledWith('left')
  })
})

describe('getChannelMode', () => {
  it('returns what native reports', () => {
    native.getChannelMode.mockReturnValue('right')
    expect(getChannelMode()).toBe('right')
  })
})

describe('onChannelModeChanged', () => {
  it('passes each change to listeners as { mode }', () => {
    const seen: ChannelModeChangedEvent[] = []
    const unsubscribe = onChannelModeChanged.addListener((e) => seen.push(e))
    fire('left')
    fire('stereo')
    unsubscribe()
    fire('right')
    expect(seen).toEqual([{ mode: 'left' }, { mode: 'stereo' }])
  })
})

describe('useChannelMode', () => {
  it('reads the current mode', () => {
    native.getChannelMode.mockReturnValue('left')
    const { result } = renderHook(() => useChannelMode())
    expect(result.current).toBe('left')
  })

  it('follows changes', () => {
    const { result } = renderHook(() => useChannelMode())
    expect(result.current).toBe('stereo')
    fire('right')
    expect(result.current).toBe('right')
    fire('stereo')
    expect(result.current).toBe('stereo')
  })

  // The getter ran during render and saw 'stereo'; the change to 'left'
  // landed before the effect subscribed.
  it('re-reads a change that landed between the render read and the effect', () => {
    native.getChannelMode.mockImplementationOnce(() => {
      native.getChannelMode.mockReturnValue('left')
      native.onChannelModeChanged?.({ mode: 'left' })
      return 'stereo'
    })
    const { result } = renderHook(() => useChannelMode())
    expect(result.current).toBe('left')
  })

  it('stops following after unmount', () => {
    const { result, unmount } = renderHook(() => useChannelMode())
    unmount()
    fire('left')
    expect(result.current).toBe('stereo')
  })
})
