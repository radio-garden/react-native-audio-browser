require "json"

package = JSON.parse(File.read(File.join(__dir__, "package.json")))

Pod::Spec.new do |s|
  s.name         = "AudioBrowser"
  s.version      = package["version"]
  s.summary      = package["description"]
  s.homepage     = package["homepage"]
  s.license      = package["license"]
  s.authors      = package["author"]

  s.platforms    = { :ios => "16.0", :visionos => 1.0 }
  s.source       = { :git => "https://github.com/puckey/react-native-audio-browser.git", :tag => "#{s.version}" }

  s.swift_version = '6.3'

  s.source_files = [
    # Implementation (Swift)
    "ios/**/*.{swift}",
    # Autolinking/Registration (Objective-C++)
    "ios/**/*.{m,mm}",
    # Headers (Objective-C)
    "ios/**/*.{h}",
    # Implementation (C++ objects)
    "cpp/**/*.{hpp,cpp}",
  ]

  s.exclude_files = ["ios/Tests/**/*"]

  # Public headers for CarPlay scene delegate and Objective-C audio tap bridge
  s.public_header_files = ["ios/CarPlay/*.h", "ios/AudioTap/*.h"]
  # AudioBrowser-Swift.h uses CMTime and AVAudioFrameCount without importing frameworks when ObjC++ disables modules
  s.prefix_header_contents = <<~PCH
    #ifdef __OBJC__
    #import <AVFoundation/AVFoundation.h>
    #import <CoreMedia/CoreMedia.h>
    #endif
  PCH

  load 'nitrogen/generated/ios/AudioBrowser+autolinking.rb'
  add_nitrogen_files(s)

  s.dependency 'React-jsi'
  s.dependency 'React-callinvoker'
  s.dependency 'Kingfisher', '~> 8.6'
  s.dependency 'SwiftDraw', '~> 0.18'
  install_modules_dependencies(s)

  s.frameworks = 'CarPlay', 'Intents', 'MediaToolbox'
end
