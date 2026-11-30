import { nativeBrowser } from '../native'
import { NativeUpdatedValue } from '../utils/NativeUpdatedValue'
import { useNativeUpdatedValue } from '../utils/useNativeUpdatedValue'

/**
 * A start and end position within the Active Track, in seconds.
 * Playback that reaches the end from inside the range seeks back to the start.
 * The stored end is not clamped to the track's duration.
 */
export type LoopRange = { start: number; end: number }

/** The current Loop Range, or undefined after a clear. */
export type LoopRangeChangedEvent = { range?: LoopRange }

/**
 * Sets or replaces the Active Track's Loop Range without moving playback.
 *
 * Positions are seconds. An end at or beyond the duration loops at the track's
 * end, including when the duration is not known yet. A seek is always honoured
 * and keeps the range: playback before the start can enter and loop, while
 * playback from at or beyond the end continues normally.
 *
 * At its end, the range takes priority over repeat mode and queue advance
 * without changing the repeat mode. An end-of-track sleep timer pauses there
 * instead of looping and is then cleared. Time-based timers keep their deadline.
 *
 * Changing the Active Track or switching to an Android Remote Output clears
 * the range. It is not persisted through Restore. iOS AirPlay supports looping.
 * Looping seeks back, so a short gap or rebuffer can occur at each turn.
 *
 * @param range - Start and end positions in seconds; start must be less than end.
 * @throws If either position is negative, start is not less than end, there is
 * no Active Track, the Active Track is live, or an Android Remote Output is active.
 * @see {@link clearLoopRange}, {@link useLoopRange}
 */
export function setLoopRange(range: LoopRange): void {
  nativeBrowser.setLoopRange(range)
}

/**
 * Reads the current Loop Range synchronously.
 * @returns The range exactly as set, with an unclamped end, or `undefined`
 * when none is set. Reading it does not move playback.
 */
export function getLoopRange(): LoopRange | undefined {
  return nativeBrowser.getLoopRange()
}

/**
 * Clears the Loop Range without moving playback or changing repeat mode.
 * @returns `true` if a range was cleared, or `false` if none was set.
 * A successful clear emits {@link onLoopRangeChanged}; a no-op does not.
 */
export function clearLoopRange(): boolean {
  return nativeBrowser.clearLoopRange()
}

/**
 * Observes every set, replacement, successful clear and automatic clear.
 *
 * Subscribe with `addListener(({ range }) => ...)`, which returns an
 * unsubscribe function. `range` is `undefined` after a clear, including a
 * change of Active Track or a switch to an Android Remote Output.
 * Setting the same range again still emits an event; a no-op clear does not.
 */
export const onLoopRangeChanged =
  NativeUpdatedValue.emitterize<LoopRangeChangedEvent>(
    (cb) => (nativeBrowser.onLoopRangeChanged = cb)
  )

/**
 * Reads the current Loop Range and re-renders when it changes or is cleared.
 *
 * A change between render and subscription is re-read, so automatic clears
 * cannot leave the component showing a stale range. Unmounting the component
 * does not clear the Player's range or stop its loop.
 * @returns The current range, or `undefined` when none is set.
 */
export function useLoopRange(): LoopRange | undefined {
  return useNativeUpdatedValue(getLoopRange, onLoopRangeChanged, 'range')
}
