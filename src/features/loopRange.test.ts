/** @vitest-environment happy-dom */

import { act, cleanup, renderHook } from '@testing-library/react'
import { afterEach, beforeEach, expect, it, vi } from 'vitest'

const native = vi.hoisted(() => ({
  setLoopRange: vi.fn(),
  getLoopRange: vi.fn<() => { start: number; end: number } | undefined>(),
  clearLoopRange: vi.fn<() => boolean>(),
  onLoopRangeChanged: undefined as
    | ((event: { range?: { start: number; end: number } }) => void)
    | undefined
}))
vi.mock('../native', () => ({ nativeBrowser: native }))
const {
  setLoopRange,
  getLoopRange,
  clearLoopRange,
  onLoopRangeChanged,
  useLoopRange
} = await import('./loopRange')
beforeEach(() => {
  vi.clearAllMocks()
  native.getLoopRange.mockReturnValue(undefined)
})
afterEach(cleanup)
it('passes set, get and clear through to native', () => {
  const range = { start: 10, end: 20 }
  setLoopRange(range)
  expect(native.setLoopRange).toHaveBeenCalledWith(range)
  native.getLoopRange.mockReturnValue(range)
  expect(getLoopRange()).toEqual(range)
  native.clearLoopRange.mockReturnValue(true)
  expect(clearLoopRange()).toBe(true)
  native.clearLoopRange.mockReturnValue(false)
  expect(clearLoopRange()).toBe(false)
})
it('publishes set and automatic clear to the hook and listeners', () => {
  const listener = vi.fn()
  const off = onLoopRangeChanged.addListener(listener)
  const { result } = renderHook(useLoopRange)
  const range = { start: 10, end: 20 }
  act(() => native.onLoopRangeChanged?.({ range }))
  expect(result.current).toEqual(range)
  act(() => native.onLoopRangeChanged?.({ range: undefined }))
  expect(result.current).toBeUndefined()
  expect(listener).toHaveBeenLastCalledWith({ range: undefined })
  off()
})
it('reads a change that arrives between render and subscription', () => {
  native.getLoopRange.mockImplementationOnce(() => {
    native.onLoopRangeChanged?.({ range: undefined })
    return { start: 10, end: 20 }
  })
  const { result } = renderHook(useLoopRange)
  expect(result.current).toBeUndefined()
})
