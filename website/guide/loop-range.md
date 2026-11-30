---
description: 'Repeat a passage of the Active Track with a native Loop Range, with seek behavior, sleep timers, lifetime rules and platform limits.'
---

# Loop Range

A **Loop Range** repeats a passage of the **Active Track**. When playback
reaches its end from inside the range, the Player seeks back to its start.
Android and iOS turn the loop natively, without JS timers or progress events,
so it keeps going with the app backgrounded or the screen locked. Web checks
the media element's position independently of progress events.

The Player owns the range. Leaving a screen or unmounting a component does
not end the loop. There is at most one range, and changing the Active Track
clears it.

## Set, replace and clear

Call [`setLoopRange`](/api/features/loopRange/#setlooprange) with start and
end positions in **seconds**:

```ts
import {
  setLoopRange,
  clearLoopRange,
  seekTo
} from 'react-native-audio-browser'

setLoopRange({ start: 12, end: 24 })

// Setting the range never seeks. Choose when to start at its beginning.
seekTo(12)

// A second set replaces the range, without seeking.
setLoopRange({ start: 16, end: 28 })

clearLoopRange() // true: a range was cleared
clearLoopRange() // false: no range was set
```

[`clearLoopRange`](/api/features/loopRange/#clearlooprange) stops the loop
without moving playback or changing repeat mode. It returns whether a range
was actually cleared.

An end at or beyond the track's duration means "loop at the track's end".
You can set it before the duration is known. The Player uses the actual track
end once it becomes known, while keeping the positions you supplied:

```ts
setLoopRange({ start: 12, end: 120 })
// If the track ends at 90 seconds, playback loops there back to 12.
```

If the start is also beyond the track's end, playback never enters the range
and does not loop.

## Seeks are always honoured

A seek keeps the range, whether it comes from your UI, a lock-screen scrubber,
a notification or another remote control:

| Seek destination     | What playback does                                        |
| -------------------- | --------------------------------------------------------- |
| Before the start     | Plays the lead-in, enters the range and loops at its end. |
| Inside the range     | Loops when playback reaches the end.                      |
| At or beyond the end | Plays on normally to the track's end.                     |

Seeking back inside the range makes it loop again. Setting a range while
playback is outside it also leaves playback where it is.

The loop seeks back rather than clipping the media item. The track's duration,
queue and lock-screen scrubber keep their normal meaning. A short gap at the
turn is expected, and a streaming source may rebuffer; looping is not gapless.

## Show and edit the range

[`useLoopRange`](/api/features/loopRange/#uselooprange) returns the current
range, or `undefined` when none is set. It follows sets, replacements and
automatic clears, including a change that arrives between render and
subscription.

This slider edits the end of a passage whose start your UI has chosen.
Committing the slider deliberately seeks to the start; the setter itself
does not. Render it after the track's duration is known:

```tsx
import { Button, Text, View } from 'react-native'
import Slider from '@react-native-community/slider'
import {
  clearLoopRange,
  seekTo,
  setLoopRange,
  useLoopRange
} from 'react-native-audio-browser'

function PassageEndSlider(props: { start: number; duration: number }) {
  const range = useLoopRange()
  const { start, duration } = props
  if (!Number.isFinite(duration) || duration <= start || start < 0) {
    return null
  }

  function applyEnd(end: number) {
    if (end <= start) return
    setLoopRange({ start, end })
    seekTo(start)
  }

  return (
    <View>
      <Text>{range ? `${range.start}–${range.end}s` : 'No loop'}</Text>
      <Slider
        minimumValue={start}
        maximumValue={duration}
        value={Math.max(start, Math.min(range?.end ?? duration, duration))}
        onSlidingComplete={applyEnd}
      />
      <Button title="Clear loop" onPress={() => clearLoopRange()} />
    </View>
  )
}
```

Outside React, read a synchronous snapshot with
[`getLoopRange`](/api/features/loopRange/#getlooprange), or subscribe to
[`onLoopRangeChanged`](/api/features/loopRange/#onlooprangechanged):

```ts
import { getLoopRange, onLoopRangeChanged } from 'react-native-audio-browser'

const range = getLoopRange() // { start, end } | undefined

const unsubscribe = onLoopRangeChanged.addListener(({ range }) => {
  console.log('Loop Range is now', range)
})

// Later:
unsubscribe()
```

The getter returns the range as set, without clamping its end. The event fires
on every set, including a replacement with the same positions, and on every
successful or automatic clear. A clear emits `{ range: undefined }`; clearing
when no range exists emits nothing.

## Lifetime and validation

A change of Active Track clears the range and emits a change event: skipping
to another track, loading one, replacing the queue or advancing naturally to
the next track. Replacing the queue clears it even if the new queue contains
the same track. On Android and iOS, Restore also starts without a Loop Range.

A loop back within the same track, a skip to the same Active Track, and a
metadata update keep it. The range belongs to the Player, so it also survives
ordinary seeks and leaving the screen that set it.

`setLoopRange` throws synchronously when:

- Either position is negative.
- `start` is not less than `end`.
- There is no Active Track.
- The Active Track is live.
- Playback is on an Android **Remote Output**.

A rejected set leaves an existing range unchanged and emits no change event.
An end beyond the duration, or a duration that is not known yet, is valid.

## Repeat mode and sleep timers

At its end, the Loop Range takes priority over repeat mode and queue advance.
A range ending at the track's end loops back to its start even when repeat
mode is `off`, `track` or `queue`. Repeat mode keeps its value and applies
again once the range is cleared.

An [end-of-track sleep timer](/guide/sleep-timer) takes priority over the
Loop Range: playback pauses at the range end on the current pass, and the
timer is cleared as it would be at a normal track end. The range stays set.
A time-based sleep timer keeps its deadline while the range loops.

## Outputs and platforms

Loop Range works on Android, iOS and web. Android Auto and CarPlay play through
the phone, so the loop applies there too. iOS AirPlay continues to use AVPlayer
and supports looping.

Android **Remote Outputs** — Cast and Sonos — do not support it. A successful
switch to one clears the range and emits a change event. A pending handover
that is cancelled keeps the range. Setting one while a Remote Output is active
throws. After playback returns to the phone, set the range again to loop.

## API summary

| API                            | Purpose                                             |
| ------------------------------ | --------------------------------------------------- |
| `setLoopRange({ start, end })` | Set or replace a range in seconds, without seeking. |
| `clearLoopRange()`             | Clear it; return whether one existed.               |
| `getLoopRange()`               | Read the original positions, or `undefined`.        |
| `onLoopRangeChanged`           | Observe `{ range }` on sets and clears.             |
| `useLoopRange()`               | Read the current range in a component.              |
