---
description: 'Play only the left or right channel of a stereo source, in both ears, with setChannelMode, getChannelMode, onChannelModeChanged and useChannelMode.'
---

# Channel Mode

**Channel Mode** chooses which stereo channel or channels of the source the
player plays. It is for sources that put different content on each side: a
practice track with one instrument on the left and the backing on the right,
or a language course with one language on each channel. The listener hears
only the side they want, in both ears.

A [`ChannelMode`](/api/features/playback/#channelmode) is one of three values:

| Mode       | What plays                                            |
| ---------- | ----------------------------------------------------- |
| `'stereo'` | The source unchanged. The player starts in this mode. |
| `'left'`   | Only the left channel, in both ears as centred mono.  |
| `'right'`  | Only the right channel, in both ears as centred mono. |

A mono source plays the same in every mode. A source with more than two
channels uses its first two as left and right: `'left'` and `'right'` play
only the chosen one of those two, in both ears, and its other channels are
silent. `'stereo'` plays it unchanged.

On web the mode applies only when the app opts in at setup. See [Web](#web).

::: warning HLS on iOS
On iOS, an HLS source (`.m3u8`) ignores Channel Mode and always plays in
stereo: AVPlayer does not let an app process HLS audio. The mode stays set
and applies again when a progressive file (mp3, m4a) plays.
:::

An [audio tap](/guide/audio-tap) on iOS receives the audio before Channel
Mode applies, so its consumers hear both channels in every mode.

### Audio formats

The mode applies to audio the device decodes. Audio it does not decode plays
unchanged:

- **Android:** the player decodes to PCM, and every linear PCM format (8-,
  16-, 24- and 32-bit integer, and float) reaches Channel Mode. Encoded audio
  the device sends on undecoded, such as Dolby (AC-3, E-AC-3) passed through
  to an HDMI receiver, plays unchanged.
- **iOS:** the mode applies to 32-bit float audio with one buffer per
  channel. If AVPlayer hands the library's audio tap any other format, the
  source plays unchanged.

## Setting the mode

Set it with
[`setChannelMode`](/api/features/playback/#setchannelmode) and read it back,
synchronously, with
[`getChannelMode`](/api/features/playback/#getchannelmode):

```ts
import { getChannelMode, setChannelMode } from 'react-native-audio-browser'

setChannelMode('left')
getChannelMode() // 'left'
```

The mode is a setting of the player, not of a track. It stays when the next
track starts, when you replace the queue, and through `stop()` and `reset()`.

You can set it before `setupPlayer` too, on every platform: `getChannelMode()`
returns it and `onChannelModeChanged` reports it at once, and the player
plays in it from setup on.

## Where it applies

The mode applies only to playback on the device. Android Auto plays on the
phone, so the mode applies there too.

A [Remote Output](/guide/audio-output#remote-outputs-android) (Cast, Sonos)
plays the source unchanged. While one plays, the player keeps the mode and
`getChannelMode()` still returns it, and it applies again as soon as playback
returns to the phone. No API reports whether the mode currently applies.

### Audio offload (Android)

Audio offload skips the audio processing that Channel Mode needs. While the
mode is `'left'` or `'right'`, the player turns
[`audioOffload`](/guide/configuration#android-options-android) off. When the mode
returns to `'stereo'`, the offload preferences from setup apply again. Without
`audioOffload` in setup, Channel Mode never turns offload on.

Switching between `'stereo'` and another mode while offload is in use makes
the player choose its audio tracks again, so the switch may not be seamless.

## Web

On web, Channel Mode needs `web.audioProcessing`, which is off by default:

```ts
await setupPlayer({ web: { audioProcessing: true } })
```

With it on, playback always goes through a Web Audio graph, in every mode,
`'stereo'` included. The browser lets that graph hear a source from another
origin only when the source was fetched with CORS, so the player requests
every source with CORS. **Every source must then send CORS headers**
(`Access-Control-Allow-Origin`), even while the mode is `'stereo'`. A source
without them fails to load with a playback error. Many radio streams send no
CORS headers, so leave the option off in an app that plays them.

With it off, there is no graph and no CORS request, and `setChannelMode` only
stores and reports the mode: `getChannelMode()` and `onChannelModeChanged`
work as on the other platforms, but the audio does not change.

The option is read at the first `setupPlayer` call only. The browser starts
the audio graph on the first play the user starts, as it does for any
autoplay-restricted audio.

## Keeping a control in sync

[`useChannelMode()`](/api/features/playback/#usechannelmode) returns the
current mode and re-renders when it changes, whoever changed it:

```tsx
import { setChannelMode, useChannelMode } from 'react-native-audio-browser'
import type { ChannelMode } from 'react-native-audio-browser'

const modes: ChannelMode[] = ['stereo', 'left', 'right']

function ChannelModePicker() {
  const mode = useChannelMode()
  return (
    <View style={{ flexDirection: 'row' }}>
      {modes.map((m) => (
        <Button
          key={m}
          title={m === mode ? `[${m}]` : m}
          onPress={() => setChannelMode(m)}
        />
      ))}
    </View>
  )
}
```

Outside React, subscribe with
[`onChannelModeChanged`](/api/features/playback/#onchannelmodechanged). Each
event is a param object, `{ mode }`:

```ts
import { onChannelModeChanged } from 'react-native-audio-browser'

const unsubscribe = onChannelModeChanged.addListener(({ mode }) => {
  console.log('Channel Mode is now', mode)
})
```

## Saving the mode

The library does not save the mode, and restoring a playback session does not
change it. If your app wants the choice to survive a relaunch, save it
yourself and set it again at launch:

```ts
setChannelMode(await loadSavedChannelMode())
await setupPlayer()
```
