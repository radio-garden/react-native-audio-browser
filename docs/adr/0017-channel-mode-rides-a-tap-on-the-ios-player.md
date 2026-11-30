# Channel Mode rides a tap on the iOS player

**Status:** accepted

On iOS, **Channel Mode** is applied by an `MTAudioProcessingTap` on the AVPlayer item's audio mix. The playback stack does not move to AVAudioEngine. AVPlayer gives a tap no audio for HLS, so on iOS Channel Mode has no effect on an HLS source. The mode stays set and applies again when a progressive file (mp3, m4a) plays.

An item has one audio mix, and the native audio tap (`AVPlayerAudioTap`, [`canon/audio-tap.md`](../../canon/audio-tap.md)) also needs one. So while a tap consumer is subscribed, the audio tap's mix replaces the item's Channel Mode mix, and the audio tap plays Channel Mode itself: it captures the audio for its consumers first, then applies Channel Mode, then the output gain. When the last consumer leaves, the item gets its Channel Mode mix back.

## Considered options

- **Move playback to AVAudioEngine**: rejected. It would rebuild everything the **PlayerEngine** gets from AVPlayer: streaming, HLS, buffering, AirPlay and now playing. That is a very large change for one setting.
- **A tap on the AVPlayer item (chosen)**: a small change inside the engine. It costs Channel Mode on HLS. A source that puts different content on each side is usually a file, not a live stream, so the cost is small.

For the audio tap beside it:

- **Two inputs in one mix, a Channel Mode tap on the audio track and the audio tap on the track mix**: rejected. The order AVFoundation runs them in is not documented, so what a consumer hears could change between OS versions.
- **The audio tap replaces the Channel Mode mix and plays the mode after it captures (chosen)**: one tap runs at a time, and the order is fixed in our code.
- **Consumers hear the audio after Channel Mode**: rejected. A consumer such as a recognizer or a visualizer observes the decoded source, the same way it ignores the volume (`spec-tapped-pcm-is-independent-of-player-volume`). If it followed the mode, a change of mode would change the consumer's input mid-stream.

## Consequences

- **Each item that loads needs its own tap.** An item that loads without one plays in stereo, whatever the mode.
- **An HLS source plays in stereo on iOS, but follows Channel Mode on Android and web.** The public docs must say so. If Channel Mode is needed on HLS later, the only way is to leave AVPlayer, and that reopens this decision.
- **The audio tap plays Channel Mode only for an item that had a Channel Mode mix.** The iOS 27 audio tap reaches HLS audio, but an HLS item still plays in stereo while a consumer is subscribed. So subscribing a consumer never changes what the listener hears.
- **Tap consumers receive the audio before Channel Mode** (`spec-tapped-pcm-precedes-channel-mode`).
