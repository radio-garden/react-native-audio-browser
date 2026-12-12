---
description: 'Observe decoded PCM audio buffers from native iOS or Android code while a stream plays, independent of player volume, for visualizers or speech recognition.'
---

# Audio Tap (iOS & Android)

Native iOS and Android code in your host app can observe the active stream's
decoded LPCM samples without replacing the player or disturbing playback.

- **Android** — works across every API level the library targets via a
  pass-through Media3 `AudioProcessor` installed in ExoPlayer's
  `DefaultAudioSink`. While a consumer is subscribed, audio offload
  (`AUDIO_OFFLOAD_MODE_ENABLED`) is temporarily disabled so decoded PCM flows
  through the processor pipeline, and restored once the last consumer cancels.
- **iOS** — attaches lazily only when at least one consumer is subscribed, and
  stays inert until the app and library are built with **Xcode 27** and run on
  **iOS 27.0+**.

::: warning iOS availability
Below Xcode 27 or on iOS 26 and earlier, `AudioTap.isSupported` (Objective-C:
`RNABAudioTap.isSupported`) is `false` and `subscribe` returns an inert token
without touching playback. On Android, `AudioTap.isSupported` is always `true`.
:::

## Subscribing on Android (Kotlin)

Import `com.audiobrowser.tap.AudioTap`, `AudioTapConsumer`, `AudioTapFormat`,
and `AudioTapSubscription`:

```kotlin
import com.audiobrowser.tap.AudioTap
import com.audiobrowser.tap.AudioTapConsumer
import com.audiobrowser.tap.AudioTapFormat
import com.audiobrowser.tap.AudioTapSubscription
import java.nio.ByteBuffer

class TapObserver : AudioTapConsumer {
  private var token: AudioTapSubscription? = null

  fun start() {
    token = AudioTap.subscribe(this)
  }

  fun stop() {
    token?.cancel()
    token = null
  }

  override fun onPrepare(format: AudioTapFormat) {
    // Interleaved signed 16-bit native-order PCM (C.ENCODING_PCM_16BIT) before buffers arrive.
  }

  override fun onBuffer(buffer: ByteBuffer, presentationTimeUs: Long, droppedFrames: Int) {
    // Read-only view on com.audiobrowser.audio-tap; each consumer gets its own position/limit.
  }

  override fun onReset() {
    // End, track switch, stop, error, or seek.
  }
}
```

Retain the returned `AudioTapSubscription` token and call `cancel()` (or
`close()`) when finished.

## Subscribing on iOS (Objective-C / Swift)

Which header you import depends on how your app links `AudioBrowser`:

- **CocoaPods React Native apps** — CocoaPods `AudioBrowser` exports C++ Nitrogen
  headers and disables module ObjC header installation, so Swift files cannot
  `import AudioBrowser`. Use `#import <AudioBrowser/RNABAudioTap.h>` in
  Objective-C++ or via your app's Swift bridging header.
- **SwiftPM / Swift-only targets** — `import AudioBrowser` exposes
  `AudioTap`, `AudioTapConsumer`, and `AudioTapSubscription` directly.

```objc
#import <AudioBrowser/RNABAudioTap.h>

@interface TapObserver : NSObject <RNABAudioTapConsumer>
@property (nonatomic, strong, nullable) RNABAudioTapSubscription *token;
@end

@implementation TapObserver

- (void)start {
  self.token = [RNABAudioTap subscribe:self];
}

- (void)audioTapDidPrepareFormat:(AVAudioFormat *)format {
  // Negotiated Float32 LPCM format before buffers arrive.
}

- (void)audioTapDidReceiveBuffer:(AVAudioPCMBuffer *)buffer
                presentationTime:(CMTime)pts
                   droppedFrames:(AVAudioFrameCount)droppedFrames {
  // Shared read-only buffer on com.audiobrowser.audio-tap.
}

- (void)audioTapDidReset {
  // End, track switch, stop, error, or seek.
}

@end
```

Retain both the consumer and the returned subscription token; releasing or
cancelling the token detaches the tap once no consumers remain.

## Delivery semantics

- **Delivery queue / thread** — all three callbacks fire sequentially on the
  dedicated `com.audiobrowser.audio-tap` queue (iOS) or daemon thread (Android),
  never on CoreAudio's render thread or ExoPlayer's playback thread.
- **Read-only shared buffers** — every subscriber receives the same decoded PCM
  data (`AVAudioPCMBuffer` on iOS; independent read-only `ByteBuffer` views on
  Android); never mutate it in place, and avoid blocking delivery since one slow
  consumer can cause ring overflow (`droppedFrames`) for all subscribers.
- **Volume-independent PCM** — tapped buffers hold full-scale decoded LPCM even
  when `volume` is `0` or a sleep-timer fade is running; speaker attenuation is
  applied downstream of the tap.
- **Audio offload on Android** — offloaded playback bypasses Media3's audio
  processors, so subscribing automatically switches `AUDIO_OFFLOAD_MODE_ENABLED`
  off until the last consumer cancels.
- **Lifecycle resets** — track switches, stops, errors, end-of-track, and
  seeks trigger a reset followed by a fresh prepare when the next audio starts.
  Pausing produces a gap with no reset.

## Converting to 16 kHz mono (iOS)

Speech recognizers expect 16 kHz mono Float32. Rebuild your `AVAudioConverter`
from the tap's negotiated LPCM `AVAudioFormat` in `audioTapDidPrepare`, reset it
on both `audioTapDidReset` and `droppedFrames > 0`, and convert via an input
block.

### Objective-C (CocoaPods host apps)

```objc
#import <AudioBrowser/RNABAudioTap.h>

@interface Mono16kConverter : NSObject <RNABAudioTapConsumer>
@property (nonatomic, strong) AVAudioFormat *target;
@property (nonatomic, strong, nullable) AVAudioConverter *converter;
@end

@implementation Mono16kConverter

- (instancetype)init {
  if ((self = [super init])) {
    _target = [[AVAudioFormat alloc]
        initWithCommonFormat:AVAudioPCMFormatFloat32
                  sampleRate:16000
                    channels:1
                 interleaved:NO];
  }
  return self;
}

- (void)audioTapDidPrepareFormat:(AVAudioFormat *)format {
  self.converter = [[AVAudioConverter alloc] initFromFormat:format
                                                   toFormat:self.target];
}

- (void)audioTapDidReceiveBuffer:(AVAudioPCMBuffer *)buffer
                presentationTime:(CMTime)pts
                   droppedFrames:(AVAudioFrameCount)droppedFrames {
  AVAudioConverter *converter = self.converter;
  if (!converter) return;
  if (droppedFrames > 0) [converter reset];
  double ratio = self.target.sampleRate / buffer.format.sampleRate;
  AVAudioFrameCount cap = (AVAudioFrameCount)(buffer.frameLength * ratio) + 16;
  AVAudioPCMBuffer *out = [[AVAudioPCMBuffer alloc]
      initWithPCMFormat:self.target frameCapacity:cap];
  if (!out) return;
  __block BOOL fed = NO;
  [converter convertToBuffer:out error:nil
      withInputFromBlock:^AVAudioBuffer *(AVAudioPacketCount n,
                                          AVAudioConverterInputStatus *st) {
    if (fed) { *st = AVAudioConverterInputStatus_NoDataNow; return nil; }
    fed = YES;
    *st = AVAudioConverterInputStatus_HaveData;
    return buffer;
  }];
  if (out.frameLength > 0) { /* Forward 16 kHz mono samples in out. */ }
}

- (void)audioTapDidReset { [self.converter reset]; }

@end
```

### Swift 6 (`import AudioBrowser`)

```swift
import AudioBrowser
import AVFoundation
import CoreMedia
import Foundation

final class Mono16kConverter: AudioTapConsumer, @unchecked Sendable {
  private let target = AVAudioFormat(
    commonFormat: .pcmFormatFloat32,
    sampleRate: 16_000,
    channels: 1,
    interleaved: false
  )!
  private let lock = NSLock()
  private var converter: AVAudioConverter?

  func audioTapDidPrepare(format: AVAudioFormat) {
    let next = AVAudioConverter(from: format, to: target)
    lock.withLock { converter = next }
  }

  func audioTapDidReceive(
    buffer: AVAudioPCMBuffer,
    presentationTime: CMTime,
    droppedFrames: AVAudioFrameCount
  ) {
    guard let conv = lock.withLock({ converter }) else { return }
    if droppedFrames > 0 { conv.reset() }
    let ratio = target.sampleRate / buffer.format.sampleRate
    let cap = AVAudioFrameCount(ceil(Double(buffer.frameLength) * ratio)) + 16
    guard let out = AVAudioPCMBuffer(
      pcmFormat: target,
      frameCapacity: cap
    ) else { return }

    var fed = false
    _ = conv.convert(to: out, error: nil) { _, outStatus in
      guard !fed else {
        outStatus.pointee = .noDataNow
        return nil
      }
      fed = true
      outStatus.pointee = .haveData
      return buffer
    }
    if out.frameLength > 0 {
      // Forward 16 kHz mono samples in `out`.
    }
  }

  func audioTapDidReset() {
    lock.withLock { converter?.reset() }
  }
}
```
