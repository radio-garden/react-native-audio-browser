import { nativeBrowser } from '../../native'
import { NativeUpdatedValue } from '../../utils/NativeUpdatedValue'
import { useNativeUpdatedValue } from '../../utils/useNativeUpdatedValue'

// MARK: - Types

/**
 * Which stereo channel or channels of the source the player plays:
 * - `'stereo'`: the source unchanged.
 * - `'left'`: only the left channel, in both ears as centred mono.
 * - `'right'`: only the right channel, in both ears as centred mono.
 */
export type ChannelMode = 'stereo' | 'left' | 'right'

/** Event data for when the channel mode changes. */
export interface ChannelModeChangedEvent {
  /** The new channel mode */
  mode: ChannelMode
}

// MARK: - Getters

/**
 * Gets the channel mode. `'stereo'` until it is set.
 */
export function getChannelMode(): ChannelMode {
  return nativeBrowser.getChannelMode()
}

// MARK: - Setters

/**
 * Sets the channel mode. It stays through track and queue changes, stop and
 * reset. A mode set before `setupPlayer` is kept, reported and applied once
 * the player is set up. The library does not save it: an app that wants it to
 * survive a relaunch sets it again itself.
 * @param mode - The channel mode to set
 * @remarks On Android, a mode other than `'stereo'` turns `audioOffload` off
 * while it is set, as offload skips the processing the mode needs.
 */
export function setChannelMode(mode: ChannelMode): void {
  nativeBrowser.setChannelMode(mode)
}

// MARK: - Event Callbacks

/**
 * Emits each time the channel mode changes. Subscribe with
 * `onChannelModeChanged.addListener(cb)`, which returns an unsubscribe
 * function.
 */
export const onChannelModeChanged =
  NativeUpdatedValue.emitterize<ChannelModeChangedEvent>(
    (cb) => (nativeBrowser.onChannelModeChanged = cb)
  )

// MARK: - Hooks

/**
 * Hook that returns the current channel mode and updates when it changes.
 * @returns The current channel mode
 */
export function useChannelMode(): ChannelMode {
  return useNativeUpdatedValue(getChannelMode, onChannelModeChanged, 'mode')
}
