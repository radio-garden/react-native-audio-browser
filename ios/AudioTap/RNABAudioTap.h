#import <AVFoundation/AVFoundation.h>
#import <CoreMedia/CoreMedia.h>
#import <Foundation/Foundation.h>

NS_ASSUME_NONNULL_BEGIN

/// Receives decoded PCM buffers and stream lifecycle events from the active player.
@protocol RNABAudioTapConsumer <NSObject>

/// Called on the com.audiobrowser.audio-tap queue before any buffer for the active stream.
- (void)audioTapDidPrepareFormat:(AVAudioFormat *)format;

/// Called on com.audiobrowser.audio-tap with shared read-only LPCM samples for the active stream.
/// All consumers share the underlying ring; droppedFrames counts overflow frames skipped since
/// the previous delivered buffer when any consumer falls behind.
- (void)audioTapDidReceiveBuffer:(AVAudioPCMBuffer *)buffer
                presentationTime:(CMTime)presentationTime
                   droppedFrames:(AVAudioFrameCount)droppedFrames;

/// Called on com.audiobrowser.audio-tap when the tapped stream ends, seeks,
/// changes, or detaches. Pausing causes a gap with no reset.
- (void)audioTapDidReset;

@end

/// Token keeping an `RNABAudioTap` subscription alive until cancelled or released.
@interface RNABAudioTapSubscription : NSObject

- (instancetype)init NS_UNAVAILABLE;

/// Detaches the consumer. Safe to call more than once.
- (void)cancel;

@end

/// Objective-C facade for `AudioTap` (`import AudioBrowser` triggers C++ Nitro umbrella headers in CocoaPods host apps).
@interface RNABAudioTap : NSObject

- (instancetype)init NS_UNAVAILABLE;

/// YES only when built with the iOS 27 SDK and running on iOS 27.0 or later.
@property (class, readonly) BOOL isSupported;

/// Subscribes `consumer` weakly. Retain both `consumer` and the returned token to keep receiving;
/// below iOS 27 this returns an inert token and never touches playback.
+ (RNABAudioTapSubscription *)subscribe:(id<RNABAudioTapConsumer>)consumer __attribute__((warn_unused_result));

@end

NS_ASSUME_NONNULL_END
