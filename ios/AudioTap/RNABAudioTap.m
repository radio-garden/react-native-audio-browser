#import "RNABAudioTap.h"

#if __has_include(<AudioBrowser/AudioBrowser-Swift.h>)
#import <AudioBrowser/AudioBrowser-Swift.h>
#elif __has_include("AudioBrowser-Swift.h")
#import "AudioBrowser-Swift.h"
#endif

@interface RNABAudioTapSubscription ()
@property (nonatomic, strong, readonly) RNABAudioTapSubscriptionBridge *bridge;
- (instancetype)initWithBridge:(RNABAudioTapSubscriptionBridge *)bridge;
@end

@implementation RNABAudioTapSubscription

- (instancetype)initWithBridge:(RNABAudioTapSubscriptionBridge *)bridge {
    self = [super init];
    if (self) {
        _bridge = bridge;
    }
    return self;
}

- (void)cancel {
    [self.bridge cancel];
}

- (void)dealloc {
    [_bridge cancel];
}

@end

@implementation RNABAudioTap

+ (BOOL)isSupported {
    return RNABAudioTapBridge.isSupported;
}

+ (RNABAudioTapSubscription *)subscribe:(id<RNABAudioTapConsumer>)consumer {
    __weak id<RNABAudioTapConsumer> weakConsumer = consumer;
    RNABAudioTapSubscriptionBridge *bridge = [RNABAudioTapBridge
        subscribeOnPrepare:^(AVAudioFormat *format) {
            [weakConsumer audioTapDidPrepareFormat:format];
        }
        onReceive:^(AVAudioPCMBuffer *buffer, CMTime presentationTime, AVAudioFrameCount droppedFrames) {
            [weakConsumer audioTapDidReceiveBuffer:buffer
                                  presentationTime:presentationTime
                                     droppedFrames:droppedFrames];
        }
        onReset:^{
            [weakConsumer audioTapDidReset];
        }];
    return [[RNABAudioTapSubscription alloc] initWithBridge:bridge];
}

@end
