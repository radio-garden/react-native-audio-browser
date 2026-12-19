## [1.0.0-next.45](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.44...v1.0.0-next.45) (2026-12-18)

### Bug Fixes

* **ios:** move artwork and playback persistence work off the main actor ([4f47cb0](https://github.com/radio-garden/react-native-audio-browser/commit/4f47cb05af0a0c5de76282bfacb6ffea92986a83))

### Performance Improvements

* avoid main thread waits in the playback bridge ([db912ae](https://github.com/radio-garden/react-native-audio-browser/commit/db912aee3fcedc666baf65c0305ee0bc7d7fdd04))

### Other changes

* integrate next service binding fixes ([b9b126d](https://github.com/radio-garden/react-native-audio-browser/commit/b9b126d0f255eb7835e65ac02d8ff1cc514a160a))

## [1.0.0-next.44](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.43...v1.0.0-next.44) (2026-12-16)

### Bug Fixes

* **android:** retain warnings recorded during battery checks ([bc5d1ab](https://github.com/radio-garden/react-native-audio-browser/commit/bc5d1ab1b604dc7bf167ce9b74645f13c0e852c8))

### Performance Improvements

* **android:** move browse decoding and battery checks off main ([72ee0ba](https://github.com/radio-garden/react-native-audio-browser/commit/72ee0ba4a4bffc9795ddd1becf34a59120f8b1a0))

### Other changes

* merge next for Android threading checks ([bc05755](https://github.com/radio-garden/react-native-audio-browser/commit/bc05755851c8400ed7ee52e39d8b141fcaf4d15f))

## [1.0.0-next.43](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.42...v1.0.0-next.43) (2026-12-16)

### Bug Fixes

* **android:** set up and play when Android refuses the service bind ([d20dab1](https://github.com/radio-garden/react-native-audio-browser/commit/d20dab195c30161dc66b544aa5a924ee0f78e539))
* **android:** turn off only the feature whose registration Android refuses ([672efab](https://github.com/radio-garden/react-native-audio-browser/commit/672efabd5916f1cbb8bbdf05e4881d0c6197d77c))

## [1.0.0-next.42](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.41...v1.0.0-next.42) (2026-12-16)

### Features

* **android:** log the media service's lifecycle under a tag a host can keep ([b55fcdd](https://github.com/radio-garden/react-native-audio-browser/commit/b55fcdd37e65e827bc0f5681a73d59e4e08f5e2d)), closes [svc#n](https://github.com/radio-garden/svc/issues/n)

### Bug Fixes

* **android:** count a network as online when Android 11 refuses its capabilities ([aee3efe](https://github.com/radio-garden/react-native-audio-browser/commit/aee3efee323894946822f33f49b2a3a759f79d88))
* **android:** follow the player owner instead of caching it, and bind again after a dead binding ([97d9b96](https://github.com/radio-garden/react-native-audio-browser/commit/97d9b96fdf15947b9af2e6882bdb5850ff66e7ee))
* **android:** give the process one player owner instead of reading the service's binder ([7964a18](https://github.com/radio-garden/react-native-audio-browser/commit/7964a1837fb17558ecc7d054e9560cbc3c145819))
* **android:** keep a replaced AudioBrowser off the player owner, and catch a refused rebind ([26e3187](https://github.com/radio-garden/react-native-audio-browser/commit/26e3187eca33f36a36cbe4514387453797377025))
* **android:** keep playing when Android 11 refuses a network callback registration ([be4592b](https://github.com/radio-garden/react-native-audio-browser/commit/be4592b0c028a287461f3679c5132a60f330051f))
* **android:** let a refused bind leave nothing bound, and end each owner's wiring with it ([5a05b7b](https://github.com/radio-garden/react-native-audio-browser/commit/5a05b7be7c33b8b214332411a3a22ac9fcd5ac95))
* **android:** release a session left by an earlier service before building one ([093e9e4](https://github.com/radio-garden/react-native-audio-browser/commit/093e9e41a77502e22f2b3f7d2c68f89424ec5ee1))
* **android:** start the media service when Android refuses its headless bind ([86183d6](https://github.com/radio-garden/react-native-audio-browser/commit/86183d6fba932cde2314595b0bcd4dbead705491))
* **android:** stop the network monitor without unregistering a callback Android refused ([24e2df7](https://github.com/radio-garden/react-native-audio-browser/commit/24e2df7c5b734a6fa6835dd258d3f8744b69ac09))

### Documentation

* **android:** name wireIfNew's parameter in its KDoc ([896e9f0](https://github.com/radio-garden/react-native-audio-browser/commit/896e9f0fc6ef7ea6e5fdfb891cad0ec08338b269))

## [1.0.0-next.41](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.40...v1.0.0-next.41) (2026-12-10)

### Bug Fixes

* **android:** move SystemVolumeMonitor AudioManager reads off main thread ([ffe3d0e](https://github.com/radio-garden/react-native-audio-browser/commit/ffe3d0ea5ce4f5c6b24283ff96564b2f4adb061f))
* **android:** skip remote outputs teardown during Player.setupFromStore ([4ac0a8c](https://github.com/radio-garden/react-native-audio-browser/commit/4ac0a8c9c47b87e9a9a97bfd7e46ad5011ab4fc5))

## [1.0.0-next.40](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.39...v1.0.0-next.40) (2026-12-10)

### Bug Fixes

* **web:** keep the latest track selection when an earlier one resolves last ([6efe45a](https://github.com/radio-garden/react-native-audio-browser/commit/6efe45a350d56393682bcd3fff41643ca17c6713))
* **web:** record the queue's source path only when its expansion applies ([004cfea](https://github.com/radio-garden/react-native-audio-browser/commit/004cfead3b3a449778b74d0d39f98605ec107d22))
* **web:** skip the initial navigation when there is nothing to browse ([37d2cef](https://github.com/radio-garden/react-native-audio-browser/commit/37d2cef2e81455dc744293fdce614d72fbae0e62))

## [1.0.0-next.39](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.38...v1.0.0-next.39) (2026-12-09)

### Bug Fixes

* **web:** clear the navigation error when a refresh reloads the page ([48f9bd6](https://github.com/radio-garden/react-native-audio-browser/commit/48f9bd6378269afe16d334625c46ca5cd89a4392))
* **web:** keep the content while a refresh reloads the page ([2743048](https://github.com/radio-garden/react-native-audio-browser/commit/274304828c53daf43974b6df6ff986ba1583a3d6)), closes [#351](https://github.com/radio-garden/react-native-audio-browser/issues/351)

### Code Refactors

* **web:** leave clearing the navigation error to navigate ([5dafe36](https://github.com/radio-garden/react-native-audio-browser/commit/5dafe36aac1220e2680e774b88f06205fda70aac))

## [1.0.0-next.38](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.37...v1.0.0-next.38) (2026-12-09)

### Bug Fixes

* **android:** run OutputMonitor AudioManager calls off the main thread ([def699a](https://github.com/radio-garden/react-native-audio-browser/commit/def699af74d5b39a50edc81f63c2758a3f35006f))

### Performance Improvements

* **android:** skip OutputMonitor foreground polling below API 33 ([c4f8a09](https://github.com/radio-garden/react-native-audio-browser/commit/c4f8a09cb32648d9e35d2e1e081e951ef87a8278))

## [1.0.0-next.37](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.36...v1.0.0-next.37) (2026-12-08)

### Bug Fixes

* **web:** add a seekBy during a load to the position the load starts at ([77348ff](https://github.com/radio-garden/react-native-audio-browser/commit/77348ff49a4072e423dbccd5b95d64b8470bf089))
* **web:** hold the Media Session scrubber still while playback stalls ([16c9c84](https://github.com/radio-garden/react-native-audio-browser/commit/16c9c84f655d705f0897a6c1eb3d96e09fb7e14b))
* **web:** hydrate a page's favorites after its artwork resolves ([f5eed95](https://github.com/radio-garden/react-native-audio-browser/commit/f5eed959c013836caa480aeed537909ab7df44e3))
* **web:** keep a stalled live stream playing in the Media Session ([de2467e](https://github.com/radio-garden/react-native-audio-browser/commit/de2467ee9518acc1da0f468e2e9a99bd4f2f7f37))
* **web:** let setFavorites change tracks that are already queued or on screen ([eb813ec](https://github.com/radio-garden/react-native-audio-browser/commit/eb813ec9d623062673734c4b7b9d104b80a9ac01)), closes [#343](https://github.com/radio-garden/react-native-audio-browser/issues/343)
* **web:** report the Media Session position at the real rate, without progress events ([5399834](https://github.com/radio-garden/react-native-audio-browser/commit/5399834dc0ddffb0842d3ae3109d22dda8298013))
* **web:** resync the Media Session playback state when the duration changes ([6533dd7](https://github.com/radio-garden/react-native-audio-browser/commit/6533dd7572d42b2f53b38a228674239a3bf8fc85))
* **web:** route the heart toggle through the setFavorites restamp, by queue index ([ac1ca06](https://github.com/radio-garden/react-native-audio-browser/commit/ac1ca062bcb8d9aa4aa35b1b41a256604a1e8ed4)), closes [#343](https://github.com/radio-garden/react-native-audio-browser/issues/343)
* **web:** show a favorite toggle on the active track, and keep it one track ([c017287](https://github.com/radio-garden/react-native-audio-browser/commit/c017287835be3f879c472adcf0170ef0c32e007c))
* **web:** toggle the active track's favorite from its flag alone ([c38c23a](https://github.com/radio-garden/react-native-audio-browser/commit/c38c23a33c07ce5b0d2acac9a31fc284119f48d4))
* **web:** toggle the active track's favorite from its own flag ([ed7b4a5](https://github.com/radio-garden/react-native-audio-browser/commit/ed7b4a58e88b146f6a8a4c77807d6ab62c1f61af))

### Code Refactors

* **web:** name the position hook after the clock, and read the element for every report ([5581343](https://github.com/radio-garden/react-native-audio-browser/commit/558134371de4d3fac2a1e1da3656e51162847b08))

## [1.0.0-next.36](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.35...v1.0.0-next.36) (2026-12-08)

### Bug Fixes

* **ios:** keep remote command targets across option updates ([7969f79](https://github.com/radio-garden/react-native-audio-browser/commit/7969f79555d13fbd1a80cc9fb4f44d2ef4a9aa7d))
* **ios:** keep the now-playing session across player reloads ([86188f0](https://github.com/radio-garden/react-native-audio-browser/commit/86188f0b14aa6a054cbc02a7642a073b8e3e146c))
* **ios:** never remove a remote command target from a live center ([ef81f13](https://github.com/radio-garden/react-native-audio-browser/commit/ef81f13e835b797ff594a3da3e53b491d68024ec))
* **web:** build the player once when setupPlayer() calls overlap ([4142fda](https://github.com/radio-garden/react-native-audio-browser/commit/4142fdaa26d6b25722bfb640b0e146de188b51f5))
* **web:** clamp setVolume to 0–1 instead of throwing ([0496887](https://github.com/radio-garden/react-native-audio-browser/commit/0496887c8370cd48389107d36ce4cb5f84535e03))
* **web:** clear the tabs when the browser is configured without them ([a0a309f](https://github.com/radio-garden/react-native-audio-browser/commit/a0a309f5a915919888bff732fcdfad2baa573318)), closes [#349](https://github.com/radio-garden/react-native-audio-browser/issues/349)
* **web:** follow the play intent when the browser pauses or resumes the audio ([311822e](https://github.com/radio-garden/react-native-audio-browser/commit/311822ea880e341c516da243ef4ad3f194f73e4e))
* **web:** guard an outside pause and an outside resume alike ([ccebb0f](https://github.com/radio-garden/react-native-audio-browser/commit/ccebb0f589ec8cb45349820d1c42a5147d7b28f3))
* **web:** hydrate a track load() gets when the queue has no current entry ([47d7106](https://github.com/radio-garden/react-native-audio-browser/commit/47d71068696634da2aff336f388bd96078331a66))
* **web:** hydrate favorites and resolve artwork for tracks from add() and load() ([ca849d8](https://github.com/radio-garden/react-native-audio-browser/commit/ca849d89c81ceefd4d1bff61e2d76eb086142a31))
* **web:** keep the intent after stop() when the element resumes from outside ([5d6149c](https://github.com/radio-garden/react-native-audio-browser/commit/5d6149cc9fe748fc467f995389a2e23d7dcce14d))
* **web:** keep the shuffle order when shuffle is enabled while already on ([f785168](https://github.com/radio-garden/react-native-audio-browser/commit/f78516894e8a7e3288c309587010b823746628d8))
* **web:** leave the intent alone on a pause event a play() has overtaken ([f407c49](https://github.com/radio-garden/react-native-audio-browser/commit/f407c4943c79662e0f95ae344c3a26ea3fd03588))
* **web:** log an error when setVolume ignores a NaN level ([3cee2bd](https://github.com/radio-garden/react-native-audio-browser/commit/3cee2bd7b9c9ff8681f0dbd2f8403e984f75ce44))
* **web:** read -1 from getQueueVersion() before the player is set up ([9fe4bed](https://github.com/radio-garden/react-native-audio-browser/commit/9fe4bed7d263244c0392de55417bee28ceb8e5d1))
* **web:** register the Media Session handlers at setupPlayer() ([22158fb](https://github.com/radio-garden/react-native-audio-browser/commit/22158fb6f67cc21993abb5cd969c196cf8c262ae))
* **web:** reload a failed track on a skip to the active index ([397a725](https://github.com/radio-garden/react-native-audio-browser/commit/397a725d3dfdb43c079e980fdd4375ec1e858931))
* **web:** report a 2xx browse response that does not parse as http-error ([37a98d7](https://github.com/radio-garden/react-native-audio-browser/commit/37a98d71f0e9e1b7683536bffa5f888ae187a0e9))
* **web:** throw on a fractional index in add and move ([1991627](https://github.com/radio-garden/react-native-audio-browser/commit/199162758f8879c54d1e9494287045bb104cf35a)), closes [#369](https://github.com/radio-garden/react-native-audio-browser/issues/369)
* **web:** throw on a NaN index in add and move, instead of corrupting the queue ([223c472](https://github.com/radio-garden/react-native-audio-browser/commit/223c47245220dc6a295a76643c480d739e4a9718)), closes [#369](https://github.com/radio-garden/react-native-audio-browser/issues/369)

### Code Refactors

* **ios:** build the now-playing session through a seam ([085e8be](https://github.com/radio-garden/react-native-audio-browser/commit/085e8be241ab57b24872915a2170404618edd001))
* **web:** await the decoder so a rejecting one is http-error too ([a8ba6fd](https://github.com/radio-garden/react-native-audio-browser/commit/a8ba6fdd8a6294d173441b20a33d6e2cf55ae77e))
* **web:** name the idle state that re-prepare and skip share ([e968c36](https://github.com/radio-garden/react-native-audio-browser/commit/e968c36bbdc0bf233bd17f5383eaec30cd285573))
* **web:** raise each request failure once in HttpClient ([7895e5d](https://github.com/radio-garden/react-native-audio-browser/commit/7895e5d3fe678980bf05dcdcdf7d4e4401406393))

### Documentation

* **web:** limit the setVolume NaN rule to iOS and web ([115924d](https://github.com/radio-garden/react-native-audio-browser/commit/115924de58ce42057e08a11920b0e09cc91e0cb0))
* **web:** say that insert's fraction check differs from native ([d1adec8](https://github.com/radio-garden/react-native-audio-browser/commit/d1adec85ca9e22b35945efee608c46a92c1dc37a))

## [1.0.0-next.35](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.34...v1.0.0-next.35) (2026-12-08)

### Bug Fixes

* **android:** clear the lint errors in the session callback and connection-end source ([963070f](https://github.com/radio-garden/react-native-audio-browser/commit/963070f3ecf1f947a844d489b6ccb70bbf3dde7f))

## [1.0.0-next.34](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.33...v1.0.0-next.34) (2026-12-08)

### Bug Fixes

* **web:** align URL building, route errors, player setup, and queue state with native ([632ba96](https://github.com/radio-garden/react-native-audio-browser/commit/632ba9694bcc056063b300b41516a64b633bea14))

### Code Refactors

* **web:** own pendingSeek on LoadAttempt and simplify BrowserManager ([f927874](https://github.com/radio-garden/react-native-audio-browser/commit/f9278742ccb1304b23e917d9484d1b786ebeb362))

## [1.0.0-next.33](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.32...v1.0.0-next.33) (2026-12-08)

### Bug Fixes

* **android:** use API 24 default network callback for Cast ([fa3d3f7](https://github.com/radio-garden/react-native-audio-browser/commit/fa3d3f70e7c9ddb4a4f2e036a70fc7604f616b96))

## [1.0.0-next.32](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.31...v1.0.0-next.32) (2026-12-08)

### Features

* **gate:** take a resolver per request kind ([9fbca82](https://github.com/radio-garden/react-native-audio-browser/commit/9fbca82d8495d2a803f38dbe615df7580b4a8050))

### Bug Fixes

* **gate:** ask the resolver only for the request kinds it lists ([b4cff38](https://github.com/radio-garden/react-native-audio-browser/commit/b4cff38ca603bc04dc25cc24ab48ec34bce753b6))
* **gate:** take a resolver map after the chrome, and refuse a play only false allows ([2a1a6b6](https://github.com/radio-garden/react-native-audio-browser/commit/2a1a6b67c7c5dc26c522479c6df0fa2623284e6e))

### Code Refactors

* **gate:** extract the Android gate and drop the tile's served-chrome memo ([cbc48e4](https://github.com/radio-garden/react-native-audio-browser/commit/cbc48e4851f8d586a4885c24397fa064431a1d24))

## [1.0.0-next.31](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.30...v1.0.0-next.31) (2026-12-03)

### Bug Fixes

* address PR [#541](https://github.com/radio-garden/react-native-audio-browser/issues/541) review blockers and nits ([2b34f45](https://github.com/radio-garden/react-native-audio-browser/commit/2b34f45a9d4c75a8bb2384d6f41ef5eee895084b))
* address review blockers for Cast ktfmt, setup serialization, and sleep timer state ([db60ca5](https://github.com/radio-garden/react-native-audio-browser/commit/db60ca54d600a0292b7dce82a8fcb9a2e9659b64))
* align header merging, Android NaN volume handling, and Package.swift formatting ([954a1c3](https://github.com/radio-garden/react-native-audio-browser/commit/954a1c339e83a3dfcaf7bd08b5797651c386d198))
* **android:** drop continuous MediaRouter discovery flag on remote outputs ([104bdb4](https://github.com/radio-garden/react-native-audio-browser/commit/104bdb4853a034216c6e9e1bcf6f72796a734e19))
* **android:** keep artwork disk cache across process starts ([de5eba3](https://github.com/radio-garden/react-native-audio-browser/commit/de5eba3bf86e20a0cbd1908969cc6cded6cdecee))
* **android:** pass track artwork path to request-layer transforms ([0976a3a](https://github.com/radio-garden/react-native-audio-browser/commit/0976a3acb433cf22f544517d324cb064bfc21f1b))
* **android:** return fallback on sync calls after dispose ([9184fa1](https://github.com/radio-garden/react-native-audio-browser/commit/9184fa1e55f039f477347bb4133a6ceb51a4eaa2))
* **android:** seek to live edge on retry and prioritize focus suppression ([0d1c02a](https://github.com/radio-garden/react-native-audio-browser/commit/0d1c02a44d398f4aba3d41fb3ace9de4894d5d9e))
* **android:** share in-flight layer resolvers per generation ([dc7e769](https://github.com/radio-garden/react-native-audio-browser/commit/dc7e769f89e4cff93444d411b4821c227dcbb05e))
* **ios:** synchronize JS callback properties across threads ([bcd9890](https://github.com/radio-garden/react-native-audio-browser/commit/bcd9890099519f7bcb4f508bfa01f4add35e0e6f))
* **ios:** wake retry loop on connectivity changes and run spec retry cases ([a973be3](https://github.com/radio-garden/react-native-audio-browser/commit/a973be34cf7fc771d32f28a7d3cda3f1ac1a0b98))

### Code Refactors

* Android and iOS naming and cleanup follow-ups ([1420f1c](https://github.com/radio-garden/react-native-audio-browser/commit/1420f1ca05e5b0bd0a34f3a95561478c808fdd74))

### Other changes

* **stream-cases:** grant ACCESS_LOCAL_NETWORK on Android 17 ([934a8ef](https://github.com/radio-garden/react-native-audio-browser/commit/934a8ef950fa0045a825061878df310b1eb475c0))

## [1.0.0-next.30](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.29...v1.0.0-next.30) (2026-12-02)

### Features

* **ios:** let a gate resolver refuse what a Siri request plays ([ccbea32](https://github.com/radio-garden/react-native-audio-browser/commit/ccbea32661a665bda54e3bd5f7aaf018bdd10e20))

### Bug Fixes

* **android:** release settled Promise continuations in AwaitCancellable ([fbc3d9c](https://github.com/radio-garden/react-native-audio-browser/commit/fbc3d9c8000835b796a1b2632bcc190e708a378a))
* **ios:** derive Siri media-item resolution from MediaIntentCriteria ([31aa68a](https://github.com/radio-garden/react-native-audio-browser/commit/31aa68a4fb014d8c59d916843905a73550e83e74))
* **ios:** handle cold Siri resume race with launch restore and isolate play gate reason ([1555420](https://github.com/radio-garden/react-native-audio-browser/commit/1555420afa9dc940324dd09e6ab12ae09b765d9f))
* **ios:** resolve the media items of a Siri play request ([19bdc9b](https://github.com/radio-garden/react-native-audio-browser/commit/19bdc9b725690845cb75c224bc1afce195d0afc9))

### Documentation

* **canon:** specify that a gate resolver can refuse what a Siri request plays ([f643799](https://github.com/radio-garden/react-native-audio-browser/commit/f643799cc310ffb3c79f8cbfaf8b4ad3101f92ac))
* **gate:** explain how a resolver refuses what a voice request plays ([3ff97dd](https://github.com/radio-garden/react-native-audio-browser/commit/3ff97dd3187b711ff6de768283fd013205a9783d))

## [1.0.0-next.29](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.28...v1.0.0-next.29) (2026-12-01)

### Code Refactors

* **android:** remove unused Player.imageLoader field ([046bef5](https://github.com/radio-garden/react-native-audio-browser/commit/046bef5d42fd91bb4bd7547cdfd93bac4b933b5c))

### Other changes

* build lib/ directly in build and prepack instead of prepare ([a10df83](https://github.com/radio-garden/react-native-audio-browser/commit/a10df836257ee327ca70a08a140a94f40162232e))

## [1.0.0-next.28](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.27...v1.0.0-next.28) (2026-11-30)

### Bug Fixes

* **ios:** stop rebuilding CarPlay Now Playing buttons on shuffle or repeat change ([98ff317](https://github.com/radio-garden/react-native-audio-browser/commit/98ff3178df6d1c2442303b5a61887c5ccb0145f2))

### Documentation

* specify CarPlay Now Playing button row stability in canon ([16d823a](https://github.com/radio-garden/react-native-audio-browser/commit/16d823a0134442528418d4c6d1a5e89ffa6ae413))

## [1.0.0-next.27](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.26...v1.0.0-next.27) (2026-11-29)

### Features

* **ios:** add AudioTap registry and lock-free PCM ring buffer ([5fd07c5](https://github.com/radio-garden/react-native-audio-browser/commit/5fd07c59c0aee57db8def65ff5306a6f45454a24))
* **ios:** attach iOS 27 MTAudioProcessingTap in AVPlayerEngine ([52008df](https://github.com/radio-garden/react-native-audio-browser/commit/52008df6ea5d9be5bd72fe41c01082a6e160a462)), closes [#if](https://github.com/radio-garden/react-native-audio-browser/issues/if)

### Bug Fixes

* **android:** re-run now-playing formatter when playWhenReady changes ([26efd98](https://github.com/radio-garden/react-native-audio-browser/commit/26efd98f6c436fe7de37e2a9ce0295b15bf5b5dd))
* **ios:** re-run now-playing formatter on playWhenReady changes in terminal states ([22ef39f](https://github.com/radio-garden/react-native-audio-browser/commit/22ef39f97dd217abd74a43459c59c14508aef0b8))
* time out silent browseCallback and searchCallback after 10 s ([c84a0a2](https://github.com/radio-garden/react-native-audio-browser/commit/c84a0a291d7738ba925005bb6c30bc4db821ffcd))

### Documentation

* **canon:** specify 10 s timeout for browse and search callbacks ([1dc1e49](https://github.com/radio-garden/react-native-audio-browser/commit/1dc1e49478a6e4086aa62f085aa435de0e2e1732))
* **canon:** specify native audio tap behaviour ([8da7e21](https://github.com/radio-garden/react-native-audio-browser/commit/8da7e21cdeeba247573fdf40b577c0c5b8244d31))
* **canon:** specify now-playing formatter re-runs on playWhenReady changes ([844a735](https://github.com/radio-garden/react-native-audio-browser/commit/844a73587ed901cd8f5fa615399c4e0b7786e5e9))

## [1.0.0-next.26](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.25...v1.0.0-next.26) (2026-11-29)

### Features

* pass playback state to the now-playing formatter ([166ece0](https://github.com/radio-garden/react-native-audio-browser/commit/166ece05d6211f23f8f1eefe2efd035c9cf81bc4)), closes [#if](https://github.com/radio-garden/react-native-audio-browser/issues/if)

### Bug Fixes

* **android:** give playable browse rows their contextual path as mediaId ([bf2d0b4](https://github.com/radio-garden/react-native-audio-browser/commit/bf2d0b4671e3731f6e86110c03e0504b71c45bc1))
* **ios:** ignore a disabled persisted track when setup stages playWhenReady ([b80d2f3](https://github.com/radio-garden/react-native-audio-browser/commit/b80d2f37fdee5985b07b244380b52f5483639b5f))
* **ios:** report paused immediately on a paused restore ([ef49a27](https://github.com/radio-garden/react-native-audio-browser/commit/ef49a27c390a9c6f77e28952e943a78804a71058))
* **ios:** restore default now-playing lines when the formatter throws ([7a192f8](https://github.com/radio-garden/react-native-audio-browser/commit/7a192f803179bfa6a9f5252d976bad20ffaf0189))
* keep repeat mode and shuffle changes made during a launch restore ([3edcdb3](https://github.com/radio-garden/react-native-audio-browser/commit/3edcdb39f6e7f0370e0e8fc14d55325460fc9963))

### Documentation

* add launch-restore canon specs ([f8d9278](https://github.com/radio-garden/react-native-audio-browser/commit/f8d9278f5650dd49329e2753c98baf14a4af5c5b))
* **canon:** add spec for a silent browseResolver beside media, artwork and search ([710cd80](https://github.com/radio-garden/react-native-audio-browser/commit/710cd80134e109341fd2fd333fc97d573fd42445))
* record Android browse-row contextual mediaId split in ADR 0016 ([7e43c81](https://github.com/radio-garden/react-native-audio-browser/commit/7e43c8183dfb95cbbfef02cde01825e56424b146))

## [1.0.0-next.25](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.24...v1.0.0-next.25) (2026-11-29)

### Features

* **android:** offer a paused restore on a connected car's card ([581fd6d](https://github.com/radio-garden/react-native-audio-browser/commit/581fd6d4b10464c5ebf7acf20a46b1660e74817d))
* **ios:** put a paused restore on CarPlay's now-playing when a car connects ([a5cf8c3](https://github.com/radio-garden/react-native-audio-browser/commit/a5cf8c39678abf0ba181c0d094f26bf2d39470ab))

### Bug Fixes

* **android:** fail a layer resolver that has not settled within 10 s ([4ad8364](https://github.com/radio-garden/react-native-audio-browser/commit/4ad8364cb72a6567846c50b48452fb4723ade96a))
* **android:** keep artwork when the request resolver fails ([4b2ff84](https://github.com/radio-garden/react-native-audio-browser/commit/4b2ff840b76d2dd4d194f3505e7379c3e66cef53))
* **android:** post no notification for a restore that hasn't played ([51b0d23](https://github.com/radio-garden/react-native-audio-browser/commit/51b0d2322b4715c89cf9fe28d0fafa06b0ef8a98))
* **ios:** fail a config callback that has not settled within 10 s ([9b36659](https://github.com/radio-garden/react-native-audio-browser/commit/9b366597a69bd5dd0d3d625563f244d21b80ed9b))
* **ios:** fail a layer resolver that has not settled within 10 s ([a21d54f](https://github.com/radio-garden/react-native-audio-browser/commit/a21d54fb759dcc0abf295155091b15ebc98e9e31))
* **ios:** keep artwork when the request layer fails ([6a59ac6](https://github.com/radio-garden/react-native-audio-browser/commit/6a59ac69817b8e9458a93012e939e11ce354688f))
* **ios:** let a cancellation inside media.resolve cancel the media request ([ebdb063](https://github.com/radio-garden/react-native-audio-browser/commit/ebdb063dd8d201b203956c801a4f2088c03d903c))
* **web:** fail a browse or search whose transform throws ([2796aaa](https://github.com/radio-garden/react-native-audio-browser/commit/2796aaa6ff05e3fd955e4114d17d0afce0757ade))
* **web:** fail a layer resolver that has not settled within 10 s ([1cf1cad](https://github.com/radio-garden/react-native-audio-browser/commit/1cf1cad4a2ba5d39dbe8fabb0c90436343c2b031))
* **web:** fail an async config callback that has not settled within 10 s ([9f00e48](https://github.com/radio-garden/react-native-audio-browser/commit/9f00e48504b40c51898fe6f7560933934e62ff1e))
* **web:** keep a left page's browse failure off the page the user moved to ([3844179](https://github.com/radio-garden/react-native-audio-browser/commit/38441797478b8db898fbd83b5fc70b40c4db2d45))
* **web:** keep a page and its artwork when the request resolver fails ([889276c](https://github.com/radio-garden/react-native-audio-browser/commit/889276c99978aa28b7e0cc262544ecfe9e49c78f))

### Code Refactors

* **android:** extract stall rule into StallTracker ([a8ea5f3](https://github.com/radio-garden/react-native-audio-browser/commit/a8ea5f3fa8b509edaec77293856ff760756910e7))
* **android:** give the resolve and transform sequences one home ([20f17b4](https://github.com/radio-garden/react-native-audio-browser/commit/20f17b40954eca5ebd28a3e8f35e94fed862c8fd))
* drop the 10 s sharing window from GenerationMemo ([8ea45dc](https://github.com/radio-garden/react-native-audio-browser/commit/8ea45dc0fd48bcb3fc732bb70a60a1a1491a5d09))
* **web:** hand content resolution the navigation id from navigate ([e361f60](https://github.com/radio-garden/react-native-audio-browser/commit/e361f6026d8058720232b19234e0ee3f81d0c6eb))
* **web:** route every async config callback through awaitAsyncConfig ([0594ff6](https://github.com/radio-garden/react-native-audio-browser/commit/0594ff676eab966de1de11fb700999b4054a7e76))

### Documentation

* **canon:** drop the request gaps this branch closes ([2d8f435](https://github.com/radio-garden/react-native-audio-browser/commit/2d8f435563b2fec1ae05fe02028d0ec1ecd3fe30))
* **canon:** drop the silent layer resolver gaps ([2e47895](https://github.com/radio-garden/react-native-audio-browser/commit/2e47895b488d9c05220152022ba4380cf272fe99))
* record when a restored session claims a connected car's card ([c73fe88](https://github.com/radio-garden/react-native-audio-browser/commit/c73fe88773548fc18d2af407201d030075826966))
* **web:** name the iOS step that runs media.resolve last ([f813576](https://github.com/radio-garden/react-native-audio-browser/commit/f81357688e337d261750653d0531138588c91e05))

## [1.0.0-next.24](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.23...v1.0.0-next.24) (2026-11-28)

### Documentation

* canon layer resolvers that never answer, artwork, and transform order ([53609a8](https://github.com/radio-garden/react-native-audio-browser/commit/53609a87b07a1909813dd60faaed2692a6ae9b08))
* link the canon from CONTRIBUTING.md by URL ([14ca804](https://github.com/radio-garden/react-native-audio-browser/commit/14ca8045d9b8e4b6dbe18030ba729be0d80d5671))
* say how a change adds or updates a spec of the canon ([691186d](https://github.com/radio-garden/react-native-audio-browser/commit/691186df8fb82a39478b93b4f1c0fafc2f07bccc))
* say media.resolve merges headers and query, and rename the resolver spec ([bd0e6d0](https://github.com/radio-garden/react-native-audio-browser/commit/bd0e6d074a601ee08cafa03549ff04ffb10caec5))
* write the canon of requests, retry and a controller's requests ([33c9e63](https://github.com/radio-garden/react-native-audio-browser/commit/33c9e63c479fb19194c74bdd6b55054ddb6f6758)), closes [#463](https://github.com/radio-garden/react-native-audio-browser/issues/463) [#519](https://github.com/radio-garden/react-native-audio-browser/issues/519) [#519](https://github.com/radio-garden/react-native-audio-browser/issues/519)

## [1.0.0-next.23](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.22...v1.0.0-next.23) (2026-11-28)

### Bug Fixes

* **android:** apply a car's play from another list on Main as well ([26a60a5](https://github.com/radio-garden/react-native-audio-browser/commit/26a60a54251473813656ea479bc16f13129c7e23))
* **android:** keep the favorite state a restamp set when a car's queue is applied ([a5df371](https://github.com/radio-garden/react-native-audio-browser/commit/a5df3718000978a37544aa998e7eff4213a575dd))
* **android:** keep the request layer when the browse resolver throws ([3dafb4c](https://github.com/radio-garden/react-native-audio-browser/commit/3dafb4c9a0d4646b5ea89bb835d127875fd5d725))
* **android:** keep the retry loop's give-up out of the retry tests' waits ([7976267](https://github.com/radio-garden/react-native-audio-browser/commit/79762675a13ad1669f846bee95f73c74ee2cd92d))
* **android:** load a controller's pick of a queue item on an idle engine ([1354cb9](https://github.com/radio-garden/react-native-audio-browser/commit/1354cb9e309f5c9a2bdf7ab488dbd51fe4a0d463))
* **android:** load nothing on a controller's next or previous that stays put ([039a348](https://github.com/radio-garden/react-native-audio-browser/commit/039a34894d81f2fc251f0e45c16092945f7c83eb))
* **android:** load where a controller's next or previous lands, as the app's does ([eeef5dc](https://github.com/radio-garden/react-native-audio-browser/commit/eeef5dcaf86390fcc11f72259c2df6d6e02f8b0d))
* **android:** one rule for a next or previous that stays on its item ([e725327](https://github.com/radio-garden/react-native-audio-browser/commit/e725327592c466bcaf9acebc5cd214b56f6fa760))
* **android:** reload a live item a pause left after a cancelled retry ([413b179](https://github.com/radio-garden/react-native-audio-browser/commit/413b179f33543445a91c10f5b78d3ad87539dd8a))
* **android:** skip to a car's pick in the queue's list where its check runs ([b23b859](https://github.com/radio-garden/react-native-audio-browser/commit/b23b859c1f62606f03b61c6005143bcf295b9da9))
* **android:** wait for the retry loop's held engine at real-time pace ([0c6ac5e](https://github.com/radio-garden/react-native-audio-browser/commit/0c6ac5ecec095e8f5cbb15a306a8c18c0ea0d925))
* **ios:** keep the request layer when the browse resolver throws ([15750f5](https://github.com/radio-garden/react-native-audio-browser/commit/15750f5c0b5087695ffaf5363115cafcf595c03e))
* resolve the request layer before the browse layer on a browse ([1d0f55e](https://github.com/radio-garden/react-native-audio-browser/commit/1d0f55ed3c4d498c023a61d1c7a217d2bd62dcaf))

### Code Refactors

* **android:** build a car's queue from its tracks alone ([13bbb6d](https://github.com/radio-garden/react-native-audio-browser/commit/13bbb6d94c61c64586deb99052cac3c109cdbe62))
* **android:** resolve a controller's play request, then apply it by mode ([5380a02](https://github.com/radio-garden/react-native-audio-browser/commit/5380a0281adad3f17e8a6b605628ad7d7feec198))
* **ios:** build RequestPipeline in the Swift test target ([20b9166](https://github.com/radio-garden/react-native-audio-browser/commit/20b91661b6a1bf7d3ca98d38c15af0d59f3cda8e))

## [1.0.0-next.22](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.21...v1.0.0-next.22) (2026-11-28)

### Bug Fixes

* **android:** draw the view more tile as a plain grid item ([2dfb0b5](https://github.com/radio-garden/react-native-audio-browser/commit/2dfb0b55ed9ad12ce11e1094de1f5c5f3fd386e4))
* **android:** draw the view more tile's icon at the car's size hint ([7b272b3](https://github.com/radio-garden/react-native-audio-browser/commit/7b272b35ec459391357e0a11b697015288468042))
* **android:** drop a car's pick in the queue's list when the app replaced the queue ([c825ef9](https://github.com/radio-garden/react-native-audio-browser/commit/c825ef98719a3933c76484f5a04f921752e8939e))
* **android:** keep the shuffle order on a controller's pick in the queue ([4615a00](https://github.com/radio-garden/react-native-audio-browser/commit/4615a005c949d01e7a106d23afcb91d8385a903c))
* **android:** match a controller's queue to the player's by track, not only id ([6795665](https://github.com/radio-garden/react-native-audio-browser/commit/67956658ad60de4eb50cc9c05d96b71c4da40ef3))
* **android:** pin the view more tile's artwork, and route through one ArtworkRoutes ([4b5fe02](https://github.com/radio-garden/react-native-audio-browser/commit/4b5fe02f5b8b84a6ed6877259748d5d91ce49a37))
* **android:** skip to a controller's pick in the queue the player holds ([29bfc86](https://github.com/radio-garden/react-native-audio-browser/commit/29bfc862f854d4b67c74db8b13cdb98fc85aacab))
* **android:** update a held queue's tracks in place on a controller's pick ([db6a390](https://github.com/radio-garden/react-native-audio-browser/commit/db6a3908ebe156e72c2e57234ef563ed1decc4aa))

### Code Refactors

* **android:** let Player.skipTo own a controller's pick in the queue ([1fcfe3a](https://github.com/radio-garden/react-native-audio-browser/commit/1fcfe3ad3f76b4edead18c2f95687b5cc10a676c))

## [1.0.0-next.21](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.20...v1.0.0-next.21) (2026-11-28)

### Features

* restore the last session at setup, paused ([0690223](https://github.com/radio-garden/react-native-audio-browser/commit/06902233a181abbfb549c3f04e05ae9a3623ae14))

### Bug Fixes

* **ios:** keep the request layer when the media transform throws ([dda030f](https://github.com/radio-garden/react-native-audio-browser/commit/dda030f288eea09f9bdf01a6ae9d48eedd8ed221))
* **ios:** run media.resolve after the media transform, as Android and web do ([d114e6c](https://github.com/radio-garden/react-native-audio-browser/commit/d114e6c5e70fcaa682c599c79e858d9080fd69ad))

### Code Refactors

* **ios:** skip a failing media request layer in one place ([feebdee](https://github.com/radio-garden/react-native-audio-browser/commit/feebdee37a2a0b3bedead70ba011be133441e2e8))

## [1.0.0-next.20](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.19...v1.0.0-next.20) (2026-11-28)

### Features

* **android:** expire a cached browse page at its response's max-age ([1ce963a](https://github.com/radio-garden/react-native-audio-browser/commit/1ce963a4866c133fd2012c5a3125f537784ec43a))
* **ios:** add a bounded retry schedule for artwork loads ([c3c74dc](https://github.com/radio-garden/react-native-audio-browser/commit/c3c74dc420ca0d556cfd2bcd864a6b7efb30f1a5))
* **ios:** add Wakeups and ArtworkPair ([b584ce2](https://github.com/radio-garden/react-native-audio-browser/commit/b584ce2df58227563ea66f4a3885fe105dd6c102))
* **ios:** expire a cached browse page at its response's max-age ([5899d61](https://github.com/radio-garden/react-native-audio-browser/commit/5899d6160b220e7f2475e50d3c671b153d6db6fb))

### Bug Fixes

* **android:** expire a page whose Age used up its max-age, and stop page timers on dispose ([4b56d2d](https://github.com/radio-garden/react-native-audio-browser/commit/4b56d2d003e4c16e03f3a0cce851bb97df20e8c5))
* **android:** keep every page at least 30 s, and run every load on the page scope ([bfff940](https://github.com/radio-garden/react-native-audio-browser/commit/bfff940c0eb231a06b71e6a37696b15bab4d78e2))
* **android:** keep URL artwork smaller than the size hint at its own size ([99ccc52](https://github.com/radio-garden/react-native-audio-browser/commit/99ccc5291f08df146b0f8af71e2c59c3c76edd13))
* **android:** let a retry's push start its refetch, and track Media3 visits per controller ([62c35c4](https://github.com/radio-garden/react-native-audio-browser/commit/62c35c434412a00500b78731c7ca7db083a079c1))
* **android:** resolve the media URL when the request layer fails ([23c691b](https://github.com/radio-garden/react-native-audio-browser/commit/23c691b9305f5774cc2af9e8163c30e81ab0c098))
* **android:** serve an expired page at once and refetch it once behind it ([a268bde](https://github.com/radio-garden/react-native-audio-browser/commit/a268bdefd65dcbfa16aefd439591999fca287aa0))
* **android:** space a failed refetch's retries for visits too, and tell a visit from a re-query ([a4f1fc0](https://github.com/radio-garden/react-native-audio-browser/commit/a4f1fc0392ae2351c636086bb67b48b50179f55f))
* **ios:** count a reconnect against the artwork retry schedule ([21c0f65](https://github.com/radio-garden/react-native-audio-browser/commit/21c0f65a8c07bd767431802cde93df6cd9212961))
* **ios:** don't report a seek's buffering as a stall ([fb54d5d](https://github.com/radio-garden/react-native-audio-browser/commit/fb54d5dedba08f8977a38dc0f0911a5de0e2412c))
* **ios:** drop a stale page that was removed during its failed refetch ([6a383c1](https://github.com/radio-garden/react-native-audio-browser/commit/6a383c1d6a126f65e946c2d5c9c90291a4f2a561))
* **ios:** expire a page whose Age used up its max-age, and push only what the car shows ([6c7c8c2](https://github.com/radio-garden/react-native-audio-browser/commit/6c7c8c2546ff80e79ef441293373cc3977d3849c))
* **ios:** keep every page at least 30 s, and retry a failing refetch while it fails ([089d17e](https://github.com/radio-garden/react-native-audio-browser/commit/089d17ebbb1ac85b10fe5573bebacea0545b0ca9))
* **ios:** keep the media config when the request layer fails ([2343026](https://github.com/radio-garden/react-native-audio-browser/commit/23430269b65e14d38fdaeebdd39bb5fe550342b2))
* **ios:** leave a fresh page's expiry alone when its refresh fails ([8401db9](https://github.com/radio-garden/react-native-audio-browser/commit/8401db9a757f92c7130c6a6bb82fa7f2d684524e))
* **ios:** let a pause reach the outgoing player during a re-setup ([9399f0d](https://github.com/radio-garden/react-native-audio-browser/commit/9399f0d4b6a6853455f119a3b089cc20810a6eb7))
* **ios:** let a retry's push start its refetch, and match CarPlay's shown page by its stripped path ([656087c](https://github.com/radio-garden/react-native-audio-browser/commit/656087c355fec3b30589d47124dce42012b5196e))
* **ios:** log no cancelled artwork load, and no URL in a failure ([fcb5a77](https://github.com/radio-garden/react-native-audio-browser/commit/fcb5a77370c323db5f5f52d6010b6e9224783cbf))
* **ios:** measure the stall grace from where playing was proven ([1870aed](https://github.com/radio-garden/react-native-audio-browser/commit/1870aed70fc5a464224745f38bce7c4671c07d52))
* **ios:** refresh only a shown page, and only on a positive max-age ([e01c173](https://github.com/radio-garden/react-native-audio-browser/commit/e01c1735bf73d8b182ec1fef67d42a2644fe6c77))
* **ios:** retry a failed CarPlay artwork load ([bc3e26c](https://github.com/radio-garden/react-native-audio-browser/commit/bc3e26c81ed082f8917a9fe80b2481bd60c21767))
* **ios:** retry a row's artwork while a template lists it ([1a3e4e2](https://github.com/radio-garden/react-native-audio-browser/commit/1a3e4e27cbb366c31fcc944b1f14834ca0c773d5))
* **ios:** retry CarPlay artwork in one loop that ends with its row ([80c40c4](https://github.com/radio-garden/react-native-audio-browser/commit/80c40c4f6411de3d2d035d66e9e42e8e7b93a8d4))
* **ios:** say why an artwork load failed ([f140917](https://github.com/radio-garden/react-native-audio-browser/commit/f140917080028cfd7ecc1d1ea6e660d79a005aad))
* **ios:** serve an expired page at once and refetch it once behind it ([3d62deb](https://github.com/radio-garden/react-native-audio-browser/commit/3d62debac51d4a8e62b2141413d6b92426cd94fe))
* **ios:** space a failed refetch's retries for visits too ([2a78b38](https://github.com/radio-garden/react-native-audio-browser/commit/2a78b3884e06b159ce7bc1243825fc4d7693f3c0))
* **ios:** stage setters sent during an un-awaited re-setup ([ce93c6a](https://github.com/radio-garden/react-native-audio-browser/commit/ce93c6a44b75a39e7d7b93f9016b293afb44d0aa))
* leave the playing item as it plays on a skip to it on Android ([674f61c](https://github.com/radio-garden/react-native-audio-browser/commit/674f61c79ac74b4e19805f344be9def3a1f6c820))
* leave the playing live item at its edge in place on a skip to it on iOS ([853ad27](https://github.com/radio-garden/react-native-audio-browser/commit/853ad2767d7f145f5e5d73d81de0529e7b767007))
* skip in place on Android only for a live item at its edge, as iOS does ([356b5e6](https://github.com/radio-garden/react-native-audio-browser/commit/356b5e66f190989ac1e6f932b31e4aba2c1029b1))

### Code Refactors

* **ios:** build the media request in RequestLayer.media ([a2ae195](https://github.com/radio-garden/react-native-audio-browser/commit/a2ae1950a821efb02cdff7d833e202b2e50d9d71))
* **ios:** give Fetched a file of its own ([56ef17b](https://github.com/radio-garden/react-native-audio-browser/commit/56ef17b9c1cc805495b1de540a2bd5bc962d7cd7))
* **ios:** name the player's audio session hold as one latch step ([3eb7bfc](https://github.com/radio-garden/react-native-audio-browser/commit/3eb7bfcfcb49123de4e93aa055083603ce2564d9))

### Documentation

* **android:** drop the seek from where isStalled differs from iOS ([4c07cbc](https://github.com/radio-garden/react-native-audio-browser/commit/4c07cbc15f11f023f0b206cc7d7310758b16cfd0))
* say Media3 reads a progressive ICY stream without a length as live ([6e915b5](https://github.com/radio-garden/react-native-audio-browser/commit/6e915b5ab22eb6093a0239757a68a600acd39763))

## [1.0.0-next.19](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.18...v1.0.0-next.19) (2026-11-28)

### Bug Fixes

* **android:** decode embedded artwork to fit within the size hint ([fb80bdb](https://github.com/radio-garden/react-native-audio-browser/commit/fb80bdb8eed922ecea584990e5ac6662a43676ff))

## [1.0.0-next.18](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.17...v1.0.0-next.18) (2026-11-27)

### Bug Fixes

* keep the playing track when its page moved it ([01c5b33](https://github.com/radio-garden/react-native-audio-browser/commit/01c5b335409157fc2d1ce5e4fb7ed32b0c7b44e8))
* play nothing for a track its linked page disables ([72623cf](https://github.com/radio-garden/react-native-audio-browser/commit/72623cf531609a41694be5f98d43cafd21d24ed1))
* **web:** resolve request-only work without the browse layer ([a695859](https://github.com/radio-garden/react-native-audio-browser/commit/a69585970eb2f9c15a54ed20c3cf3a36b3125d0e))

### Documentation

* say the refusal of a disabled linked track covers expansion only ([2369b6f](https://github.com/radio-garden/react-native-audio-browser/commit/2369b6f07532ac0b713df15b83665d8d69309190))

## [1.0.0-next.17](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.16...v1.0.0-next.17) (2026-11-27)

### Features

* **android:** add the viewMoreArtwork browser option ([3e72769](https://github.com/radio-garden/react-native-audio-browser/commit/3e72769c91a52e3c9bcc80abbab75422f07c29d1))
* let a preview section queue the page it links to ([75e50e0](https://github.com/radio-garden/react-native-audio-browser/commit/75e50e0b2dd9905ded77f8eaca0b677b0496d90a))
* queue a preview's own tracks when its linked page gives no queue ([ba3b378](https://github.com/radio-garden/react-native-audio-browser/commit/ba3b3780adb58fdc5ea633abd9f7f141e2b7ba0a))

### Bug Fixes

* **android:** handle the favorite custom command in one place ([c1cb6ce](https://github.com/radio-garden/react-native-audio-browser/commit/c1cb6cebc357cb9e182af51b7ce3918139d3ce5d))
* **android:** replace stored engine options the engine fails to build from ([ff64ee7](https://github.com/radio-garden/react-native-audio-browser/commit/ff64ee7c4cb746c76dc745c54a848c9e3a35f32e))
* **android:** report a live item's stall at the end of its window ([3da25e8](https://github.com/radio-garden/react-native-audio-browser/commit/3da25e8d352c91392a75f9ae2bc7631700e91fa3))
* **android:** request browse artwork at the size the car draws it ([b7370e4](https://github.com/radio-garden/react-native-audio-browser/commit/b7370e464fe408067cd541c0d9bcc733d2e9de43))
* **android:** retry every 5xx, as iOS does ([0d981e7](https://github.com/radio-garden/react-native-audio-browser/commit/0d981e734fc334842651368ea0d22dea5274994d))
* **ios:** detach a player when it is destroyed, and release after a lost resume ([d2684ce](https://github.com/radio-garden/react-native-audio-browser/commit/d2684ce572767f727ed38a946a0828c25f30b25e))
* **ios:** detach the player from the audio session when the browser is freed ([11a2fd8](https://github.com/radio-garden/react-native-audio-browser/commit/11a2fd84b07d3c91ba74fef1bd09405e8a6a6e05))
* **ios:** drop an activation's follow-up once the player that asked was replaced ([e5a378c](https://github.com/radio-garden/react-native-audio-browser/commit/e5a378c4956a8278e1e5e5b0a3b052efc1676483))
* **ios:** ignore audio session calls from a player the controller no longer serves ([8c406ca](https://github.com/radio-garden/react-native-audio-browser/commit/8c406cad5e2a14fc0e7f23284e4f12bc47cc6b05))
* **ios:** keep a refusal from before a reload off the new player ([99108d5](https://github.com/radio-garden/react-native-audio-browser/commit/99108d599f442d5d7059541b64df6a86666e3a41))
* **ios:** keep one audio session controller for the process ([9aaf2c3](https://github.com/radio-garden/react-native-audio-browser/commit/9aaf2c3d87c7f0a13f077f32bd324b1cf7de08c3))
* **ios:** skip an interruption's resume once another interruption began ([73092e7](https://github.com/radio-garden/react-native-audio-browser/commit/73092e7ffd2d4a2ce4c4863dc6d87386878374b1))

### Code Refactors

* **ios:** have the Player call the audio session controller itself ([dee18ea](https://github.com/radio-garden/react-native-audio-browser/commit/dee18ea1e0eb55c994a997a48772c5e4237aee08))
* **ios:** put the AudioSessionController under test ([e18c053](https://github.com/radio-garden/react-native-audio-browser/commit/e18c05378ec86d1cd4393da96c24aa5b7e5715bd))

## [1.0.0-next.16](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.15...v1.0.0-next.16) (2026-11-26)

### Features

* **android:** report requests that timed out before the browser registered ([d230f31](https://github.com/radio-garden/react-native-audio-browser/commit/d230f31c4136ce86718dd4faea1f9d1e9d4dc378))

### Bug Fixes

* **android:** offer search on the first cold start after an app update ([37ffd50](https://github.com/radio-garden/react-native-audio-browser/commit/37ffd50440a8e5df589c13d65762b88cf8e9581f))
* **android:** remember whether the browser had search across cold starts ([d0ed95c](https://github.com/radio-garden/react-native-audio-browser/commit/d0ed95c0dd6877439c565e7dbaf735d297b9bead))

## [1.0.0-next.15](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.14...v1.0.0-next.15) (2026-11-25)

### Bug Fixes

* **android:** give no output for devices no listener picks ([fdc34e2](https://github.com/radio-garden/react-native-audio-browser/commit/fdc34e29cae09751fbf484b5c4fbb8441bd0b9a3))
* **android:** read an Automotive media bus as the phone speaker ([1a7f123](https://github.com/radio-garden/react-native-audio-browser/commit/1a7f1233b48fa6ba6a3aaf3d62831d40e19131a1))
* **android:** read media routed only to unpickable devices as the speaker ([85c171d](https://github.com/radio-garden/react-native-audio-browser/commit/85c171df1a50b7870dffa56adee2d8e05f824fcb))

## [1.0.0-next.14](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.13...v1.0.0-next.14) (2026-11-25)

### Bug Fixes

* **android:** decide the now-playing stall at the state change ([b0f9e26](https://github.com/radio-garden/react-native-audio-browser/commit/b0f9e26498d6a64eebfb7347d798b10dd180124c))
* **android:** don't count waiting at an item's end as a stall ([18eadcb](https://github.com/radio-garden/react-native-audio-browser/commit/18eadcba883d54f2271c781938fe0f0347cab544))
* **android:** give the media and artwork config callbacks the JS-callback time limit ([78fe36a](https://github.com/radio-garden/react-native-audio-browser/commit/78fe36ac2f7db8d8dfd29e208819924ce08f0af3))
* **android:** head a view-more page with its section's title ([ba30bad](https://github.com/radio-garden/react-native-audio-browser/commit/ba30badc33bfd59e1d516fb0d576c20ec3cb8b16))
* **android:** let a cancelled artwork resolve stay cancelled ([4c7966a](https://github.com/radio-garden/react-native-audio-browser/commit/4c7966a9f1f7dfab6485133ea7fc76798b08e582))
* **android:** plant the log tree once per process ([cc7a636](https://github.com/radio-garden/react-native-audio-browser/commit/cc7a636c50a6dba2213970564a70deebc8811b92))
* **ios:** decode raster bytes served from an .svg URL ([aaefed3](https://github.com/radio-garden/react-native-audio-browser/commit/aaefed33f9098a8f44fe5742148ad33e18dd2099))
* **ios:** keep the release when a track loads without a play ([2eb49e1](https://github.com/radio-garden/react-native-audio-browser/commit/2eb49e19ca0e8595ed9749881ff66531e7db5796))
* **ios:** pause on a remote stop of a live track ([c39818e](https://github.com/radio-garden/react-native-audio-browser/commit/c39818e8a6a0453c75d94a5c57d09652acdfbe56))
* **ios:** pause when the system refuses the audio session ([4caa367](https://github.com/radio-garden/react-native-audio-browser/commit/4caa367fef7d8ff23f426389e9c4cddb97137191))
* **ios:** rasterize SVG artwork on the lock screen and CarPlay now-playing ([3284ca5](https://github.com/radio-garden/react-native-audio-browser/commit/3284ca534149be56d139be8f0b0525a309498b21))
* **ios:** release the audio session only when nothing needs it ([311fa30](https://github.com/radio-garden/react-native-audio-browser/commit/311fa3077ed789b2f9aa8c6fceebf155367d5da8))

### Performance Improvements

* **android:** build the player engine once at startup ([9cad5e8](https://github.com/radio-garden/react-native-audio-browser/commit/9cad5e89e51c66aa56902336b91c5d42ab6b5d8a))
* **android:** decode artwork embedded in a stream off the main thread ([7803fce](https://github.com/radio-garden/react-native-audio-browser/commit/7803fce37296a525d803886f4792d3ea50229a5c))
* **android:** delete the stale artwork cache off the main thread ([c535889](https://github.com/radio-garden/react-native-audio-browser/commit/c53588964b6daccf1bc9ae305cad4467a7384ba3))
* **ios:** re-send only the CarPlay rows whose playing state changed ([008036d](https://github.com/radio-garden/react-native-audio-browser/commit/008036d396b91edfa665069d9d1295489395d67b))
* **ios:** set the audio session category off the main thread ([48f3ae9](https://github.com/radio-garden/react-native-audio-browser/commit/48f3ae942074e8fbfeaf18363dbbb7cb726f8034))

## [1.0.0-next.13](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.12...v1.0.0-next.13) (2026-11-24)

### Bug Fixes

* **ios:** draw CarPlay images on a canvas the size of their slot ([f0b752e](https://github.com/radio-garden/react-native-audio-browser/commit/f0b752e1836df73ea9b95aac984c4497502bff4b))
* **ios:** draw the CarPlay slot canvas in a cached Kingfisher processor ([ae49ff1](https://github.com/radio-garden/react-native-audio-browser/commit/ae49ff1c8c81d4445daaf6f81a9f106562127fd4))
* **ios:** keep the display scale of a light/dark artwork pair ([58e9ccb](https://github.com/radio-garden/react-native-audio-browser/commit/58e9ccba90f75e93d2ecb338befb06465feed71c))
* **ios:** name a downsampled artwork's cache entry by its display scale ([848aed4](https://github.com/radio-garden/react-native-audio-browser/commit/848aed485cb0de56755943d047e17da0d165664c))

## [1.0.0-next.12](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.11...v1.0.0-next.12) (2026-11-24)

### Features

* **ios:** take CarPlay tab images from the asset catalog ([628f072](https://github.com/radio-garden/react-native-audio-browser/commit/628f072393370304d78bbb2e0f1b5e4996829470))

### Bug Fixes

* **ios:** redraw restamped CarPlay tabs, keep tab image loads current ([6ed9b5d](https://github.com/radio-garden/react-native-audio-browser/commit/6ed9b5dec88e2aa01ba1b2b921bca393a03514cf))

## [1.0.0-next.11](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.10...v1.0.0-next.11) (2026-11-24)

### Bug Fixes

* **ios:** escape &, = and + in search paths ([b5d1aff](https://github.com/radio-garden/react-native-audio-browser/commit/b5d1aff2b902c6997f629690708585a277c9c8eb))

## [1.0.0-next.10](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.9...v1.0.0-next.10) (2026-11-23)

### Features

* **ios:** handle the togglePlayPause remote command ([61c2431](https://github.com/radio-garden/react-native-audio-browser/commit/61c24310bc1a3ffde1007345c13f0a5e2a526bb7)), closes [#171](https://github.com/radio-garden/react-native-audio-browser/issues/171)

### Code Refactors

* **ios:** enable togglePlayPause from a row of the capability table ([ff0930c](https://github.com/radio-garden/react-native-audio-browser/commit/ff0930c4b08736bc8bdb3785344c2e3a772b9cc3))
* **ios:** name the toggle's playing state remoteIsPlaying ([baeaa1d](https://github.com/radio-garden/react-native-audio-browser/commit/baeaa1d0da9a0cc224119f596c3a714d29edd353))

## [1.0.0-next.9](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.8...v1.0.0-next.9) (2026-11-23)

### Bug Fixes

* **android:** build the "view more" row's extras once, and test it through a browse ([59adfa4](https://github.com/radio-garden/react-native-audio-browser/commit/59adfa408b79d22af447a26812336b64f76450d9))
* **android:** give a grid section's "view more" tile an icon ([95f239e](https://github.com/radio-garden/react-native-audio-browser/commit/95f239ec7096523fdbb204c6d48c300d08e776c0))

## [1.0.0-next.8](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.7...v1.0.0-next.8) (2026-11-21)

### Bug Fixes

* **android:** answer a search's results without waiting for the browser ([74682a8](https://github.com/radio-garden/react-native-audio-browser/commit/74682a89a4489b3c91db71a27a03adecc4308b55))
* **android:** give JS a rejected promise's message without the Java class and stack ([18037c1](https://github.com/radio-garden/react-native-audio-browser/commit/18037c1912d0195467e7d7815d8bc4f94b7639d5))
* **android:** offer search to a controller that connects before the browser is configured ([a41baaa](https://github.com/radio-garden/react-native-audio-browser/commit/a41baaa1259608e1d0b108b2608939978927c13b))
* **android:** report a failing browse, search or resolver callback as callback-error, not unknown-error ([ca7896b](https://github.com/radio-garden/react-native-audio-browser/commit/ca7896b11f5827e28a131da70f03185a689fe510))
* **android:** run a search onGetSearchResult finds nothing cached for ([55f9085](https://github.com/radio-garden/react-native-audio-browser/commit/55f9085eee0b5080066969ba9a00f834373df35a))
* **ios:** compile CarPlay image rows in Release with Swift 6.3 ([014d041](https://github.com/radio-garden/react-native-audio-browser/commit/014d041bff403ed07ab082003dc163e08f98e70d)), closes [#431](https://github.com/radio-garden/react-native-audio-browser/issues/431) [#431](https://github.com/radio-garden/react-native-audio-browser/issues/431)
* **ios:** give JS a BrowserError's message alone ([7ceca35](https://github.com/radio-garden/react-native-audio-browser/commit/7ceca35b1fcc8242735c487a2db49a8e81802da7))
* **ios:** report a failing browse, search or resolver callback as callback-error, not unknown-error ([bc875be](https://github.com/radio-garden/react-native-audio-browser/commit/bc875be6ce22dce4afd344bdd10c335ced723bd8))
* **web:** report a failing browse, search or resolver callback as callback-error, not network-error ([9ca8e71](https://github.com/radio-garden/react-native-audio-browser/commit/9ca8e7149d7cf69115d0b8f9adca5ac5c6694232))

### Code Refactors

* **android:** move the search records out of MediaSessionCallback ([3b763bb](https://github.com/radio-garden/react-native-audio-browser/commit/3b763bb1a39bc6a0811a1efb6e3695839ee7c2fe))
* **android:** say once what a browser with search is ([1cdba17](https://github.com/radio-garden/react-native-audio-browser/commit/1cdba170f368f3ff713114545ff901d71567cf58))
* drop openOutputPicker's anchor ([802655f](https://github.com/radio-garden/react-native-audio-browser/commit/802655fbc197ec68203e3c9979a5cf485eb17ce9))

### Documentation

* say callback-error also covers a callback that throws ([ce22ef9](https://github.com/radio-garden/react-native-audio-browser/commit/ce22ef959e75e6d0e7be9b8925b9aaf4a695520f)), closes [#380](https://github.com/radio-garden/react-native-audio-browser/issues/380) [#436](https://github.com/radio-garden/react-native-audio-browser/issues/436)
* say that a car connected before configureBrowser keeps its search box ([e7c72a9](https://github.com/radio-garden/react-native-audio-browser/commit/e7c72a93440912fc415b2dbaab23bf3246d61fc2))
* say when Android Auto shows a search box before configureBrowser ([b64c244](https://github.com/radio-garden/react-native-audio-browser/commit/b64c2440b09855722ea6536fedd6a39def482cd7))

## [1.0.1](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0...v1.0.1) (2026-11-21)

### Bug Fixes

* **ios:** compile CarPlay image rows in Release with Swift 6.3 ([122006b](https://github.com/radio-garden/react-native-audio-browser/commit/122006b9458187d1f17ba429bc9a17fd2219d6eb)), closes [#431](https://github.com/radio-garden/react-native-audio-browser/issues/431) [#431](https://github.com/radio-garden/react-native-audio-browser/issues/431)

## [1.0.0-next.7](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.6...v1.0.0-next.7) (2026-11-21)

### Bug Fixes

* **ios:** give JS a rejected search promise's message alone ([cb1d4aa](https://github.com/radio-garden/react-native-audio-browser/commit/cb1d4aa263e8ea890771cc93393968cd9eb54f58))

### Code Refactors

* **ios:** drop JSCallbackError's fallback for Nitro before 0.37.2 ([7b396a3](https://github.com/radio-garden/react-native-audio-browser/commit/7b396a35d748daa6b1b880a1e6aea4608f227500))
* **ios:** name JSCallbackError for what it now holds, JSPromiseRejection ([4e404d1](https://github.com/radio-garden/react-native-audio-browser/commit/4e404d1289450db9a426a822cd7dcebff9281957))

### Documentation

* say how to build Nitro 0.37.2 on React Native 0.88 with use_frameworks ([6b22c61](https://github.com/radio-garden/react-native-audio-browser/commit/6b22c61cd8d0d0a94951e117c5c4cfe785c4157e)), closes [margelo/nitro#2046](https://github.com/margelo/nitro/issues/2046) [#2052](https://github.com/radio-garden/react-native-audio-browser/issues/2052)

### Other changes

* require react-native-nitro-modules 0.37.2 or later ([74381af](https://github.com/radio-garden/react-native-audio-browser/commit/74381afca3fa1f047aa0268fd8c744ec1db07960)), closes [margelo/nitro#1824](https://github.com/margelo/nitro/issues/1824)

## [1.0.0-next.6](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.5...v1.0.0-next.6) (2026-11-21)

### Features

* **android:** find the track for an id a controller plays before any browse ([786127f](https://github.com/radio-garden/react-native-audio-browser/commit/786127f03f53406acaa17ee2191bdbb8502a8ccd))
* open the iOS output picker from an anchor ([7a53911](https://github.com/radio-garden/react-native-audio-browser/commit/7a539117e1a303c348ebfc3f5dae52f66bff0acf))
* **web:** fill {id} in an artwork config with the track's id ([713eacb](https://github.com/radio-garden/react-native-audio-browser/commit/713eacbeb3f7e71d8a3eca5f7bdd1e539340c2e2))
* **web:** resolve now-playing artwork through nowPlayingArtwork ([d1589f2](https://github.com/radio-garden/react-native-audio-browser/commit/d1589f285a5d9e5094c4fc1076aa15c5ecb5ad0c))

### Bug Fixes

* **android:** bound the artwork registry by the characters it holds ([88dc9d6](https://github.com/radio-garden/react-native-audio-browser/commit/88dc9d650dcf3581c1305903245506f4dd4eeb0d))
* **android:** drop a car play only when the app replaces what plays ([46fbdac](https://github.com/radio-garden/react-native-audio-browser/commit/46fbdac5637e90097c450141e8b9d44b80278cf7))
* **android:** drop an engine error for a connection the player already stopped ([03a5bdd](https://github.com/radio-garden/react-native-audio-browser/commit/03a5bdd7a79c6e934e0488f5f8227dbea7645337))
* **android:** give up a Cast session whose receiver goes silent after a loss ([93eed31](https://github.com/radio-garden/react-native-audio-browser/commit/93eed3169d88b14004789771b24d88839c951401))
* **android:** hand back when the Cast SDK fails the start of the held session ([32c5437](https://github.com/radio-garden/react-native-audio-browser/commit/32c5437d799ffdd807c9abb2d53db006a9b731f0))
* **android:** hold a receiver's last position once it stops reporting ([1af4d4c](https://github.com/radio-garden/react-native-audio-browser/commit/1af4d4c3b87db2b8f5ce24a32e9759fa282f9820))
* **android:** ignore a receiver's position while a load first buffers ([3933fb5](https://github.com/radio-garden/react-native-audio-browser/commit/3933fb52cc0bf324a94935217d7089f00e088402))
* **android:** keep the failure report of a hand-back's first connection ([9200089](https://github.com/radio-garden/react-native-audio-browser/commit/92000894a7d44743a045787ba1f25cd14aaaa31d))
* **android:** log the exception of a failed voice search ([f70191e](https://github.com/radio-garden/react-native-audio-browser/commit/f70191e6a9f74c20390e4af1b161459af3c41bd9))
* **android:** play a tapped search result when its search fails ([26e9746](https://github.com/radio-garden/react-native-audio-browser/commit/26e97466f0dbddc1ff7728acaa9cba7c0c470bdb))
* **android:** publish data: queue artwork through the provider on a phone too ([9bdf4ac](https://github.com/radio-garden/react-native-audio-browser/commit/9bdf4acf7c5915964c389384bb71230f4f58ba97))
* **android:** read a receiver that no longer reports its item from its last report ([76cd0bd](https://github.com/radio-garden/react-native-audio-browser/commit/76cd0bd3047fbd717c53a479577d0c48bf0b0a2e))
* **android:** report a browse that fails before it is served, and let a newer play win ([ebff090](https://github.com/radio-garden/react-native-audio-browser/commit/ebff090c7d9f01a33b666b13466bd59f32817d54))
* **android:** resume a Cast failure where the receiver last played ([f7ea2f6](https://github.com/radio-garden/react-native-audio-browser/commit/f7ea2f6c525c3fbf85f3cb95b463ff9274efe8c6))
* **android:** serve data: artwork through the artwork provider ([fc75c03](https://github.com/radio-garden/react-native-audio-browser/commit/fc75c03a3b4295196572c7f696eabb452f94f4c1))
* **android:** stop calling a malformed request a network error ([8e67a20](https://github.com/radio-garden/react-native-audio-browser/commit/8e67a20b4ae715730868b5b946d39dd1f28a9646))
* **android:** tell a controller once why a voice search plays nothing ([b17ebcc](https://github.com/radio-garden/react-native-audio-browser/commit/b17ebcc98371505a57fbecde4ed89f8f3d1ffeb0))
* **android:** tell a failed HTTP search from an empty one ([3a4f724](https://github.com/radio-garden/react-native-audio-browser/commit/3a4f72417ccceb1f42d50ae52005d73df091d32e))
* **android:** tell controllers why a voice search plays nothing ([32151d8](https://github.com/radio-garden/react-native-audio-browser/commit/32151d80e93dcb407bd9dcba58ad65e85301c0a6))
* **codegen:** hand Kotlin and Swift a throwing JS callback's message without its stack ([0ee271b](https://github.com/radio-garden/react-native-audio-browser/commit/0ee271b0d4b3f849b3097d01fb9137315e41ccc8))
* **ios:** build RequestPipeline with Xcode 26.4 again ([6d292c1](https://github.com/radio-garden/react-native-audio-browser/commit/6d292c1d0fd83dcdf1daf08120d3b99c3b5a7e46))
* **ios:** keep the output picker open until it ends ([b19743c](https://github.com/radio-garden/react-native-audio-browser/commit/b19743c75f616fd495ebaf51ed9d1ac16376bc9c))
* **ios:** load a data: artwork URL as now-playing artwork ([b4653fa](https://github.com/radio-garden/react-native-audio-browser/commit/b4653fa53356b19717c0baefb60dd237f6308768))
* **ios:** run a JS callback's subscriber on the caller's actor with Swift 6.3 ([319db21](https://github.com/radio-garden/react-native-audio-browser/commit/319db21137fb38650f78537c401e8d2d6f54e595)), closes [#isolation](https://github.com/radio-garden/react-native-audio-browser/issues/isolation)
* **ios:** swap the carrier in for a live item before its reload, so a reconnect is read once ([5656b68](https://github.com/radio-garden/react-native-audio-browser/commit/5656b68bdd5a45d1b4c8aee32c2be5c7eefce4f1)), closes [#299](https://github.com/radio-garden/react-native-audio-browser/issues/299)
* leave the query off a data: URL ([2816211](https://github.com/radio-garden/react-native-audio-browser/commit/2816211e7bea47f4ba107a6578040862f8a8562a))
* release callers of a silent resolver once a newer config answers ([b8a6907](https://github.com/radio-garden/react-native-audio-browser/commit/b8a69078ce9fc8fde45c44b292998102639593a3))
* **scripts:** launch the example app with am start in stream-cases ([78fb99e](https://github.com/radio-garden/react-native-audio-browser/commit/78fb99eb167426161abdfaaf32e90f9a866907c9)), closes [#318](https://github.com/radio-garden/react-native-audio-browser/issues/318)
* show a rejected JS callback promise's message alone on Android and iOS ([e78e80f](https://github.com/radio-garden/react-native-audio-browser/commit/e78e80fa9f2e1681f5504017944aa642297b100c))
* stop one silent request or browse resolver holding every request ([33abe82](https://github.com/radio-garden/react-native-audio-browser/commit/33abe8267e800ce7f47a0940756917ddeaba95b9))
* **web:** give JS the track's artworkSource as now-playing artwork ([ca33a3e](https://github.com/radio-garden/react-native-audio-browser/commit/ca33a3e097840bb39cf8800ff713ff98b8233d94))
* **web:** keep the config's query on a queued track's artworkSource ([f0707aa](https://github.com/radio-garden/react-native-audio-browser/commit/f0707aa385f0c3285aca2b5264b3c9d0a200c4dd))
* **web:** leave blob:, data: and protocol-relative URLs out of baseUrl ([8fb6fae](https://github.com/radio-garden/react-native-audio-browser/commit/8fb6fae176ee8f16ca81f49f8c9104fc5bf178b0))
* **web:** resolve now-playing artwork through the artwork config ([418a6b1](https://github.com/radio-garden/react-native-audio-browser/commit/418a6b1eebf0869eb5af6839e2423c75d89868c7))

### Code Refactors

* **codegen:** evaluate the JSError unwrap's argument once, and include what it uses ([d215da5](https://github.com/radio-garden/react-native-audio-browser/commit/d215da59e5418f4aed585a583f2995669a62c527))
* keep one JS error-name rule per platform, beside what uses it ([21325ce](https://github.com/radio-garden/react-native-audio-browser/commit/21325ce6b8c5e3f13f4baab9377dc94ded995731))
* **web:** build now-playing metadata in one place ([c206e5c](https://github.com/radio-garden/react-native-audio-browser/commit/c206e5c26037b52823f3ae30fcd9d838b40135ee))
* **web:** resolve artwork through one BrowserManager method ([f0175af](https://github.com/radio-garden/react-native-audio-browser/commit/f0175af44917aa93cb5946d5e3dd81d438f8a86d))

### Documentation

* **browser:** say what a rejected search's message holds on Android ([ec8fe18](https://github.com/radio-garden/react-native-audio-browser/commit/ec8fe18157bce37a96162026ca1d5e2303ad39d4)), closes [margelo/nitro#1014](https://github.com/margelo/nitro/issues/1014)

### Other changes

* **example:** pass the output button's frame to openOutputPicker ([a06a922](https://github.com/radio-garden/react-native-audio-browser/commit/a06a9221806862102eb183f6caea092f22d82a67))

## [1.0.0-next.5](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.4...v1.0.0-next.5) (2026-11-20)

### Features

* add a skipToQueueItem capability for picks of a queue item ([b8635fe](https://github.com/radio-garden/react-native-audio-browser/commit/b8635feb217c76818ffdceffb070a73fedd35881))

### Bug Fixes

* **android:** hold stopped against a late buffering or playing event ([60cc91d](https://github.com/radio-garden/react-native-audio-browser/commit/60cc91d9abe0ae7cb17b22d5aa7074ab09146f02))
* **android:** keep a configuration's tabs query apart from its navigation ([146684c](https://github.com/radio-garden/react-native-audio-browser/commit/146684c52046482da0b4b72e8e877d59ed4d2c53))
* **android:** let setFavorites change tracks that are already queued or on screen ([8e63179](https://github.com/radio-garden/react-native-audio-browser/commit/8e63179b001e2c54abe9b6cbdfa382678d796873)), closes [#343](https://github.com/radio-garden/react-native-audio-browser/issues/343)
* **android:** re-query the tabs on every configuration ([92ab94b](https://github.com/radio-garden/react-native-audio-browser/commit/92ab94bc04023b8d65ce2f087394bc535e61425a))
* **android:** report buffering for a prepare after a stop ([b28589e](https://github.com/radio-garden/react-native-audio-browser/commit/b28589efdb11949192e284c69252c9e22e362209))
* **android:** restamp the content cache on a favorite change ([6e93715](https://github.com/radio-garden/react-native-audio-browser/commit/6e93715dddfafa527cd43a4ea0859ba41ea60f95))
* **android:** send the queue event of a favorite restamp itself ([8431d8f](https://github.com/radio-garden/react-native-audio-browser/commit/8431d8fce3d86aa1e2b3b4f299e5671d60fb42ef))
* **android:** send the queue to JS whenever its tracks change ([d304791](https://github.com/radio-garden/react-native-audio-browser/commit/d30479186d64c076d470d2007e2fda0d01c445b2))
* **android:** tell Android Auto the root changed when the tabs do ([543e2f0](https://github.com/radio-garden/react-native-audio-browser/commit/543e2f0dea29d26125daf3654fe02f785e28cd32))
* **ios:** hold a stopped track against a late played-to-end ([5282a4c](https://github.com/radio-garden/react-native-audio-browser/commit/5282a4ce59f49dd3fb54b808881a41587b24ccaf)), closes [#401](https://github.com/radio-garden/react-native-audio-browser/issues/401) [#401](https://github.com/radio-garden/react-native-audio-browser/issues/401)
* **ios:** ignore an image row tap at a negative index ([9a7c9e2](https://github.com/radio-garden/react-native-audio-browser/commit/9a7c9e20e509a0dca0ea23f87d7b04a52513bb54))
* **ios:** leave file:, data: and protocol-relative URLs out of baseUrl ([3e3ee92](https://github.com/radio-garden/react-native-audio-browser/commit/3e3ee92de6375a2d78291103c5b8ba0a46082406))
* **ios:** list only the tracks after the current one in CarPlay's Up Next ([fd041f2](https://github.com/radio-garden/react-native-audio-browser/commit/fd041f296e756e17d41f79cf25d9305b4a0084b4))
* **ios:** log each playback state transition ([5d18ad8](https://github.com/radio-garden/react-native-audio-browser/commit/5d18ad86ee4db78896af8c2e0004ca905bb88b35)), closes [#401](https://github.com/radio-garden/react-native-audio-browser/issues/401)
* **ios:** name every event case in the public transition log ([246db5c](https://github.com/radio-garden/react-native-audio-browser/commit/246db5c2a94f317d10c33ce95b3655b7ca43d309))
* **ios:** rebuild Up Next instead of skipping when its row predates a queue change ([3e10bc2](https://github.com/radio-garden/react-native-audio-browser/commit/3e10bc2859c17d3bf2035df8a53ad7786270922b))
* **ios:** reload a failed track on a skip to the active index ([fe70b4a](https://github.com/radio-garden/react-native-audio-browser/commit/fe70b4a649d65df59ec4ec233774a61667654e7c)), closes [#376](https://github.com/radio-garden/react-native-audio-browser/issues/376)

### Code Refactors

* **android:** gather the stopped rule of the playback state machine ([c38f01f](https://github.com/radio-garden/react-native-audio-browser/commit/c38f01f1f7585f2f58918cfb9313323536236a56))
* **android:** restamp the queue in one place ([8e54e71](https://github.com/radio-garden/react-native-audio-browser/commit/8e54e71b052accb1f0c083db9abdfdd233461428))
* **ios:** drop QueueManager's nextTracks and previousTracks ([43528fa](https://github.com/radio-garden/react-native-audio-browser/commit/43528fad7b7e32c4557a314532fd5041b80855e6))

### Documentation

* state what skipToQueueItem covers, and give iOS one rule for a pick ([50a2db9](https://github.com/radio-garden/react-native-audio-browser/commit/50a2db93e5400844e878cdf12aa580e4e827fec0))

## [1.0.0-next.4](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.3...v1.0.0-next.4) (2026-11-20)

### Bug Fixes

* **android:** accept a page without a path, and a tabs page without a title ([f45091c](https://github.com/radio-garden/react-native-audio-browser/commit/f45091cf54b1e4413e2b8acd4c49ca23737145b7)), closes [#375](https://github.com/radio-garden/react-native-audio-browser/issues/375)
* **android:** decode `favorited` from a route's response ([5196ceb](https://github.com/radio-garden/react-native-audio-browser/commit/5196ceb43f498681109e8c0c02de5fc1c86a02a8)), closes [#377](https://github.com/radio-garden/react-native-audio-browser/issues/377)
* **android:** fail a navigation with callback-error when a request transform throws ([5e494ac](https://github.com/radio-garden/react-native-audio-browser/commit/5e494ac288d94ed53cde57ceebb81a603af8e0b0)), closes [#380](https://github.com/radio-garden/react-native-audio-browser/issues/380) [#395](https://github.com/radio-garden/react-native-audio-browser/issues/395)
* **android:** give a protocol-relative URL the scheme of baseUrl ([2238ed6](https://github.com/radio-garden/react-native-audio-browser/commit/2238ed6835299ae4c44883745e279aed86a3f7e7))
* **android:** hydrate favorites when setupPlayer runs before the service connects ([8a95254](https://github.com/radio-garden/react-native-audio-browser/commit/8a952542406cd2f22b61d763cebda1b0b060850a))
* **android:** keep playing on the Cast receiver while its session is suspended ([3dcaf5d](https://github.com/radio-garden/react-native-audio-browser/commit/3dcaf5db195810ac593e27a96aeb1f0f2545ce70))
* **android:** keep the JS stack out of a throwing transformSync's callback-error ([76abbea](https://github.com/radio-garden/react-native-audio-browser/commit/76abbea44fd1f10dcf55fe5a9c4bb4ee18b36f88))
* **android:** leave a protocol-relative URL as it is, as web and iOS do ([705a87f](https://github.com/radio-garden/react-native-audio-browser/commit/705a87fb185414d2f94162e2267aa288f1b9b962)), closes [#353](https://github.com/radio-garden/react-native-audio-browser/issues/353) [#406](https://github.com/radio-garden/react-native-audio-browser/issues/406)
* **android:** leave URLs with a scheme out of baseUrl ([300b718](https://github.com/radio-garden/react-native-audio-browser/commit/300b71820fc7b882405c0efa1730639dc584aeda))
* **android:** match a User-Agent or Content-Type header in any case ([e6680df](https://github.com/radio-garden/react-native-audio-browser/commit/e6680df2895140f9657c3eeb646b54b182d5e5fa)), closes [#352](https://github.com/radio-garden/react-native-audio-browser/issues/352) [#135](https://github.com/radio-garden/react-native-audio-browser/issues/135)
* **android:** move a media User-Agent header in any case to the default's key ([c65d999](https://github.com/radio-garden/react-native-audio-browser/commit/c65d999204e2442cfc92ce29adb78ac4fa38bcb5))
* **android:** move every User-Agent spelling of a media request, keeping the last ([758e85e](https://github.com/radio-garden/react-native-audio-browser/commit/758e85e36a22ecda725c51fa67ff0131852fabb6))
* **android:** play a Playable track selected through navigate(track) ([a938393](https://github.com/radio-garden/react-native-audio-browser/commit/a9383936af4ab0562c37c7728e0880f89cdce84d))
* **android:** play a voice search that arrives through the media session ([1e10845](https://github.com/radio-garden/react-native-audio-browser/commit/1e108456c57f6a02825e6417f9caf801b7b1b4b2))
* **android:** re-resolve after a dropped read and on a return to a queue item ([6e48fa3](https://github.com/radio-garden/react-native-audio-browser/commit/6e48fa33cf6651928209f2d02cf81a52cff4fc92))
* **android:** re-resolve the media URL on every reload, as iOS and web do ([8a1e288](https://github.com/radio-garden/react-native-audio-browser/commit/8a1e288309617b30e61233fedaef2dc6dda063b7))
* **android:** recover a contextual path's parent without rewriting it ([2b5ca76](https://github.com/radio-garden/react-native-audio-browser/commit/2b5ca76bd905b3e2fe9024299d85c5e526b8c5c0)), closes [#356](https://github.com/radio-garden/react-native-audio-browser/issues/356) [#374](https://github.com/radio-garden/react-native-audio-browser/issues/374)
* **android:** replay at a Cast resume only the stop made during the suspension ([d3d9e17](https://github.com/radio-garden/react-native-audio-browser/commit/d3d9e1750600c2ef8e143422801650daf3528859))
* **android:** save the resume snapshot when a seek lands while paused ([b42584f](https://github.com/radio-garden/react-native-audio-browser/commit/b42584f23d1928cbd41cb9276884d61e7f239fbb)), closes [#365](https://github.com/radio-garden/react-native-audio-browser/issues/365)
* **android:** send the item loaded during a Cast suspension at the resume ([a55c288](https://github.com/radio-garden/react-native-audio-browser/commit/a55c2882010937d4a84983c2d3eea18a6bfe1377))
* **android:** stop the Cast receiver at the resume after a stop during a suspension ([b35c944](https://github.com/radio-garden/react-native-audio-browser/commit/b35c9443d581dc8c420008669c52f2832458fb7c))
* **android:** throw on an index that is NaN, infinite or beyond Int, instead of using track 0 ([29da41a](https://github.com/radio-garden/react-native-audio-browser/commit/29da41ab6ee1a98313f5f69630ed6b42d4f73e20)), closes [#369](https://github.com/radio-garden/react-native-audio-browser/issues/369)

### Code Refactors

* **android:** gate both voice search routes in one place ([b31a64e](https://github.com/radio-garden/react-native-audio-browser/commit/b31a64e246d5ad1fc2bf9b56cfb5d0137abc3984))
* **android:** name the media layer merge mergeConfigOrBase ([ac40586](https://github.com/radio-garden/react-native-audio-browser/commit/ac4058699b62648fe3f922b7ba95df580602c68a))

### Documentation

* **guide:** list a return to a track, and scope Android's HLS retry ([37f98e1](https://github.com/radio-garden/react-native-audio-browser/commit/37f98e1331369871e885b7e993d313e19040b98f))
* **guide:** scope a return to an HLS track on Android ([566fb6b](https://github.com/radio-garden/react-native-audio-browser/commit/566fb6b653b9493c222d4fd786740773fa5e144d))

## [1.0.0-next.3](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.2...v1.0.0-next.3) (2026-11-19)

### Bug Fixes

* **android:** clear the navigation error on a content reload, and report a failed one ([4c1703d](https://github.com/radio-garden/react-native-audio-browser/commit/4c1703db35f97bd5d7d03cdd1bcb273ab1c3ec15))
* **android:** drop the now-playing formatter when a later setup passes none ([1c7f4b3](https://github.com/radio-garden/react-native-audio-browser/commit/1c7f4b3118555024f08878bb55e76d9171606be4))
* **android:** join a query onto a path that already has one with `&` ([c099361](https://github.com/radio-garden/react-native-audio-browser/commit/c099361cff4dd15d6b7c373d3310b6025ef0d29c))
* **android:** keep a rebuffer threshold above the automatic maximum ([9bbcba4](https://github.com/radio-garden/react-native-audio-browser/commit/9bbcba46b05479398e8e023facda0c29c8c9c84f))
* **android:** lead the shuffle order of a queue the session sets with its start track ([7e6c4bd](https://github.com/radio-garden/react-native-audio-browser/commit/7e6c4bd4e524256501bb15590a0009dcfd58b9ca))
* **android:** report a 2xx page response that does not parse as an http-error ([07c51af](https://github.com/radio-garden/react-native-audio-browser/commit/07c51af9710cc3360839455a44c9ef1bdde94435))
* call the listeners after one that throws ([f09bfb4](https://github.com/radio-garden/react-native-audio-browser/commit/f09bfb402505a022e42f2dd5709ecde31eeffb7f))
* classify a static page with light and dark artwork as a page ([1c66062](https://github.com/radio-garden/react-native-audio-browser/commit/1c660620f51dff284866cf1c86c9d3b9e26679d9))
* clear useNowPlaying when the active track goes away ([d9aa3e7](https://github.com/radio-garden/react-native-audio-browser/commit/d9aa3e746b771be8295f016160f82b9eaf98cfe2))
* declare queueMicrotask for React Native's types ([abb7c1e](https://github.com/radio-garden/react-native-audio-browser/commit/abb7c1ecd1a037b712b50ff3ba1a7b03ef901faa))
* **errors:** keep a retrying error out of getPlaybackError and usePlaybackError ([992b6a8](https://github.com/radio-garden/react-native-audio-browser/commit/992b6a8203dce4f1a479f4b2084970ce6c6bb57e))
* **ios:** accept a page without a path, and a tabs page without a title ([f7311d0](https://github.com/radio-garden/react-native-audio-browser/commit/f7311d027349220a90fee7940488a624043b889c))
* **ios:** clamp setVolume to 0–1 ([e1b5501](https://github.com/radio-garden/react-native-audio-browser/commit/e1b5501f01b88d2cc494cdd419709a48fb21ff4c))
* **ios:** clear the navigation error when a content refresh succeeds ([3d3c886](https://github.com/radio-garden/react-native-audio-browser/commit/3d3c8868a4afa5d8634c7504393363a6c157be06))
* **ios:** clear the tabs when the browser is configured without them ([218e6ba](https://github.com/radio-garden/react-native-audio-browser/commit/218e6bafccbd55366b90bfe9e02b096974104d50))
* **ios:** decode `favorited` from a route's response ([59eb7a0](https://github.com/radio-garden/react-native-audio-browser/commit/59eb7a05643b96bf39709c3a8648b04a5ea6fabb))
* **ios:** do not restart a failed stream when an interruption ends ([c497dda](https://github.com/radio-garden/react-native-audio-browser/commit/c497dda28b4ac0a802cf77e5755a547a3c0de00d))
* **ios:** fail a navigation with callback-error when a request transform throws ([0224519](https://github.com/radio-garden/react-native-audio-browser/commit/0224519471efbf8848ca15b4c2a8030f0672913e))
* **ios:** keep the content while notifyContentChanged refetches it ([9d29a79](https://github.com/radio-garden/react-native-audio-browser/commit/9d29a791a35a9606951fc7dfe967fa6d415c24e5))
* **ios:** keep the error when a pause arrives with no asset loaded ([144dc42](https://github.com/radio-garden/react-native-audio-browser/commit/144dc42f45a24604b9c34856cc423bde10ecf306))
* **ios:** keep the state paused when first audio is reported after a pause ([3820be3](https://github.com/radio-garden/react-native-audio-browser/commit/3820be3a6a672d945273886732beaf673d750b1a))
* **ios:** let setFavorites change tracks that are already queued or on screen ([1744a9d](https://github.com/radio-garden/react-native-audio-browser/commit/1744a9d278db6dbb7f3fd343cac81fcd6c1a3078))
* **ios:** match a User-Agent or Content-Type header in any case ([dee7971](https://github.com/radio-garden/react-native-audio-browser/commit/dee79717c14cf884b1b9a0b7e1b3d928e1cbe326)), closes [#135](https://github.com/radio-garden/react-native-audio-browser/issues/135)
* **ios:** play the latest of two track selections, whichever resolves last ([393403e](https://github.com/radio-garden/react-native-audio-browser/commit/393403e0019849702a5dacaeebdb4421720014bb))
* **ios:** rasterize SVG artwork at the size of its CarPlay slot ([c0735ca](https://github.com/radio-garden/react-native-audio-browser/commit/c0735ca279a4662f8492cf1d4c013bff0cb1a99f))
* **ios:** recover a contextual path's parent without rewriting it ([11befbf](https://github.com/radio-garden/react-native-audio-browser/commit/11befbfc2c35611070d597d424238caea6ab4f78))
* **ios:** release the audio session when playback ends in an error ([016c26f](https://github.com/radio-garden/react-native-audio-browser/commit/016c26f4d95f6bc5186fa666c4ca61b6c04edc6d))
* **ios:** render no SVG artwork for a canvas without a usable size ([592d1d4](https://github.com/radio-garden/react-native-audio-browser/commit/592d1d41de5f9efc717431d144a6ea29e8124333))
* **ios:** report a 2xx response that does not parse as http-error ([c51f309](https://github.com/radio-garden/react-native-audio-browser/commit/c51f309044b7c39533e7ced9a6867f9ca04eae8e))
* **ios:** report a path with no route and no base URL as content-not-found ([0e35cb1](https://github.com/radio-garden/react-native-audio-browser/commit/0e35cb1c6c2b3b50204ccbc855a3b3e4e7e73000))
* **ios:** report nothing of the previous track while the next one loads ([dec1c14](https://github.com/radio-garden/react-native-audio-browser/commit/dec1c14405d4dd38e2caed79c6b2c77ff61ac1de))
* **ios:** save the resume snapshot when a seek lands while nothing plays ([b6247ba](https://github.com/radio-garden/react-native-audio-browser/commit/b6247baf2d2c1415414e03cf9a1dedbb89b910d2))
* **ios:** search when a Siri play request holds the app's name and more ([bcda705](https://github.com/radio-garden/react-native-audio-browser/commit/bcda705a25127b88ebe20d4c8a78447bf2a4c16e))
* **ios:** send a heart toggle through the same restamp as setFavorites ([e7eae8e](https://github.com/radio-garden/react-native-audio-browser/commit/e7eae8ea1390ec83132ef732e2ce009f306a516c))
* **ios:** stop skipToNext at the end of a shuffled queue unless repeat is queue ([293128f](https://github.com/radio-garden/react-native-audio-browser/commit/293128f300eae8c51898ca6625239db4da9b227f))
* **ios:** throw on an index that is NaN, infinite or beyond Int, instead of crashing ([c8a282a](https://github.com/radio-garden/react-native-audio-browser/commit/c8a282a8938b4846a55f97f7f9bd6c48539d901f))
* **ios:** title a 2xx http-error "Server Error" ([e5af8c8](https://github.com/radio-garden/react-native-audio-browser/commit/e5af8c885255b59cde76da96deb14bd5e898720a))
* **sleep-timer:** round useSleepTimer's secondsLeft up so 0 shows only at the deadline ([e1ca9ec](https://github.com/radio-garden/react-native-audio-browser/commit/e1ca9ecdf5cf73e398dc0732932cd2243da8d5f7))
* **sleep-timer:** tick useSleepTimer's countdown on the deadline, not on the clock's seconds ([130ce11](https://github.com/radio-garden/react-native-audio-browser/commit/130ce1197787afe7767d60eb23657fe56858507b))

### Code Refactors

* **android:** drop the unreachable fallback in the rebuffer tuning ([65f7d59](https://github.com/radio-garden/react-native-audio-browser/commit/65f7d594202c47fa08ff19171240afdc94efe2fa))
* **ios:** map every HTTP status error to http-error in one place ([30019ee](https://github.com/radio-garden/react-native-audio-browser/commit/30019ee6fc517ce827e6e7d751c015280af001a9))
* **ios:** move the header-name helper beside the other extensions ([e138b15](https://github.com/radio-garden/react-native-audio-browser/commit/e138b15d6bf982587a3d9b0166ab3271bd59d6bc))
* **ios:** number a track selection once, after classifying it ([f6a2512](https://github.com/radio-garden/react-native-audio-browser/commit/f6a2512795ab970799ceb117bdf6b35c3a23c255))
* **ios:** pass one fitting to ArtworkImageFetcher ([d295390](https://github.com/radio-garden/react-native-audio-browser/commit/d295390e087140b40e979d30d0005b6b24077a46))

## [1.0.0-next.2](https://github.com/radio-garden/react-native-audio-browser/compare/v1.0.0-next.1...v1.0.0-next.2) (2026-11-19)

### Bug Fixes

* **ios:** hold stopped and ended tracks against late AVPlayer events ([2dcd8a3](https://github.com/radio-garden/react-native-audio-browser/commit/2dcd8a35672fbb4b75b816ed4ac96dd81d834e7c))

## [1.0.0](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0...v1.0.0) (2026-11-18)

### ⚠ BREAKING CHANGES

* the `on*` emitters no longer have `lastValue`. Read the
matching getter (`getOutput`, `getQueue`, …) for the current value. The
favorite, queue-ended and metadata events have no getter: subscribe to them.
* **android:** remoteOutputs is an object with a flag per output;
remoteOutputs: true becomes remoteOutputs: {}.
* **android:** `OutputType` gains `'remote'`. Code that maps every
`OutputType` exhaustively (a `Record<OutputType, …>` or an exhaustive
`switch`) needs a case for it.
* `Section.subtitle` is removed. A section's view-all row
is titled by the `viewMoreTitle` browser option instead, and a section
with a `path` now gets that row at every `display`, not only grids.
* Section.style and Track.style are declaration blocks
(objects), not strings — 'rail' is now display: 'grid' with
gridWrap: false, and there is no string shorthand. Track.childrenStyle
is replaced by style.display on the browsable track.
Track.artworkCarPlayTinted is replaced by
style.artworkRendering: 'stencil'.
* `groupTitle` and `imageRow`/`ImageRowItem` are removed
from the Track model. Group tracks with `sections` on a resolved page
(`Section { title?, subtitle?, style?: 'list' | 'grid' | 'grid-row',
path?, children }`); a flat `children` list is still accepted as sugar
for one untitled section. Pages that used `imageRow` become sections
with `style: 'grid-row'`.
* onPlaybackActiveTrackChanged and onPlaybackQueueChanged
no longer fire when a track's favorited state changes in place. Consumers
reacting to favorite toggles must subscribe to onFavoriteChanged (or use
the useActiveTrack/useQueue hooks, which handle both).
* `FavoritesMatchMode` and `FavoriteConfig` are
removed — the `favorite` capability is `boolean` and `setFavorites`
ids are matched exactly against a track's identity (`id` when set,
falling back to `src`). Store favorites as the value you put in
`Track.id`. Set ids consistently across surfaces: a row carrying an
`id` no longer src-matches a track without one.
* the Track/ResolvedTrack/ImageRowItem field `url` is
now `path`, and `albumUrl`/`resolveAlbumUrl` are
`albumPath`/`resolveAlbumPath` — in both the TS API and the browse
JSON wire format. Update your types and rename the keys your browse
endpoints emit.
* **android:** `android.notificationButtons` is now
`android.remoteButtonLayout`, and its `backSecondary` / `forwardSecondary`
fields are gone — no Android surface ever rendered them. The type
`NotificationButtonLayout` is now `RemoteButtonLayout` and
`NotificationButton` is now `RemoteButton`; nothing in this path is
notification-specific, which is what disguised the bug. Buttons that
previously named a secondary slot should move to `overflow`.

All three fields of the layout are now required, so a layout always describes the whole arrangement — use
`undefined` for an empty position and `[]` for no overflow. Omit
`remoteButtonLayout` (or set it to `null`) to derive one from
capabilities.
* `Track.artwork` is `string | ArtworkVariants` rather than
`string`. Setting a URL is unchanged; reading the field now needs narrowing.
`artworkSource` is unaffected and stays a single resolved `ImageSource`.
* **errors:** `PlaybackError` gains a required `kind`, so code that
constructs one (fixtures, mocks) must be updated — it is output-only in the
public API, so reading it is unaffected. iOS `code` values change: two new
values, and failures that reported `failed-to-load`/`playback-failed` may now
report something narrower. `not-connected-to-internet` is preserved. Android
and web `code` values are unchanged.
* **queue:** setQueue(tracks, startIndex, startPositionMs) is now
setQueue(tracks, startIndex, startPosition) with the position in
seconds. Callers passing milliseconds must divide by 1000.
* **setup:** - autoUpdateNowPlaying setup option renamed to nowPlaying.
- keepSessionAliveOnError now defaults to true (Android matches iOS out of the
  box; pass false to opt back into session teardown on terminal errors).
- Wire types renamed: PartialSetupPlayerOptions → NativeSetupPlayerOptions,
  Partial{Android,IOS}SetupPlayerOptions → Native{Android,IOS}SetupOptions.
- In setup, ios.playbackRates replaces the flat iosPlaybackRates field.
- shuffle removed from AndroidUpdateOptions/AndroidOptions — it is player
  state, owned by setShuffleEnabled().
- Options (getOptions / onOptionsChanged) no longer carries repeatMode (use
  getRepeatMode()); android.ratingType is now optional; iosPlaybackRates added.
- RetryConfig.maxRetries is now optional — omit it to retry without an attempt
  cap, bounded only by maxRetryDurationMs.
- Removed: deprecated no-op autoUpdateMetadata, dead exports
  AndroidSetupPlayerOptions / IOSSetupPlayerOptions / PlayerOptions /
  FeedbackOptions, and the stale likeOptions doc examples.

Verified: vitest 64/64, tsc/oxlint clean, Android JVM suite 153/153, swift
test 391/391, example iOS app builds.
* **android:** display-time artwork is Track-first via a resolution registry
* **ios:** minimum iOS deployment target is now 16.0 (was 15.1).
* the browse-list detail line no longer falls back to `artist` when `subtitle` is empty — it shows `subtitle` only, and `artist` is reserved for the now-playing secondary line. Consumers that relied on `artist` appearing in browse rows should set `subtitle` instead.
* the `favorite` capability now defaults to `false` (was
`true`). Apps that relied on the default now-playing heart must opt in with
`updateOptions({ capabilities: { favorite: true } })`.

### Features

* add a `timeout` NavigationError code; route the browse watchdog through it ([5d89039](https://github.com/radio-garden/react-native-audio-browser/commit/5d890390890e6a864a51c0a491f7e2c1d2937ef3))
* add ArtworkRequestConfig.nowPlayingUrlTemplate (now-playing-only) ([c2831c6](https://github.com/radio-garden/react-native-audio-browser/commit/c2831c66205c653d9f930c3069c9cfeb0f9a020c))
* add carPlayLoadingTitle for CarPlay loading screens ([fdce2f3](https://github.com/radio-garden/react-native-audio-browser/commit/fdce2f3610677820e3cc2d9a95991fd60c155e80))
* add getBrowserConfiguration() to read back the public-shape config ([a0d6ff5](https://github.com/radio-garden/react-native-audio-browser/commit/a0d6ff5bc48f2175d5a88c165256459eaa67a46e))
* add getTimedMetadata() and useTimedMetadata() ([9b6cc20](https://github.com/radio-garden/react-native-audio-browser/commit/9b6cc20812e460d3e98a04221450989fe5963df8))
* add gridTile 'image', the ImageGridElement family ([9d1eb70](https://github.com/radio-garden/react-native-audio-browser/commit/9d1eb7089fafbda6983e8c89772c7ae4a7617ed5)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* add invalidateAllContent and run request.transform for browse ([4f265b1](https://github.com/radio-garden/react-native-audio-browser/commit/4f265b14ca92c699a4912ec08c97a61d09d7e5ad))
* add seekToLiveEdge() playback primitive ([b380fd2](https://github.com/radio-garden/react-native-audio-browser/commit/b380fd26648ef21e6fc09f52028481cb1b931241))
* add Track.request per-track request override (type + codegen) ([6f33e44](https://github.com/radio-garden/react-native-audio-browser/commit/6f33e4434e42402866cef065528d23009739b64f))
* album joins the now-playing render pipeline (NowPlayingUpdate.album) ([f010ac0](https://github.com/radio-garden/react-native-audio-browser/commit/f010ac0d77262b43c4a580eefa1e85bbc39334d6))
* allow artwork to differ between light and dark appearances ([db05df3](https://github.com/radio-garden/react-native-audio-browser/commit/db05df311fcc4d5451021fc55a78c17646e30273))
* allow browser config callbacks to return sync or async ([9b0f045](https://github.com/radio-garden/react-native-audio-browser/commit/9b0f0455d47dc2e22b14a6185d8371d80e92754d))
* allow media.resolve to return sync or async (RequestConfig | Promise<RequestConfig>) ([89ec484](https://github.com/radio-garden/react-native-audio-browser/commit/89ec4846dd57df708142ec2160d9264d6ec22f4b))
* **android:** add RatingFavorites helper mapping heart rating to favorite intent ([88cafaf](https://github.com/radio-garden/react-native-audio-browser/commit/88cafaf7c89bb2f15045412d6513f1ff48fb0c79))
* **android:** add StuckRecoveryPolicy recovery cap for stuck-player recovery ([8c77bdc](https://github.com/radio-garden/react-native-audio-browser/commit/8c77bdcf767d880cef43e4039b42e2da9ded5716))
* **android:** ArtworkUris token-based content URI build/parse ([6877f43](https://github.com/radio-garden/react-native-audio-browser/commit/6877f43430c99b787e2fb47f48cfa8f2bc2cfacb))
* **android:** BrowseArtworkRegistry (plain-data token store for the artwork provider) ([bbd1c1d](https://github.com/radio-garden/react-native-audio-browser/commit/bbd1c1d26a64174c5b56760f31ef3b5f1c95f70a))
* **android:** chase missing intermediate certs via AIA ([421faaf](https://github.com/radio-garden/react-native-audio-browser/commit/421faafde7ec260e651643d857214eee77aef8cb))
* **android:** CoilArtworkLoaderHolder (process-wide provider deps, identity-guarded clear) ([9f690a0](https://github.com/radio-garden/react-native-audio-browser/commit/9f690a09860f603af6eb6f29b14b1c5336016971))
* **android:** exported token-gated ArtworkContentProvider with bounded streaming + LRU ([a0d70d7](https://github.com/radio-garden/react-native-audio-browser/commit/a0d70d710449738ed32bc65d69955c107b7bb32b))
* **android:** flatten sections at the Media3 boundary ([ddd3e77](https://github.com/radio-garden/react-native-audio-browser/commit/ddd3e77616bd0bdbfaec73e6c496a1831c5655a4)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **android:** let a live-only app turn off media3's periodic position update ([f523e83](https://github.com/radio-garden/react-native-audio-browser/commit/f523e83277d15bba94200bada1686360a05af573))
* **android:** play on Cast devices selected in the Output Switcher ([f53b9e0](https://github.com/radio-garden/react-native-audio-browser/commit/f53b9e005099506a417316706df8c1f84c547940))
* **android:** play on Sonos rooms selected in the Output Switcher ([7be7081](https://github.com/radio-garden/react-native-audio-browser/commit/7be7081a253378c8a51a85ed5681f304d7f6ceed))
* **android:** playback interval tick manager + wiring ([3d43784](https://github.com/radio-garden/react-native-audio-browser/commit/3d43784e9c9f192fd44d5153f5f1053e478f6de4))
* **android:** re-resolve media URL on retry to refresh expired tokens ([d26f972](https://github.com/radio-garden/react-native-audio-browser/commit/d26f9729d40703efa3216172fba9abe20ce06fcc))
* **android:** real car-connection signal; unify API as isCarConnected ([4dbd5f8](https://github.com/radio-garden/react-native-audio-browser/commit/4dbd5f8608be3095b4d6a356894ea7c99918440d))
* **android:** recover from StuckPlayerException with proof-of-life budget refill ([f186ea0](https://github.com/radio-garden/react-native-audio-browser/commit/f186ea0dfeb15eb36e80341d81434935802e7576))
* **android:** render the Browse Gate on Android Auto as a message tile ([3879e0e](https://github.com/radio-garden/react-native-audio-browser/commit/3879e0e08d3e1793ae28a39f0c21572e634f4dcc)), closes [androidx/media#2901](https://github.com/androidx/media/issues/2901)
* **android:** report a remote output selected in the Output Switcher ([17254c8](https://github.com/radio-garden/react-native-audio-browser/commit/17254c814de3007971da96b86c86a0ced1b4b676))
* **android:** resolve now-playing artwork from nowPlayingArtwork ({id} token) ([51228dd](https://github.com/radio-garden/react-native-audio-browser/commit/51228dd3db2ba0acb2826d16057e49c02ddc530c))
* **android:** route Assistant heart rating to favorites via RatingFavorites ([d7ec342](https://github.com/radio-garden/react-native-audio-browser/commit/d7ec342d3dcfe1cf92a5652d208f12e62dfce6d6))
* **android:** route browse-delivery (children/item/search) artwork through the content provider ([f3a9d63](https://github.com/radio-garden/react-native-audio-browser/commit/f3a9d63564fac5189bff845ae7b29d02e6892b3f))
* **android:** serve an empty browse level or search as an empty-content tile ([a58c2a7](https://github.com/radio-garden/react-native-audio-browser/commit/a58c2a7200f988ea95f64bfd14acfe25edf43716))
* **android:** surface browse errors in Android Auto ([4560e5a](https://github.com/radio-garden/react-native-audio-browser/commit/4560e5a1107b724606431ef52c41cd8e3a1deda3))
* **android:** TrackFactory.toBrowseMediaItem (content:// for http(s), passthrough otherwise) ([78e5af2](https://github.com/radio-garden/react-native-audio-browser/commit/78e5af27f3528ad3196e9950ec77d82f4bea5fca))
* **android:** trim mode to verticals + always-unknown reference; serialize reference=my (all platforms) ([9560353](https://github.com/radio-garden/react-native-audio-browser/commit/9560353c8bc62784966e1c2b46c39fd261b1e44a))
* **android:** wire artwork provider holder/registry/scope lifecycle in Service ([9d35895](https://github.com/radio-garden/react-native-audio-browser/commit/9d35895c9af07c41fab73bf26264e68270b187b2))
* Browse Gate (full-page external-surface gate) + CarPlay connection state ([5e684aa](https://github.com/radio-garden/react-native-audio-browser/commit/5e684aa5b3e1c701e4e13d6df99bd2a00bcf094a))
* **browse:** image rows expand to a grid group on Android Auto; url-less rows are pure previews ([1a421ec](https://github.com/radio-garden/react-native-audio-browser/commit/1a421ec8e633bd192c639d272edfd49ec28b5adc))
* **browse:** playable image-row thumbnails via ImageRowItem.src ([53f29b5](https://github.com/radio-garden/react-native-audio-browser/commit/53f29b5b091830b984538b0a17541da7e639a648))
* **browser/android:** carry request/browse resolvers in BrowserConfig ([e81801e](https://github.com/radio-garden/react-native-audio-browser/commit/e81801e12c3fe75c54bf68ac6b18ec3ff8f1e9b1))
* **browser/android:** resolve request/browse thunks once per generation, cached ([21cb0dd](https://github.com/radio-garden/react-native-audio-browser/commit/21cb0ddba1733e47f621b61365d33f01efe69886))
* **browser/ios:** carry request/browse resolvers in BrowserConfig ([80e3469](https://github.com/radio-garden/react-native-audio-browser/commit/80e346936fd55e00672907899cf3e358ddf1b6f6))
* **browser/ios:** resolve request/browse thunks once per generation, cached ([7bad573](https://github.com/radio-garden/react-native-audio-browser/commit/7bad5733306cf7c8c26ec1a08a30715793fd7100))
* **browser/web:** resolve request/browse thunks once per generation, cached ([269d75f](https://github.com/radio-garden/react-native-audio-browser/commit/269d75fb8a1016861965aa49ab1815061553f935))
* **browser:** add RequestConfigResolver and widen request/browse layers ([9eca4f7](https://github.com/radio-garden/react-native-audio-browser/commit/9eca4f714b4d2ae39631758d28d4f3b2ccee9743))
* **browser:** lower request/browse resolver union into native sibling fields ([84f030d](https://github.com/radio-garden/react-native-audio-browser/commit/84f030dc22b073dd8006fd7cd20555dbf8c667a4))
* **browse:** scope queue expansion to the tapped section ([d624fe1](https://github.com/radio-garden/react-native-audio-browser/commit/d624fe1a918d21cc6e1b4d20a4044aa24e26c9fe)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **car:** match the now-playing row indicator by stable track id ([e13cf57](https://github.com/radio-garden/react-native-audio-browser/commit/e13cf5738b2df47c9afbd872e5389bc3c6b1efdc))
* **carplay:** configurable list playing-indicator location ([8efd51c](https://github.com/radio-garden/react-native-audio-browser/commit/8efd51c084082e6c93e6573776ae26c35738d08c)), closes [#92](https://github.com/radio-garden/react-native-audio-browser/issues/92)
* **carplay:** gate page as centered empty-view text + nav-bar button ([196135a](https://github.com/radio-garden/react-native-audio-browser/commit/196135a3f68da0a83511cb4a65f14bbb1595e548))
* **carplay:** gate page as row-less enhanced header with titled CPButton ([b4fd6c9](https://github.com/radio-garden/react-native-audio-browser/commit/b4fd6c9f02e705a5fe445fbc286cbbe97f9718f8))
* classify now-playing stalls as buffering vs offline + reconnect on restore ([bf7f3f1](https://github.com/radio-garden/react-native-audio-browser/commit/bf7f3f1b91d145648cb542357eca6fd45850f35a))
* configurable favorites match mode, favorite as the single switch ([a3203a3](https://github.com/radio-garden/react-native-audio-browser/commit/a3203a3ea8f59dc37be6408433bfb4c6597e5ed9))
* dev-mode validation warnings for browser configuration ([c0998d1](https://github.com/radio-garden/react-native-audio-browser/commit/c0998d15331505ff6cfeaa8a8280d4c260b3658e))
* **errors:** classify playback failures into a cross-platform kind ([caaf655](https://github.com/radio-garden/react-native-audio-browser/commit/caaf6556e182beb428dfbb5867dec5a46901db78))
* **errors:** surface classified playback failures while retrying ([7be7c90](https://github.com/radio-garden/react-native-audio-browser/commit/7be7c90e9b6080b7c1754708d8b08c68679aa63d))
* **example:** add the style lab ([43be533](https://github.com/radio-garden/react-native-audio-browser/commit/43be5336260be6760683c2741af04cc77322a382)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* export getTrackIdentity ([407533e](https://github.com/radio-garden/react-native-audio-browser/commit/407533e15a903704c58c6c790e668f30a28c8680))
* fade out the sleep timer before pausing ([afa5dc4](https://github.com/radio-garden/react-native-audio-browser/commit/afa5dc4f203f26c23268afb0909e2ae9a8e287b6))
* **gate:** nitro spec + gate.ts (overloads, resolver mapping, onGate, built-in fallback) ([6c8e81c](https://github.com/radio-garden/react-native-audio-browser/commit/6c8e81cd8f9d645d863bc181501efae708cc3d57))
* give handleTrackLoad the start position a controller asks for ([a5b5961](https://github.com/radio-garden/react-native-audio-browser/commit/a5b596128b47869099c6d8519f1d60e18675f11f))
* gridTile card and condensed — the tile-family style vocabulary ([77cd1c1](https://github.com/radio-garden/react-native-audio-browser/commit/77cd1c107c9f1d6b2f08750411323a646d920816))
* imageShape and accessorySymbol — inherited style item properties ([b39cd7a](https://github.com/radio-garden/react-native-audio-browser/commit/b39cd7ad42007a205d26fe926403c2b544dee64c))
* **ios:** add playback-stalled to cross-platform error vocabulary ([293a23f](https://github.com/radio-garden/react-native-audio-browser/commit/293a23f4a835ef33e13e5682871a75276ce97441))
* **ios:** apply nowPlayingUrlTemplate on the now-playing artwork path ([88f64dc](https://github.com/radio-garden/react-native-audio-browser/commit/88f64dc18309e7839c1970c96e3a3ced2e20316c))
* **ios:** consolidate iOS player-UI options under ios update bag (TS) ([29c8dfb](https://github.com/radio-garden/react-native-audio-browser/commit/29c8dfb4c687a94c1e1d9da1e8909b5876e658e8))
* **ios:** grey out next/previous when the queue has nowhere to skip ([7947f7f](https://github.com/radio-garden/react-native-audio-browser/commit/7947f7f3944164838704387c5ddc719f1ed81387))
* **ios:** implement the now-playing formatter ([b4dc460](https://github.com/radio-garden/react-native-audio-browser/commit/b4dc460ab0c89f4abb8c15b8e6e503af17e84eae))
* **ios:** map reference + mediaType verticals into SearchParams (+ wire serialization) ([a315ea8](https://github.com/radio-garden/react-native-audio-browser/commit/a315ea84c400f6803bb7bd0451fef43e11c63ce4))
* **ios:** media-services-reset recovery + AirPlay stall watchdog ([8e15525](https://github.com/radio-garden/react-native-audio-browser/commit/8e15525f909150d0567624915d27330279f936ba))
* **ios:** MediaIntentCriteria reference enum + mode-from-mediaType only ([a3e8458](https://github.com/radio-garden/react-native-audio-browser/commit/a3e84584d799e0952a63fb80feeec22a021aa1e9))
* **ios:** navigating to a tab's path selects that tab ([f7e91a5](https://github.com/radio-garden/react-native-audio-browser/commit/f7e91a523c69da1c11ce4a3a38e9f7928c25de70))
* **ios:** playback interval tick manager + wiring ([76d5c67](https://github.com/radio-garden/react-native-audio-browser/commit/76d5c67ac45413b2966f0784ed6068c98f060e62))
* **ios:** playback reliability — stall recovery, spurious-EOF guard, interruption filter ([1689087](https://github.com/radio-garden/react-native-audio-browser/commit/168908737b2a95addadfcaff2e9ce8433e356f38))
* **ios:** read CarPlay options + playbackRates from PlayerUpdateOptions ([ce7b075](https://github.com/radio-garden/react-native-audio-browser/commit/ce7b075af7231f90eefcc8d9bca22efe88d0264c))
* **ios:** refresh CarPlay now-playing buttons on updateOptions ([4e839ac](https://github.com/radio-garden/react-native-audio-browser/commit/4e839ac8eae63729098cf153cf170857a35c9546))
* **ios:** release the audio session on stop so other apps resume ([#60](https://github.com/radio-garden/react-native-audio-browser/issues/60)) ([7dbcc7f](https://github.com/radio-garden/react-native-audio-browser/commit/7dbcc7fdcc56173769114ae07d450fa2ea80775f))
* **ios:** render a plain wrapping grid as row elements ([38cb435](https://github.com/radio-garden/react-native-audio-browser/commit/38cb43508574580cf088187c9f6d4514f6ebd8a9)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* **ios:** render and scope pages from first-class sections ([15e116b](https://github.com/radio-garden/react-native-audio-browser/commit/15e116b32fa38c5d286764c63af9fddc332eeb2a)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **ios:** resolve now-playing artwork from config.nowPlayingArtwork ({id} token) ([309fe2a](https://github.com/radio-garden/react-native-audio-browser/commit/309fe2a2f0ba84fe8b9b9cbf943d54c63b5dcf01))
* **ios:** show CarPlay Now Playing instantly with metadata on track tap ([39e0184](https://github.com/radio-garden/react-native-audio-browser/commit/39e01845c9a1e97ae15084d50e33f6cb6f3b3b22))
* make FormattedNavigationError.message optional; drop hardcoded "Loading…" ([cee6532](https://github.com/radio-garden/react-native-audio-browser/commit/cee65328fe9710d688ba0b3ea4b6999ba176c1e9))
* model an empty browse result as a navigation error ([5a67a47](https://github.com/radio-garden/react-native-audio-browser/commit/5a67a47095d0909e97e697a831ebea3702b107e0))
* native flashNowPlaying/clearNowPlayingFlash (transient now-playing line) ([0e7d1a0](https://github.com/radio-garden/react-native-audio-browser/commit/0e7d1a0ff8c2bc29f217980daebcf5aee0ded1b0))
* now-playing formatter (autoUpdateNowPlaying) + keepSessionAliveOnError ([edc9530](https://github.com/radio-garden/react-native-audio-browser/commit/edc953042dfbd0c6e52b0a4b23eb45e8e4a2c2c6))
* onPlaybackActiveTrackChanged fires on transitions only ([a5e5c7d](https://github.com/radio-garden/react-native-audio-browser/commit/a5e5c7d02a2d293add63d35755d10ae2814912b2)), closes [#38](https://github.com/radio-garden/react-native-audio-browser/issues/38) [#42](https://github.com/radio-garden/react-native-audio-browser/issues/42) [#43](https://github.com/radio-garden/react-native-audio-browser/issues/43) [#44](https://github.com/radio-garden/react-native-audio-browser/issues/44)
* **output:** cross-platform audio output API + Android implementation ([51b66a6](https://github.com/radio-garden/react-native-audio-browser/commit/51b66a61c7b1cacf5ddf755b8d072a9a8db774ce))
* pass the request kind to formatNavigationError ([764e7bb](https://github.com/radio-garden/react-native-audio-browser/commit/764e7bb365fb5536a7f1d046ab007164513f14ca))
* pass the request kind to formatNavigationError ([765dc5c](https://github.com/radio-garden/react-native-audio-browser/commit/765dc5cffd460cd76a5bd65e80d70fbca485c25e))
* **player:** split the retry budget on whether the load ever played ([c39f0d8](https://github.com/radio-garden/react-native-audio-browser/commit/c39f0d89e7c7cf6d645cffdcb952239a88b5368b))
* **queue:** add getQueueVersion() ([47ee90c](https://github.com/radio-garden/react-native-audio-browser/commit/47ee90ce72c2f35c7aaaab67225b018d17f5d87b))
* **queue:** setQueue start position is now seconds ([e5309f9](https://github.com/radio-garden/react-native-audio-browser/commit/e5309f97cad24a6c094440b2964ab575bd8f0b15)), closes [#74](https://github.com/radio-garden/react-native-audio-browser/issues/74)
* **queue:** thread startIndex/startPositionMs through setQueue and start playback ([9df3143](https://github.com/radio-garden/react-native-audio-browser/commit/9df31436ce6670d9e81d763ef986dca4e614ecc4))
* rename the grid-row section style to rail ([17b688f](https://github.com/radio-garden/react-native-audio-browser/commit/17b688f40b7a3dc672378907ff83344c14f74bc7))
* rename Track.url to Track.path, albumUrl to albumPath ([5b7bbf3](https://github.com/radio-garden/react-native-audio-browser/commit/5b7bbf3dbe00e2f01e4dbe3aa0575244cec44a51))
* render now-playing from `artist`, browse-list line from `subtitle` ([7f8c427](https://github.com/radio-garden/react-native-audio-browser/commit/7f8c42713ae09ed95f116a44f211f69826fc7b68))
* replace Section.subtitle with a global viewMoreTitle option ([b7bbdea](https://github.com/radio-garden/react-native-audio-browser/commit/b7bbdea50ceb0970aed0e0b501afacf0992b3ccf))
* resolve every request kind through a layered request → kind → route chain ([601691d](https://github.com/radio-garden/react-native-audio-browser/commit/601691d68a6fe05652da0576e227883a893bc7ff))
* round-trip an opaque Track.id ([#47](https://github.com/radio-garden/react-native-audio-browser/issues/47)) ([cec53e0](https://github.com/radio-garden/react-native-audio-browser/commit/cec53e002402a0332ad943983610d04658eb4cf1))
* **search:** reshape SearchMode to container verticals + add reference axis (TS + codegen) ([05590f7](https://github.com/radio-garden/react-native-audio-browser/commit/05590f727fa0ee10313fdf073e6b693585ef74e2))
* Section replaces groupTitle adjacency and imageRow in the spec ([c73f91f](https://github.com/radio-garden/react-native-audio-browser/commit/c73f91fbb103d2cb0b46b8dc2bdc96e8e0d8bd73)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **setup:** atomic single-call setupPlayer — the full launch description on the wire ([80f24c0](https://github.com/radio-garden/react-native-audio-browser/commit/80f24c06bf4d383e70943a145019a37a974a7a38))
* **spec:** add onPlaybackInterval tick + setPlaybackIntervalEnabled ([b43bf30](https://github.com/radio-garden/react-native-audio-browser/commit/b43bf302c41a19a89cf4b70512a84cd7f37b2598))
* **stream-server:** add a DVR window to live HLS ([72e1a77](https://github.com/radio-garden/react-native-audio-browser/commit/72e1a771069e9a235fd0564bc3a7e3b51b7030ed))
* **stream-server:** add a slow live stream and live HLS with a dropped segment ([297d1b2](https://github.com/radio-garden/react-native-audio-browser/commit/297d1b2592befd9f5a4b4de60568995a4e7882be))
* style is a declaration block (TrackStyle / SectionStyle) ([ac9480c](https://github.com/radio-garden/react-native-audio-browser/commit/ac9480c89dc702d11e81677bb6f66115645d0f84)), closes [#132](https://github.com/radio-garden/react-native-audio-browser/issues/132)
* tappable album line on CarPlay Now Playing (albumUrl / resolveAlbumUrl) ([63721aa](https://github.com/radio-garden/react-native-audio-browser/commit/63721aa24cc61991572df98e4e4dd40580e51100)), closes [radio-garden/react-native-audio-browser#54](https://github.com/radio-garden/react-native-audio-browser/issues/54)
* the inert-declaration diagnostic — warn on style that can never render ([9f50e45](https://github.com/radio-garden/react-native-audio-browser/commit/9f50e4542e0e1bf71169be49f43e1c7f01f87428)), closes [#if](https://github.com/radio-garden/react-native-audio-browser/issues/if)
* track identity is id, falling back to src ([4889ca6](https://github.com/radio-garden/react-native-audio-browser/commit/4889ca60bbcd77aacbed9b09829eeb945d62ad43)), closes [#42](https://github.com/radio-garden/react-native-audio-browser/issues/42)
* **track:** add icyCharset for legacy-encoded ICY StreamTitle ([c0c342a](https://github.com/radio-garden/react-native-audio-browser/commit/c0c342a347da48e4bd6f0b99aff1899daabdef72)), closes [#145](https://github.com/radio-garden/react-native-audio-browser/issues/145)
* **ts:** single-call setupPlayer — launch options (capabilities, playWhenReady, repeatMode) in setup ([7982fdc](https://github.com/radio-garden/react-native-audio-browser/commit/7982fdc1f86052cf0df8de5524938b376311810c))
* **web:** mirror now-playing to the browser Media Session API ([ecbbdea](https://github.com/radio-garden/react-native-audio-browser/commit/ecbbdea00538abca011fe1bb3f3d73131c85a684))
* **web:** playback interval tick in web stub ([84beda8](https://github.com/radio-garden/react-native-audio-browser/commit/84beda83675f105caef637d2673961cc907500b5))
* **web:** resolve pages to sections and scope the queue to the tapped section ([192950f](https://github.com/radio-garden/react-native-audio-browser/commit/192950fad0776c0796705376602d00847fc6ee97))

### Bug Fixes

* a failed search rejects instead of resolving empty ([729afdf](https://github.com/radio-garden/react-native-audio-browser/commit/729afdf77508a349d3a7dd93f85016e9886ad2e0))
* **android, ios:** fix runtime and build failures with iOS and Android on modern versions of RN ([c78ab51](https://github.com/radio-garden/react-native-audio-browser/commit/c78ab513f3721f35a71fc76d16eed80e3ef4129d))
* **android,web:** four defects the iOS audit surfaced on the other platforms ([b5b2006](https://github.com/radio-garden/react-native-audio-browser/commit/b5b2006adfa239aefef710d919dd4b70f82fda95))
* **android:** a now-playing screen and browse tiles that Android Automotive OS can show ([649f4c4](https://github.com/radio-garden/react-native-audio-browser/commit/649f4c4c33c9613a60c7efcf55088bcd01db2264)), closes [#200](https://github.com/radio-garden/react-native-audio-browser/issues/200)
* **android:** actually run the teardown, and finish it ([d6299a5](https://github.com/radio-garden/react-native-audio-browser/commit/d6299a51a34c42eea8bc791a25d06a81e9012bd5))
* **android:** align the app's OkHttp modules with the OkHttp BOM ([5c0f6da](https://github.com/radio-garden/react-native-audio-browser/commit/5c0f6da712c4832a3204341c0f844ddf8a521099))
* **android:** announce the equalizer once an audio session exists ([fabca5c](https://github.com/radio-garden/react-native-audio-browser/commit/fabca5c5ae76ea3132c5315a3132df9cde64f62d))
* **android:** announce the phone speaker when a left remote output has no local reading ([cd09bfe](https://github.com/radio-garden/react-native-audio-browser/commit/cd09bfedd8d4db10e71d7ca8d1bb864991d95b58))
* **android:** answer without a player instead of throwing, as iOS does ([f975163](https://github.com/radio-garden/react-native-audio-browser/commit/f975163eb715de553c13922195e074fe23f5ba5e))
* **android:** apply a legacy controller's heart rating to the favorite ([2701281](https://github.com/radio-garden/react-native-audio-browser/commit/27012817da8ad789158ea3edc6eb4d71f8d8b8c5)), closes [#205](https://github.com/radio-garden/react-native-audio-browser/issues/205)
* **android:** artwork resolution registry lifecycle + header fallback ([1879d76](https://github.com/radio-garden/react-native-audio-browser/commit/1879d76c9206950e9de6e6c6ff77954fa3b403ff))
* **android:** ask for an open-ended range on a progressive read from the start ([e13c4b9](https://github.com/radio-garden/react-native-audio-browser/commit/e13c4b96b19e6429a394ca3eaed67bee2c91324c))
* **android:** bound artwork disk cache + reject failed PNG encode + trim load timeout ([cf282dd](https://github.com/radio-garden/react-native-audio-browser/commit/cf282dd37933eee605d0af4790e7ea2e12b2c591))
* **android:** bound the chase itself, not just each fetch ([6aa429e](https://github.com/radio-garden/react-native-audio-browser/commit/6aa429e5dc20e501a07b5083da15e3200ecfd3a8))
* **android:** bound the formatNavigationError hop ([00cecb1](https://github.com/radio-garden/react-native-audio-browser/commit/00cecb1b07ab738956beffdd21fe75fc01631e0b))
* **android:** build the player once per change of setup options ([b2c0e2d](https://github.com/radio-garden/react-native-audio-browser/commit/b2c0e2d4b780fa2d1e48bddf1faf8cea204dfac3))
* **android:** cap the AIA certificate fetch at 1 MiB ([fd770a7](https://github.com/radio-garden/react-native-audio-browser/commit/fd770a7280c2847159e99490eae7352d5a52fb71)), closes [PKCS#7](https://github.com/radio-garden/PKCS/issues/7)
* **android:** chase AIA only when the chain is actually missing something ([d9d7d6d](https://github.com/radio-garden/react-native-audio-browser/commit/d9d7d6d15ecae8df7d8903efbd560c20142a2fc6))
* **android:** clear the stream title when playback stops ([e62b475](https://github.com/radio-garden/react-native-audio-browser/commit/e62b4757e4926830a112f31f10d1f7c70d425554))
* **android:** continuous retry refill, teardown save leak, buffer defaults, audioOffload crash, cache re-setup ([67b3191](https://github.com/radio-garden/react-native-audio-browser/commit/67b3191a4efe484fea2f412b3ff20c8ac76d295c)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** converge intent semantics and natural-end event order with native ([5bc6298](https://github.com/radio-garden/react-native-audio-browser/commit/5bc62989de7d9cbbc72b8f5f2d24a650eb9395ca))
* **android:** correct stale JNI descriptor for the AudioBrowser hybrid ([0d7513c](https://github.com/radio-garden/react-native-audio-browser/commit/0d7513c597e831c13c5c1839fc94d942ff725151))
* **android:** dedupe favorite events from MediaSession ([#38](https://github.com/radio-garden/react-native-audio-browser/issues/38)) ([c3c29dc](https://github.com/radio-garden/react-native-audio-browser/commit/c3c29dc17469a17ce2a2815895e68a815b83a754))
* **android:** don't clobber the queue-end position reset ([716a686](https://github.com/radio-garden/react-native-audio-browser/commit/716a6863a37675e7c301869a61db3dacb8ca68d3)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** don't report a Sonos room that another app's provider serves ([17f9d5f](https://github.com/radio-garden/react-native-audio-browser/commit/17f9d5fceaadb16faece1f43c59831eed3ce919b))
* **android:** drop a browse that outlives invalidateAllContent, and re-resolve the tabs ([73fca08](https://github.com/radio-garden/react-native-audio-browser/commit/73fca08e85e7e8f05cbef730bdbe36d1c02efbbe))
* **android:** drop a connection failure report that a seek overtakes ([bc5cdb8](https://github.com/radio-garden/react-native-audio-browser/commit/bc5cdb8d8ef1ea25b59bfd3c8bf289c51a0d8e78)), closes [#311](https://github.com/radio-garden/react-native-audio-browser/issues/311)
* **android:** drop every caller header on a cross-origin redirect ([33f568e](https://github.com/radio-garden/react-native-audio-browser/commit/33f568eda7436cbf997b2737b6a1481e062b800f))
* **android:** drop play intent when playback ends naturally ([cf4b912](https://github.com/radio-garden/react-native-audio-browser/commit/cf4b912e16899f63c98b0aba088c972d82fa6a0d))
* **android:** drop the outgoing stream's metadata that lands after a track change ([0edef07](https://github.com/radio-garden/react-native-audio-browser/commit/0edef07599040c547c041a8c7bee6d1f18fd285b))
* **android:** emit stop() state change; exclude STOPPED from playing ([b8f28ac](https://github.com/radio-garden/react-native-audio-browser/commit/b8f28ac7a61c72f7cf6b000cd4ecc9576d30bea8))
* **android:** end a play-from-search when the service scope is cancelled ([36696da](https://github.com/radio-garden/react-native-audio-browser/commit/36696da11a03c3758b66d536907e213990cf11e5))
* **android:** end a waiting play-from-search on a task swipe while AudioBrowser is bound ([d09156a](https://github.com/radio-garden/react-native-audio-browser/commit/d09156abe1f914daaf49c3ee07aea7db37edc6f1))
* **android:** end the JS callbacks that have a fallback at a timeout ([12526d4](https://github.com/radio-garden/react-native-audio-browser/commit/12526d4938b47e9cb15686f8adb841e868164578))
* **android:** end the other JS-callback awaits when their caller is cancelled ([43138dc](https://github.com/radio-garden/react-native-audio-browser/commit/43138dc6d2256dc3848332076eb7d0db4298969f))
* **android:** expand image rows in search results ([b856d78](https://github.com/radio-garden/react-native-audio-browser/commit/b856d78ab81b7e23e51975536dc9402332149eca))
* **android:** expose request layer for now-playing artwork when no artwork config set ([071e0e9](https://github.com/radio-garden/react-native-audio-browser/commit/071e0e92ce35345ff32aa32bb8c308d6f043a880))
* **android:** fail load() on an invalid track instead of crashing ([2b9e869](https://github.com/radio-garden/react-native-audio-browser/commit/2b9e869cec89395eca16a78bac94fe9fca32a85a)), closes [#190](https://github.com/radio-garden/react-native-audio-browser/issues/190)
* **android:** fire the end-of-track sleep timer under repeat-track ([8848251](https://github.com/radio-garden/react-native-audio-browser/commit/884825152c7a617845a3727f6844123ffe40310d))
* **android:** fire the end-of-track sleep timer when a remote output ends a track ([f0dbe86](https://github.com/radio-garden/react-native-audio-browser/commit/f0dbe86049f87a6441ebf44640356765e313ae90))
* **android:** forward ICY response headers and harden stream recovery ([79dbbd1](https://github.com/radio-garden/react-native-audio-browser/commit/79dbbd17b9d2d7976dac16cebaab5d7a22560967))
* **android:** give handleTrackLoad the first index when a request leaves it unset ([b740920](https://github.com/radio-garden/react-native-audio-browser/commit/b74092024c4a6e3f928dc10e0aadd26f28566111))
* **android:** give no session to a client binding after a swipe's shutdown ([ad3d269](https://github.com/radio-garden/react-native-audio-browser/commit/ad3d2697cca84e69c670518b13dd020c3a779953))
* **android:** give the retry Wi-Fi lock a backstop and say what the focus hand-over leaves open ([1cff464](https://github.com/radio-garden/react-native-audio-browser/commit/1cff4640cf783741a88dfc5b4c9f84e926a419c1))
* **android:** give up offline within the recovery budget after a stuck player ([24e6d8d](https://github.com/radio-garden/react-native-audio-browser/commit/24e6d8d16339fc91f9de6899a696ccdd4b593aae))
* **android:** go foreground at once on a play-from-search or play-key start ([#181](https://github.com/radio-garden/react-native-audio-browser/issues/181)) ([c163526](https://github.com/radio-garden/react-native-audio-browser/commit/c163526262af59d98206b05cead45efdecc3ec42)), closes [#180](https://github.com/radio-garden/react-native-audio-browser/issues/180)
* **android:** guard post-gate artwork re-check open against concurrent prune (no uncaught FileNotFoundException) ([1f9e684](https://github.com/radio-garden/react-native-audio-browser/commit/1f9e68491e95c51c6ecfec4d7d2c71b3d51033bf))
* **android:** guard search against offline and re-run it when connectivity returns ([6e185d8](https://github.com/radio-garden/react-native-audio-browser/commit/6e185d83540e11234c9588fb7e01b83ed7b01a8e))
* **android:** hand back before a remote output goes, and report each Cast load's end once ([c44c4d9](https://github.com/radio-garden/react-native-audio-browser/commit/c44c4d9972ee2871f682a20d985513ca69e0fe94))
* **android:** harden Android Auto media session integration ([5c6959f](https://github.com/radio-garden/react-native-audio-browser/commit/5c6959f36b8a309490ada80e12cfd39d73e8a5bf))
* **android:** harden the AIA fetch against the server that supplied the URL ([d411c63](https://github.com/radio-garden/react-native-audio-browser/commit/d411c63bca29cdad7d1b00fca7ef3a24ada37c29))
* **android:** hold a setup() rebuild through a transient focus loss ([38aceed](https://github.com/radio-garden/react-native-audio-browser/commit/38aceed6e287f4e2c231fd9fcec3503c9c403cbb))
* **android:** hold audio focus while the retry loop waits to reconnect ([b65f133](https://github.com/radio-garden/react-native-audio-browser/commit/b65f13365b1da20bd0490554d5df7345fe168630))
* **android:** keep a Cast playing report that arrives before the item shows ([2e67eca](https://github.com/radio-garden/react-native-audio-browser/commit/2e67ecad26c098fd52abd427720f384fba35faf0))
* **android:** keep a Cast queue's duration, skips and play intent ([206e202](https://github.com/radio-garden/react-native-audio-browser/commit/206e2023bdbd3504367d8d396c4694b237ac072f))
* **android:** keep a Cast session's queue, errors and controls right ([bcf601e](https://github.com/radio-garden/react-native-audio-browser/commit/bcf601ed5b05031fbbe5132bd332ce22c08db500))
* **android:** keep a failed receiver check from stopping remote outputs ([4c46115](https://github.com/radio-garden/react-native-audio-browser/commit/4c461152ad508cfbc59d8fdc5dc62a83ebcbd7c2))
* **android:** keep a handleTrackLoad's seek when a controller starts a track ([802c1dd](https://github.com/radio-garden/react-native-audio-browser/commit/802c1dd4011efc4b6399e4a42b77d3955179332f)), closes [#273](https://github.com/radio-garden/react-native-audio-browser/issues/273)
* **android:** keep a recovered load's budget, and stay stopped when the network returns ([f75b843](https://github.com/radio-garden/react-native-audio-browser/commit/f75b8436aab2a7c6ef413eb9dfd69e3af7c6188c))
* **android:** keep a remote receiver's title for the outgoing item off the next one ([3238069](https://github.com/radio-garden/react-native-audio-browser/commit/3238069b42889990200f21e9941145b85b760cc6))
* **android:** keep a seek right after a load when remote outputs are on ([bf58217](https://github.com/radio-garden/react-native-audio-browser/commit/bf58217b037fe015ecf3850ec61be04429cc8907))
* **android:** keep a Sonos room's errors, stops, tracks and volume right ([f98d09e](https://github.com/radio-garden/react-native-audio-browser/commit/f98d09e4669ed7d7dcb5d84a30050defb6f78c51))
* **android:** keep a stream title posted before a stop off the stopped player ([3791cf1](https://github.com/radio-garden/react-native-audio-browser/commit/3791cf1d559244e3efed6cce9b4242e57ee9a57a)), closes [#270](https://github.com/radio-garden/react-native-audio-browser/issues/270)
* **android:** keep an ended queue ended on prepare() and a skip that doesn't move ([4809459](https://github.com/radio-garden/react-native-audio-browser/commit/48094597857f460670b5f9ad6c8374531522bab3))
* **android:** keep ENDED across a setup() rebuild, so play restarts ([a7ace3e](https://github.com/radio-garden/react-native-audio-browser/commit/a7ace3eca784dcbc330dd10e78aa04580bb684fb))
* **android:** keep the error state through a pause and clear it with an emptied queue ([e6b469e](https://github.com/radio-garden/react-native-audio-browser/commit/e6b469e04c37d1902b98f88229a19e1382a66319))
* **android:** keep the platform's hostname-aware trust path ([9c2f6fe](https://github.com/radio-garden/react-native-audio-browser/commit/9c2f6fe685f5cf6ca3a5c698ba073e78be4beab9))
* **android:** keep the player when the task is removed while AudioBrowser is bound ([6e53ad7](https://github.com/radio-garden/react-native-audio-browser/commit/6e53ad7c8b2e86f16f04bce132b17f9f0e66a9b6)), closes [#189](https://github.com/radio-garden/react-native-audio-browser/issues/189)
* **android:** keep the retry loop's give-up out of RetryMaskingTest's reconnect test ([5697ad0](https://github.com/radio-garden/react-native-audio-browser/commit/5697ad0c86bddf3ef3fa9fb9e99ad2e324284437)), closes [#295](https://github.com/radio-garden/react-native-audio-browser/issues/295)
* **android:** keep the saved position when the task is swiped away ([6b23deb](https://github.com/radio-garden/react-native-audio-browser/commit/6b23deba4bff817a982e4a9c6892c016c693bf34))
* **android:** keep the state of an idle engine across a setup() rebuild ([9afb3fc](https://github.com/radio-garden/react-native-audio-browser/commit/9afb3fc9dc6693b9b45aefdf2ba8b3b5c22c905c))
* **android:** leave a Sonos room alone once another app plays there ([46132a9](https://github.com/radio-garden/react-native-audio-browser/commit/46132a9112c91d71d5720bb4196e0bfea462c56b))
* **android:** leave MediaTransferReceiver to the host app ([f45eecd](https://github.com/radio-garden/react-native-audio-browser/commit/f45eecdc5db79f026de38ddd9a3ccfa5c3d08516))
* **android:** leave the current track alone when the queue changes on an idle engine ([681b6e0](https://github.com/radio-garden/react-native-audio-browser/commit/681b6e0c927a19d5a194fda46449a94cfe585f73))
* **android:** let a cancelled request config transform or resolve end ([fe1aacc](https://github.com/radio-garden/react-native-audio-browser/commit/fe1aacc909882015a653ddd958bdf1adfb56bb19))
* **android:** let a gate decision's cancelled caller see the cancellation ([0c7c9f3](https://github.com/radio-garden/react-native-audio-browser/commit/0c7c9f3efeb0f474f7c6af0bae2e4727061360a9))
* **android:** load an idle engine on setPlayWhenReady(true), as play() does ([63d327c](https://github.com/radio-garden/react-native-audio-browser/commit/63d327c3667c80baba8940b22521e2a19b5b8ee8))
* **android:** make a session stop a stop, and tell the session when the paused mask moves ([3e20f88](https://github.com/radio-garden/react-native-audio-browser/commit/3e20f88d320e3056c0fde486e8bdc608c6aa5891))
* **android:** make connectedService @Volatile ([6730f39](https://github.com/radio-garden/react-native-audio-browser/commit/6730f390e6f70e1bf4722bc2769b1a9c44e7601c)), closes [#138](https://github.com/radio-garden/react-native-audio-browser/issues/138)
* **android:** offer no seek bar for a live track ([9e0635f](https://github.com/radio-garden/react-native-audio-browser/commit/9e0635fe6d2f0c8030fd28f2f99149ec5aadd9b8))
* **android:** own the queue on this side while casting ([cb6837e](https://github.com/radio-garden/react-native-audio-browser/commit/cb6837ec87dd2139380b466afc119438cf814cbf))
* **android:** pass nowPlayingArtwork in default NativeBrowserConfiguration ([c124f52](https://github.com/radio-garden/react-native-audio-browser/commit/c124f522fe8005fc80d21498e8226c0707233f13))
* **android:** pause a live track with a DVR window in place ([d6072c1](https://github.com/radio-garden/react-native-audio-browser/commit/d6072c1ee9236dee4502c6525cb4912f2e4fa774))
* **android:** play on the phone when a remote output that failed hands back ([d736405](https://github.com/radio-garden/react-native-audio-browser/commit/d73640513bf2746c81d0729fc2ab5a8b8f0f150c))
* **android:** play the audio a connection delivered before its end surfaces ([7e01127](https://github.com/radio-garden/react-native-audio-browser/commit/7e01127551dc6016c4e6bfa73d609a2d2452a35c)), closes [#301](https://github.com/radio-garden/react-native-audio-browser/issues/301)
* **android:** play the next track after removing a failed one ([97fc6b5](https://github.com/radio-garden/react-native-audio-browser/commit/97fc6b519bed4d78f146223bba70593649481b9a))
* **android:** publish one button layout to every surface ([3463e27](https://github.com/radio-garden/react-native-audio-browser/commit/3463e2734484075e53cad156486f486c080a10aa)), closes [#107](https://github.com/radio-garden/react-native-audio-browser/issues/107)
* **android:** push commands to connected controllers, destroy sleep timer, intercept setPlayWhenReady ([1e9d43f](https://github.com/radio-garden/react-native-audio-browser/commit/1e9d43ffd2b9932bc0372f95495d076c3bce859f)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **android:** put the whole AIA fetch inside one budget ([d138342](https://github.com/radio-garden/react-native-audio-browser/commit/d13834204abe63744df242a882e3fe4a190a7624))
* **android:** queue-ended event fires for shuffled queues ([d0af950](https://github.com/radio-garden/react-native-audio-browser/commit/d0af95036feb5f8199f99823a3022511c80c4848)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** raise the rebuffer threshold only after a real underrun ([e5da73c](https://github.com/radio-garden/react-native-audio-browser/commit/e5da73c925d1adcd85b7ca9d3f2df0eaa1980ef2))
* **android:** ratings only with favoriting on, and a car favorite control for every track ([fdd2a6d](https://github.com/radio-garden/react-native-audio-browser/commit/fdd2a6d556f037492d656323fcb2b974f4c042be))
* **android:** re-decode ICY titles by their Latin-1 shape, not raw bytes ([ac960c8](https://github.com/radio-garden/react-native-audio-browser/commit/ac960c8c2c6679b18575647f29ee18f0fe630527))
* **android:** re-derive the playing state when setup() rebuilds the engine ([8f6a42b](https://github.com/radio-garden/react-native-audio-browser/commit/8f6a42b87b3f99c32583ee8f0fe5dd884dee0d50))
* **android:** re-setup caches, pause eager write, stale sleep timer, reset state ([2d823f6](https://github.com/radio-garden/react-native-audio-browser/commit/2d823f66d0c5033955c51537fda5ec2e3a6b43dc)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** read a transient audio focus loss as paused ([168d757](https://github.com/radio-garden/react-native-audio-browser/commit/168d7574f28075ed4fba1fa79a9d19bb34f6c555)), closes [#183](https://github.com/radio-garden/react-native-audio-browser/issues/183)
* **android:** reconnect a live stream that the server closes cleanly ([9d1c5f9](https://github.com/radio-garden/react-native-audio-browser/commit/9d1c5f9b68e5c89f71cbbcb77838928680607de7))
* **android:** refill the load-error retry window on healthy playback ([f726a7d](https://github.com/radio-garden/react-native-audio-browser/commit/f726a7ddb1c957f419cc2012d35cfdc5d0e51d66)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** reject setupPlayer when the service bind failed ([bf3d211](https://github.com/radio-garden/react-native-audio-browser/commit/bf3d211f803fc42b124259dbe68a0fa7d516e63c)), closes [#157](https://github.com/radio-garden/react-native-audio-browser/issues/157)
* **android:** release a live stream's source on pause ([a964078](https://github.com/radio-garden/react-native-audio-browser/commit/a9640780e5e6175d88ff727675271e8f8be41f0a))
* **android:** release everything dispose() registered ([40a07bb](https://github.com/radio-garden/react-native-audio-browser/commit/40a07bbb73416ee0d0486baaab83e63b229c691d))
* **android:** repeat modes don't end the queue; resumption info query is side-effect free ([1b86bb8](https://github.com/radio-garden/react-native-audio-browser/commit/1b86bb89f5899af15a7020bf104df49e7f68fbcf)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **android:** replay the track from its start on a play after a stop at its end ([91374d4](https://github.com/radio-garden/react-native-audio-browser/commit/91374d4e080becac9a2f84a8b63ff9eeb035f7da))
* **android:** report INVALID_STATE when a heart tap applies to nothing ([7d7af6e](https://github.com/radio-garden/react-native-audio-browser/commit/7d7af6ec9cb5088ba8305e1bf6244a52414c5b55))
* **android:** report online from the default network only ([e6633ea](https://github.com/radio-garden/react-native-audio-browser/commit/e6633ea9e25e3e3c26c21117b954840710e2e89c))
* **android:** Request-Config Layers carry the base path, matching iOS/web ([d439eb8](https://github.com/radio-garden/react-native-audio-browser/commit/d439eb88b39590b220f9fe6ea6cad7203d03566e))
* **android:** resolve configureBrowser JS-thread deadlock in default-path resolution ([5445e92](https://github.com/radio-garden/react-native-audio-browser/commit/5445e9283024451347c0727d36e541c4fb761d53))
* **android:** resolve init-order NPE in MediaSessionCommandManager ([7a0bbf3](https://github.com/radio-garden/react-native-audio-browser/commit/7a0bbf3213759c4a82b6cd1a3b204a96ece2a425))
* **android:** resolver-produced-nothing only clears artwork without an artwork URL ([4a41925](https://github.com/radio-garden/react-native-audio-browser/commit/4a419251cdd437f1f29f17cd1ef2ab5a29284542))
* **android:** restamp the heart rating when the favorite capability changes ([03c1680](https://github.com/radio-garden/react-native-audio-browser/commit/03c1680bcc2c783ec6b2c3db0d55f2ef37f8fdd7))
* **android:** restamp the queue's heart ratings in one replacement ([ea8a75c](https://github.com/radio-garden/react-native-audio-browser/commit/ea8a75c4718f05a343b3b02dc9da24b8c76bd910))
* **android:** retry in place a cached file of known length that fails going upstream ([01276d2](https://github.com/radio-garden/react-native-audio-browser/commit/01276d26a8d53d8fc684ad3cc77629ace2cc975b)), closes [#312](https://github.com/radio-garden/react-native-audio-browser/issues/312)
* **android:** run media resolve for every track the player plays ([03b895d](https://github.com/radio-garden/react-native-audio-browser/commit/03b895d420e97cd3b11abebcb6a2bdde042fd550))
* **android:** run the artwork transform on image-row items ([2d0f464](https://github.com/radio-garden/react-native-audio-browser/commit/2d0f4648a7affbccd7a988de3a3c6728a2ee227e))
* **android:** save the current position when the task is swiped away ([5404299](https://github.com/radio-garden/react-native-audio-browser/commit/540429933ddacb6dbb400c3b9c3f5326f3887740))
* **android:** save the position on teardown even when not playing ([e783625](https://github.com/radio-garden/react-native-audio-browser/commit/e783625673deed7c00844dafbb7eec9809e73521))
* **android:** say in the retry log that the delay can be skipped ([62b179b](https://github.com/radio-garden/react-native-audio-browser/commit/62b179b4cbc3d09a5da996ce4b8194ea2dbfb590))
* **android:** send a Sonos room a track as a file, so it knows its length ([1ae2ee0](https://github.com/radio-garden/react-native-audio-browser/commit/1ae2ee01a690a9e48b1496e814dd71472e1f1aa6))
* **android:** send Previous and Next as the standard skip actions ([f0d0122](https://github.com/radio-garden/react-native-audio-browser/commit/f0d01225387268ac82da429fc5bcb573663d68f1))
* **android:** send SessionError alongside Android Auto browse-error tiles ([d3656c3](https://github.com/radio-garden/react-native-audio-browser/commit/d3656c3315bff393d26f0bb98e3882492a7e2483)), closes [androidx/media#2901](https://github.com/androidx/media/issues/2901)
* **android:** serve a car browse only once the browser is configured ([2660962](https://github.com/radio-garden/react-native-audio-browser/commit/2660962a88996941dd00522679b5a5e652dd0537))
* **android:** serve and report only this app's own remote output routes ([124d78b](https://github.com/radio-garden/react-native-audio-browser/commit/124d78b5ee25d1c63f2188fb389f06a1d086fc51))
* **android:** serve browse artwork as seekable file FDs (fix pipe FD-leak, permit-wedge, re-encode; bound concurrency) ([1d94bcf](https://github.com/radio-garden/react-native-audio-browser/commit/1d94bcfc9337712655519324f6c935c6e649b761))
* **android:** settle every promise after dispose and on a dead binding ([0599c7e](https://github.com/radio-garden/react-native-audio-browser/commit/0599c7e92b68ada3e866dcef5bb69fa3dc0b8a7b))
* **android:** settle every setupPlayer that waits for the service ([ee99afe](https://github.com/radio-garden/react-native-audio-browser/commit/ee99afec7976b4a3c77e6deea7f179ef51635194))
* **android:** settle the session after a give-up, keep the device awake and count any network with internet as online during a reconnect wait ([38359ff](https://github.com/radio-garden/react-native-audio-browser/commit/38359ff78db897e82c56f56c31f9bbdb9bbd9d65))
* **android:** show a stream's title again after a stop and play ([c789b86](https://github.com/radio-garden/react-native-audio-browser/commit/c789b8632c9d13ef812c3cf6967e1be4e059f60e))
* **android:** show the session an ended queue on an idle engine as ended ([bd30a8e](https://github.com/radio-garden/react-native-audio-browser/commit/bd30a8ef37c39cb2118ec0e8a01cf87373035f36))
* **android:** stale formatter result no longer overwrites an active flash ([61e9aa7](https://github.com/radio-garden/react-native-audio-browser/commit/61e9aa7092fc8ba5e6a793ae1d5e67fd96497094))
* **android:** stay paused when a load fails while paused ([fc938ba](https://github.com/radio-garden/react-native-audio-browser/commit/fc938ba0f83f90f246408dff6429912a9bd14d35))
* **android:** stay paused when a pause lands during a retry ([d208301](https://github.com/radio-garden/react-native-audio-browser/commit/d20830102e288d7fa3f723e66bfeb1578fbeca86))
* **android:** stop a crafted AIA extension from hanging the handshake ([cba13ea](https://github.com/radio-garden/react-native-audio-browser/commit/cba13eac0a6c06b5d746a80df638a1aa8a4f6f39))
* **android:** stop logging request and response bodies in release ([a70f611](https://github.com/radio-garden/react-native-audio-browser/commit/a70f611691ad73bd191cdbb6b7580ecae39a25ae))
* **android:** stop playback on a task swipe while Bluetooth is on ([143c41f](https://github.com/radio-garden/react-native-audio-browser/commit/143c41f7e5ae2d6ed35b76c06c98902851dcdf6f))
* **android:** stop re-sending media headers across a redirect ([3318f0f](https://github.com/radio-garden/react-native-audio-browser/commit/3318f0feaf3b4074c67d59673ebb924480ddd221))
* **android:** stop reporting a left remote output when the local reading is empty ([d35170c](https://github.com/radio-garden/react-native-audio-browser/commit/d35170ce090055c541550c9cb3969dd08468fcea))
* **android:** stop sleeping 300ms on the JS thread in reset() ([c326970](https://github.com/radio-garden/react-native-audio-browser/commit/c3269707c2bcee805be4b95a09528b6cf7f2e19a)), closes [#96](https://github.com/radio-garden/react-native-audio-browser/issues/96)
* **android:** stop telling the session the same state, queue and position on each reconnect ([588a83e](https://github.com/radio-garden/react-native-audio-browser/commit/588a83e3a4e95cd69531cf20581b0d148c4521ac))
* **android:** tear down artwork provider scope before player.destroy() on all paths ([dca7e42](https://github.com/radio-garden/react-native-audio-browser/commit/dca7e4233b8ebe1dfdec2c021eec3201c31a16cf))
* **android:** tell a Sonos room's own stream by the URI it was sent ([06c7845](https://github.com/radio-garden/react-native-audio-browser/commit/06c784516317952c3ae4619f3ad2a0672bd50f37))
* **android:** tell the session when a stop leaves a terminal error ([d74eb38](https://github.com/radio-garden/react-native-audio-browser/commit/d74eb3898457be7e49484bf7b95d50c192d82f2a))
* **android:** thread the chase deadline through every fetch ([8ca7e48](https://github.com/radio-garden/react-native-audio-browser/commit/8ca7e48328934f89f90c604ab86c8f82dc39ca0f))
* **android:** time out a play no remote output reports playing ([63101b2](https://github.com/radio-garden/react-native-audio-browser/commit/63101b208d93b7067c9f9a5db31a6ec3b605c78d))
* **android:** time out only an item a remote output never starts, and end on removing the last ([b23d2b1](https://github.com/radio-garden/react-native-audio-browser/commit/b23d2b1fbc5970d88c4c2dccf3bc71b8a50a8717))
* **android:** unregister the system volume receiver on dispose ([c8f88f5](https://github.com/radio-garden/react-native-audio-browser/commit/c8f88f5a857449cdcffdfe6fd22a7fd611742c1c))
* **android:** use onPlaybackResumption(isForPlayback) to avoid network at boot ([f1968e3](https://github.com/radio-garden/react-native-audio-browser/commit/f1968e3d97cfe0eff83d579e87c496ec1bc99cc0))
* **android:** use per-call unique temp file for artwork cache writes (close concurrent-producer race) ([f514e5a](https://github.com/radio-garden/react-native-audio-browser/commit/f514e5a7857c52a3f29d3d3bbe99cef519ee77fa))
* **android:** warn when remote outputs are on without MediaTransferReceiver ([b34e65d](https://github.com/radio-garden/react-native-audio-browser/commit/b34e65d70a6476329046c57ae4bbc9992f90adcc))
* **android:** word every Android Auto tile through formatNavigationError ([eaf209e](https://github.com/radio-garden/react-native-audio-browser/commit/eaf209e273c78351db71ed0e73ece45c47b72dbf))
* **api:** setQueue should not start playback ([328bb54](https://github.com/radio-garden/react-native-audio-browser/commit/328bb5470a9de5cb4881baec3b01c6430e7f72c4))
* **apps:** drop the track title from browse row keys ([6d906a9](https://github.com/radio-garden/react-native-audio-browser/commit/6d906a9998f1aabc4f866baa05328d3076dab96e))
* **browse:** abort queue expansion when the tapped id is gone ([c91c2c6](https://github.com/radio-garden/react-native-audio-browser/commit/c91c2c641856f2470bdcdc20bbc9ab87e9f6f5e1))
* **browse:** exempt image-row tracks from the url/src child validation ([2b1515b](https://github.com/radio-garden/react-native-audio-browser/commit/2b1515ba09ce13394eebcc9651aac72e61dbb210))
* **browser/android:** apply resolved request layer to media, artwork, and search ([0896310](https://github.com/radio-garden/react-native-audio-browser/commit/08963103fb5702cdc1b701a296f10abef7a0d386))
* **browser/ios:** apply resolved request layer to media and artwork too ([0b05f8b](https://github.com/radio-garden/react-native-audio-browser/commit/0b05f8bd4448e1e3643d13fc81d75ecd097242b0))
* **browser/ios:** pass requestResolver/browseResolver to default config init ([7838dbd](https://github.com/radio-garden/react-native-audio-browser/commit/7838dbd8fed40b2abe93cef4d09fa7d1c0c9b3b2))
* **browser/web:** apply resolved request layer to artwork and tabs too ([2b19f04](https://github.com/radio-garden/react-native-audio-browser/commit/2b19f0497cadc4d597a029727dbdc208d7ee9306))
* **browser/web:** retry on resolver rejection; tidy docs and async test ([1aaef03](https://github.com/radio-garden/react-native-audio-browser/commit/1aaef032f51fab0baf3f9e365143ff8b252e6b18))
* **build:** declare the emitted declarations CommonJS ([2307144](https://github.com/radio-garden/react-native-audio-browser/commit/230714404944a52dee36722750bda127408f01f1))
* **carplay:** clamp now-playing buttons to the template cap; guard empty image rows ([b1d3388](https://github.com/radio-garden/react-native-audio-browser/commit/b1d33889fe9899dc0670afcc60fb36520c0d56e2)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** downsample list artwork to the car display scale ([855ee9d](https://github.com/radio-garden/react-native-audio-browser/commit/855ee9d653598855cd6cddadabec7e94169b0883)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** exception-safe template-stack mutations; pop now-playing to front ([4012b61](https://github.com/radio-garden/react-native-audio-browser/commit/4012b6143126084c10ab0dec36605489a2fc00ca))
* **carplay:** gate page renders message as enhanced section header above the button row ([f70b20f](https://github.com/radio-garden/react-native-audio-browser/commit/f70b20f8fb8c9297f6152b08a955c46823feb710))
* **carplay:** gate pages must be CPListTemplates, not CPInformationTemplates ([dfa5d4d](https://github.com/radio-garden/react-native-audio-browser/commit/dfa5d4d0e49e9592560859a98707dbcff5a8a954))
* **carplay:** guard the template-stack depth limit in safePush ([957b960](https://github.com/radio-garden/react-native-audio-browser/commit/957b96048f79f6afa632d045a8e4b996f1611222))
* **carplay:** remove default tab images ([5a5750d](https://github.com/radio-garden/react-native-audio-browser/commit/5a5750dd78337047420cae5fb4af46960565daa1))
* **carplay:** render placeholders and the favorite glyph at car sizes ([f970ebd](https://github.com/radio-garden/react-native-audio-browser/commit/f970ebd18e20a9c38a911296492ac9754de6ebf2)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** render sections in source order ([642048b](https://github.com/radio-garden/react-native-audio-browser/commit/642048bf088c3427c6a0dbba884f2e533a144941))
* **carplay:** render the loading hint at subtitle size ([436ad81](https://github.com/radio-garden/react-native-audio-browser/commit/436ad814db5eb596b62abf8c9736648167d71c5c))
* **carplay:** show the empty-content page when tabs empty out at runtime ([a029336](https://github.com/radio-garden/react-native-audio-browser/commit/a029336dc8f08fee25077ae522df5f61ec766426)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** text-only gate header button via transparent placeholder image ([21cba7d](https://github.com/radio-garden/react-native-audio-browser/commit/21cba7d5d39069ce30113f3618b138429214201c))
* **ci:** fetch all branch refs in release workflow for semantic-release ([9e15592](https://github.com/radio-garden/react-native-audio-browser/commit/9e1559288da54537a866b388117af695ac4bcc9c))
* **ci:** make the SwiftFormat version pin actually take effect ([577f138](https://github.com/radio-garden/react-native-audio-browser/commit/577f138958aad36afd74c5ea248e01c424ea6b95))
* clarify children is optional in unclassifiable-route warning ([0e3247d](https://github.com/radio-garden/react-native-audio-browser/commit/0e3247d6c25f6043062653b514f0edf5edadfced))
* classify artwork-only RouteConfig and sparse request configs correctly ([270dc54](https://github.com/radio-garden/react-native-audio-browser/commit/270dc54838af8353c27909cefd4474028f686cde))
* clear the previous track's now-playing state before the track change event ([9d2fb87](https://github.com/radio-garden/react-native-audio-browser/commit/9d2fb874a73b5f6cdef615f74c2cd0d549182500))
* complete regenerated bindings for setSleepTimer fadeDuration ([872c265](https://github.com/radio-garden/react-native-audio-browser/commit/872c2656342f692a6d7e2e25b52b3dd429437088))
* drop a page in flight across invalidateContentCache of its path ([831249b](https://github.com/radio-garden/react-native-audio-browser/commit/831249bb9c3f8db6d21bdba3d456b6fd6be4109a))
* drop stale JS callbacks when the runtime reloads ([d841d55](https://github.com/radio-garden/react-native-audio-browser/commit/d841d558d02b8f96a01d3e9fc505515668f9b06e)), closes [mrousavy/nitro#1481](https://github.com/mrousavy/nitro/issues/1481)
* **example:** Android Studio builds find node via NODE_BINARY ([9a21cc9](https://github.com/radio-garden/react-native-audio-browser/commit/9a21cc9d82200f26cf4634a8cf3160237a0ac68c))
* **example:** build the Android release variant on React Native 0.88 ([d59d829](https://github.com/radio-garden/react-native-audio-browser/commit/d59d8299533a0d0fd2c8f09ad8a8fef57d7ed6ed)), closes [#218](https://github.com/radio-garden/react-native-audio-browser/issues/218)
* **gate-android:** atomic gate-state snapshot, fail-closed on resolver error ([b0d59ad](https://github.com/radio-garden/react-native-audio-browser/commit/b0d59ada9b4bf5b197345cfeeb5a70520d30bbd1))
* **gate-android:** conform to button-less NativeGate spec ([223b095](https://github.com/radio-garden/react-native-audio-browser/commit/223b095b4cb974711d03c9a0bb43f281aeb0a4cc))
* **gate-ios:** fail-closed on resolver error, serialize tab-bar builds, doc fixes ([0a6ab0e](https://github.com/radio-garden/react-native-audio-browser/commit/0a6ab0eb3e8dfc46c606bea8a701e6ea430667f8))
* **gate-ios:** remove gate button, fail-closed init default, generation token covers clear ([26327f6](https://github.com/radio-garden/react-native-audio-browser/commit/26327f6687392eeb5a3cdbc18ceb22ccc485123c))
* **gate:** rip out gate button entirely; TS hardening; web fail-closed default + codegen ([447363e](https://github.com/radio-garden/react-native-audio-browser/commit/447363eadc8a35ddb20baae46527c61ef26f0e45))
* getNowPlaying and onNowPlayingChanged carry the formatter's lines ([ec69560](https://github.com/radio-garden/react-native-audio-browser/commit/ec695609c8ff1e78fac835472d02e807ddbe5c87)), closes [#178](https://github.com/radio-garden/react-native-audio-browser/issues/178)
* hooks read the current value, not the last event, and iOS re-setup emits its reset state ([fbda2e9](https://github.com/radio-garden/react-native-audio-browser/commit/fbda2e994d8b26305d7cb7b0f92ea5c9538df526))
* hooks read the getter once per mount, and emitters drop lastValue ([5fcaca7](https://github.com/radio-garden/react-native-audio-browser/commit/5fcaca7a0164790f60516548d49cc830a037cf32))
* **ios:** a 2xx status in the error log leaves retrying to the error chain ([ed94acc](https://github.com/radio-garden/react-native-audio-browser/commit/ed94accbccdb0e33f3b36b44a1c01199d2795c10))
* **ios:** a live stream that ends goes through the retry loop ([b26c500](https://github.com/radio-garden/react-native-audio-browser/commit/b26c500f17ab2aed62dcb5938fbe5b3a07129671))
* **ios:** a media-services reset during a pending retry reloads once ([c2b40d2](https://github.com/radio-garden/react-native-audio-browser/commit/c2b40d2fed5db49df58bd7ac71dab5da1107687a))
* **ios:** a paused live stream holds no connection ([175443e](https://github.com/radio-garden/react-native-audio-browser/commit/175443efe2f55c446b53969b1e4c86920420b9a5))
* **ios:** a played-to-end that arrives during a load starts no retry ([88362f1](https://github.com/radio-garden/react-native-audio-browser/commit/88362f110a45fe2b5f954afd46844b7eac49e68a))
* **ios:** a resume while the state held buffering starts a stall watch ([de6f58f](https://github.com/radio-garden/react-native-audio-browser/commit/de6f58f5de2f04a461b290cbcf1c6a0af0df5a4e))
* **ios:** a retry after the AVPlayer itself failed reloads on a new one ([9a35adb](https://github.com/radio-garden/react-native-audio-browser/commit/9a35adbaf096b0455ce1d2fab1b6bbaa959efdf1))
* **ios:** a stall that outlasts a timeout goes through the retry loop ([63f6484](https://github.com/radio-garden/react-native-audio-browser/commit/63f6484b501582e629fea499040d90d799231a67))
* **ios:** a terminal error leaves nothing that can play ([bd077d6](https://github.com/radio-garden/react-native-audio-browser/commit/bd077d6119dcb19c4a91e738bd3674de99e42a5d))
* **ios:** activate and release the audio session off the main thread ([63f58ce](https://github.com/radio-garden/react-native-audio-browser/commit/63f58cee5b44ec68d3c4b8d62ee9faeeee4eade9)), closes [#163](https://github.com/radio-garden/react-native-audio-browser/issues/163)
* **ios:** activate the audio session on play, not at setup ([3d37cce](https://github.com/radio-garden/react-native-audio-browser/commit/3d37cce1698c90e5ec6597ab43bf8c4dc167c662))
* **ios:** align media/artwork resolution with the web stub and Android ([c31fbd1](https://github.com/radio-garden/react-native-audio-browser/commit/c31fbd1edb8d35bff0656223ebcf90494602d195))
* **ios:** an on-demand item that reports played-to-end has ended ([ad4804a](https://github.com/radio-garden/react-native-audio-browser/commit/ad4804a50a1b50b02c3aba84f3d37a4e4987c521))
* **ios:** an on-demand track that ends short goes through the retry loop ([e3f8c11](https://github.com/radio-garden/react-native-audio-browser/commit/e3f8c11cf5bbd33d846b2692c1a12dbd4e161705))
* **ios:** answer Siri's play-media intent within its time budget ([7b85d8d](https://github.com/radio-garden/react-native-audio-browser/commit/7b85d8de935d4a6b56978513a3b9beff98a368e1))
* **ios:** apply every audio session category the options name ([8b3a4bf](https://github.com/radio-garden/react-native-audio-browser/commit/8b3a4bf945160feb3aa70a2c9885660795427090))
* **ios:** ask for CarPlay's album path again after a nil answer ([cfd47a3](https://github.com/radio-garden/react-native-audio-browser/commit/cfd47a37b280a7a34cba92cf7faea95410714fe3))
* **ios:** ask for CarPlay's album path once per track ([9a028dc](https://github.com/radio-garden/react-native-audio-browser/commit/9a028dc70db017e5fa05fbed4cc92e6b7f5da48e))
* **ios:** break the LRU cache's node cycle ([25dc942](https://github.com/radio-garden/react-native-audio-browser/commit/25dc942cf06c10d7fb3d6b2f38dcb4cf51980359))
* **ios:** Browse Gate no longer blocks playback resume ([70f210e](https://github.com/radio-garden/react-native-audio-browser/commit/70f210eca4894d6491cf78b88edbe4009137dac9))
* **ios:** cancel CarPlay's album-path resolve on the next track change ([53cb5f6](https://github.com/radio-garden/react-native-audio-browser/commit/53cb5f64e090143acccb2d01d9ed7467e82f22b8))
* **ios:** cap a paused seekable live item's forward buffer ([f7f2b64](https://github.com/radio-garden/react-native-audio-browser/commit/f7f2b64aab0badb068e1b71e9c6a73b35002bcda))
* **ios:** CarPlay list-item factory compile errors ([f1df5cf](https://github.com/radio-garden/react-native-audio-browser/commit/f1df5cf978a200cc14d136f9e3240ee9619ae5dd))
* **ios:** claim the system now-playing surface when the first load fails ([7f653fa](https://github.com/radio-garden/react-native-audio-browser/commit/7f653fabc50d91d00d663edfafe37c43f56fae3a))
* **ios:** classify playback failures in one table ([aecd1ba](https://github.com/radio-garden/react-native-audio-browser/commit/aecd1ba8b9654b90122833a11ec940cf89ba7567))
* **ios:** clear cached pages and the last search on a new configuration ([fdc023a](https://github.com/radio-garden/react-native-audio-browser/commit/fdc023a7f5eda7802f8a4aa763c1da6e6c1e75cb))
* **ios:** clear CarPlay navigation guard when pushTemplate fails ([6dee688](https://github.com/radio-garden/react-native-audio-browser/commit/6dee688ee2f67da377e4a96ab61ae0640a18af14))
* **ios:** clear pendingRetryTask when the retry completes ([3d9c3c4](https://github.com/radio-garden/react-native-audio-browser/commit/3d9c3c4d6ed077ca44f4d20b98bba4164763df88))
* **ios:** clear the stream's title on stop ([35cce5f](https://github.com/radio-garden/react-native-audio-browser/commit/35cce5f8a955f06fb7330006cb4b475d5fb4b82f))
* **ios:** connect a live track queued, then played, without a paused between ([5378209](https://github.com/radio-garden/react-native-audio-browser/commit/537820965089494acc64bba47dc36711cca0bfb6))
* **ios:** connectivity returning to a stalled stream retries through the loop ([b2cebfe](https://github.com/radio-garden/react-native-audio-browser/commit/b2cebfe53e8e3b7c1d73e1700a06d97d0c047794))
* **ios:** correct next/previous availability under shuffle ([8feec5d](https://github.com/radio-garden/react-native-audio-browser/commit/8feec5d9d7c0747a42015c7646c6a375524ac401))
* **ios:** do not automaticaly play completed content ([897d932](https://github.com/radio-garden/react-native-audio-browser/commit/897d932d3b03318e879e5b9eb69cb160a8c21b33))
* **ios:** don't stamp now-playing 'playing' from a terminal state ([45d04c5](https://github.com/radio-garden/react-native-audio-browser/commit/45d04c546310b85278b1200ea4eaaab0629bab63))
* **ios:** drop a browse that outlives invalidateAll ([6b7bd36](https://github.com/radio-garden/react-native-audio-browser/commit/6b7bd3621f3c3dc089db786df6bd2e76138f6830))
* **ios:** drop a formatter result that lands after now-playing is cleared ([15dc4e4](https://github.com/radio-garden/react-native-audio-browser/commit/15dc4e48c2cf9a48b81c7d63100f0cc251c25033))
* **ios:** drop an artwork fetch when now-playing is cleared ([c356a33](https://github.com/radio-garden/react-native-audio-browser/commit/c356a332ad42b8a726474869b8f0c7fd931c8192))
* **ios:** drop play intent when playback ends naturally ([119ee11](https://github.com/radio-garden/react-native-audio-browser/commit/119ee11c0c2c28dc364ff0c8900303523472f9da)), closes [#83](https://github.com/radio-garden/react-native-audio-browser/issues/83)
* **ios:** drop stale item deliveries; re-resolve on play-from-error and live reconnect ([d2a86b9](https://github.com/radio-garden/react-native-audio-browser/commit/d2a86b9a0fd67d33c812b49505ea2c03fc2aa297)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **ios:** drop the rating argument missed by the rating removal ([88ff232](https://github.com/radio-garden/react-native-audio-browser/commit/88ff2322f9c46545e52bd0fad01b54caa5b8cdb9))
* **ios:** emit onOnlineChanged before the player is set up ([641c9a2](https://github.com/radio-garden/react-native-audio-browser/commit/641c9a26e8f7021336f3f6c4aa2f99163028b1c0))
* **ios:** end a cancelled CarPlay page load without an error ([9f4cd5f](https://github.com/radio-garden/react-native-audio-browser/commit/9f4cd5f85e7ddd833f688b28b1389a8f654a6fed))
* **ios:** end the JS callbacks that have a fallback at a timeout ([e26b454](https://github.com/radio-garden/react-native-audio-browser/commit/e26b4543240ae71c5f488a83d5f8ff9f826c07f0))
* **ios:** end the other JS-callback awaits when their caller is cancelled ([4fdc17d](https://github.com/radio-garden/react-native-audio-browser/commit/4fdc17dd0709a5df31da495cc263e4b74e2e0028))
* **ios:** escape query delimiters when building contextual URLs ([70b35f6](https://github.com/radio-garden/react-native-audio-browser/commit/70b35f626383c55fa437a494586f36578ac14ac2))
* **ios:** exclude .stopped from PlayingStateManager's playing computation ([75267a7](https://github.com/radio-garden/react-native-audio-browser/commit/75267a76a209e58fd4ca4f7a838fc3cb3005ea59))
* **ios:** fail a reload of a track without a source ([77773f6](https://github.com/radio-garden/react-native-audio-browser/commit/77773f660cd25b8b4e9f453d5a8193ad437fbb78))
* **ios:** fetch now-playing artwork again once the connection is back ([557d4a6](https://github.com/radio-garden/react-native-audio-browser/commit/557d4a6add1fcc63b4c60fb4faa4b2dae4214ab1))
* **ios:** fire the active track change for a track without a src ([2a0ddc9](https://github.com/radio-garden/react-native-audio-browser/commit/2a0ddc917785098a6a6ea5db148078b2f6ab77ef))
* **ios:** five verified player and browser defects ([e8e2716](https://github.com/radio-garden/react-native-audio-browser/commit/e8e2716c6a70b00db0b995007e3daec90e8bf057))
* **ios:** harden handlePlayMediaIntent for cold Siri launches ([514a00d](https://github.com/radio-garden/react-native-audio-browser/commit/514a00d9600a5315c5d58a159d064e3cb6e2cc0c))
* **ios:** hold a seek made in .error for the restart ([bbe4af9](https://github.com/radio-garden/react-native-audio-browser/commit/bbe4af98cd7866220f09acd9f9f0ba05a13d0b2a))
* **ios:** honor ios.category/mode/options/policy at setup ([62ea149](https://github.com/radio-garden/react-native-audio-browser/commit/62ea149e2ca9c1041a27852a76ea88d17a8256a1))
* **ios:** ignore a NaN or infinite time passed to seek, skip and setQueue ([675fcea](https://github.com/radio-garden/react-native-audio-browser/commit/675fcea3840732b69280767a589360471cd733a6))
* **ios:** isolate HybridAudioBrowser's shared state to the main actor ([aff8fe1](https://github.com/radio-garden/react-native-audio-browser/commit/aff8fe1677c8843cc56d53a674f881798ef9aec1))
* **ios:** isolate the last two racing fields on HybridAudioBrowser ([7955832](https://github.com/radio-garden/react-native-audio-browser/commit/79558323d06e6bfc45e8e561c263627a842c1949))
* **ios:** keep a held start position through a restart from an error or a media-services reset ([9973e16](https://github.com/radio-garden/react-native-audio-browser/commit/9973e16adddc3d508939e6e2f14cf893ed24901a))
* **ios:** keep a pause during a retry paused, and release the session ([9a3d50b](https://github.com/radio-garden/react-native-audio-browser/commit/9a3d50bd7d7f1773a8559691752d433142257ead)), closes [#60](https://github.com/radio-garden/react-native-audio-browser/issues/60)
* **ios:** keep a seek made during a load when the load reloads ([4fd18ab](https://github.com/radio-garden/react-native-audio-browser/commit/4fd18abcb3093ea6213a799fdb998307b6e8c2df))
* **ios:** keep an ended or superseded CarPlay run from acting ([d39e5a3](https://github.com/radio-garden/react-native-audio-browser/commit/d39e5a38980c2b83ca03542e25e672dc300ea6cf))
* **ios:** keep CarPlay browsing stack and survive JS reloads ([36916ea](https://github.com/radio-garden/react-native-audio-browser/commit/36916ea084a861463cab9ce4e68c170d6a259ab0))
* **ios:** keep CarPlay on the live player and its own loads ([53aa0dd](https://github.com/radio-garden/react-native-audio-browser/commit/53aa0dd8bd6dd80c6743f49f71f048a82380686d))
* **ios:** keep queryTabs and reload behaviour through the browser split ([20f73fd](https://github.com/radio-garden/react-native-audio-browser/commit/20f73fde91680fabe5d838f2c7d94bd5b07dd8ca))
* **ios:** keep remote commands enabled when their options change ([d749f7f](https://github.com/radio-garden/react-native-audio-browser/commit/d749f7fda718d4efe7d2b48619a3fd1cc5f7ab2b))
* **ios:** keep the resume snapshot current and JS's callback order ([554e780](https://github.com/radio-garden/react-native-audio-browser/commit/554e780e486d4404bf34447e50d40d5e1859c951))
* **ios:** leave a load that fails while paused to the next play ([988046a](https://github.com/radio-garden/react-native-audio-browser/commit/988046a0bad9a0e391387a3e91fd674ebfd15b3f))
* **ios:** leave a reconnect to the pending retry during an online backoff ([8a6e3a7](https://github.com/radio-garden/react-native-audio-browser/commit/8a6e3a7203e43f07325f7c81b46dc886a5b0f143))
* **ios:** leave the audio session alone until setupPlayer configures it ([4510731](https://github.com/radio-garden/react-native-audio-browser/commit/4510731373f60ca67f93488c0314a3ee614c9956))
* **ios:** leave the shared command center to the host app ([fac5c97](https://github.com/radio-garden/react-native-audio-browser/commit/fac5c97e0317c483c043b815aef02b1b751fed3d))
* **ios:** let a newer configuration or navigation supersede a pending start path ([c817304](https://github.com/radio-garden/react-native-audio-browser/commit/c817304a8be43fbfddec60c644d6f3d6383e5dbe))
* **ios:** log whether retry is disabled or the error is not retryable ([bcfea1e](https://github.com/radio-garden/react-native-audio-browser/commit/bcfea1e491a23443584cc97ecc6f46c7f008fade))
* **ios:** look the player up again after Siri playback awaits ([70cdeb8](https://github.com/radio-garden/react-native-audio-browser/commit/70cdeb8e7790905e62e21be54e7e43e10b16a604))
* **ios:** make CarPlay favorite toggle authoritative and sync the heart ([f34a7e4](https://github.com/radio-garden/react-native-audio-browser/commit/f34a7e4c84834e5d25796dad54c2c5262ff691d8))
* **ios:** make RemoteCommand internal to keep NSNumber out of the C++ header ([9d35415](https://github.com/radio-garden/react-native-audio-browser/commit/9d3541521d20c3d4825c8d38e1fee29d6a25e752))
* **ios:** nine verified player, browser and CarPlay defects ([c0e08d7](https://github.com/radio-garden/react-native-audio-browser/commit/c0e08d73a881bd7f1f88cfebfa941494d5b55fac))
* **ios:** pass Track.id at every ResolvedTrack construction site ([6f9a797](https://github.com/radio-garden/react-native-audio-browser/commit/6f9a797ae37c3830f5b52ad9bc3a37e707dd1f45)), closes [#47](https://github.com/radio-garden/react-native-audio-browser/issues/47)
* **ios:** pause a live track with a DVR window in place ([f70fb9c](https://github.com/radio-garden/react-native-audio-browser/commit/f70fb9cd6e1a2d2eb79e2c3472180e11b7f21cf8))
* **ios:** pause on unplug without a JS output subscriber ([1db7133](https://github.com/radio-garden/react-native-audio-browser/commit/1db71335dd6ba7447eb595eb91f1285fd42ad17a))
* **ios:** pause playback when the output device disappears ([ce6384b](https://github.com/radio-garden/react-native-audio-browser/commit/ce6384b315e542ba0676c4ce0e5e21bd5e77d1b5))
* **ios:** pause the engine when a pause arrives during a load ([7da4579](https://github.com/radio-garden/react-native-audio-browser/commit/7da4579d7e0762f3bdbce53d0deaac09161fd243))
* **ios:** publish queue changes once the queue has settled ([62db1f0](https://github.com/radio-garden/react-native-audio-browser/commit/62db1f03e9bed4f0123b6047bc29770841fd8320))
* **ios:** re-resolve media URL on connectivity-restored reconnect (refresh expired token; align with error-retry path + Android) ([518b897](https://github.com/radio-garden/react-native-audio-browser/commit/518b8976a82930faa2e186d97e7f81f4b08d8f2e))
* **ios:** rebuild get-only RequestConfig via copying() instead of mutating ([0539f6e](https://github.com/radio-garden/react-native-audio-browser/commit/0539f6ee649a07a63978dac244cb90788c8f4b24))
* **ios:** reconnect at once when a stream stalls on a connection the drop killed ([86dd40b](https://github.com/radio-garden/react-native-audio-browser/commit/86dd40b3750aaa9d476546eef9587b224811f1e0))
* **ios:** refetch artwork once its response's max-age has passed ([fbffbf9](https://github.com/radio-garden/react-native-audio-browser/commit/fbffbf9c8e2e570b545f323132c5e3fc9119243f)), closes [#196](https://github.com/radio-garden/react-native-audio-browser/issues/196) [#195](https://github.com/radio-garden/react-native-audio-browser/issues/195)
* **ios:** refill the retry budget after sustained playback ([a9252a8](https://github.com/radio-garden/react-native-audio-browser/commit/a9252a8b93bfca60b9176cd3a78aea24fd066119))
* **ios:** reflect audio-session interruptions in playback state ([3831434](https://github.com/radio-garden/react-native-audio-browser/commit/38314342efbf800db218bcee037c8d0dd5a63bcc))
* **ios:** refuse a track with neither src nor path, as Android does ([8bf1030](https://github.com/radio-garden/react-native-audio-browser/commit/8bf1030da01fb9a82ddeaff0300ba70bb8da62e7)), closes [#190](https://github.com/radio-garden/react-native-audio-browser/issues/190)
* **ios:** refuse Siri playback once its bridge is replaced ([a1d5f43](https://github.com/radio-garden/react-native-audio-browser/commit/a1d5f433d826061441d894e8b71389e87dffb6fc))
* **ios:** refuse Swift compilers older than 6.3 ([53464a6](https://github.com/radio-garden/react-native-audio-browser/commit/53464a60caf2890ff9673d28e820a152a892b2a8)), closes [swiftlang/swift#86829](https://github.com/swiftlang/swift/issues/86829) [#86852](https://github.com/radio-garden/react-native-audio-browser/issues/86852) [#error](https://github.com/radio-garden/react-native-audio-browser/issues/error) [#error](https://github.com/radio-garden/react-native-audio-browser/issues/error)
* **ios:** render a stop with the play intent down ([e5a3f25](https://github.com/radio-garden/react-native-audio-browser/commit/e5a3f25123e2c2a2a70d448a368980849f84d1b1))
* **ios:** render CarPlay browse sections in source order ([fb6e9d5](https://github.com/radio-garden/react-native-audio-browser/commit/fb6e9d564cb5e660a7baac6f7cae545f5c83f54c))
* **ios:** replace a connect that opens and sends nothing ([7e5dd30](https://github.com/radio-garden/react-native-audio-browser/commit/7e5dd309736a28c473ce12381e76cb13e45998b5))
* **ios:** replace the top CarPlay page when a push would exceed the depth limit ([1701606](https://github.com/radio-garden/react-native-audio-browser/commit/1701606ee6d35df5e76faec501ad30b6c9008899)), closes [#90](https://github.com/radio-garden/react-native-audio-browser/issues/90)
* **ios:** report a failed Siri favorite as a failure ([3de8e61](https://github.com/radio-garden/react-native-audio-browser/commit/3de8e61a74374ea57aa84080dc489878a346083a))
* **ios:** report paused for a pause during a retry ([7c82c7c](https://github.com/radio-garden/react-native-audio-browser/commit/7c82c7cdffdad4196698ebeb710f4b5febf23e47))
* **ios:** report the wrapped cause a failure is classified by ([115c3ac](https://github.com/radio-garden/react-native-audio-browser/commit/115c3acd12981eabec1ebfb2d4fc1fa74390e291))
* **ios:** resolve a request's layers once ([c58f8d2](https://github.com/radio-garden/react-native-audio-browser/commit/c58f8d282ed83d508eee37e92ade5cc92169ed0e))
* **ios:** resolve the new config's layers on a retry ([d1536c1](https://github.com/radio-garden/react-native-audio-browser/commit/d1536c1682e51f17f284a962cae13e63f0722ff8))
* **ios:** resolve the request layers before using them ([390b19e](https://github.com/radio-garden/react-native-audio-browser/commit/390b19e58350ee89abc089a285866385e2a7d1c8))
* **ios:** restore now-playing when a CarPlay tap is cut off ([10b9fbd](https://github.com/radio-garden/react-native-audio-browser/commit/10b9fbd23bdd2137d5807feae75016ad26460172))
* **ios:** restore the SPM test-stub build after the artwork variants change ([1d2edad](https://github.com/radio-garden/react-native-audio-browser/commit/1d2edaded7c1fd884eb7eed33e4443e0d284fcf5))
* **ios:** resume a Load from its own position ([d309501](https://github.com/radio-garden/react-native-audio-browser/commit/d309501baef8b2a45b7bdbc3521e6b7816bf5891))
* **ios:** resume an on-demand track after a media-services reset ([e900452](https://github.com/radio-garden/react-native-audio-browser/commit/e90045201158ff3c62d83838485c7c63bcdefc95))
* **ios:** resume from no position when the item's time isn't finite ([3ec03aa](https://github.com/radio-garden/react-native-audio-browser/commit/3ec03aad933743d4bf4d8c79ed0309d8b032d8a5))
* **ios:** retry the failures Android retries ([880037f](https://github.com/radio-garden/react-native-audio-browser/commit/880037fcb4e582cb1ec6abfc800f06310fcb5230)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **ios:** retry-refill kill switch, move()/addAt() pointer corruption, stuck reload, stop-vs-resume ([cbaa9b6](https://github.com/radio-garden/react-native-audio-browser/commit/cbaa9b6535ac3c37bbbf8a228712771ed20648e2))
* **ios:** retry, interruption, and sleep-timer edge cases ([d47ac92](https://github.com/radio-garden/react-native-audio-browser/commit/d47ac926d6e88b7fe938b9e8d9d78cc33d9f1482))
* **ios:** retry() during a pending retry reloads once ([fbd0748](https://github.com/radio-garden/react-native-audio-browser/commit/fbd0748804eb9460621a524502d57a4aba517bc0))
* **ios:** run the request and browse resolvers in sequence ([3c8fb9a](https://github.com/radio-garden/react-native-audio-browser/commit/3c8fb9a8801e19c80c87691da89c9f7c922717fa))
* **ios:** save a queue's start position with its track change ([3e5cdc5](https://github.com/radio-garden/react-native-audio-browser/commit/3e5cdc5cfb3697193788148648c512c3ecc04050))
* **ios:** save the end of a track and publish an error's clear with its state ([f58e471](https://github.com/radio-garden/react-native-audio-browser/commit/f58e4717128babe9dbb65866d81b3423835625c3))
* **ios:** search seeds its config's static path like web and Android ([d52f815](https://github.com/radio-garden/react-native-audio-browser/commit/d52f8155bfadd934b81d997789f9d3d85f324140))
* **ios:** send an artwork config's contentType as Content-Type ([113abf6](https://github.com/radio-garden/react-native-audio-browser/commit/113abf63ea128a0ed9b10e983141906f4ae817e8))
* **ios:** send artworkSource headers with CarPlay's fallback fetch ([9ca543d](https://github.com/radio-garden/react-native-audio-browser/commit/9ca543d147a828502d791931aec0397dae388578))
* **ios:** setQueue swaps the queue atomically and threads startPositionMs ([d879fc4](https://github.com/radio-garden/react-native-audio-browser/commit/d879fc48056645ffaa7f88e9f775af154eea419a))
* **ios:** show correct play/pause state on CarPlay/lock screen ([96d620c](https://github.com/radio-garden/react-native-audio-browser/commit/96d620c00de6eb3e7cdaf3aa204485556393f849))
* **ios:** shuffle-order maintenance, skip-availability freshness, unplug-vs-resume, ended persist, retry cancel window ([e7c86c2](https://github.com/radio-garden/react-native-audio-browser/commit/e7c86c2809047f86c7822aea0fa76c8ca7eeb0a9))
* **ios:** six verified player, browser and CarPlay defects ([c0b173f](https://github.com/radio-garden/react-native-audio-browser/commit/c0b173f899165d67b5a6011c706404ff3f210d55))
* **ios:** skip the gate report on a cancelled Siri decision ([612fac5](https://github.com/radio-garden/react-native-audio-browser/commit/612fac5a89e27241b48387fd00a6c0d6ed20cdf8))
* **ios:** skip the tabs event of the tabs CarPlay was built from ([a345d7a](https://github.com/radio-garden/react-native-audio-browser/commit/a345d7ac5a51de5d9de134399d10d5fa450da0b5))
* **ios:** stale seek-completion generation guard; repeat modes don't end the queue ([51b28bf](https://github.com/radio-garden/react-native-audio-browser/commit/51b28bfafc26123f2df6576b5b874b5e0eeff1da)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **ios:** start a retry's reconnect on a short forward buffer ([cb5fe6e](https://github.com/radio-garden/react-native-audio-browser/commit/cb5fe6e506c299138b501b8dd08162863670b748)), closes [#286](https://github.com/radio-garden/react-native-audio-browser/issues/286)
* **ios:** start over when reload() follows the end or a stop ([2900b72](https://github.com/radio-garden/react-native-audio-browser/commit/2900b721be8613becdda0629e57fb5f84ac5445d))
* **ios:** start shuffled playback from the track being played ([8d0c5aa](https://github.com/radio-garden/react-native-audio-browser/commit/8d0c5aa422e7a311b371920d6549fa72123a8660))
* **ios:** stop nitro promise callbacks inheriting MainActor isolation ([d791026](https://github.com/radio-garden/react-native-audio-browser/commit/d79102608b42f2456b2f323481144ca7638c33ba))
* **ios:** stop redundant now-playing updates that flash CarPlay buttons ([69357d2](https://github.com/radio-garden/react-native-audio-browser/commit/69357d28fd9b6ecfe9f39807437df484de64d119))
* **ios:** stop showing in-app navigation errors on the car screen ([c352ccd](https://github.com/radio-garden/react-native-audio-browser/commit/c352ccd8cc8e4a68ddf020c3446d1771cd1f3beb))
* **ios:** store the toggled favorited on the queued track ([c63f34d](https://github.com/radio-garden/react-native-audio-browser/commit/c63f34d60a8451cb988f38698c6d48d6b7c62924))
* **ios:** suppress avPlayerPaused from .ended ([59dde3b](https://github.com/radio-garden/react-native-audio-browser/commit/59dde3bee4498369807ddc48e285f0f16963832d))
* **ios:** suppress bufferingSufficient from .stopped and .error ([cbc58e3](https://github.com/radio-garden/react-native-audio-browser/commit/cbc58e38bb32a2c4e8b8c40a8b018659bd5df36b)), closes [#83](https://github.com/radio-garden/react-native-audio-browser/issues/83)
* **ios:** the remaining audit findings ([468d7d9](https://github.com/radio-garden/react-native-audio-browser/commit/468d7d997355610f5f7f1dbac8e9c653a2e80d50))
* **ios:** the stall watch fails only a stall that receives no data ([31e3aaa](https://github.com/radio-garden/react-native-audio-browser/commit/31e3aaa0bb471dc066490a79d2d51a03412b1dae))
* **ios:** thread nowPlayingArtwork through BrowserConfig + memberwise init ([a126437](https://github.com/radio-garden/react-native-audio-browser/commit/a12643752fffb72170a8ba59a4721a9aa3eb1b1d))
* **ios:** title a path-less tile shelf in the section header ([20f7b9d](https://github.com/radio-garden/react-native-audio-browser/commit/20f7b9d6eb4dce51f671ee1837ce3d111c837b00)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* **ios:** unregister the player's observers on destroy ([db70992](https://github.com/radio-garden/react-native-audio-browser/commit/db709927c28b4db9c70116ebd7d885ba6d770001))
* **ios:** wait for connectivity on a monitor that reports the current path ([27b8174](https://github.com/radio-garden/react-native-audio-browser/commit/27b81741a1c915a1a69e3adc800ba8edff6c4eac))
* **ios:** with retry off, a live end goes to the error without buffering ([728e7f5](https://github.com/radio-garden/react-native-audio-browser/commit/728e7f5762b5c13b488e54bbd6f51ac0e8e097ed))
* keep configureBrowser JSDoc attached to the function ([736cbea](https://github.com/radio-garden/react-native-audio-browser/commit/736cbea96942c528fcc436756b8d8f6f7d08afd6))
* normalize the offline playback-error code across platforms ([3b1dbe9](https://github.com/radio-garden/react-native-audio-browser/commit/3b1dbe9d6958751f787e04bdb5fc795bff8bb27a))
* nowPlayingArtwork runs for id-less tracks — unfilled {id} left literal ([0e202c4](https://github.com/radio-garden/react-native-audio-browser/commit/0e202c4534e451896cd519a88ef7ab6762c22aa0))
* pass nowPlayingArtwork through toNativeConfig (was dropped JS→native) ([7b38918](https://github.com/radio-garden/react-native-audio-browser/commit/7b38918b1c82446d2f653e911e564a7b0c26ab6e))
* pin queue expansion to the tapped copy of a duplicate identity ([8afeb79](https://github.com/radio-garden/react-native-audio-browser/commit/8afeb79379c67a97856fdd32c1992b48056643f0)), closes [#94](https://github.com/radio-garden/react-native-audio-browser/issues/94)
* play on a toggle after a terminal error ([948a41e](https://github.com/radio-garden/react-native-audio-browser/commit/948a41ef29e1f141dd50ab69149af24c9e32c109))
* **player:** emit READY only while paused so a buffer-while-paused settles ([8c02e2d](https://github.com/radio-garden/react-native-audio-browser/commit/8c02e2dde634e2b9bc044fc2c2eb48858da50d0f))
* **sleep-timer:** land the fade's silence on the deadline, and make it audible throughout ([0a3b9c1](https://github.com/radio-garden/react-native-audio-browser/commit/0a3b9c1e47c8e4caf635d5a01eaa9a08478487c2))
* **ts:** re-sync the sleep timer hooks before subscribing ([e9b5604](https://github.com/radio-garden/react-native-audio-browser/commit/e9b56047b1de478165baf861067df7fe226a9ece))
* **web:** accept page-object search response shape ([523fef5](https://github.com/radio-garden/react-native-audio-browser/commit/523fef574f044633258504bbc023689ad17b8736))
* **web:** actionable error when a browse endpoint returns a non-page body ([fd80216](https://github.com/radio-garden/react-native-audio-browser/commit/fd802169b9a593911d62323688e9b07dff4a0f81))
* **web:** apply a media config's headers to media requests ([5aef269](https://github.com/radio-garden/react-native-audio-browser/commit/5aef2699fc53bf360efd381d2fa652c34e205523))
* **web:** converge intent semantics and natural-end event order with native ([bcb9f01](https://github.com/radio-garden/react-native-audio-browser/commit/bcb9f012902d24bb560808cd517b3a7580b26475))
* **web:** copy the queue on read; halt before fade-restore in setPlayWhenReady ([da9e516](https://github.com/radio-garden/react-native-audio-browser/commit/da9e5164612a285e1072699cac548013b25303cd))
* **web:** drive playback state through a ported state machine ([82df7b0](https://github.com/radio-garden/react-native-audio-browser/commit/82df7b0c31bcb31a82684dd4cbb2e7fa5c138fd1)), closes [#80](https://github.com/radio-garden/react-native-audio-browser/issues/80) [#80](https://github.com/radio-garden/react-native-audio-browser/issues/80)
* **web:** drop play intent at queue end; emit all playWhenReady writes ([8aa5729](https://github.com/radio-garden/react-native-audio-browser/commit/8aa5729b74c6a3c47008ec5986c996421f0d67b7))
* **web:** emit queue-changed on mutations; regenerate shuffle order on no-current remove ([ee5b23e](https://github.com/radio-garden/react-native-audio-browser/commit/ee5b23ed0a4e187b27f5591f77b0fa233b2eb67f))
* **web:** exclude 'stopped' from derivePlayingState's playing flag ([22933f4](https://github.com/radio-garden/react-native-audio-browser/commit/22933f4553bda6ae6c7d48be2c81e21ff76af3a5))
* **web:** forget the resume position on a fresh load ([53da820](https://github.com/radio-garden/react-native-audio-browser/commit/53da820fdc562141924c91d5ba489dfcf24bce4d))
* **web:** keep the play intent when play() is refused mid-load ([31cf9e1](https://github.com/radio-garden/react-native-audio-browser/commit/31cf9e1fadad77d86863d9eaee680bfe8aa28caa))
* **web:** play on a toggle after a terminal error ([be0938f](https://github.com/radio-garden/react-native-audio-browser/commit/be0938f40833db90c4ba6b7b0b214ee2e4252438))
* **web:** queue insert index, playing-state emission, stale load rejections, skip-while-stopped ([b1374d0](https://github.com/radio-garden/react-native-audio-browser/commit/b1374d026ed14f9f0ae1101c0e9e5c0c486480db))
* **web:** reset the shuffle order on clear(); bound move()'s destination index ([f52e9b6](https://github.com/radio-garden/react-native-audio-browser/commit/f52e9b6e86e404ccd9fe2013bf1d160cb4916daa))
* **web:** reset() emits the emptied queue ([89101ca](https://github.com/radio-garden/react-native-audio-browser/commit/89101caaad31b78267f0236536b49f5e9a9b09d2))
* **web:** resolve artworkSource without an artwork config, as Android does ([af365b8](https://github.com/radio-garden/react-native-audio-browser/commit/af365b8afe6bc1b32cb0dd5e2f6b97eec4517334))
* **web:** resolve media requests and report playback like native ([28bb18b](https://github.com/radio-garden/react-native-audio-browser/commit/28bb18b9034bb7f0120a55b63f1d2d69e615c525))
* **web:** resolve search-result artwork with the resolved request layer ([f51073c](https://github.com/radio-garden/react-native-audio-browser/commit/f51073cc918b9ef94b6700d0cb0d521bd4746950))
* **web:** setPlayWhenReady drives the engine; stop() kills in-flight loads; setQueue position units ([9bdc98f](https://github.com/radio-garden/react-native-audio-browser/commit/9bdc98f46899c329c2066ed34c2efffa8560043a))
* **web:** shuffle-order maintenance, reload re-resolution leak, queue edge cases, now-playing album ([7a055b6](https://github.com/radio-garden/react-native-audio-browser/commit/7a055b6d4ed586c33748c196892ebcacce563e15)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **web:** start playback when a track is selected (parity with iOS/Android) ([5f3c8d8](https://github.com/radio-garden/react-native-audio-browser/commit/5f3c8d8cd18891cc129cff4f3b0afbac6cbc2da5))
* **web:** suppress bufferingSufficient from terminal states ([94dd570](https://github.com/radio-garden/react-native-audio-browser/commit/94dd570aba2487562be0d72afad435c9cecafeae))

### Performance Improvements

* **ios:** resolve a page's artwork concurrently ([e8ec57c](https://github.com/radio-garden/react-native-audio-browser/commit/e8ec57c4f1361b66f19645b4c13849660ad70ae1))
* **ts:** pause usePolledProgress while backgrounded ([1da4c25](https://github.com/radio-garden/react-native-audio-browser/commit/1da4c2588f8678073f193080ea75e5b09fd530be))
* **web:** import shaka's core build, not the UI build ([0f58162](https://github.com/radio-garden/react-native-audio-browser/commit/0f581624566b2a3b9166b370695ba7c7482c1cdb))

### Code Refactors

* add SilenceBudget and ReconnectPacer, tested from one case file ([f2e4b10](https://github.com/radio-garden/react-native-audio-browser/commit/f2e4b101dc5704a51924ec7d44691df528e18e7e))
* **android:** add a cancellable await for JS callbacks ([95a8215](https://github.com/radio-garden/react-native-audio-browser/commit/95a8215296ecda8909b336cede8141ad797ed977))
* **android:** bound retry by silence and pace reconnects in the library's own loop ([87b0aa2](https://github.com/radio-garden/react-native-audio-browser/commit/87b0aa238d6a999061332207b261d2ae73efc93a))
* **android:** BrowserManager owns artwork URL resolution ([9fc3647](https://github.com/radio-garden/react-native-audio-browser/commit/9fc36479555f433ce7daab803b5a1923df02a93a))
* **android:** capture the service across the updateOptions hop ([32791a2](https://github.com/radio-garden/react-native-audio-browser/commit/32791a26671be898dd835d01626b287a09cdd5c8))
* **android:** display-time artwork is Track-first via a resolution registry ([b922ac3](https://github.com/radio-garden/react-native-audio-browser/commit/b922ac3d5cddb12b941da9443b170348c4dd98ba))
* **android:** drop the rebuild's play-intent write ([5cbd826](https://github.com/radio-garden/react-native-audio-browser/commit/5cbd8266bed13c5d0f35ba6a18277e42361e8698))
* **android:** engine construction out of setup() into buildPlayerEngine ([34afb38](https://github.com/radio-garden/react-native-audio-browser/commit/34afb3895046db6d05b8a92883a34731e1e3c0d3))
* **android:** EqualizerController + SleepTimerManager out of Player ([df06495](https://github.com/radio-garden/react-native-audio-browser/commit/df064953bcd8f63121fc8430c5c0ea50ff5dd058))
* **android:** extract CoilArtworkLoader decode core; downsample raster via .size() ([a0c29d9](https://github.com/radio-garden/react-native-audio-browser/commit/a0c29d9b7479eca8a60d1d5461212b96360d1ed0))
* **android:** generalise the Cast switch to a list of remote outputs ([802b015](https://github.com/radio-garden/react-native-audio-browser/commit/802b015dcd254240d98faeb450a29d2766f1f10f))
* **android:** InterceptingPlayer extracted with one dispatch definition ([9ca5780](https://github.com/radio-garden/react-native-audio-browser/commit/9ca578057f2f2e44e8d7a06a79ba95d42ee1d573))
* **android:** make AIA fetcher yield issuer candidates ([8434ed5](https://github.com/radio-garden/react-native-audio-browser/commit/8434ed5a3793d8b928ca52ac7e4c4adc57b12cb0)), closes [PKCS#7](https://github.com/radio-garden/PKCS/issues/7)
* **android:** map a browser exception to its NavigationError in one place ([84b6f4f](https://github.com/radio-garden/react-native-audio-browser/commit/84b6f4f876529915b64f3e8c96bf671b58d948f1))
* **android:** media layer merge delegates to the Transformable overload ([ce9fc69](https://github.com/radio-garden/react-native-audio-browser/commit/ce9fc69654d0fe1fe9dc5a45137fff8bd134bd36))
* **android:** move media URL resolution into BrowserUrlResolution ([6c19c51](https://github.com/radio-garden/react-native-audio-browser/commit/6c19c51a89d1dceb6af95c4e202747683aacd01d))
* **android:** NowPlayingUpdater — now-playing logic behind a NowPlayingSurface seam ([caf28ed](https://github.com/radio-garden/react-native-audio-browser/commit/caf28ed3c857d51e88164f0007a8b72fa3bfe57a))
* **android:** one button definition for session and notification layouts ([8eb9211](https://github.com/radio-garden/react-native-audio-browser/commit/8eb9211c0a19388f078c1a1fc1d7a470cd4a6584))
* **android:** one Capability decision core behind the session commands ([68c9e51](https://github.com/radio-garden/react-native-audio-browser/commit/68c9e510cf33d76d9cf730548bfd5b759efe3334))
* **android:** one teardown for a task swipe's shutdown and onDestroy ([fe664f8](https://github.com/radio-garden/react-native-audio-browser/commit/fe664f84e5fbd123171e04ad022b481c373d969f))
* **android:** one Track→MediaItem conversion; ResolvedTrackFactory deleted ([4aa5f7d](https://github.com/radio-garden/react-native-audio-browser/commit/4aa5f7d84d7eb27f49b5960d6090bd0fad5a6117))
* **android:** PlaybackStateMachine — pure transitions out of onEvents ([67544e6](https://github.com/radio-garden/react-native-audio-browser/commit/67544e6f61151a1d5226da28b338096db8227fc5))
* **android:** Player delegates now-playing to NowPlayingUpdater ([53c077b](https://github.com/radio-garden/react-native-audio-browser/commit/53c077b3fd55ece193a8de211d01ec7eb05b9e9e))
* **android:** rebuild a restamped media item in one place ([e598b85](https://github.com/radio-garden/react-native-audio-browser/commit/e598b85d9f66702c76dc280385cf0407fe10bab9))
* **android:** reduce the retry policy's error classification to one Boolean ([b266603](https://github.com/radio-garden/react-native-audio-browser/commit/b266603b9d0be012f70c5a29180e91f435d050a2))
* **android:** review follow-ups on the Player extractions ([029d9c3](https://github.com/radio-garden/react-native-audio-browser/commit/029d9c38ca441a43177c12ef8fdafecc5624c836))
* **android:** send remote outputs one item at a time, from one controller ([ae6867e](https://github.com/radio-garden/react-native-audio-browser/commit/ae6867ee1af03aa4f9ad8f5101bce4ff5d941f9e)), closes [#210](https://github.com/radio-garden/react-native-audio-browser/issues/210)
* **android:** single definition of transform-wins layer semantics ([b1f4c5a](https://github.com/radio-garden/react-native-audio-browser/commit/b1f4c5a471c13b162c3b25e6c085b22240dc7f15))
* **android:** single writer for PlayingState ([e8b8ffd](https://github.com/radio-garden/react-native-audio-browser/commit/e8b8ffd2d8cac798defdeb9a2ac217395fb0f936))
* **android:** state-machine review follow-ups ([a44baa4](https://github.com/radio-garden/react-native-audio-browser/commit/a44baa4ceb77575bc0afed7443b7b8fc583a6285))
* **android:** unify browse/search request building behind buildApiRequest ([b0dd889](https://github.com/radio-garden/react-native-audio-browser/commit/b0dd889c797d75f46e0342407dd6c4f31f06ab06))
* **carplay:** a code-only NavigationError gets a shorthand ([ceff50f](https://github.com/radio-garden/react-native-audio-browser/commit/ceff50fd7deb78bed6da014df37ef2dcaede8751))
* **events:** one emitter shape for every on* export ([a8ff8dc](https://github.com/radio-garden/react-native-audio-browser/commit/a8ff8dc417c06713b689cbcf14cadb479b5d85d0)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **example-nextjs:** drop the unreachable children fallback ([9e7233f](https://github.com/radio-garden/react-native-audio-browser/commit/9e7233fae427c53681ac2b1caf1a0164cf54a64d))
* extract browser config lowering into private browser-config module ([b406b70](https://github.com/radio-garden/react-native-audio-browser/commit/b406b701ff759347823613f633fe3a1067f1c8db))
* hold the play intent and connectivity in ReconnectPacer, and pin six more cases ([63e9f30](https://github.com/radio-garden/react-native-audio-browser/commit/63e9f306d0ba30f4973ca1b621be9d0884a6a444))
* **ios:** add a cancellable await for JS callbacks ([dd6bdf3](https://github.com/radio-garden/react-native-audio-browser/commit/dd6bdf35e0f61d0994721906a201031eefad030f))
* **ios:** apply the player options in one idempotent applyOptions ([8d0ff6d](https://github.com/radio-garden/react-native-audio-browser/commit/8d0ff6dd8e88111ee6f4690eec50853966d3211a))
* **ios:** ask the track-load handler once in TrackSelector ([cb9dc51](https://github.com/radio-garden/react-native-audio-browser/commit/cb9dc514e40471a99b403f2038ee1f01943c120d))
* **ios:** bound retry by silence and pace reconnects with the units ([ff980a3](https://github.com/radio-garden/react-native-audio-browser/commit/ff980a36537f8c47a44dad847d3fb699ef3c3b67))
* **ios:** build MediaIntentCriteria from the intent's fields alone ([f144079](https://github.com/radio-garden/react-native-audio-browser/commit/f144079c057a0cfda61b3491f15512f44e74f576))
* **ios:** build the player complete before publishing it ([7d783de](https://github.com/radio-garden/react-native-audio-browser/commit/7d783debddea6cfc60b3894055e48cda50a19b83))
* **ios:** build the player from init parameters; NetworkMonitor emits ([49eced8](https://github.com/radio-garden/react-native-audio-browser/commit/49eced83589b6e2a2b6434f86e3577e6dc489543))
* **ios:** call JS where the bridge's own events are emitted ([3b01910](https://github.com/radio-garden/react-native-audio-browser/commit/3b01910adcdd2af42f788142eda1aa71865a0c34))
* **ios:** cancel the CarPlay page watchdog in one place ([6022e94](https://github.com/radio-garden/react-native-audio-browser/commit/6022e94ae42d02b0dd81e1746c02c6365452d538))
* **ios:** claim the silent primer on the Load ([b117031](https://github.com/radio-garden/react-native-audio-browser/commit/b1170312492d4c6ff901f1ca82e94b97ecc99c6c))
* **ios:** compose request layers in one tested place ([120673d](https://github.com/radio-garden/react-native-audio-browser/commit/120673d4ce305464533d5232c4fef4affa0ed125))
* **ios:** cut CarPlay's list item and Now Playing comments to what the code cannot say ([dd5d49f](https://github.com/radio-garden/react-native-audio-browser/commit/dd5d49f4851e85b2f9a48611cd2df7539d52f5f9))
* **ios:** cut the bridge's comments to what the code cannot say ([f470ad0](https://github.com/radio-garden/react-native-audio-browser/commit/f470ad00db87fa0a596e59fe517a757343f5d976))
* **ios:** cut the Player's comments to what the code cannot say ([7fd9256](https://github.com/radio-garden/react-native-audio-browser/commit/7fd9256f0adf9e51ebb8723e822f6dfbc05334a1))
* **ios:** decide CarPlay artwork from the Browser layer's result ([3545453](https://github.com/radio-garden/react-native-audio-browser/commit/35454532c08b653012e1613f7ba6b60c6d6caa2e))
* **ios:** dedupe and simplify the audit fixes ([627dcdb](https://github.com/radio-garden/react-native-audio-browser/commit/627dcdbca4ee42db1184d2373faef0eb7ef426dc))
* **ios:** delete dead browser code and type HttpClient's method ([5209ae5](https://github.com/radio-garden/react-native-audio-browser/commit/5209ae5f06c7c4ed8c9b5359783a7899b6281bb6))
* **ios:** delete the bridge's dead code and identity wrappers ([728ee2a](https://github.com/radio-garden/react-native-audio-browser/commit/728ee2a64405e30c275ccae5c2c12bf4b3f17311))
* **ios:** derive the ErrorStatus from one pure rule ([c15b89b](https://github.com/radio-garden/react-native-audio-browser/commit/c15b89b784cd0d4454034c13fc0b6d74b30fd89e))
* **ios:** dispatch remote commands through one helper ([b1aa907](https://github.com/radio-garden/react-native-audio-browser/commit/b1aa90757890ddf575b96806231581e54dcf6bbd))
* **ios:** drive the publish's media-stack effects through the PlayerEngine ([e195dc0](https://github.com/radio-garden/react-native-audio-browser/commit/e195dc0c4127a668d8931e56e80db4042f247234))
* **ios:** drop iOS 15, make now-playing session-only ([0463d2e](https://github.com/radio-garden/react-native-audio-browser/commit/0463d2ec320b591e82b0d16281ef22d6d607718d))
* **ios:** drop RemoteCommand's payloads ([a670e3f](https://github.com/radio-garden/react-native-audio-browser/commit/a670e3f2aa6e8ee5b1893683bcbc9bf0d7f25d18))
* **ios:** drop the Player's queue pass-throughs ([82b4039](https://github.com/radio-garden/react-native-audio-browser/commit/82b4039c562f2da79c13ae9785601d8139207d2c))
* **ios:** drop the single-implementer protocols and route every failure one way ([d989ccd](https://github.com/radio-garden/react-native-audio-browser/commit/d989ccd0673ff6397aa50bb3bce7d0ceed2c65e3))
* **ios:** drop the unused CPInterfaceController.safePop(animated:) ([43a744e](https://github.com/radio-garden/react-native-audio-browser/commit/43a744e2fa5d06ada0edcb6162b98a852a02427e))
* **ios:** drop the write-only track cache ([2c277ad](https://github.com/radio-garden/react-native-audio-browser/commit/2c277ad1d72b1a8d8ae1f92b138bc74ab0235bb4))
* **ios:** expose BrowserManager's events as emitters ([fc6e72a](https://github.com/radio-garden/react-native-audio-browser/commit/fc6e72a1beb633b9b9543205bac99b08a8e40e29))
* **ios:** fold the bridge's small repetitions ([d852704](https://github.com/radio-garden/react-native-audio-browser/commit/d852704d9e463e28a70d7509289bc554ca79a479))
* **ios:** give each engine event one entry point in the Player ([7c01a57](https://github.com/radio-garden/react-native-audio-browser/commit/7c01a571662e6e4e8d46771f59aff742ff3ce875))
* **ios:** give playback persistence one owner ([fe91fdf](https://github.com/radio-garden/react-native-audio-browser/commit/fe91fdf5bbb3f3740e883a1a62105dc73b3033ce))
* **ios:** give the Browse Gate its own type ([a46e598](https://github.com/radio-garden/react-native-audio-browser/commit/a46e598604d17a231afeb692b2e420f54c5d37c3))
* **ios:** give the Load a type and one place to begin ([09f57f9](https://github.com/radio-garden/react-native-audio-browser/commit/09f57f9dcae342a468586c05a142c878c82ad2c5))
* **ios:** hold favorites in a FavoriteSet value type ([7f26808](https://github.com/radio-garden/react-native-audio-browser/commit/7f26808b63fa2b595aa31a25a5cd32c4c3881c07))
* **ios:** hold the deferred seek as pure state ([39cde22](https://github.com/radio-garden/react-native-audio-browser/commit/39cde22c81c085890c93087b13274ceef0d0418e))
* **ios:** hold the player's error as one ErrorStatus ([fbddccf](https://github.com/radio-garden/react-native-audio-browser/commit/fbddccf01c81b552df7c642bb42070a723845042))
* **ios:** invert the player layer: a Player over a PlayerEngine ([f1bb977](https://github.com/radio-garden/react-native-audio-browser/commit/f1bb9775c3c2587f7d53c7d16ae6d1762f09eb5a))
* **ios:** keep a cancelled CarPlay refresh out of the error log ([b1dde4f](https://github.com/radio-garden/react-native-audio-browser/commit/b1dde4f30e08094389c0bfdce1c7f2d6c19a0332))
* **ios:** keep navigation errors in one state that a newer report wins ([67973f2](https://github.com/radio-garden/react-native-audio-browser/commit/67973f2be371bd1c10b872717c21ad000ead99ea))
* **ios:** keep the now-playing state in NowPlayingUpdater ([ef5a775](https://github.com/radio-garden/react-native-audio-browser/commit/ef5a775ae926967a6a1fe428d9fac55dd05a779c))
* **ios:** let JsonModels' memberwise inits replace the hand-written ones ([792aac3](https://github.com/radio-garden/react-native-audio-browser/commit/792aac36e29d3c4c6b47e4c7891ad785505addbe))
* **ios:** let SleepTimerManager own its VolumeFader ([a1c2208](https://github.com/radio-garden/react-native-audio-browser/commit/a1c22082577e5cec013bf0d06ae1e61a2bab23fe))
* **ios:** load CarPlay artwork as session tasks ([91a8017](https://github.com/radio-garden/react-native-audio-browser/commit/91a8017425671fa1cacec92d7fc340289cc36617))
* **ios:** make CarPlay's concurrent gate decisions and refreshes child tasks ([f0071ae](https://github.com/radio-garden/react-native-audio-browser/commit/f0071aed671d9510466b6302966e8ff6b8858569))
* **ios:** make HttpClient throw, and give its errors readable messages ([dbab0d9](https://github.com/radio-garden/react-native-audio-browser/commit/dbab0d94aa50d1ae891e3fb2ab0cf96918fd0a9f))
* **ios:** make invalidate-all one BrowserManager.invalidateAll() ([8c6266d](https://github.com/radio-garden/react-native-audio-browser/commit/8c6266d0d6662b529f2e9a565ba2123e538422a8))
* **ios:** make SimpleRouter an enum that parses each segment once ([1067811](https://github.com/radio-garden/react-native-audio-browser/commit/106781135df5691dd4cc066e600909e85c7ea10c))
* **ios:** merge the retry policy and its error handling into one RetryLoop ([4076c32](https://github.com/radio-garden/react-native-audio-browser/commit/4076c32ff92742035d55f312ebddfa4dffa1363c))
* **ios:** move a search's query params and cache key onto SearchParams ([1e6213d](https://github.com/radio-garden/react-native-audio-browser/commit/1e6213dca5b7391bfafca3f5e9be213553aae606))
* **ios:** move CarPlay's Now Playing button rules into a tested file ([01ee965](https://github.com/radio-garden/react-native-audio-browser/commit/01ee96541d724d40618300e9cad67e16e7b7db9d))
* **ios:** move contextual-path stamping out of PageResolver ([f4a0cd3](https://github.com/radio-garden/react-native-audio-browser/commit/f4a0cd33e72e2cbd304cb3ed558d65c5dec17c3d))
* **ios:** move MediaIntentCriteria to CarPlay/ ([120fef7](https://github.com/radio-garden/react-native-audio-browser/commit/120fef7992738f2151a3e094f8de2e4990abc9b2))
* **ios:** move queue expansion into SectionScope.queue ([f5ad7d6](https://github.com/radio-garden/react-native-audio-browser/commit/f5ad7d64724a236c040685b499bed30499b9c80f))
* **ios:** move SectionPresentation to CarPlay ([0e6b09a](https://github.com/radio-garden/react-native-audio-browser/commit/0e6b09a471837701c3727695235121e97508cf26))
* **ios:** move Siri playback out of the bridge ([f5009f2](https://github.com/radio-garden/react-native-audio-browser/commit/f5009f2928c5dbf2f4c81ff9bab7ecaf6d03810c))
* **ios:** move the artwork request order into RequestLayer ([550efb1](https://github.com/radio-garden/react-native-audio-browser/commit/550efb1d19e47f2256e30edefbce44d913707337))
* **ios:** move the audio session into AudioSessionController ([56f6ddd](https://github.com/radio-garden/react-native-audio-browser/commit/56f6ddd5bb731c1168e19726e25a3416b569e885))
* **ios:** move the healthy-playback refill into RetryLoop ([37ecc30](https://github.com/radio-garden/react-native-audio-browser/commit/37ecc3021415360077b6f6c1dccc506a7f68e04b))
* **ios:** observe each AVPlayer and AVPlayerItem with one observer ([12f2e4f](https://github.com/radio-garden/react-native-audio-browser/commit/12f2e4f65d4f79b8bc36acb78f30160bc3b26f4c))
* **ios:** parse JsonStyle's shared declarations once ([b683be7](https://github.com/radio-garden/react-native-audio-browser/commit/b683be7a16127be8f00ce4aa36da55826784876a))
* **ios:** preview a tapped track on Now Playing through the Player ([368869a](https://github.com/radio-garden/react-native-audio-browser/commit/368869aa386cfaaf59ce86988682f876703ecf98))
* **ios:** publish the coordinator's state from one diff ([f069e85](https://github.com/radio-garden/react-native-audio-browser/commit/f069e850fdd4ad2f14f8773af1d53eed2bb1ca2f))
* **ios:** put the active-track favorite swap on TrackPlayer ([a21c540](https://github.com/radio-garden/react-native-audio-browser/commit/a21c54047f7904d5d7cdfea165513db764171cba))
* **ios:** rank the now-playing lines in a tested NowPlayingLines ([87c5657](https://github.com/radio-garden/react-native-audio-browser/commit/87c56579eabf42fc1ac504f23f1e0cd134384b04))
* **ios:** remove dead code ([9680289](https://github.com/radio-garden/react-native-audio-browser/commit/9680289f3842b79c5125e4dda0f5830e696acb3c))
* **ios:** remove the unused duration callback ([6332145](https://github.com/radio-garden/react-native-audio-browser/commit/6332145a18cfcbb9322645c850dc01736cd1fa86))
* **ios:** render SF Symbols in one place ([d05073a](https://github.com/radio-garden/react-native-audio-browser/commit/d05073ac86f3dbd87b0ffdde903c1a33bc3ced1d))
* **ios:** replace OnceValue with a main-actor ReadyValue ([4713f5d](https://github.com/radio-garden/react-native-audio-browser/commit/4713f5d0f2799838afd09dfb7b4836d2dcbf6bb9))
* **ios:** require MediaLoader's URL resolver and drop its main-actor hops ([29c893d](https://github.com/radio-garden/react-native-audio-browser/commit/29c893d8fc73a61dfc934964215c3e3193b8494c))
* **ios:** route invalidateAll's failed reload through the bridge's one report ([2d60288](https://github.com/radio-garden/react-native-audio-browser/commit/2d60288be7b74d6a79ed15defa2038564c3a44e9))
* **ios:** route remote commands through one handler ([cefdc05](https://github.com/radio-garden/react-native-audio-browser/commit/cefdc05ce68d22349e5e68aa2a51be5e96b6bed9))
* **ios:** run CarPlay as a session created once the player is ready ([3c3883e](https://github.com/radio-garden/react-native-audio-browser/commit/3c3883ea093a7e0e561a00ab655134e6fef353c7))
* **ios:** set now-playing fields by key ([cfd18c7](https://github.com/radio-garden/react-native-audio-browser/commit/cfd18c7aeb5727461fcad9a640c0f1da4da908f0))
* **ios:** shrink BrowserConfig and call handleTrackLoad on the main actor ([03a5db8](https://github.com/radio-garden/react-native-audio-browser/commit/03a5db8c32e703732a1b4f43057ae5e5671a07d8))
* **ios:** shrink LRUCache to an ordered array ([0ef1dc0](https://github.com/radio-garden/react-native-audio-browser/commit/0ef1dc04efa899544a67bfb7c3ba3ccc142a0c8b))
* **ios:** single source of truth for active-track favorited ([#3245](https://github.com/radio-garden/react-native-audio-browser/issues/3245)) ([caf1a5a](https://github.com/radio-garden/react-native-audio-browser/commit/caf1a5a7ef0965abe5b20e9b1069c5a966f9fe69))
* **ios:** split BrowserManager into a page resolver and a request pipeline ([6c1b166](https://github.com/radio-garden/react-native-audio-browser/commit/6c1b166086e54487779f7e60b0f735bd12bb4659))
* **ios:** split the bridge into files by spec area ([ebbc687](https://github.com/radio-garden/react-native-audio-browser/commit/ebbc687e07c1dd954d9c5be5f7970cf7c9d7166b))
* **ios:** stop writing the now-playing playbackState ([55b4a7b](https://github.com/radio-garden/react-native-audio-browser/commit/55b4a7b929bf049bd29a59b4453413beeeffe9ca))
* **ios:** switch command centers directly and read skip state from the queue ([d95b0cf](https://github.com/radio-garden/react-native-audio-browser/commit/d95b0cff366055dabcc1b94966b71208761be9cc))
* **ios:** tidy media-reset + AirPlay-watchdog wiring ([b374615](https://github.com/radio-garden/react-native-audio-browser/commit/b3746155e948dce5902466ad0f4541a2af623461))
* **ios:** use Subscription in CarPlay and refresh the phase 3 docs ([fd28657](https://github.com/radio-garden/react-native-audio-browser/commit/fd2865721edf2d2d1cdc4804f7a3188af1dc646e))
* **ios:** vend the Siri handlers from one Swift switch ([8f902ce](https://github.com/radio-garden/react-native-audio-browser/commit/8f902ce6cb60885de5e44817767572f276b2c1cd))
* rename setPlaybackInterval → trackPlaybackTime ([d1b8221](https://github.com/radio-garden/react-native-audio-browser/commit/d1b8221db3f78993b46108f771d9736127402050))
* replace nowPlayingUrlTemplate with top-level nowPlayingArtwork config kind ([9c04201](https://github.com/radio-garden/react-native-audio-browser/commit/9c042016e7cd936b8174f03b0ad08549e413dabe))
* **spec:** rename onSearch to search ([5277418](https://github.com/radio-garden/react-native-audio-browser/commit/5277418e298e5fe237857227166f611088792a4e)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **surface:** keep internals out of the runtime export barrel ([1496452](https://github.com/radio-garden/react-native-audio-browser/commit/1496452667ebffd18bd9c9a97b75f35091748459)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **ts:** drop redundant mounted guard in usePolledProgress ([16f6350](https://github.com/radio-garden/react-native-audio-browser/commit/16f6350143c78f0ca362da528cacbeb9b219dc92))
* **types:** seal the native bridge layer from the published types ([b0294d8](https://github.com/radio-garden/react-native-audio-browser/commit/b0294d8f2afb5954a5aaa3875d609d2f0a5d6d6b))
* unify progress + interval timers into shared PlaybackTimer ([ded05f1](https://github.com/radio-garden/react-native-audio-browser/commit/ded05f1e966d088a47417c6e28dc3a9c129d9a97))
* **web:** copy the queue at the API boundary, not in the getter ([3be2495](https://github.com/radio-garden/react-native-audio-browser/commit/3be249531663b7efe98ca850e2f2f597d9aacafa))
* **web:** extract PlaybackTimer for the progress/interval timers ([d1a0844](https://github.com/radio-garden/react-native-audio-browser/commit/d1a08440c903cec5763ce7373c0fe04d511c08e3))
* **web:** extract PlayingState derivation into a tested pure function ([9c5283f](https://github.com/radio-garden/react-native-audio-browser/commit/9c5283faa7733ab93fd7fcd98b05a74c3b7c8bc2))
* **web:** extract pure track-navigation classifier ([7e08ed3](https://github.com/radio-garden/react-native-audio-browser/commit/7e08ed3f1e388f31bc74d8e1218284cccc925041))
* **web:** extract QueueManager from the player inheritance chain ([de47d93](https://github.com/radio-garden/react-native-audio-browser/commit/de47d93b22945280073bcf029d84672ac3032897))
* **web:** rename PlaylistPlayer → QueuePlayer per CONTEXT glossary ([f0b2a90](https://github.com/radio-garden/react-native-audio-browser/commit/f0b2a90f67bd230f081ff7f38bce7de0d7998d66))

### Documentation

* a Track carrying both path and src is treated as playable ([f170b65](https://github.com/radio-garden/react-native-audio-browser/commit/f170b657f9cf884e9283f99a016cad84bf9c9b4a))
* add a hero button that copies agent instructions ([bdc2da0](https://github.com/radio-garden/react-native-audio-browser/commit/bdc2da0e678ab0a883d80f4f8453d7513b74534d))
* add Artwork guide, refresh guides and API reference ([1d63157](https://github.com/radio-garden/react-native-audio-browser/commit/1d631572a1dc0b9f5399b5d41ae0d7151b160265))
* add Browse Gate to the domain glossary ([95d4a54](https://github.com/radio-garden/react-native-audio-browser/commit/95d4a54fcc994f06a638f076b5c8108f4b56d3a2))
* add CONTEXT.md domain glossary ([21a62fa](https://github.com/radio-garden/react-native-audio-browser/commit/21a62fa6809a1077905bd8973afdc10b8e9933ef)), closes [#39](https://github.com/radio-garden/react-native-audio-browser/issues/39) [#40](https://github.com/radio-garden/react-native-audio-browser/issues/40)
* add Favorites guide and align browse-tree vocabulary ([e8ab0ca](https://github.com/radio-garden/react-native-audio-browser/commit/e8ab0cae1f31c9e9ee7b71473a3a19be522e8867))
* add README, contributing/CoC scaffolding, and search-guide pointer ([c80ed2e](https://github.com/radio-garden/react-native-audio-browser/commit/c80ed2efbc5f782ab56ed60fd07635c777ca8609))
* ADR 0002 — voice intents handled in-app via a single play funnel ([a52bc97](https://github.com/radio-garden/react-native-audio-browser/commit/a52bc97d66d5ea8a260b0e18787e88f77dc8bf6f))
* ADR 0007 — the browse-address field is named path ([1a18907](https://github.com/radio-garden/react-native-audio-browser/commit/1a189073ec615e479963fd83e7345505f99d0742))
* ADR 0010 — sections are first-class (proposed) ([1d4f7e8](https://github.com/radio-garden/react-native-audio-browser/commit/1d4f7e89db27a06b46c9cbda8cce920b4d4e67de)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93) [#122](https://github.com/radio-garden/react-native-audio-browser/issues/122)
* **adr:** say what close=N sends in 0014's short-burst consequence ([7030c8d](https://github.com/radio-garden/react-native-audio-browser/commit/7030c8dbf3406a090fd7fdf21719d1bab3c04baf))
* **adr:** web converges with native on contracts, not class structure ([e837295](https://github.com/radio-garden/react-native-audio-browser/commit/e83729521c4d8709bbb33f6492310b77589a0a41)), closes [#82](https://github.com/radio-garden/react-native-audio-browser/issues/82) [#82](https://github.com/radio-garden/react-native-audio-browser/issues/82)
* **ai:** split out and refresh platform architecture docs ([7bfded4](https://github.com/radio-garden/react-native-audio-browser/commit/7bfded4c9f4bffe0e15622deba1250f894e13385))
* **android:** note play()'s prepare() is a no-op unless STATE_IDLE ([1623e1a](https://github.com/radio-garden/react-native-audio-browser/commit/1623e1ac84dc5ede70818b0e3bf0375be30cba4f))
* **android:** rebuild the comments in the Android browse tree ([2e9efff](https://github.com/radio-garden/react-native-audio-browser/commit/2e9effff307828eef5d4913cd88ccc33a957b265))
* **android:** rebuild the comments in the Android entry points and service ([e35894d](https://github.com/radio-garden/react-native-audio-browser/commit/e35894d81436e68f523bea8c91910817685b06e3))
* **android:** rebuild the comments in the Android HTTP and TLS code ([cf119c2](https://github.com/radio-garden/react-native-audio-browser/commit/cf119c23fd130de8304890339fbe0fef1f22e9ac))
* **android:** rebuild the comments in the Android models, extensions, Cast and utilities ([de850d9](https://github.com/radio-garden/react-native-audio-browser/commit/de850d979094f9eb040589bb6ce9ac6649966428))
* **android:** rebuild the comments in the Android player ([ec6d238](https://github.com/radio-garden/react-native-audio-browser/commit/ec6d238c127a9a9f780621d41390574ab623552f))
* **android:** rebuild the comments in the Android remote switch ([de0ab6c](https://github.com/radio-garden/react-native-audio-browser/commit/de0ab6c39f07e199a77c825961f972285bdfd4b6))
* **android:** rebuild the comments in the Android Sonos support ([18ea4a0](https://github.com/radio-garden/react-native-audio-browser/commit/18ea4a0b4223e6578925d18baa83a5c12e704429))
* **android:** record why the play-from-search filter is exported ([94a3997](https://github.com/radio-garden/react-native-audio-browser/commit/94a3997355d49288582386b87e3641277a8dba87)), closes [#96](https://github.com/radio-garden/react-native-audio-browser/issues/96)
* **android:** rework the MediaSessionCallback comments ([d2c28df](https://github.com/radio-garden/react-native-audio-browser/commit/d2c28df71b8d1c0e647329d24d7ec61d4d34559a))
* **android:** say onEvents walks events in constant order ([f6d4339](https://github.com/radio-garden/react-native-audio-browser/commit/f6d4339155b0b6520dcb749d03a691fd9435574a))
* **android:** say only a hidden-API bypass reaches a Sonos room's volume ([0822741](https://github.com/radio-garden/react-native-audio-browser/commit/0822741d1eddfdaaf9839c6504383de734a1e17d))
* **android:** state what installing AIA chasing opts you into ([0ec97b4](https://github.com/radio-garden/react-native-audio-browser/commit/0ec97b47e6a1078410429e3651a8678e180189a9))
* **browse-gate:** make buttonTitle's CarPlay layout-switch explicit ([d47d44f](https://github.com/radio-garden/react-native-audio-browser/commit/d47d44f85697da02ad08f557d148ab8fefb2e2d9))
* **browse-gate:** rewrite gate docs in plainer language ([fe617b2](https://github.com/radio-garden/react-native-audio-browser/commit/fe617b2ddca3013ac5674f5ba1c602adb58c6c7b))
* **browser:** document request/browse resolver option on the public API ([60631a3](https://github.com/radio-garden/react-native-audio-browser/commit/60631a3625282d8a9d7063acba37927da170d898))
* CarPlay SDK capability audit + runnable feature lab ([2a79dac](https://github.com/radio-garden/react-native-audio-browser/commit/2a79dac1e34386ee15d556da79d71a38eaab8398))
* **carplay:** drop the obsolete Intents Extension; document in-app Siri handling ([4352082](https://github.com/radio-garden/react-native-audio-browser/commit/4352082e384a51751a41bf0840d91761c55490f6))
* **CONTEXT:** refine glossary in term-by-term pass ([6ab3523](https://github.com/radio-garden/react-native-audio-browser/commit/6ab3523efe4226ef7e8a7f85189eecd4221421b2))
* **CONTEXT:** tighten glossary after independent review ([d10e5c0](https://github.com/radio-garden/react-native-audio-browser/commit/d10e5c0d8de7b67ef123cf4f6f87b60c6886f5c0)), closes [#41](https://github.com/radio-garden/react-native-audio-browser/issues/41)
* correct route matching, response shapes, artwork headers, and layering docs ([885e7ae](https://github.com/radio-garden/react-native-audio-browser/commit/885e7ae2edad7f1f8cd473e6868859b89aa48d6f))
* correct the ADRs' claims about current code ([cf5f9ab](https://github.com/radio-garden/react-native-audio-browser/commit/cf5f9abfaf788dfb805d4b7afbce3d40100a8a2c))
* correct the guides against the code ([7b92e36](https://github.com/radio-garden/react-native-audio-browser/commit/7b92e36e65db36b081d002254c5db25bf29560f8))
* correct the README, glossary and site pages ([632f68b](https://github.com/radio-garden/react-native-audio-browser/commit/632f68b44e9d74664d19f315592e98b88f5e9617))
* cover in-app search — search(), hasSearch(), navigate-on-tap ([57e65e2](https://github.com/radio-garden/react-native-audio-browser/commit/57e65e2b8c93eb1254ce48e66d2f6c4071605a66))
* cross-link README to guides and API; add Track Player migration callout ([64e1c7a](https://github.com/radio-garden/react-native-audio-browser/commit/64e1c7a511dd88d935a7f62d3881e7e62507c757))
* cut the page banner down to one line ([4f2c810](https://github.com/radio-garden/react-native-audio-browser/commit/4f2c8109f0ba7f0abb3c36e4791bece11fc0af08))
* define Artwork vs image in the glossary ([411d4fb](https://github.com/radio-garden/react-native-audio-browser/commit/411d4fb7e127a234ec1c215b4d3faf5f6865f0ad))
* define Request-Config Layer in the domain glossary ([ac1f07a](https://github.com/radio-garden/react-native-audio-browser/commit/ac1f07a29d8447932eac9c8f0db38e9ac51b5ec9))
* describe Google Cast in the audio output guide ([5948d46](https://github.com/radio-garden/react-native-audio-browser/commit/5948d46e12b7e507faec1279a06c37a741b5ec8f))
* describe how a live track pauses ([7546799](https://github.com/radio-garden/react-native-audio-browser/commit/7546799f1bd0e95db013e7dbf86fc4282df04750))
* describe Sonos in the audio output guide ([e2b4902](https://github.com/radio-garden/react-native-audio-browser/commit/e2b4902c17587ce933d28f228eeacf550a332c05))
* describe the stream server in the contributing guide ([6f0bb11](https://github.com/radio-garden/react-native-audio-browser/commit/6f0bb1111830a62982172a4ff08656fc20d802da))
* design spec for AAOS browse artwork content:// provider ([#63](https://github.com/radio-garden/react-native-audio-browser/issues/63)) ([3f8e012](https://github.com/radio-garden/react-native-audio-browser/commit/3f8e0124aa8c6f6209535b7134a43d795f0e9c80))
* design spec for CarPlay search button ([2d63bea](https://github.com/radio-garden/react-native-audio-browser/commit/2d63bea78c89c42e906a5cccd3af4ab4a5b6e973))
* document retrying errors, the split budgets, and the now-playing election ([3a3ff24](https://github.com/radio-garden/react-native-audio-browser/commit/3a3ff248060381d564e6e188d98c601942d7f5d9))
* drop bookmark from the capability-defaults comment ([0e62894](https://github.com/radio-garden/react-native-audio-browser/commit/0e62894498a3bad3d8b636af2767dab5f3907aa0))
* expand glossary prose guidance; clarify favorites surfacing & setFavorites ([fee9cfe](https://github.com/radio-garden/react-native-audio-browser/commit/fee9cfef55971863330f1b779f8dd8f40b8bfcaa))
* expand now-playing guide — the four metadata layers ([78a8314](https://github.com/radio-garden/react-native-audio-browser/commit/78a8314f34d2a581eb7686a61c60622757715d7b))
* fail the site build on a dead link ([62006ee](https://github.com/radio-garden/react-native-audio-browser/commit/62006eea315fc786cac025e39dafb60a52fb2a66))
* fix configureBrowser example and document reconfigure semantics ([8ab2224](https://github.com/radio-garden/react-native-audio-browser/commit/8ab2224066ce4cf26196d0023c82e2964d8b3f86))
* fix five guide contradictions found in a fresh-reader review ([3745f85](https://github.com/radio-garden/react-native-audio-browser/commit/3745f85a9e52828f0408ff055e26e4d0265e7781))
* fix plan Android test command (apps/example-native/android, ANDROID_HOME) ([df801f6](https://github.com/radio-garden/react-native-audio-browser/commit/df801f6e1b6581311e6b4a5fff4709d3ff17e61c))
* fix stale BrowserSource cross-reference to SearchSource shape ([f5c2ba4](https://github.com/radio-garden/react-native-audio-browser/commit/f5c2ba4b32364982a2d8eb11cdcd0610e245d864))
* fix Track.favorited comment to name the `favorite` capability ([842fd6f](https://github.com/radio-garden/react-native-audio-browser/commit/842fd6f6be2bf157a37ac2611cf798c74a626ac3))
* follow the remote button layout rename ([e083d26](https://github.com/radio-garden/react-native-audio-browser/commit/e083d26a7959a20712cf26f0577f20ebf48a7f9c))
* **gate:** spec to button-less API (drop buttonTitle/onButtonPressed; shouldGate→GateResolver) ([7270116](https://github.com/radio-garden/react-native-audio-browser/commit/727011675af5d0d83feb5c4baecc109b538c8c6f))
* **gate:** state that the gate is iOS and Android only ([918c423](https://github.com/radio-garden/react-native-audio-browser/commit/918c4239178f26e506d627e9ecde65ba0ed03753)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **gate:** task reports (2-3, 4, 6) ([f1e8498](https://github.com/radio-garden/react-native-audio-browser/commit/f1e84988f854c6e44f3a7a21f36426ea420a85f3))
* **gating:** [#61](https://github.com/radio-garden/react-native-audio-browser/issues/61) folded into [#62](https://github.com/radio-garden/react-native-audio-browser/issues/62) (Part 1); update proposal status ([c39e047](https://github.com/radio-garden/react-native-audio-browser/commit/c39e047034c1c73f3dabbc7a53edb1b84e4d5d3d))
* **gating:** link proposal to issues [#61](https://github.com/radio-garden/react-native-audio-browser/issues/61)/[#62](https://github.com/radio-garden/react-native-audio-browser/issues/62); retitle (throw-based) ([b6d3433](https://github.com/radio-garden/react-native-audio-browser/commit/b6d343357dac3dfe7a1be1e998870731a640a0bf))
* **gating:** proposal — throw GatedError mechanism + review outcome (onBrowseGate/[#61](https://github.com/radio-garden/react-native-audio-browser/issues/61), defer rest) ([8de7e41](https://github.com/radio-garden/react-native-audio-browser/commit/8de7e419bbadafe20e5ac41d38cd84fcf59ef066))
* give each glossary term its own heading ([20e5a50](https://github.com/radio-garden/react-native-audio-browser/commit/20e5a50b8ab0c0f5c214338de456ddd76bc94e90))
* how to enable AIA intermediate-cert chasing on Android ([3b3f1c1](https://github.com/radio-garden/react-native-audio-browser/commit/3b3f1c13a7e398c959d19f47e880b29d5b86e759))
* implementation plan for AAOS artwork content:// provider ([#63](https://github.com/radio-garden/react-native-audio-browser/issues/63)) ([23b6b9c](https://github.com/radio-garden/react-native-audio-browser/commit/23b6b9ca47bf4fd448e7dc57035456a243cdd855))
* **ios:** cut comment blocks the compiler already enforces ([546c6dd](https://github.com/radio-garden/react-native-audio-browser/commit/546c6ddd97a80e483fc01fb4d5dd8a828b707c8c)), closes [#SendableClosureCaptures](https://github.com/radio-garden/react-native-audio-browser/issues/SendableClosureCaptures)
* **ios:** describe QueueChange and drop the removed files ([a99c411](https://github.com/radio-garden/react-native-audio-browser/commit/a99c4112511e821a3411bd4a6582dd4af9d9a8d0))
* **ios:** describe the bridge split and the types phase 3 added ([70db29a](https://github.com/radio-garden/react-native-audio-browser/commit/70db29aa988ad523fa01bcf09c7d4ea8c4dbb144))
* **ios:** describe the bridge's new seams ([56b5a3a](https://github.com/radio-garden/react-native-audio-browser/commit/56b5a3ad6986080c305edae4be67d90e6515bd26))
* **ios:** describe the Player's new owners in the architecture docs ([82a57da](https://github.com/radio-garden/react-native-audio-browser/commit/82a57da2c64b68d2a72ccbc767bc023f703cf43a))
* **ios:** drop dead engine settings and stale names ([029912b](https://github.com/radio-garden/react-native-audio-browser/commit/029912b81c8f0a8889628c32d94b9dd08e71cece))
* **ios:** rebuild the comments in the iOS browse tree ([d6e7bfe](https://github.com/radio-garden/react-native-audio-browser/commit/d6e7bfeaeb6c2c301e3305c875950144d9a999b4))
* **ios:** rebuild the comments in the iOS CarPlay support ([fbf61c4](https://github.com/radio-garden/react-native-audio-browser/commit/fbf61c4bc1c22033131be9f2c3ef6e4273c1a803))
* **ios:** rebuild the comments in the iOS entry points and models ([b6139dc](https://github.com/radio-garden/react-native-audio-browser/commit/b6139dc9165a2a12a94d155d9a07142eff746b23))
* **ios:** rebuild the comments in the iOS extensions ([fbd497c](https://github.com/radio-garden/react-native-audio-browser/commit/fbd497c5ea118b83677c82853db7b2cee4bf92d1))
* **ios:** rebuild the comments in the iOS player ([9a0ba04](https://github.com/radio-garden/react-native-audio-browser/commit/9a0ba043c7604acb7a2c451cd38b5832db5e6503))
* **ios:** rebuild the comments in the iOS tests ([5c4f895](https://github.com/radio-garden/react-native-audio-browser/commit/5c4f895a1fef10eaa4a51a9db5f05d64ffda5af4))
* **ios:** rebuild the comments in the iOS utilities ([7b517db](https://github.com/radio-garden/react-native-audio-browser/commit/7b517db88a1d636aae7718cd8b2c3144ab9f104b))
* **ios:** say why the AirPlay nudge stays outside the retry loop ([03150f0](https://github.com/radio-garden/react-native-audio-browser/commit/03150f0fafdc967e4b0c1556aa0de07829692386))
* live streams guide — formats, dropouts, fresh URLs, live edge ([98b7365](https://github.com/radio-garden/react-native-audio-browser/commit/98b7365bc244eaa14d4f7cd01bb115765cc12c79)), closes [#133](https://github.com/radio-garden/react-native-audio-browser/issues/133)
* make the API reference navigable — types in the sidebar, real titles ([ed74511](https://github.com/radio-garden/react-native-audio-browser/commit/ed74511e9640ff889a2e729376d495f779b76ad6))
* match the API doc comments to what each platform does ([0bcf101](https://github.com/radio-garden/react-native-audio-browser/commit/0bcf101f75d2b6799822ef32eecf4cb21d5fa66b))
* **metadata:** mark the three metadata events as native-only ([fcb72f0](https://github.com/radio-garden/react-native-audio-browser/commit/fcb72f05c1a6b48737ded3875b8c1c1285505051)), closes [#118](https://github.com/radio-garden/react-native-audio-browser/issues/118) [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* move the index pointer into the frontmatter ([082639a](https://github.com/radio-garden/react-native-audio-browser/commit/082639ae612714dd8a4e4263b0c4bca774dedcb9))
* name the destination on the agent-instructions button ([fdfbb8a](https://github.com/radio-garden/react-native-audio-browser/commit/fdfbb8aae3f9252c080005781cad18bc6f285870))
* place the index key next to url ([874f98b](https://github.com/radio-garden/react-native-audio-browser/commit/874f98b17eea931fcf8ce8f04a114b22450a0349))
* plainer style vocabulary — roles, advertised layout, parent item ([7b0d553](https://github.com/radio-garden/react-native-audio-browser/commit/7b0d553f9d9b8b55bbb6edaf08f9ac66d343bfd6))
* **plan:** Android Assistant like -> favorites; remove public rating API ([0faca4a](https://github.com/radio-garden/react-native-audio-browser/commit/0faca4a3d276fffd43ef60ee5420b923ce63418f))
* point every Markdown page at the docs index ([9df0ab4](https://github.com/radio-garden/react-native-audio-browser/commit/9df0ab4589135fde138041102f540f4b5e251e79))
* record that a remote plays one item and the switch owns the queue ([427bdd9](https://github.com/radio-garden/react-native-audio-browser/commit/427bdd9fd981586b3cd09f015ee59e59361b3688))
* record the style lab verdicts in the SDK audit ([4846dae](https://github.com/radio-garden/react-native-audio-browser/commit/4846dae01c06f97b1c2f9b1461df58083c11b87b)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* remove TODO.md (triaged into GitHub issues) ([997f707](https://github.com/radio-garden/react-native-audio-browser/commit/997f707f134c13bdedb01b682eee4cc3b82be782))
* rename CONTEXT.md to GLOSSARY.md ([2aa7f5c](https://github.com/radio-garden/react-native-audio-browser/commit/2aa7f5c9fa6171c3f69d33f52d130dfaa0902413))
* rename now-playing-metadata guide to now-playing (scope outgrew the name) ([e1afce6](https://github.com/radio-garden/react-native-audio-browser/commit/e1afce68c60a6ca8671490711df9cce36e9fef20))
* request-pipeline unification implementation plan ([4c7d225](https://github.com/radio-garden/react-native-audio-browser/commit/4c7d225b775feb4ea04ec0ccc77318dabe81abcb))
* restate retry as silence bounds, connects pace (ADR 0014) ([3ce62fd](https://github.com/radio-garden/react-native-audio-browser/commit/3ce62fdd335f095947335a1b5533bcda77f0358c))
* revise AAOS artwork spec after review (exported provider, browse-only rewrite, drop cold-start fallback) ([63db955](https://github.com/radio-garden/react-native-audio-browser/commit/63db95535829df74605b9cce1a914c2acb86d849))
* revise AAOS artwork spec after review (exported provider, browse-only rewrite, drop cold-start fallback) ([c9b4c6c](https://github.com/radio-garden/react-native-audio-browser/commit/c9b4c6cd9a22a425ccae9c49d0a64e9ee8acd96b))
* rewrite internal links in the Markdown pages to their .md twins ([98ea057](https://github.com/radio-garden/react-native-audio-browser/commit/98ea057970d34ac23fb07949f1d73d9de72292e1)), closes [api/features/queue/#setqueue](https://github.com/radio-garden/api/features/queue//issues/setqueue)
* rewrite README intro and Features list ([a603db4](https://github.com/radio-garden/react-native-audio-browser/commit/a603db44de07fb276e3c23528d9d973d0285452b))
* say how a paused seekable live track buffers ([8a4f794](https://github.com/radio-garden/react-native-audio-browser/commit/8a4f7948735587427b2abaf5433317062b95c013))
* say Xcode 27 needs Nitro's [#1824](https://github.com/radio-garden/react-native-audio-browser/issues/1824) fix to launch on iOS below 18 ([39d773b](https://github.com/radio-garden/react-native-audio-browser/commit/39d773b83294c3664b16650c5c728f79b3bf5fa2)), closes [margelo/nitro#1652](https://github.com/margelo/nitro/issues/1652) [margelo/nitro#2052](https://github.com/margelo/nitro/issues/2052)
* **search:** note reference='my' resolution via callback or transform ([adfc9e0](https://github.com/radio-garden/react-native-audio-browser/commit/adfc9e0e86aa7bf667f7eb61d8a91783b422860e))
* **search:** play-funnel reference+SearchMode plan + glossary update ([694c24f](https://github.com/radio-garden/react-native-audio-browser/commit/694c24f02b8f4b99dfaee7786513b18607ed955f))
* section styling design — style as a declaration block (ADR 0011) ([15baab4](https://github.com/radio-garden/react-native-audio-browser/commit/15baab43b93b48df3f7e4087857ee56d670bc98b))
* sections vocabulary, guides, examples; ADR 0010 accepted ([7eb74c3](https://github.com/radio-garden/react-native-audio-browser/commit/7eb74c3575412a60db694a2f6f2920d5636e3a48))
* serve the docs as Markdown for coding agents ([e51cdc9](https://github.com/radio-garden/react-native-audio-browser/commit/e51cdc9e16270427d78b96bea42229d1af88ebc9))
* skip-allowance example for flashNowPlaying ([85ea88e](https://github.com/radio-garden/react-native-audio-browser/commit/85ea88e81a921f8951aab53cd402867f7a8c9c2d))
* **spec:** Android Assistant like -> favorites; remove public rating API ([460e136](https://github.com/radio-garden/react-native-audio-browser/commit/460e136f7793fb2dcaa895d9151f3ee5ae8dd812))
* **src:** state the export rules once, in a CLAUDE.md ([3b237bd](https://github.com/radio-garden/react-native-audio-browser/commit/3b237bd4a7c9716121027998f5dfa73156061cac))
* state each fact once and drop what goes stale ([ba70917](https://github.com/radio-garden/react-native-audio-browser/commit/ba7091759b35fdb710238cf663ffa9219da0a0a5))
* state which tile families take a shape and an accessory ([d105061](https://github.com/radio-garden/react-native-audio-browser/commit/d1050615b68b912e466031965d65974d73d3cf0c)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* style mechanics named — inherited properties, scope override ([71aea0c](https://github.com/radio-garden/react-native-audio-browser/commit/71aea0c2c3ebb1511c912354118edbb7d0491e55))
* the section-header lab session — findings and the reconciliation ([f9f3159](https://github.com/radio-garden/react-native-audio-browser/commit/f9f31595007cacece441cd8129701cc3b735b9b6))
* **ts:** clarify title/subtitle/artist semantics on Track ([1a70167](https://github.com/radio-garden/react-native-audio-browser/commit/1a70167feaaff3e6245163b2054e83fc357e0b9f))
* Unit 1 implementation plan — iOS Siri resume intent ([f5bf6b7](https://github.com/radio-garden/react-native-audio-browser/commit/f5bf6b7cec3d14749da193936a925564c03045ff))
* use optional chaining for routeParams in configureBrowser example ([215b8d0](https://github.com/radio-garden/react-native-audio-browser/commit/215b8d0a5ff2abdc360768154dc5af57c778d8ec))
* v3 AAOS artwork spec - token-gated provider (no arbitrary fetch), scheme passthrough, bounded scope, snapshot caching ([7513bf2](https://github.com/radio-garden/react-native-audio-browser/commit/7513bf2f91b87e9306efb3c165d3b3636cc3d9e3))
* warn that getBrowserConfiguration returns a live reference ([5975d2f](https://github.com/radio-garden/react-native-audio-browser/commit/5975d2fbb2144b0636e84ece54c1a89de2582e95))
* **web:** point artwork-resolution comment at the shared resolveArtworkUrl ([bb0de5d](https://github.com/radio-garden/react-native-audio-browser/commit/bb0de5dacebbd12258f4ca9b5f496f626a0de6a6))
* **website:** add gate & search guides + sidebar entries ([66b9dda](https://github.com/radio-garden/react-native-audio-browser/commit/66b9ddaafdefd341eb5c2f9b4fdffba8ac65e47a))
* **website:** brand the landing page with a live browse demo ([89a56ce](https://github.com/radio-garden/react-native-audio-browser/commit/89a56ce5462791ea83eeea7d03e2903efe92e708))
* **website:** embed live example-web demo and expand docs ([fbc4132](https://github.com/radio-garden/react-native-audio-browser/commit/fbc41320ddae01bb07ee4689a44d440090e153fd))

### Other changes

* add a local stream server that misbehaves on demand ([7760258](https://github.com/radio-garden/react-native-audio-browser/commit/77602583b241c8ea797a9e06095c8ce3a9cc85fd))
* **android:** apply ktfmt formatting drift ([b88c21f](https://github.com/radio-garden/react-native-audio-browser/commit/b88c21f19ca84398dae7c05e9e6001b72597a7ee))
* **android:** compile against nested ios options wire type ([9cf66c0](https://github.com/radio-garden/react-native-audio-browser/commit/9cf66c02a1580683bdeb4731f1da2daccd9c9e23))
* **android:** retire eager SVG byte-embedding now the artwork provider is DHU-verified ([e4f68d1](https://github.com/radio-garden/react-native-audio-browser/commit/e4f68d1ef671ca2e695d5d538edf77c73e4babb6))
* **apps:** add attribution and update metadata for sample HLS stream ([ee5cea0](https://github.com/radio-garden/react-native-audio-browser/commit/ee5cea04e4049631d866fb4997a306b7bbd8abbe))
* **apps:** add authenticated-stream examples and a redirect probe ([117b35f](https://github.com/radio-garden/react-native-audio-browser/commit/117b35fb73d3296effc625cefc7d99c035dcfa12))
* **apps:** update example-nextjs to modern RN and lib API ([04d3e78](https://github.com/radio-garden/react-native-audio-browser/commit/04d3e783f46c7c90ce13c928b7e501f0ee7d3c7c))
* **apps:** upgrade example apps to react-native 0.86.2 ([5835c42](https://github.com/radio-garden/react-native-audio-browser/commit/5835c42d3980c73530ad88c684f381b93ba75219))
* codegen for playback interval ([d666545](https://github.com/radio-garden/react-native-audio-browser/commit/d666545c1d765c05c7cbe1a1e0c65a76b7157aa5))
* **codegen:** regenerate bindings for request/browse resolvers ([8ce1315](https://github.com/radio-garden/react-native-audio-browser/commit/8ce1315cd396cd493eb88b1d3b840d70e9273813))
* drop spent implementation plans ([3411fa0](https://github.com/radio-garden/react-native-audio-browser/commit/3411fa09849cef36aac8f2ed55cd984a598160d9))
* drop spent superpowers plans and review reports ([90d2cc2](https://github.com/radio-garden/react-native-audio-browser/commit/90d2cc2a7d37ebfc9e1cc5bb101dd3e706cd8f23))
* **example-native:** default adb scripts to the connected device ([bd61ee2](https://github.com/radio-garden/react-native-audio-browser/commit/bd61ee2187a02eded445028dd2a3dd989cf5de65))
* **example-native:** remove the unused jest harness ([7f351eb](https://github.com/radio-garden/react-native-audio-browser/commit/7f351ebb64348255b342f9f53c6b9898391a7cf4))
* **example-nextjs:** match the native example's browse rendering ([1e201b8](https://github.com/radio-garden/react-native-audio-browser/commit/1e201b82cf8c46f706adce01192460693502d2ac))
* **example-nextjs:** replace dead demo tracks with real sources ([71fb546](https://github.com/radio-garden/react-native-audio-browser/commit/71fb54669f7dbbcaf21cbfedf4a37799e2dc298d))
* **example:** add a fake speaker for trying remote outputs ([ad0f6b3](https://github.com/radio-garden/react-native-audio-browser/commit/ad0f6b390ae064daf2d53182385b761b5701e48c))
* **example:** add example-web vite app ([513b94b](https://github.com/radio-garden/react-native-audio-browser/commit/513b94bc8112c126cf374efac7a08a6cd55d32a7))
* **example:** install pods with plain `pod install` ([8f554e9](https://github.com/radio-garden/react-native-audio-browser/commit/8f554e99e2ec68f9729c06c43717f3cf0e779c40))
* **example:** make the example app type-check, and check it in CI ([bd171c3](https://github.com/radio-garden/react-native-audio-browser/commit/bd171c3c4206c304b5b44de6937e47aa0b44e9e8))
* **example:** move the native example to react-native 0.88 ([a7d0059](https://github.com/radio-garden/react-native-audio-browser/commit/a7d0059400b7b962f16dde8152daa8f9858144f7))
* **example:** play the stream server's cases from the app ([8062c68](https://github.com/radio-garden/react-native-audio-browser/commit/8062c68f72200259a0044fec07ad9bfbb5a6cb01))
* **example:** raise pod deployment targets to the app's ([c6551fb](https://github.com/radio-garden/react-native-audio-browser/commit/c6551fb8cf7bd0e351ac885a2a2f148512e4c94d))
* **example:** turn retry on ([6ed92da](https://github.com/radio-garden/react-native-audio-browser/commit/6ed92da6cfa203244fdf3c74daaf5a536ef10c46))
* **ios:** delete the unused MediaURL ([fa5595b](https://github.com/radio-garden/react-native-audio-browser/commit/fa5595b6be3f2695d77f6c2002553e22e4bea73a))
* **ios:** pin SwiftFormat in mise.toml and enforce it through a wrapper ([221051f](https://github.com/radio-garden/react-native-audio-browser/commit/221051f02a48f98df2f6eeaaba9f1f94492e0719))
* let the pre-commit hook find the Android SDK without ANDROID_HOME ([89e6798](https://github.com/radio-garden/react-native-audio-browser/commit/89e67986a13d5d739e61d807ce8644444b272c4e))
* move the stream server's default port to 7385 ([379480d](https://github.com/radio-garden/react-native-audio-browser/commit/379480ddd4ce11de3454df922259d4878dcbb1a7))
* move the website out of docs/ into website/ ([aab59da](https://github.com/radio-garden/react-native-audio-browser/commit/aab59da64753244142777bee78796fd9edcc3ae3))
* **package:** describe the library on npm, with keywords and the docs site ([97bb64f](https://github.com/radio-garden/react-native-audio-browser/commit/97bb64fb2f5aaa1f287bcab7beda076f854a92a8))
* regenerate specs with the new vendored nitrogen ([24124e1](https://github.com/radio-garden/react-native-audio-browser/commit/24124e17bf2617a74939b8598f9850984f0c893c))
* **release:** 0.2.0-next.1 [skip ci] ([8b53934](https://github.com/radio-garden/react-native-audio-browser/commit/8b539342b69f69abb79e35f55d0e9c7c9254d018))
* **release:** 0.2.0-next.10 [skip ci] ([904e9ff](https://github.com/radio-garden/react-native-audio-browser/commit/904e9ff08c35937e3e5b9068fadad5c77e296b59))
* **release:** 0.2.0-next.11 [skip ci] ([67f32be](https://github.com/radio-garden/react-native-audio-browser/commit/67f32becaaccd119a865695406b452e8d43e1b6b))
* **release:** 0.2.0-next.12 [skip ci] ([33c1bd5](https://github.com/radio-garden/react-native-audio-browser/commit/33c1bd519703c63383f70616fccff9ccf33cf0dd))
* **release:** 0.2.0-next.13 [skip ci] ([235c074](https://github.com/radio-garden/react-native-audio-browser/commit/235c074e4bf17f6cc5a632969466ebbe18cdcdcd))
* **release:** 0.2.0-next.14 [skip ci] ([70c43e5](https://github.com/radio-garden/react-native-audio-browser/commit/70c43e51531ac92ad29713043b6482f6da98a8a9))
* **release:** 0.2.0-next.15 [skip ci] ([357664e](https://github.com/radio-garden/react-native-audio-browser/commit/357664ebe6faf4add243855d915643166c7de11a))
* **release:** 0.2.0-next.16 [skip ci] ([4fd7d26](https://github.com/radio-garden/react-native-audio-browser/commit/4fd7d268839371258e8b9d4e1a2651b5cf7618bf))
* **release:** 0.2.0-next.17 [skip ci] ([26326c8](https://github.com/radio-garden/react-native-audio-browser/commit/26326c855ecc5bbf6436485752729db846581349))
* **release:** 0.2.0-next.18 [skip ci] ([a75ffde](https://github.com/radio-garden/react-native-audio-browser/commit/a75ffde96cff817de8e6efaaca09ed7fa96a6426))
* **release:** 0.2.0-next.19 [skip ci] ([70f5cf0](https://github.com/radio-garden/react-native-audio-browser/commit/70f5cf023c2851e34b8d9679511658b9c7b3b221))
* **release:** 0.2.0-next.2 [skip ci] ([216b7d2](https://github.com/radio-garden/react-native-audio-browser/commit/216b7d2ab1dfdf9dc4b696ba6dc10c0660699dab))
* **release:** 0.2.0-next.20 [skip ci] ([74491d3](https://github.com/radio-garden/react-native-audio-browser/commit/74491d3f8660a0b5cd2d473db0dfda26a9742460))
* **release:** 0.2.0-next.21 [skip ci] ([5728e76](https://github.com/radio-garden/react-native-audio-browser/commit/5728e76a489cbf6d5cbde827a94e00e7ec20daab))
* **release:** 0.2.0-next.22 [skip ci] ([08ba02d](https://github.com/radio-garden/react-native-audio-browser/commit/08ba02d5e76e9832c89fdfe1efae238bafdda191))
* **release:** 0.2.0-next.23 [skip ci] ([9ce8d83](https://github.com/radio-garden/react-native-audio-browser/commit/9ce8d839f013d1abef2e5159ffcfeffd2a0ade6a))
* **release:** 0.2.0-next.24 [skip ci] ([36fa9a0](https://github.com/radio-garden/react-native-audio-browser/commit/36fa9a0130822217d462d2aa379e09a3d8af7c8a))
* **release:** 0.2.0-next.25 [skip ci] ([19d5e37](https://github.com/radio-garden/react-native-audio-browser/commit/19d5e378b8c7e3ce1a5991be6e462948f8de905a))
* **release:** 0.2.0-next.26 [skip ci] ([0e7afc4](https://github.com/radio-garden/react-native-audio-browser/commit/0e7afc43de00887f1ac8c289306967adb774eccc))
* **release:** 0.2.0-next.27 [skip ci] ([0392bea](https://github.com/radio-garden/react-native-audio-browser/commit/0392beaf3ec6b0f5fac603d7c844f4595f618176))
* **release:** 0.2.0-next.28 [skip ci] ([2858d4f](https://github.com/radio-garden/react-native-audio-browser/commit/2858d4fc201b3140372ba4641d35fcca54359fc5))
* **release:** 0.2.0-next.29 [skip ci] ([13b8e5f](https://github.com/radio-garden/react-native-audio-browser/commit/13b8e5f4ca18f49d3e5299931395e35f0ccae02f))
* **release:** 0.2.0-next.3 [skip ci] ([0ceef3f](https://github.com/radio-garden/react-native-audio-browser/commit/0ceef3f13ae5efb6a33dc3129a6e4f19b145b123))
* **release:** 0.2.0-next.30 [skip ci] ([333b3ea](https://github.com/radio-garden/react-native-audio-browser/commit/333b3ead64273441acb03bc62909e3c1705f129a))
* **release:** 0.2.0-next.31 [skip ci] ([27b545f](https://github.com/radio-garden/react-native-audio-browser/commit/27b545fa8d89ee2c82c9abf8ade1a2ec4ede24f7))
* **release:** 0.2.0-next.32 [skip ci] ([8faae06](https://github.com/radio-garden/react-native-audio-browser/commit/8faae06fc69d6cbfefc97ae859d7b69ec79e8258))
* **release:** 0.2.0-next.33 [skip ci] ([d995c05](https://github.com/radio-garden/react-native-audio-browser/commit/d995c05b1f11806acb67c1f483fc6894671c8b0a))
* **release:** 0.2.0-next.34 [skip ci] ([8c519b6](https://github.com/radio-garden/react-native-audio-browser/commit/8c519b67665c1338244fc571fe21ccd91712442d))
* **release:** 0.2.0-next.35 [skip ci] ([e8acc81](https://github.com/radio-garden/react-native-audio-browser/commit/e8acc81f09950c295231ec1eeca69ce979ce9161))
* **release:** 0.2.0-next.36 [skip ci] ([41d0703](https://github.com/radio-garden/react-native-audio-browser/commit/41d07038264dace8223480bea5404e384db34f98))
* **release:** 0.2.0-next.37 [skip ci] ([29bbc56](https://github.com/radio-garden/react-native-audio-browser/commit/29bbc567e39e8830a7b96c9a65656ff2e94e7737))
* **release:** 0.2.0-next.38 [skip ci] ([6292cad](https://github.com/radio-garden/react-native-audio-browser/commit/6292cada0c9e7d9ea9a5ea0202244338862a62b3))
* **release:** 0.2.0-next.39 [skip ci] ([003c1fd](https://github.com/radio-garden/react-native-audio-browser/commit/003c1fd00095bb0478f69cc3effdf3fb4928daa1))
* **release:** 0.2.0-next.4 [skip ci] ([11542fb](https://github.com/radio-garden/react-native-audio-browser/commit/11542fb62eed131ee377dee0abddd5af5a6aca6a))
* **release:** 0.2.0-next.40 [skip ci] ([7bd1827](https://github.com/radio-garden/react-native-audio-browser/commit/7bd18275af368af6c05d844f4ae481eb1133be9e))
* **release:** 0.2.0-next.41 [skip ci] ([6a514b2](https://github.com/radio-garden/react-native-audio-browser/commit/6a514b24cf5ff9cd2327c409b8c122faffb60fe5))
* **release:** 0.2.0-next.42 [skip ci] ([b54ed23](https://github.com/radio-garden/react-native-audio-browser/commit/b54ed23d44e55a020d7eebdf54fce8c6483cd46e))
* **release:** 0.2.0-next.43 [skip ci] ([ca5a0ee](https://github.com/radio-garden/react-native-audio-browser/commit/ca5a0ee7446b4e7132537afa72f021376a3f6baf))
* **release:** 0.2.0-next.44 [skip ci] ([e71b44c](https://github.com/radio-garden/react-native-audio-browser/commit/e71b44ce6168d8c7b14de83006ae6cb981a3d68d))
* **release:** 0.2.0-next.45 [skip ci] ([c38341b](https://github.com/radio-garden/react-native-audio-browser/commit/c38341b644319d964872a1572462e93225842461))
* **release:** 0.2.0-next.46 [skip ci] ([92f4a52](https://github.com/radio-garden/react-native-audio-browser/commit/92f4a523738af016d6f86bffd2a9587f741a76e0))
* **release:** 0.2.0-next.47 [skip ci] ([2ba767d](https://github.com/radio-garden/react-native-audio-browser/commit/2ba767dc7561ac7dbe9387afdaf59acff1ce2e3e))
* **release:** 0.2.0-next.48 [skip ci] ([55aa159](https://github.com/radio-garden/react-native-audio-browser/commit/55aa15950d0a518807201c8eed3fcbfa4a166542))
* **release:** 0.2.0-next.49 [skip ci] ([cb09ee5](https://github.com/radio-garden/react-native-audio-browser/commit/cb09ee584ddc2e309edf2fe9c58d0f83668bc09e))
* **release:** 0.2.0-next.5 [skip ci] ([2f4f2ac](https://github.com/radio-garden/react-native-audio-browser/commit/2f4f2ac8e949cbd7733e6e8ecd9e995fb37f8a34))
* **release:** 0.2.0-next.50 [skip ci] ([53a61c7](https://github.com/radio-garden/react-native-audio-browser/commit/53a61c7f66192194922f3db0e10929567fe5ec62))
* **release:** 0.2.0-next.51 [skip ci] ([0ff9a06](https://github.com/radio-garden/react-native-audio-browser/commit/0ff9a067130bb7055cd00a0afa08ce08358a59e6))
* **release:** 0.2.0-next.52 [skip ci] ([530ebec](https://github.com/radio-garden/react-native-audio-browser/commit/530ebecc1fddd97f1640f306d7cf4710f0f272ee))
* **release:** 0.2.0-next.53 [skip ci] ([57a77dc](https://github.com/radio-garden/react-native-audio-browser/commit/57a77dc52d012acc377b5471e9327edb187fec76))
* **release:** 0.2.0-next.54 [skip ci] ([e0aa849](https://github.com/radio-garden/react-native-audio-browser/commit/e0aa849b77b64660123ea895a085d011b523f487))
* **release:** 0.2.0-next.55 [skip ci] ([ad3b269](https://github.com/radio-garden/react-native-audio-browser/commit/ad3b26998ab47f6604c571f484fd6e3acdb18922))
* **release:** 0.2.0-next.56 [skip ci] ([e26816c](https://github.com/radio-garden/react-native-audio-browser/commit/e26816c9ff5ef70631aacac485d7e008d78ac70b))
* **release:** 0.2.0-next.57 [skip ci] ([cee5495](https://github.com/radio-garden/react-native-audio-browser/commit/cee54952105b929397a86227f743e062519ec901))
* **release:** 0.2.0-next.58 [skip ci] ([deba5d9](https://github.com/radio-garden/react-native-audio-browser/commit/deba5d9a794b43a54e4f449d42b57ec483db2ba0))
* **release:** 0.2.0-next.59 [skip ci] ([a485be6](https://github.com/radio-garden/react-native-audio-browser/commit/a485be6670966b71b4e59089aa1819588af91401))
* **release:** 0.2.0-next.6 [skip ci] ([428a72a](https://github.com/radio-garden/react-native-audio-browser/commit/428a72afd4a114bb6402836936201e7608c4f69b))
* **release:** 0.2.0-next.60 [skip ci] ([ca42e4b](https://github.com/radio-garden/react-native-audio-browser/commit/ca42e4b78c7a148e5dfc8a67af787280916aab7c))
* **release:** 0.2.0-next.61 [skip ci] ([6b3b2f1](https://github.com/radio-garden/react-native-audio-browser/commit/6b3b2f17bd1ebe9b0f5bc4403ea23090ec69e2cf))
* **release:** 0.2.0-next.62 [skip ci] ([194bef7](https://github.com/radio-garden/react-native-audio-browser/commit/194bef7b59f4428cb7d140d167a9079e77c8f6de))
* **release:** 0.2.0-next.63 [skip ci] ([7e83027](https://github.com/radio-garden/react-native-audio-browser/commit/7e830279375d328a11eb5867114a29a44a23e9b8))
* **release:** 0.2.0-next.64 [skip ci] ([57ad2e4](https://github.com/radio-garden/react-native-audio-browser/commit/57ad2e484366218645bdcc9ec608f5fabfa97b03))
* **release:** 0.2.0-next.65 [skip ci] ([e381149](https://github.com/radio-garden/react-native-audio-browser/commit/e3811492b4a732ecd981b0a73518d4cdc2290426))
* **release:** 0.2.0-next.66 [skip ci] ([f6285dc](https://github.com/radio-garden/react-native-audio-browser/commit/f6285dcee665874bf4f26df7a5ce8b2bafea82f8))
* **release:** 0.2.0-next.67 [skip ci] ([1b30a78](https://github.com/radio-garden/react-native-audio-browser/commit/1b30a781966286904a08ef95bc367776937a8e90))
* **release:** 0.2.0-next.68 [skip ci] ([6676959](https://github.com/radio-garden/react-native-audio-browser/commit/667695989df412c4f64388045fecedea31331774))
* **release:** 0.2.0-next.69 [skip ci] ([37bd362](https://github.com/radio-garden/react-native-audio-browser/commit/37bd362541f3ccbc086812b7f73de9fa3e54493a))
* **release:** 0.2.0-next.7 [skip ci] ([c1ee89c](https://github.com/radio-garden/react-native-audio-browser/commit/c1ee89cc0509f98e1bdde6791fe7c9fe37b2dc89))
* **release:** 0.2.0-next.70 [skip ci] ([870d6c3](https://github.com/radio-garden/react-native-audio-browser/commit/870d6c3be58b500cfb8b67692c695b82825abfbe))
* **release:** 0.2.0-next.71 [skip ci] ([0ae1363](https://github.com/radio-garden/react-native-audio-browser/commit/0ae1363609bec057329494a1cb26e4d584bdc6f8))
* **release:** 0.2.0-next.71 [skip ci] ([4a0b602](https://github.com/radio-garden/react-native-audio-browser/commit/4a0b602ff622264bb94c50d2dede741b8fc6f021))
* **release:** 0.2.0-next.71 [skip ci] ([c8b4cfa](https://github.com/radio-garden/react-native-audio-browser/commit/c8b4cfac4a5c1493775e4f47f8e7a4e1d103acd7))
* **release:** 0.2.0-next.72 [skip ci] ([dc07d69](https://github.com/radio-garden/react-native-audio-browser/commit/dc07d69f8dc219ac3ae0288f5ec2b8fca19d40c1))
* **release:** 0.2.0-next.73 [skip ci] ([24e530d](https://github.com/radio-garden/react-native-audio-browser/commit/24e530d1f3ebdd6ecd99467a5792f8f79470989d))
* **release:** 0.2.0-next.74 [skip ci] ([e169871](https://github.com/radio-garden/react-native-audio-browser/commit/e169871cc1d389d28c669c0d960994c412c8e9c0))
* **release:** 0.2.0-next.75 [skip ci] ([48784b2](https://github.com/radio-garden/react-native-audio-browser/commit/48784b2316902a1975fe806c1422852e493cb8ce))
* **release:** 0.2.0-next.76 [skip ci] ([7ba2451](https://github.com/radio-garden/react-native-audio-browser/commit/7ba2451b38c9124d7678401922ec9388b352ed5a))
* **release:** 0.2.0-next.77 [skip ci] ([cef92c0](https://github.com/radio-garden/react-native-audio-browser/commit/cef92c0c7ce4bc78f9df8863a7d8a8b13811a16f))
* **release:** 0.2.0-next.78 [skip ci] ([a645dbf](https://github.com/radio-garden/react-native-audio-browser/commit/a645dbffcff741edf657b8a203dc8902bfe7913f))
* **release:** 0.2.0-next.79 [skip ci] ([f582cf4](https://github.com/radio-garden/react-native-audio-browser/commit/f582cf4ad8995856b26f5b2545576e3a81962f39))
* **release:** 0.2.0-next.8 [skip ci] ([e0291de](https://github.com/radio-garden/react-native-audio-browser/commit/e0291deca616f23a54beca39e97ee203ae812124))
* **release:** 0.2.0-next.80 [skip ci] ([57a41d7](https://github.com/radio-garden/react-native-audio-browser/commit/57a41d7dfe9499c7ada16c7ce3d48017ff46d2bf))
* **release:** 0.2.0-next.81 [skip ci] ([9c38a87](https://github.com/radio-garden/react-native-audio-browser/commit/9c38a870a7835718f1a6343ca9ce3b78b0724a83))
* **release:** 0.2.0-next.82 [skip ci] ([0541adc](https://github.com/radio-garden/react-native-audio-browser/commit/0541adc9ba1414c630b2a3f682cb12b32e2cb25f))
* **release:** 0.2.0-next.83 [skip ci] ([68be0f7](https://github.com/radio-garden/react-native-audio-browser/commit/68be0f7a345fe09007eaaaad17eb375088554ca5))
* **release:** 0.2.0-next.84 [skip ci] ([e5ebf8a](https://github.com/radio-garden/react-native-audio-browser/commit/e5ebf8a7db5da5d24c9ddb9c284606ceed4c3e5a))
* **release:** 0.2.0-next.85 [skip ci] ([1cfb621](https://github.com/radio-garden/react-native-audio-browser/commit/1cfb62176cd5eb0be1d41966dbf1b86c704a99fc))
* **release:** 0.2.0-next.86 [skip ci] ([a28dbe3](https://github.com/radio-garden/react-native-audio-browser/commit/a28dbe3bfb2eeb663d6d0c073612b98d3282f51b))
* **release:** 0.2.0-next.87 [skip ci] ([63740dd](https://github.com/radio-garden/react-native-audio-browser/commit/63740ddcd93f0b6aee78f5b29eef971ebbcafc64))
* **release:** 0.2.0-next.88 [skip ci] ([16136cf](https://github.com/radio-garden/react-native-audio-browser/commit/16136cf34fa255e655e264394af5a4456e84ff9a))
* **release:** 0.2.0-next.89 [skip ci] ([08551c3](https://github.com/radio-garden/react-native-audio-browser/commit/08551c3220719bf3a335ee6c80779523f2100fa5))
* **release:** 0.2.0-next.9 [skip ci] ([59850a9](https://github.com/radio-garden/react-native-audio-browser/commit/59850a9d015bc073323bcd330d9b14a87f0b369f))
* **release:** 0.2.0-next.90 [skip ci] ([dc50421](https://github.com/radio-garden/react-native-audio-browser/commit/dc5042164079ebd84b09d937244d8c103662a0c4))
* **release:** 0.2.0-next.91 [skip ci] ([0638a41](https://github.com/radio-garden/react-native-audio-browser/commit/0638a41d6aa5cdd1c128a4e23fa30bd164169a5e))
* **release:** 0.2.0-next.92 [skip ci] ([8a63210](https://github.com/radio-garden/react-native-audio-browser/commit/8a6321021e2a4632f5626c5de63d1bb600168b52))
* **release:** 0.2.0-next.93 [skip ci] ([c81630e](https://github.com/radio-garden/react-native-audio-browser/commit/c81630e0da84ec1c0d40826bfe272fd933686aa3))
* **release:** 0.2.0-next.94 [skip ci] ([2421ab3](https://github.com/radio-garden/react-native-audio-browser/commit/2421ab3692d600ff055fdff3447522924c74e0ce))
* **release:** 0.2.0-next.95 [skip ci] ([eb2eb36](https://github.com/radio-garden/react-native-audio-browser/commit/eb2eb36557f0b06e9f7cc85d05e02de76d596d42))
* **release:** 0.2.0-next.96 [skip ci] ([5cf9a03](https://github.com/radio-garden/react-native-audio-browser/commit/5cf9a0345e43033f6413d254dee824851e17152a))
* **release:** 1.0.0-next.1 [skip ci] ([40b1876](https://github.com/radio-garden/react-native-audio-browser/commit/40b1876fdbf5461f2e03a13087bfcf510d399515))
* scripts for the Kotlin and Swift verification commands ([70a06cc](https://github.com/radio-garden/react-native-audio-browser/commit/70a06cc7c0e8a93439085a863cef2447ae82f4b5))
* trim the comments the Cast work added ([24ec16d](https://github.com/radio-garden/react-native-audio-browser/commit/24ec16dc641c642e170f0d0e85c40795197d0146))
* upgrade to react-native 0.88 and nitro 0.37, regenerate specs ([b11069b](https://github.com/radio-garden/react-native-audio-browser/commit/b11069bd5182c7d86624df4b50cf05b35994fdc4)), closes [mrousavy/nitro#1232](https://github.com/mrousavy/nitro/issues/1232)
* vendor nitrogen 0.37.1 with only the Swift traversal fix (margelo/nitro[#1387](https://github.com/radio-garden/react-native-audio-browser/issues/1387)) ([8b76540](https://github.com/radio-garden/react-native-audio-browser/commit/8b76540543557cfeb4982222b383b9a1966785b5)), closes [margelo/nitro#1232](https://github.com/margelo/nitro/issues/1232) [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232) [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232)

## [1.0.0-next.1](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0...v1.0.0-next.1) (2026-11-18)

### ⚠ BREAKING CHANGES

* the `on*` emitters no longer have `lastValue`. Read the
matching getter (`getOutput`, `getQueue`, …) for the current value. The
favorite, queue-ended and metadata events have no getter: subscribe to them.
* **android:** remoteOutputs is an object with a flag per output;
remoteOutputs: true becomes remoteOutputs: {}.
* **android:** `OutputType` gains `'remote'`. Code that maps every
`OutputType` exhaustively (a `Record<OutputType, …>` or an exhaustive
`switch`) needs a case for it.
* `Section.subtitle` is removed. A section's view-all row
is titled by the `viewMoreTitle` browser option instead, and a section
with a `path` now gets that row at every `display`, not only grids.
* Section.style and Track.style are declaration blocks
(objects), not strings — 'rail' is now display: 'grid' with
gridWrap: false, and there is no string shorthand. Track.childrenStyle
is replaced by style.display on the browsable track.
Track.artworkCarPlayTinted is replaced by
style.artworkRendering: 'stencil'.
* `groupTitle` and `imageRow`/`ImageRowItem` are removed
from the Track model. Group tracks with `sections` on a resolved page
(`Section { title?, subtitle?, style?: 'list' | 'grid' | 'grid-row',
path?, children }`); a flat `children` list is still accepted as sugar
for one untitled section. Pages that used `imageRow` become sections
with `style: 'grid-row'`.
* onPlaybackActiveTrackChanged and onPlaybackQueueChanged
no longer fire when a track's favorited state changes in place. Consumers
reacting to favorite toggles must subscribe to onFavoriteChanged (or use
the useActiveTrack/useQueue hooks, which handle both).
* `FavoritesMatchMode` and `FavoriteConfig` are
removed — the `favorite` capability is `boolean` and `setFavorites`
ids are matched exactly against a track's identity (`id` when set,
falling back to `src`). Store favorites as the value you put in
`Track.id`. Set ids consistently across surfaces: a row carrying an
`id` no longer src-matches a track without one.
* the Track/ResolvedTrack/ImageRowItem field `url` is
now `path`, and `albumUrl`/`resolveAlbumUrl` are
`albumPath`/`resolveAlbumPath` — in both the TS API and the browse
JSON wire format. Update your types and rename the keys your browse
endpoints emit.
* **android:** `android.notificationButtons` is now
`android.remoteButtonLayout`, and its `backSecondary` / `forwardSecondary`
fields are gone — no Android surface ever rendered them. The type
`NotificationButtonLayout` is now `RemoteButtonLayout` and
`NotificationButton` is now `RemoteButton`; nothing in this path is
notification-specific, which is what disguised the bug. Buttons that
previously named a secondary slot should move to `overflow`.

All three fields of the layout are now required, so a layout always describes the whole arrangement — use
`undefined` for an empty position and `[]` for no overflow. Omit
`remoteButtonLayout` (or set it to `null`) to derive one from
capabilities.
* `Track.artwork` is `string | ArtworkVariants` rather than
`string`. Setting a URL is unchanged; reading the field now needs narrowing.
`artworkSource` is unaffected and stays a single resolved `ImageSource`.
* **errors:** `PlaybackError` gains a required `kind`, so code that
constructs one (fixtures, mocks) must be updated — it is output-only in the
public API, so reading it is unaffected. iOS `code` values change: two new
values, and failures that reported `failed-to-load`/`playback-failed` may now
report something narrower. `not-connected-to-internet` is preserved. Android
and web `code` values are unchanged.
* **queue:** setQueue(tracks, startIndex, startPositionMs) is now
setQueue(tracks, startIndex, startPosition) with the position in
seconds. Callers passing milliseconds must divide by 1000.
* **setup:** - autoUpdateNowPlaying setup option renamed to nowPlaying.
- keepSessionAliveOnError now defaults to true (Android matches iOS out of the
  box; pass false to opt back into session teardown on terminal errors).
- Wire types renamed: PartialSetupPlayerOptions → NativeSetupPlayerOptions,
  Partial{Android,IOS}SetupPlayerOptions → Native{Android,IOS}SetupOptions.
- In setup, ios.playbackRates replaces the flat iosPlaybackRates field.
- shuffle removed from AndroidUpdateOptions/AndroidOptions — it is player
  state, owned by setShuffleEnabled().
- Options (getOptions / onOptionsChanged) no longer carries repeatMode (use
  getRepeatMode()); android.ratingType is now optional; iosPlaybackRates added.
- RetryConfig.maxRetries is now optional — omit it to retry without an attempt
  cap, bounded only by maxRetryDurationMs.
- Removed: deprecated no-op autoUpdateMetadata, dead exports
  AndroidSetupPlayerOptions / IOSSetupPlayerOptions / PlayerOptions /
  FeedbackOptions, and the stale likeOptions doc examples.

Verified: vitest 64/64, tsc/oxlint clean, Android JVM suite 153/153, swift
test 391/391, example iOS app builds.
* **android:** display-time artwork is Track-first via a resolution registry
* **ios:** minimum iOS deployment target is now 16.0 (was 15.1).
* the browse-list detail line no longer falls back to `artist` when `subtitle` is empty — it shows `subtitle` only, and `artist` is reserved for the now-playing secondary line. Consumers that relied on `artist` appearing in browse rows should set `subtitle` instead.
* the `favorite` capability now defaults to `false` (was
`true`). Apps that relied on the default now-playing heart must opt in with
`updateOptions({ capabilities: { favorite: true } })`.

### Features

* add a `timeout` NavigationError code; route the browse watchdog through it ([5d89039](https://github.com/radio-garden/react-native-audio-browser/commit/5d890390890e6a864a51c0a491f7e2c1d2937ef3))
* add ArtworkRequestConfig.nowPlayingUrlTemplate (now-playing-only) ([c2831c6](https://github.com/radio-garden/react-native-audio-browser/commit/c2831c66205c653d9f930c3069c9cfeb0f9a020c))
* add carPlayLoadingTitle for CarPlay loading screens ([fdce2f3](https://github.com/radio-garden/react-native-audio-browser/commit/fdce2f3610677820e3cc2d9a95991fd60c155e80))
* add getBrowserConfiguration() to read back the public-shape config ([a0d6ff5](https://github.com/radio-garden/react-native-audio-browser/commit/a0d6ff5bc48f2175d5a88c165256459eaa67a46e))
* add getTimedMetadata() and useTimedMetadata() ([9b6cc20](https://github.com/radio-garden/react-native-audio-browser/commit/9b6cc20812e460d3e98a04221450989fe5963df8))
* add gridTile 'image', the ImageGridElement family ([9d1eb70](https://github.com/radio-garden/react-native-audio-browser/commit/9d1eb7089fafbda6983e8c89772c7ae4a7617ed5)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* add invalidateAllContent and run request.transform for browse ([4f265b1](https://github.com/radio-garden/react-native-audio-browser/commit/4f265b14ca92c699a4912ec08c97a61d09d7e5ad))
* add seekToLiveEdge() playback primitive ([b380fd2](https://github.com/radio-garden/react-native-audio-browser/commit/b380fd26648ef21e6fc09f52028481cb1b931241))
* add Track.request per-track request override (type + codegen) ([6f33e44](https://github.com/radio-garden/react-native-audio-browser/commit/6f33e4434e42402866cef065528d23009739b64f))
* album joins the now-playing render pipeline (NowPlayingUpdate.album) ([f010ac0](https://github.com/radio-garden/react-native-audio-browser/commit/f010ac0d77262b43c4a580eefa1e85bbc39334d6))
* allow artwork to differ between light and dark appearances ([db05df3](https://github.com/radio-garden/react-native-audio-browser/commit/db05df311fcc4d5451021fc55a78c17646e30273))
* allow browser config callbacks to return sync or async ([9b0f045](https://github.com/radio-garden/react-native-audio-browser/commit/9b0f0455d47dc2e22b14a6185d8371d80e92754d))
* allow media.resolve to return sync or async (RequestConfig | Promise<RequestConfig>) ([89ec484](https://github.com/radio-garden/react-native-audio-browser/commit/89ec4846dd57df708142ec2160d9264d6ec22f4b))
* **android:** add RatingFavorites helper mapping heart rating to favorite intent ([88cafaf](https://github.com/radio-garden/react-native-audio-browser/commit/88cafaf7c89bb2f15045412d6513f1ff48fb0c79))
* **android:** add StuckRecoveryPolicy recovery cap for stuck-player recovery ([8c77bdc](https://github.com/radio-garden/react-native-audio-browser/commit/8c77bdcf767d880cef43e4039b42e2da9ded5716))
* **android:** ArtworkUris token-based content URI build/parse ([6877f43](https://github.com/radio-garden/react-native-audio-browser/commit/6877f43430c99b787e2fb47f48cfa8f2bc2cfacb))
* **android:** BrowseArtworkRegistry (plain-data token store for the artwork provider) ([bbd1c1d](https://github.com/radio-garden/react-native-audio-browser/commit/bbd1c1d26a64174c5b56760f31ef3b5f1c95f70a))
* **android:** chase missing intermediate certs via AIA ([421faaf](https://github.com/radio-garden/react-native-audio-browser/commit/421faafde7ec260e651643d857214eee77aef8cb))
* **android:** CoilArtworkLoaderHolder (process-wide provider deps, identity-guarded clear) ([9f690a0](https://github.com/radio-garden/react-native-audio-browser/commit/9f690a09860f603af6eb6f29b14b1c5336016971))
* **android:** exported token-gated ArtworkContentProvider with bounded streaming + LRU ([a0d70d7](https://github.com/radio-garden/react-native-audio-browser/commit/a0d70d710449738ed32bc65d69955c107b7bb32b))
* **android:** flatten sections at the Media3 boundary ([ddd3e77](https://github.com/radio-garden/react-native-audio-browser/commit/ddd3e77616bd0bdbfaec73e6c496a1831c5655a4)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **android:** let a live-only app turn off media3's periodic position update ([f523e83](https://github.com/radio-garden/react-native-audio-browser/commit/f523e83277d15bba94200bada1686360a05af573))
* **android:** play on Cast devices selected in the Output Switcher ([f53b9e0](https://github.com/radio-garden/react-native-audio-browser/commit/f53b9e005099506a417316706df8c1f84c547940))
* **android:** play on Sonos rooms selected in the Output Switcher ([7be7081](https://github.com/radio-garden/react-native-audio-browser/commit/7be7081a253378c8a51a85ed5681f304d7f6ceed))
* **android:** playback interval tick manager + wiring ([3d43784](https://github.com/radio-garden/react-native-audio-browser/commit/3d43784e9c9f192fd44d5153f5f1053e478f6de4))
* **android:** re-resolve media URL on retry to refresh expired tokens ([d26f972](https://github.com/radio-garden/react-native-audio-browser/commit/d26f9729d40703efa3216172fba9abe20ce06fcc))
* **android:** real car-connection signal; unify API as isCarConnected ([4dbd5f8](https://github.com/radio-garden/react-native-audio-browser/commit/4dbd5f8608be3095b4d6a356894ea7c99918440d))
* **android:** recover from StuckPlayerException with proof-of-life budget refill ([f186ea0](https://github.com/radio-garden/react-native-audio-browser/commit/f186ea0dfeb15eb36e80341d81434935802e7576))
* **android:** render the Browse Gate on Android Auto as a message tile ([3879e0e](https://github.com/radio-garden/react-native-audio-browser/commit/3879e0e08d3e1793ae28a39f0c21572e634f4dcc)), closes [androidx/media#2901](https://github.com/androidx/media/issues/2901)
* **android:** report a remote output selected in the Output Switcher ([17254c8](https://github.com/radio-garden/react-native-audio-browser/commit/17254c814de3007971da96b86c86a0ced1b4b676))
* **android:** resolve now-playing artwork from nowPlayingArtwork ({id} token) ([51228dd](https://github.com/radio-garden/react-native-audio-browser/commit/51228dd3db2ba0acb2826d16057e49c02ddc530c))
* **android:** route Assistant heart rating to favorites via RatingFavorites ([d7ec342](https://github.com/radio-garden/react-native-audio-browser/commit/d7ec342d3dcfe1cf92a5652d208f12e62dfce6d6))
* **android:** route browse-delivery (children/item/search) artwork through the content provider ([f3a9d63](https://github.com/radio-garden/react-native-audio-browser/commit/f3a9d63564fac5189bff845ae7b29d02e6892b3f))
* **android:** serve an empty browse level or search as an empty-content tile ([a58c2a7](https://github.com/radio-garden/react-native-audio-browser/commit/a58c2a7200f988ea95f64bfd14acfe25edf43716))
* **android:** surface browse errors in Android Auto ([4560e5a](https://github.com/radio-garden/react-native-audio-browser/commit/4560e5a1107b724606431ef52c41cd8e3a1deda3))
* **android:** TrackFactory.toBrowseMediaItem (content:// for http(s), passthrough otherwise) ([78e5af2](https://github.com/radio-garden/react-native-audio-browser/commit/78e5af27f3528ad3196e9950ec77d82f4bea5fca))
* **android:** trim mode to verticals + always-unknown reference; serialize reference=my (all platforms) ([9560353](https://github.com/radio-garden/react-native-audio-browser/commit/9560353c8bc62784966e1c2b46c39fd261b1e44a))
* **android:** wire artwork provider holder/registry/scope lifecycle in Service ([9d35895](https://github.com/radio-garden/react-native-audio-browser/commit/9d35895c9af07c41fab73bf26264e68270b187b2))
* Browse Gate (full-page external-surface gate) + CarPlay connection state ([5e684aa](https://github.com/radio-garden/react-native-audio-browser/commit/5e684aa5b3e1c701e4e13d6df99bd2a00bcf094a))
* **browse:** image rows expand to a grid group on Android Auto; url-less rows are pure previews ([1a421ec](https://github.com/radio-garden/react-native-audio-browser/commit/1a421ec8e633bd192c639d272edfd49ec28b5adc))
* **browse:** playable image-row thumbnails via ImageRowItem.src ([53f29b5](https://github.com/radio-garden/react-native-audio-browser/commit/53f29b5b091830b984538b0a17541da7e639a648))
* **browser/android:** carry request/browse resolvers in BrowserConfig ([e81801e](https://github.com/radio-garden/react-native-audio-browser/commit/e81801e12c3fe75c54bf68ac6b18ec3ff8f1e9b1))
* **browser/android:** resolve request/browse thunks once per generation, cached ([21cb0dd](https://github.com/radio-garden/react-native-audio-browser/commit/21cb0ddba1733e47f621b61365d33f01efe69886))
* **browser/ios:** carry request/browse resolvers in BrowserConfig ([80e3469](https://github.com/radio-garden/react-native-audio-browser/commit/80e346936fd55e00672907899cf3e358ddf1b6f6))
* **browser/ios:** resolve request/browse thunks once per generation, cached ([7bad573](https://github.com/radio-garden/react-native-audio-browser/commit/7bad5733306cf7c8c26ec1a08a30715793fd7100))
* **browser/web:** resolve request/browse thunks once per generation, cached ([269d75f](https://github.com/radio-garden/react-native-audio-browser/commit/269d75fb8a1016861965aa49ab1815061553f935))
* **browser:** add RequestConfigResolver and widen request/browse layers ([9eca4f7](https://github.com/radio-garden/react-native-audio-browser/commit/9eca4f714b4d2ae39631758d28d4f3b2ccee9743))
* **browser:** lower request/browse resolver union into native sibling fields ([84f030d](https://github.com/radio-garden/react-native-audio-browser/commit/84f030dc22b073dd8006fd7cd20555dbf8c667a4))
* **browse:** scope queue expansion to the tapped section ([d624fe1](https://github.com/radio-garden/react-native-audio-browser/commit/d624fe1a918d21cc6e1b4d20a4044aa24e26c9fe)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **car:** match the now-playing row indicator by stable track id ([e13cf57](https://github.com/radio-garden/react-native-audio-browser/commit/e13cf5738b2df47c9afbd872e5389bc3c6b1efdc))
* **carplay:** configurable list playing-indicator location ([8efd51c](https://github.com/radio-garden/react-native-audio-browser/commit/8efd51c084082e6c93e6573776ae26c35738d08c)), closes [#92](https://github.com/radio-garden/react-native-audio-browser/issues/92)
* **carplay:** gate page as centered empty-view text + nav-bar button ([196135a](https://github.com/radio-garden/react-native-audio-browser/commit/196135a3f68da0a83511cb4a65f14bbb1595e548))
* **carplay:** gate page as row-less enhanced header with titled CPButton ([b4fd6c9](https://github.com/radio-garden/react-native-audio-browser/commit/b4fd6c9f02e705a5fe445fbc286cbbe97f9718f8))
* classify now-playing stalls as buffering vs offline + reconnect on restore ([bf7f3f1](https://github.com/radio-garden/react-native-audio-browser/commit/bf7f3f1b91d145648cb542357eca6fd45850f35a))
* configurable favorites match mode, favorite as the single switch ([a3203a3](https://github.com/radio-garden/react-native-audio-browser/commit/a3203a3ea8f59dc37be6408433bfb4c6597e5ed9))
* dev-mode validation warnings for browser configuration ([c0998d1](https://github.com/radio-garden/react-native-audio-browser/commit/c0998d15331505ff6cfeaa8a8280d4c260b3658e))
* **errors:** classify playback failures into a cross-platform kind ([caaf655](https://github.com/radio-garden/react-native-audio-browser/commit/caaf6556e182beb428dfbb5867dec5a46901db78))
* **errors:** surface classified playback failures while retrying ([7be7c90](https://github.com/radio-garden/react-native-audio-browser/commit/7be7c90e9b6080b7c1754708d8b08c68679aa63d))
* **example:** add the style lab ([43be533](https://github.com/radio-garden/react-native-audio-browser/commit/43be5336260be6760683c2741af04cc77322a382)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* export getTrackIdentity ([407533e](https://github.com/radio-garden/react-native-audio-browser/commit/407533e15a903704c58c6c790e668f30a28c8680))
* fade out the sleep timer before pausing ([afa5dc4](https://github.com/radio-garden/react-native-audio-browser/commit/afa5dc4f203f26c23268afb0909e2ae9a8e287b6))
* **gate:** nitro spec + gate.ts (overloads, resolver mapping, onGate, built-in fallback) ([6c8e81c](https://github.com/radio-garden/react-native-audio-browser/commit/6c8e81cd8f9d645d863bc181501efae708cc3d57))
* give handleTrackLoad the start position a controller asks for ([a5b5961](https://github.com/radio-garden/react-native-audio-browser/commit/a5b596128b47869099c6d8519f1d60e18675f11f))
* gridTile card and condensed — the tile-family style vocabulary ([77cd1c1](https://github.com/radio-garden/react-native-audio-browser/commit/77cd1c107c9f1d6b2f08750411323a646d920816))
* imageShape and accessorySymbol — inherited style item properties ([b39cd7a](https://github.com/radio-garden/react-native-audio-browser/commit/b39cd7ad42007a205d26fe926403c2b544dee64c))
* **ios:** add playback-stalled to cross-platform error vocabulary ([293a23f](https://github.com/radio-garden/react-native-audio-browser/commit/293a23f4a835ef33e13e5682871a75276ce97441))
* **ios:** apply nowPlayingUrlTemplate on the now-playing artwork path ([88f64dc](https://github.com/radio-garden/react-native-audio-browser/commit/88f64dc18309e7839c1970c96e3a3ced2e20316c))
* **ios:** consolidate iOS player-UI options under ios update bag (TS) ([29c8dfb](https://github.com/radio-garden/react-native-audio-browser/commit/29c8dfb4c687a94c1e1d9da1e8909b5876e658e8))
* **ios:** grey out next/previous when the queue has nowhere to skip ([7947f7f](https://github.com/radio-garden/react-native-audio-browser/commit/7947f7f3944164838704387c5ddc719f1ed81387))
* **ios:** implement the now-playing formatter ([b4dc460](https://github.com/radio-garden/react-native-audio-browser/commit/b4dc460ab0c89f4abb8c15b8e6e503af17e84eae))
* **ios:** map reference + mediaType verticals into SearchParams (+ wire serialization) ([a315ea8](https://github.com/radio-garden/react-native-audio-browser/commit/a315ea84c400f6803bb7bd0451fef43e11c63ce4))
* **ios:** media-services-reset recovery + AirPlay stall watchdog ([8e15525](https://github.com/radio-garden/react-native-audio-browser/commit/8e15525f909150d0567624915d27330279f936ba))
* **ios:** MediaIntentCriteria reference enum + mode-from-mediaType only ([a3e8458](https://github.com/radio-garden/react-native-audio-browser/commit/a3e84584d799e0952a63fb80feeec22a021aa1e9))
* **ios:** navigating to a tab's path selects that tab ([f7e91a5](https://github.com/radio-garden/react-native-audio-browser/commit/f7e91a523c69da1c11ce4a3a38e9f7928c25de70))
* **ios:** playback interval tick manager + wiring ([76d5c67](https://github.com/radio-garden/react-native-audio-browser/commit/76d5c67ac45413b2966f0784ed6068c98f060e62))
* **ios:** playback reliability — stall recovery, spurious-EOF guard, interruption filter ([1689087](https://github.com/radio-garden/react-native-audio-browser/commit/168908737b2a95addadfcaff2e9ce8433e356f38))
* **ios:** read CarPlay options + playbackRates from PlayerUpdateOptions ([ce7b075](https://github.com/radio-garden/react-native-audio-browser/commit/ce7b075af7231f90eefcc8d9bca22efe88d0264c))
* **ios:** refresh CarPlay now-playing buttons on updateOptions ([4e839ac](https://github.com/radio-garden/react-native-audio-browser/commit/4e839ac8eae63729098cf153cf170857a35c9546))
* **ios:** release the audio session on stop so other apps resume ([#60](https://github.com/radio-garden/react-native-audio-browser/issues/60)) ([7dbcc7f](https://github.com/radio-garden/react-native-audio-browser/commit/7dbcc7fdcc56173769114ae07d450fa2ea80775f))
* **ios:** render a plain wrapping grid as row elements ([38cb435](https://github.com/radio-garden/react-native-audio-browser/commit/38cb43508574580cf088187c9f6d4514f6ebd8a9)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* **ios:** render and scope pages from first-class sections ([15e116b](https://github.com/radio-garden/react-native-audio-browser/commit/15e116b32fa38c5d286764c63af9fddc332eeb2a)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **ios:** resolve now-playing artwork from config.nowPlayingArtwork ({id} token) ([309fe2a](https://github.com/radio-garden/react-native-audio-browser/commit/309fe2a2f0ba84fe8b9b9cbf943d54c63b5dcf01))
* **ios:** show CarPlay Now Playing instantly with metadata on track tap ([39e0184](https://github.com/radio-garden/react-native-audio-browser/commit/39e01845c9a1e97ae15084d50e33f6cb6f3b3b22))
* make FormattedNavigationError.message optional; drop hardcoded "Loading…" ([cee6532](https://github.com/radio-garden/react-native-audio-browser/commit/cee65328fe9710d688ba0b3ea4b6999ba176c1e9))
* model an empty browse result as a navigation error ([5a67a47](https://github.com/radio-garden/react-native-audio-browser/commit/5a67a47095d0909e97e697a831ebea3702b107e0))
* native flashNowPlaying/clearNowPlayingFlash (transient now-playing line) ([0e7d1a0](https://github.com/radio-garden/react-native-audio-browser/commit/0e7d1a0ff8c2bc29f217980daebcf5aee0ded1b0))
* now-playing formatter (autoUpdateNowPlaying) + keepSessionAliveOnError ([edc9530](https://github.com/radio-garden/react-native-audio-browser/commit/edc953042dfbd0c6e52b0a4b23eb45e8e4a2c2c6))
* onPlaybackActiveTrackChanged fires on transitions only ([a5e5c7d](https://github.com/radio-garden/react-native-audio-browser/commit/a5e5c7d02a2d293add63d35755d10ae2814912b2)), closes [#38](https://github.com/radio-garden/react-native-audio-browser/issues/38) [#42](https://github.com/radio-garden/react-native-audio-browser/issues/42) [#43](https://github.com/radio-garden/react-native-audio-browser/issues/43) [#44](https://github.com/radio-garden/react-native-audio-browser/issues/44)
* **output:** cross-platform audio output API + Android implementation ([51b66a6](https://github.com/radio-garden/react-native-audio-browser/commit/51b66a61c7b1cacf5ddf755b8d072a9a8db774ce))
* pass the request kind to formatNavigationError ([764e7bb](https://github.com/radio-garden/react-native-audio-browser/commit/764e7bb365fb5536a7f1d046ab007164513f14ca))
* pass the request kind to formatNavigationError ([765dc5c](https://github.com/radio-garden/react-native-audio-browser/commit/765dc5cffd460cd76a5bd65e80d70fbca485c25e))
* **player:** split the retry budget on whether the load ever played ([c39f0d8](https://github.com/radio-garden/react-native-audio-browser/commit/c39f0d89e7c7cf6d645cffdcb952239a88b5368b))
* **queue:** add getQueueVersion() ([47ee90c](https://github.com/radio-garden/react-native-audio-browser/commit/47ee90ce72c2f35c7aaaab67225b018d17f5d87b))
* **queue:** setQueue start position is now seconds ([e5309f9](https://github.com/radio-garden/react-native-audio-browser/commit/e5309f97cad24a6c094440b2964ab575bd8f0b15)), closes [#74](https://github.com/radio-garden/react-native-audio-browser/issues/74)
* **queue:** thread startIndex/startPositionMs through setQueue and start playback ([9df3143](https://github.com/radio-garden/react-native-audio-browser/commit/9df31436ce6670d9e81d763ef986dca4e614ecc4))
* rename the grid-row section style to rail ([17b688f](https://github.com/radio-garden/react-native-audio-browser/commit/17b688f40b7a3dc672378907ff83344c14f74bc7))
* rename Track.url to Track.path, albumUrl to albumPath ([5b7bbf3](https://github.com/radio-garden/react-native-audio-browser/commit/5b7bbf3dbe00e2f01e4dbe3aa0575244cec44a51))
* render now-playing from `artist`, browse-list line from `subtitle` ([7f8c427](https://github.com/radio-garden/react-native-audio-browser/commit/7f8c42713ae09ed95f116a44f211f69826fc7b68))
* replace Section.subtitle with a global viewMoreTitle option ([b7bbdea](https://github.com/radio-garden/react-native-audio-browser/commit/b7bbdea50ceb0970aed0e0b501afacf0992b3ccf))
* resolve every request kind through a layered request → kind → route chain ([601691d](https://github.com/radio-garden/react-native-audio-browser/commit/601691d68a6fe05652da0576e227883a893bc7ff))
* round-trip an opaque Track.id ([#47](https://github.com/radio-garden/react-native-audio-browser/issues/47)) ([cec53e0](https://github.com/radio-garden/react-native-audio-browser/commit/cec53e002402a0332ad943983610d04658eb4cf1))
* **search:** reshape SearchMode to container verticals + add reference axis (TS + codegen) ([05590f7](https://github.com/radio-garden/react-native-audio-browser/commit/05590f727fa0ee10313fdf073e6b693585ef74e2))
* Section replaces groupTitle adjacency and imageRow in the spec ([c73f91f](https://github.com/radio-garden/react-native-audio-browser/commit/c73f91fbb103d2cb0b46b8dc2bdc96e8e0d8bd73)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **setup:** atomic single-call setupPlayer — the full launch description on the wire ([80f24c0](https://github.com/radio-garden/react-native-audio-browser/commit/80f24c06bf4d383e70943a145019a37a974a7a38))
* **spec:** add onPlaybackInterval tick + setPlaybackIntervalEnabled ([b43bf30](https://github.com/radio-garden/react-native-audio-browser/commit/b43bf302c41a19a89cf4b70512a84cd7f37b2598))
* **stream-server:** add a DVR window to live HLS ([72e1a77](https://github.com/radio-garden/react-native-audio-browser/commit/72e1a771069e9a235fd0564bc3a7e3b51b7030ed))
* **stream-server:** add a slow live stream and live HLS with a dropped segment ([297d1b2](https://github.com/radio-garden/react-native-audio-browser/commit/297d1b2592befd9f5a4b4de60568995a4e7882be))
* style is a declaration block (TrackStyle / SectionStyle) ([ac9480c](https://github.com/radio-garden/react-native-audio-browser/commit/ac9480c89dc702d11e81677bb6f66115645d0f84)), closes [#132](https://github.com/radio-garden/react-native-audio-browser/issues/132)
* tappable album line on CarPlay Now Playing (albumUrl / resolveAlbumUrl) ([63721aa](https://github.com/radio-garden/react-native-audio-browser/commit/63721aa24cc61991572df98e4e4dd40580e51100)), closes [radio-garden/react-native-audio-browser#54](https://github.com/radio-garden/react-native-audio-browser/issues/54)
* the inert-declaration diagnostic — warn on style that can never render ([9f50e45](https://github.com/radio-garden/react-native-audio-browser/commit/9f50e4542e0e1bf71169be49f43e1c7f01f87428)), closes [#if](https://github.com/radio-garden/react-native-audio-browser/issues/if)
* track identity is id, falling back to src ([4889ca6](https://github.com/radio-garden/react-native-audio-browser/commit/4889ca60bbcd77aacbed9b09829eeb945d62ad43)), closes [#42](https://github.com/radio-garden/react-native-audio-browser/issues/42)
* **track:** add icyCharset for legacy-encoded ICY StreamTitle ([c0c342a](https://github.com/radio-garden/react-native-audio-browser/commit/c0c342a347da48e4bd6f0b99aff1899daabdef72)), closes [#145](https://github.com/radio-garden/react-native-audio-browser/issues/145)
* **ts:** single-call setupPlayer — launch options (capabilities, playWhenReady, repeatMode) in setup ([7982fdc](https://github.com/radio-garden/react-native-audio-browser/commit/7982fdc1f86052cf0df8de5524938b376311810c))
* **web:** mirror now-playing to the browser Media Session API ([ecbbdea](https://github.com/radio-garden/react-native-audio-browser/commit/ecbbdea00538abca011fe1bb3f3d73131c85a684))
* **web:** playback interval tick in web stub ([84beda8](https://github.com/radio-garden/react-native-audio-browser/commit/84beda83675f105caef637d2673961cc907500b5))
* **web:** resolve pages to sections and scope the queue to the tapped section ([192950f](https://github.com/radio-garden/react-native-audio-browser/commit/192950fad0776c0796705376602d00847fc6ee97))

### Bug Fixes

* a failed search rejects instead of resolving empty ([729afdf](https://github.com/radio-garden/react-native-audio-browser/commit/729afdf77508a349d3a7dd93f85016e9886ad2e0))
* **android, ios:** fix runtime and build failures with iOS and Android on modern versions of RN ([c78ab51](https://github.com/radio-garden/react-native-audio-browser/commit/c78ab513f3721f35a71fc76d16eed80e3ef4129d))
* **android,web:** four defects the iOS audit surfaced on the other platforms ([b5b2006](https://github.com/radio-garden/react-native-audio-browser/commit/b5b2006adfa239aefef710d919dd4b70f82fda95))
* **android:** a now-playing screen and browse tiles that Android Automotive OS can show ([649f4c4](https://github.com/radio-garden/react-native-audio-browser/commit/649f4c4c33c9613a60c7efcf55088bcd01db2264)), closes [#200](https://github.com/radio-garden/react-native-audio-browser/issues/200)
* **android:** actually run the teardown, and finish it ([d6299a5](https://github.com/radio-garden/react-native-audio-browser/commit/d6299a51a34c42eea8bc791a25d06a81e9012bd5))
* **android:** align the app's OkHttp modules with the OkHttp BOM ([5c0f6da](https://github.com/radio-garden/react-native-audio-browser/commit/5c0f6da712c4832a3204341c0f844ddf8a521099))
* **android:** announce the equalizer once an audio session exists ([fabca5c](https://github.com/radio-garden/react-native-audio-browser/commit/fabca5c5ae76ea3132c5315a3132df9cde64f62d))
* **android:** announce the phone speaker when a left remote output has no local reading ([cd09bfe](https://github.com/radio-garden/react-native-audio-browser/commit/cd09bfedd8d4db10e71d7ca8d1bb864991d95b58))
* **android:** answer without a player instead of throwing, as iOS does ([f975163](https://github.com/radio-garden/react-native-audio-browser/commit/f975163eb715de553c13922195e074fe23f5ba5e))
* **android:** apply a legacy controller's heart rating to the favorite ([2701281](https://github.com/radio-garden/react-native-audio-browser/commit/27012817da8ad789158ea3edc6eb4d71f8d8b8c5)), closes [#205](https://github.com/radio-garden/react-native-audio-browser/issues/205)
* **android:** artwork resolution registry lifecycle + header fallback ([1879d76](https://github.com/radio-garden/react-native-audio-browser/commit/1879d76c9206950e9de6e6c6ff77954fa3b403ff))
* **android:** ask for an open-ended range on a progressive read from the start ([e13c4b9](https://github.com/radio-garden/react-native-audio-browser/commit/e13c4b96b19e6429a394ca3eaed67bee2c91324c))
* **android:** bound artwork disk cache + reject failed PNG encode + trim load timeout ([cf282dd](https://github.com/radio-garden/react-native-audio-browser/commit/cf282dd37933eee605d0af4790e7ea2e12b2c591))
* **android:** bound the chase itself, not just each fetch ([6aa429e](https://github.com/radio-garden/react-native-audio-browser/commit/6aa429e5dc20e501a07b5083da15e3200ecfd3a8))
* **android:** bound the formatNavigationError hop ([00cecb1](https://github.com/radio-garden/react-native-audio-browser/commit/00cecb1b07ab738956beffdd21fe75fc01631e0b))
* **android:** build the player once per change of setup options ([b2c0e2d](https://github.com/radio-garden/react-native-audio-browser/commit/b2c0e2d4b780fa2d1e48bddf1faf8cea204dfac3))
* **android:** cap the AIA certificate fetch at 1 MiB ([fd770a7](https://github.com/radio-garden/react-native-audio-browser/commit/fd770a7280c2847159e99490eae7352d5a52fb71)), closes [PKCS#7](https://github.com/radio-garden/PKCS/issues/7)
* **android:** chase AIA only when the chain is actually missing something ([d9d7d6d](https://github.com/radio-garden/react-native-audio-browser/commit/d9d7d6d15ecae8df7d8903efbd560c20142a2fc6))
* **android:** clear the stream title when playback stops ([e62b475](https://github.com/radio-garden/react-native-audio-browser/commit/e62b4757e4926830a112f31f10d1f7c70d425554))
* **android:** continuous retry refill, teardown save leak, buffer defaults, audioOffload crash, cache re-setup ([67b3191](https://github.com/radio-garden/react-native-audio-browser/commit/67b3191a4efe484fea2f412b3ff20c8ac76d295c)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** converge intent semantics and natural-end event order with native ([5bc6298](https://github.com/radio-garden/react-native-audio-browser/commit/5bc62989de7d9cbbc72b8f5f2d24a650eb9395ca))
* **android:** correct stale JNI descriptor for the AudioBrowser hybrid ([0d7513c](https://github.com/radio-garden/react-native-audio-browser/commit/0d7513c597e831c13c5c1839fc94d942ff725151))
* **android:** dedupe favorite events from MediaSession ([#38](https://github.com/radio-garden/react-native-audio-browser/issues/38)) ([c3c29dc](https://github.com/radio-garden/react-native-audio-browser/commit/c3c29dc17469a17ce2a2815895e68a815b83a754))
* **android:** don't clobber the queue-end position reset ([716a686](https://github.com/radio-garden/react-native-audio-browser/commit/716a6863a37675e7c301869a61db3dacb8ca68d3)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** don't report a Sonos room that another app's provider serves ([17f9d5f](https://github.com/radio-garden/react-native-audio-browser/commit/17f9d5fceaadb16faece1f43c59831eed3ce919b))
* **android:** drop a browse that outlives invalidateAllContent, and re-resolve the tabs ([73fca08](https://github.com/radio-garden/react-native-audio-browser/commit/73fca08e85e7e8f05cbef730bdbe36d1c02efbbe))
* **android:** drop a connection failure report that a seek overtakes ([bc5cdb8](https://github.com/radio-garden/react-native-audio-browser/commit/bc5cdb8d8ef1ea25b59bfd3c8bf289c51a0d8e78)), closes [#311](https://github.com/radio-garden/react-native-audio-browser/issues/311)
* **android:** drop every caller header on a cross-origin redirect ([33f568e](https://github.com/radio-garden/react-native-audio-browser/commit/33f568eda7436cbf997b2737b6a1481e062b800f))
* **android:** drop play intent when playback ends naturally ([cf4b912](https://github.com/radio-garden/react-native-audio-browser/commit/cf4b912e16899f63c98b0aba088c972d82fa6a0d))
* **android:** drop the outgoing stream's metadata that lands after a track change ([0edef07](https://github.com/radio-garden/react-native-audio-browser/commit/0edef07599040c547c041a8c7bee6d1f18fd285b))
* **android:** emit stop() state change; exclude STOPPED from playing ([b8f28ac](https://github.com/radio-garden/react-native-audio-browser/commit/b8f28ac7a61c72f7cf6b000cd4ecc9576d30bea8))
* **android:** end a play-from-search when the service scope is cancelled ([36696da](https://github.com/radio-garden/react-native-audio-browser/commit/36696da11a03c3758b66d536907e213990cf11e5))
* **android:** end a waiting play-from-search on a task swipe while AudioBrowser is bound ([d09156a](https://github.com/radio-garden/react-native-audio-browser/commit/d09156abe1f914daaf49c3ee07aea7db37edc6f1))
* **android:** end the JS callbacks that have a fallback at a timeout ([12526d4](https://github.com/radio-garden/react-native-audio-browser/commit/12526d4938b47e9cb15686f8adb841e868164578))
* **android:** end the other JS-callback awaits when their caller is cancelled ([43138dc](https://github.com/radio-garden/react-native-audio-browser/commit/43138dc6d2256dc3848332076eb7d0db4298969f))
* **android:** expand image rows in search results ([b856d78](https://github.com/radio-garden/react-native-audio-browser/commit/b856d78ab81b7e23e51975536dc9402332149eca))
* **android:** expose request layer for now-playing artwork when no artwork config set ([071e0e9](https://github.com/radio-garden/react-native-audio-browser/commit/071e0e92ce35345ff32aa32bb8c308d6f043a880))
* **android:** fail load() on an invalid track instead of crashing ([2b9e869](https://github.com/radio-garden/react-native-audio-browser/commit/2b9e869cec89395eca16a78bac94fe9fca32a85a)), closes [#190](https://github.com/radio-garden/react-native-audio-browser/issues/190)
* **android:** fire the end-of-track sleep timer under repeat-track ([8848251](https://github.com/radio-garden/react-native-audio-browser/commit/884825152c7a617845a3727f6844123ffe40310d))
* **android:** fire the end-of-track sleep timer when a remote output ends a track ([f0dbe86](https://github.com/radio-garden/react-native-audio-browser/commit/f0dbe86049f87a6441ebf44640356765e313ae90))
* **android:** forward ICY response headers and harden stream recovery ([79dbbd1](https://github.com/radio-garden/react-native-audio-browser/commit/79dbbd17b9d2d7976dac16cebaab5d7a22560967))
* **android:** give handleTrackLoad the first index when a request leaves it unset ([b740920](https://github.com/radio-garden/react-native-audio-browser/commit/b74092024c4a6e3f928dc10e0aadd26f28566111))
* **android:** give no session to a client binding after a swipe's shutdown ([ad3d269](https://github.com/radio-garden/react-native-audio-browser/commit/ad3d2697cca84e69c670518b13dd020c3a779953))
* **android:** give the retry Wi-Fi lock a backstop and say what the focus hand-over leaves open ([1cff464](https://github.com/radio-garden/react-native-audio-browser/commit/1cff4640cf783741a88dfc5b4c9f84e926a419c1))
* **android:** give up offline within the recovery budget after a stuck player ([24e6d8d](https://github.com/radio-garden/react-native-audio-browser/commit/24e6d8d16339fc91f9de6899a696ccdd4b593aae))
* **android:** go foreground at once on a play-from-search or play-key start ([#181](https://github.com/radio-garden/react-native-audio-browser/issues/181)) ([c163526](https://github.com/radio-garden/react-native-audio-browser/commit/c163526262af59d98206b05cead45efdecc3ec42)), closes [#180](https://github.com/radio-garden/react-native-audio-browser/issues/180)
* **android:** guard post-gate artwork re-check open against concurrent prune (no uncaught FileNotFoundException) ([1f9e684](https://github.com/radio-garden/react-native-audio-browser/commit/1f9e68491e95c51c6ecfec4d7d2c71b3d51033bf))
* **android:** guard search against offline and re-run it when connectivity returns ([6e185d8](https://github.com/radio-garden/react-native-audio-browser/commit/6e185d83540e11234c9588fb7e01b83ed7b01a8e))
* **android:** hand back before a remote output goes, and report each Cast load's end once ([c44c4d9](https://github.com/radio-garden/react-native-audio-browser/commit/c44c4d9972ee2871f682a20d985513ca69e0fe94))
* **android:** harden Android Auto media session integration ([5c6959f](https://github.com/radio-garden/react-native-audio-browser/commit/5c6959f36b8a309490ada80e12cfd39d73e8a5bf))
* **android:** harden the AIA fetch against the server that supplied the URL ([d411c63](https://github.com/radio-garden/react-native-audio-browser/commit/d411c63bca29cdad7d1b00fca7ef3a24ada37c29))
* **android:** hold a setup() rebuild through a transient focus loss ([38aceed](https://github.com/radio-garden/react-native-audio-browser/commit/38aceed6e287f4e2c231fd9fcec3503c9c403cbb))
* **android:** hold audio focus while the retry loop waits to reconnect ([b65f133](https://github.com/radio-garden/react-native-audio-browser/commit/b65f13365b1da20bd0490554d5df7345fe168630))
* **android:** keep a Cast playing report that arrives before the item shows ([2e67eca](https://github.com/radio-garden/react-native-audio-browser/commit/2e67ecad26c098fd52abd427720f384fba35faf0))
* **android:** keep a Cast queue's duration, skips and play intent ([206e202](https://github.com/radio-garden/react-native-audio-browser/commit/206e2023bdbd3504367d8d396c4694b237ac072f))
* **android:** keep a Cast session's queue, errors and controls right ([bcf601e](https://github.com/radio-garden/react-native-audio-browser/commit/bcf601ed5b05031fbbe5132bd332ce22c08db500))
* **android:** keep a failed receiver check from stopping remote outputs ([4c46115](https://github.com/radio-garden/react-native-audio-browser/commit/4c461152ad508cfbc59d8fdc5dc62a83ebcbd7c2))
* **android:** keep a handleTrackLoad's seek when a controller starts a track ([802c1dd](https://github.com/radio-garden/react-native-audio-browser/commit/802c1dd4011efc4b6399e4a42b77d3955179332f)), closes [#273](https://github.com/radio-garden/react-native-audio-browser/issues/273)
* **android:** keep a recovered load's budget, and stay stopped when the network returns ([f75b843](https://github.com/radio-garden/react-native-audio-browser/commit/f75b8436aab2a7c6ef413eb9dfd69e3af7c6188c))
* **android:** keep a remote receiver's title for the outgoing item off the next one ([3238069](https://github.com/radio-garden/react-native-audio-browser/commit/3238069b42889990200f21e9941145b85b760cc6))
* **android:** keep a seek right after a load when remote outputs are on ([bf58217](https://github.com/radio-garden/react-native-audio-browser/commit/bf58217b037fe015ecf3850ec61be04429cc8907))
* **android:** keep a Sonos room's errors, stops, tracks and volume right ([f98d09e](https://github.com/radio-garden/react-native-audio-browser/commit/f98d09e4669ed7d7dcb5d84a30050defb6f78c51))
* **android:** keep a stream title posted before a stop off the stopped player ([3791cf1](https://github.com/radio-garden/react-native-audio-browser/commit/3791cf1d559244e3efed6cce9b4242e57ee9a57a)), closes [#270](https://github.com/radio-garden/react-native-audio-browser/issues/270)
* **android:** keep an ended queue ended on prepare() and a skip that doesn't move ([4809459](https://github.com/radio-garden/react-native-audio-browser/commit/48094597857f460670b5f9ad6c8374531522bab3))
* **android:** keep ENDED across a setup() rebuild, so play restarts ([a7ace3e](https://github.com/radio-garden/react-native-audio-browser/commit/a7ace3eca784dcbc330dd10e78aa04580bb684fb))
* **android:** keep the error state through a pause and clear it with an emptied queue ([e6b469e](https://github.com/radio-garden/react-native-audio-browser/commit/e6b469e04c37d1902b98f88229a19e1382a66319))
* **android:** keep the platform's hostname-aware trust path ([9c2f6fe](https://github.com/radio-garden/react-native-audio-browser/commit/9c2f6fe685f5cf6ca3a5c698ba073e78be4beab9))
* **android:** keep the player when the task is removed while AudioBrowser is bound ([6e53ad7](https://github.com/radio-garden/react-native-audio-browser/commit/6e53ad7c8b2e86f16f04bce132b17f9f0e66a9b6)), closes [#189](https://github.com/radio-garden/react-native-audio-browser/issues/189)
* **android:** keep the retry loop's give-up out of RetryMaskingTest's reconnect test ([5697ad0](https://github.com/radio-garden/react-native-audio-browser/commit/5697ad0c86bddf3ef3fa9fb9e99ad2e324284437)), closes [#295](https://github.com/radio-garden/react-native-audio-browser/issues/295)
* **android:** keep the saved position when the task is swiped away ([6b23deb](https://github.com/radio-garden/react-native-audio-browser/commit/6b23deba4bff817a982e4a9c6892c016c693bf34))
* **android:** keep the state of an idle engine across a setup() rebuild ([9afb3fc](https://github.com/radio-garden/react-native-audio-browser/commit/9afb3fc9dc6693b9b45aefdf2ba8b3b5c22c905c))
* **android:** leave a Sonos room alone once another app plays there ([46132a9](https://github.com/radio-garden/react-native-audio-browser/commit/46132a9112c91d71d5720bb4196e0bfea462c56b))
* **android:** leave MediaTransferReceiver to the host app ([f45eecd](https://github.com/radio-garden/react-native-audio-browser/commit/f45eecdc5db79f026de38ddd9a3ccfa5c3d08516))
* **android:** leave the current track alone when the queue changes on an idle engine ([681b6e0](https://github.com/radio-garden/react-native-audio-browser/commit/681b6e0c927a19d5a194fda46449a94cfe585f73))
* **android:** let a cancelled request config transform or resolve end ([fe1aacc](https://github.com/radio-garden/react-native-audio-browser/commit/fe1aacc909882015a653ddd958bdf1adfb56bb19))
* **android:** let a gate decision's cancelled caller see the cancellation ([0c7c9f3](https://github.com/radio-garden/react-native-audio-browser/commit/0c7c9f3efeb0f474f7c6af0bae2e4727061360a9))
* **android:** load an idle engine on setPlayWhenReady(true), as play() does ([63d327c](https://github.com/radio-garden/react-native-audio-browser/commit/63d327c3667c80baba8940b22521e2a19b5b8ee8))
* **android:** make a session stop a stop, and tell the session when the paused mask moves ([3e20f88](https://github.com/radio-garden/react-native-audio-browser/commit/3e20f88d320e3056c0fde486e8bdc608c6aa5891))
* **android:** make connectedService @Volatile ([6730f39](https://github.com/radio-garden/react-native-audio-browser/commit/6730f390e6f70e1bf4722bc2769b1a9c44e7601c)), closes [#138](https://github.com/radio-garden/react-native-audio-browser/issues/138)
* **android:** offer no seek bar for a live track ([9e0635f](https://github.com/radio-garden/react-native-audio-browser/commit/9e0635fe6d2f0c8030fd28f2f99149ec5aadd9b8))
* **android:** own the queue on this side while casting ([cb6837e](https://github.com/radio-garden/react-native-audio-browser/commit/cb6837ec87dd2139380b466afc119438cf814cbf))
* **android:** pass nowPlayingArtwork in default NativeBrowserConfiguration ([c124f52](https://github.com/radio-garden/react-native-audio-browser/commit/c124f522fe8005fc80d21498e8226c0707233f13))
* **android:** pause a live track with a DVR window in place ([d6072c1](https://github.com/radio-garden/react-native-audio-browser/commit/d6072c1ee9236dee4502c6525cb4912f2e4fa774))
* **android:** play on the phone when a remote output that failed hands back ([d736405](https://github.com/radio-garden/react-native-audio-browser/commit/d73640513bf2746c81d0729fc2ab5a8b8f0f150c))
* **android:** play the audio a connection delivered before its end surfaces ([7e01127](https://github.com/radio-garden/react-native-audio-browser/commit/7e01127551dc6016c4e6bfa73d609a2d2452a35c)), closes [#301](https://github.com/radio-garden/react-native-audio-browser/issues/301)
* **android:** play the next track after removing a failed one ([97fc6b5](https://github.com/radio-garden/react-native-audio-browser/commit/97fc6b519bed4d78f146223bba70593649481b9a))
* **android:** publish one button layout to every surface ([3463e27](https://github.com/radio-garden/react-native-audio-browser/commit/3463e2734484075e53cad156486f486c080a10aa)), closes [#107](https://github.com/radio-garden/react-native-audio-browser/issues/107)
* **android:** push commands to connected controllers, destroy sleep timer, intercept setPlayWhenReady ([1e9d43f](https://github.com/radio-garden/react-native-audio-browser/commit/1e9d43ffd2b9932bc0372f95495d076c3bce859f)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **android:** put the whole AIA fetch inside one budget ([d138342](https://github.com/radio-garden/react-native-audio-browser/commit/d13834204abe63744df242a882e3fe4a190a7624))
* **android:** queue-ended event fires for shuffled queues ([d0af950](https://github.com/radio-garden/react-native-audio-browser/commit/d0af95036feb5f8199f99823a3022511c80c4848)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** raise the rebuffer threshold only after a real underrun ([e5da73c](https://github.com/radio-garden/react-native-audio-browser/commit/e5da73c925d1adcd85b7ca9d3f2df0eaa1980ef2))
* **android:** ratings only with favoriting on, and a car favorite control for every track ([fdd2a6d](https://github.com/radio-garden/react-native-audio-browser/commit/fdd2a6d556f037492d656323fcb2b974f4c042be))
* **android:** re-decode ICY titles by their Latin-1 shape, not raw bytes ([ac960c8](https://github.com/radio-garden/react-native-audio-browser/commit/ac960c8c2c6679b18575647f29ee18f0fe630527))
* **android:** re-derive the playing state when setup() rebuilds the engine ([8f6a42b](https://github.com/radio-garden/react-native-audio-browser/commit/8f6a42b87b3f99c32583ee8f0fe5dd884dee0d50))
* **android:** re-setup caches, pause eager write, stale sleep timer, reset state ([2d823f6](https://github.com/radio-garden/react-native-audio-browser/commit/2d823f66d0c5033955c51537fda5ec2e3a6b43dc)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** read a transient audio focus loss as paused ([168d757](https://github.com/radio-garden/react-native-audio-browser/commit/168d7574f28075ed4fba1fa79a9d19bb34f6c555)), closes [#183](https://github.com/radio-garden/react-native-audio-browser/issues/183)
* **android:** reconnect a live stream that the server closes cleanly ([9d1c5f9](https://github.com/radio-garden/react-native-audio-browser/commit/9d1c5f9b68e5c89f71cbbcb77838928680607de7))
* **android:** refill the load-error retry window on healthy playback ([f726a7d](https://github.com/radio-garden/react-native-audio-browser/commit/f726a7ddb1c957f419cc2012d35cfdc5d0e51d66)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** reject setupPlayer when the service bind failed ([bf3d211](https://github.com/radio-garden/react-native-audio-browser/commit/bf3d211f803fc42b124259dbe68a0fa7d516e63c)), closes [#157](https://github.com/radio-garden/react-native-audio-browser/issues/157)
* **android:** release a live stream's source on pause ([a964078](https://github.com/radio-garden/react-native-audio-browser/commit/a9640780e5e6175d88ff727675271e8f8be41f0a))
* **android:** release everything dispose() registered ([40a07bb](https://github.com/radio-garden/react-native-audio-browser/commit/40a07bbb73416ee0d0486baaab83e63b229c691d))
* **android:** repeat modes don't end the queue; resumption info query is side-effect free ([1b86bb8](https://github.com/radio-garden/react-native-audio-browser/commit/1b86bb89f5899af15a7020bf104df49e7f68fbcf)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **android:** replay the track from its start on a play after a stop at its end ([91374d4](https://github.com/radio-garden/react-native-audio-browser/commit/91374d4e080becac9a2f84a8b63ff9eeb035f7da))
* **android:** report INVALID_STATE when a heart tap applies to nothing ([7d7af6e](https://github.com/radio-garden/react-native-audio-browser/commit/7d7af6ec9cb5088ba8305e1bf6244a52414c5b55))
* **android:** report online from the default network only ([e6633ea](https://github.com/radio-garden/react-native-audio-browser/commit/e6633ea9e25e3e3c26c21117b954840710e2e89c))
* **android:** Request-Config Layers carry the base path, matching iOS/web ([d439eb8](https://github.com/radio-garden/react-native-audio-browser/commit/d439eb88b39590b220f9fe6ea6cad7203d03566e))
* **android:** resolve configureBrowser JS-thread deadlock in default-path resolution ([5445e92](https://github.com/radio-garden/react-native-audio-browser/commit/5445e9283024451347c0727d36e541c4fb761d53))
* **android:** resolve init-order NPE in MediaSessionCommandManager ([7a0bbf3](https://github.com/radio-garden/react-native-audio-browser/commit/7a0bbf3213759c4a82b6cd1a3b204a96ece2a425))
* **android:** resolver-produced-nothing only clears artwork without an artwork URL ([4a41925](https://github.com/radio-garden/react-native-audio-browser/commit/4a419251cdd437f1f29f17cd1ef2ab5a29284542))
* **android:** restamp the heart rating when the favorite capability changes ([03c1680](https://github.com/radio-garden/react-native-audio-browser/commit/03c1680bcc2c783ec6b2c3db0d55f2ef37f8fdd7))
* **android:** restamp the queue's heart ratings in one replacement ([ea8a75c](https://github.com/radio-garden/react-native-audio-browser/commit/ea8a75c4718f05a343b3b02dc9da24b8c76bd910))
* **android:** retry in place a cached file of known length that fails going upstream ([01276d2](https://github.com/radio-garden/react-native-audio-browser/commit/01276d26a8d53d8fc684ad3cc77629ace2cc975b)), closes [#312](https://github.com/radio-garden/react-native-audio-browser/issues/312)
* **android:** run media resolve for every track the player plays ([03b895d](https://github.com/radio-garden/react-native-audio-browser/commit/03b895d420e97cd3b11abebcb6a2bdde042fd550))
* **android:** run the artwork transform on image-row items ([2d0f464](https://github.com/radio-garden/react-native-audio-browser/commit/2d0f4648a7affbccd7a988de3a3c6728a2ee227e))
* **android:** save the current position when the task is swiped away ([5404299](https://github.com/radio-garden/react-native-audio-browser/commit/540429933ddacb6dbb400c3b9c3f5326f3887740))
* **android:** save the position on teardown even when not playing ([e783625](https://github.com/radio-garden/react-native-audio-browser/commit/e783625673deed7c00844dafbb7eec9809e73521))
* **android:** say in the retry log that the delay can be skipped ([62b179b](https://github.com/radio-garden/react-native-audio-browser/commit/62b179b4cbc3d09a5da996ce4b8194ea2dbfb590))
* **android:** send a Sonos room a track as a file, so it knows its length ([1ae2ee0](https://github.com/radio-garden/react-native-audio-browser/commit/1ae2ee01a690a9e48b1496e814dd71472e1f1aa6))
* **android:** send Previous and Next as the standard skip actions ([f0d0122](https://github.com/radio-garden/react-native-audio-browser/commit/f0d01225387268ac82da429fc5bcb573663d68f1))
* **android:** send SessionError alongside Android Auto browse-error tiles ([d3656c3](https://github.com/radio-garden/react-native-audio-browser/commit/d3656c3315bff393d26f0bb98e3882492a7e2483)), closes [androidx/media#2901](https://github.com/androidx/media/issues/2901)
* **android:** serve a car browse only once the browser is configured ([2660962](https://github.com/radio-garden/react-native-audio-browser/commit/2660962a88996941dd00522679b5a5e652dd0537))
* **android:** serve and report only this app's own remote output routes ([124d78b](https://github.com/radio-garden/react-native-audio-browser/commit/124d78b5ee25d1c63f2188fb389f06a1d086fc51))
* **android:** serve browse artwork as seekable file FDs (fix pipe FD-leak, permit-wedge, re-encode; bound concurrency) ([1d94bcf](https://github.com/radio-garden/react-native-audio-browser/commit/1d94bcfc9337712655519324f6c935c6e649b761))
* **android:** settle every promise after dispose and on a dead binding ([0599c7e](https://github.com/radio-garden/react-native-audio-browser/commit/0599c7e92b68ada3e866dcef5bb69fa3dc0b8a7b))
* **android:** settle every setupPlayer that waits for the service ([ee99afe](https://github.com/radio-garden/react-native-audio-browser/commit/ee99afec7976b4a3c77e6deea7f179ef51635194))
* **android:** settle the session after a give-up, keep the device awake and count any network with internet as online during a reconnect wait ([38359ff](https://github.com/radio-garden/react-native-audio-browser/commit/38359ff78db897e82c56f56c31f9bbdb9bbd9d65))
* **android:** show a stream's title again after a stop and play ([c789b86](https://github.com/radio-garden/react-native-audio-browser/commit/c789b8632c9d13ef812c3cf6967e1be4e059f60e))
* **android:** show the session an ended queue on an idle engine as ended ([bd30a8e](https://github.com/radio-garden/react-native-audio-browser/commit/bd30a8ef37c39cb2118ec0e8a01cf87373035f36))
* **android:** stale formatter result no longer overwrites an active flash ([61e9aa7](https://github.com/radio-garden/react-native-audio-browser/commit/61e9aa7092fc8ba5e6a793ae1d5e67fd96497094))
* **android:** stay paused when a load fails while paused ([fc938ba](https://github.com/radio-garden/react-native-audio-browser/commit/fc938ba0f83f90f246408dff6429912a9bd14d35))
* **android:** stay paused when a pause lands during a retry ([d208301](https://github.com/radio-garden/react-native-audio-browser/commit/d20830102e288d7fa3f723e66bfeb1578fbeca86))
* **android:** stop a crafted AIA extension from hanging the handshake ([cba13ea](https://github.com/radio-garden/react-native-audio-browser/commit/cba13eac0a6c06b5d746a80df638a1aa8a4f6f39))
* **android:** stop logging request and response bodies in release ([a70f611](https://github.com/radio-garden/react-native-audio-browser/commit/a70f611691ad73bd191cdbb6b7580ecae39a25ae))
* **android:** stop playback on a task swipe while Bluetooth is on ([143c41f](https://github.com/radio-garden/react-native-audio-browser/commit/143c41f7e5ae2d6ed35b76c06c98902851dcdf6f))
* **android:** stop re-sending media headers across a redirect ([3318f0f](https://github.com/radio-garden/react-native-audio-browser/commit/3318f0feaf3b4074c67d59673ebb924480ddd221))
* **android:** stop reporting a left remote output when the local reading is empty ([d35170c](https://github.com/radio-garden/react-native-audio-browser/commit/d35170ce090055c541550c9cb3969dd08468fcea))
* **android:** stop sleeping 300ms on the JS thread in reset() ([c326970](https://github.com/radio-garden/react-native-audio-browser/commit/c3269707c2bcee805be4b95a09528b6cf7f2e19a)), closes [#96](https://github.com/radio-garden/react-native-audio-browser/issues/96)
* **android:** stop telling the session the same state, queue and position on each reconnect ([588a83e](https://github.com/radio-garden/react-native-audio-browser/commit/588a83e3a4e95cd69531cf20581b0d148c4521ac))
* **android:** tear down artwork provider scope before player.destroy() on all paths ([dca7e42](https://github.com/radio-garden/react-native-audio-browser/commit/dca7e4233b8ebe1dfdec2c021eec3201c31a16cf))
* **android:** tell a Sonos room's own stream by the URI it was sent ([06c7845](https://github.com/radio-garden/react-native-audio-browser/commit/06c784516317952c3ae4619f3ad2a0672bd50f37))
* **android:** tell the session when a stop leaves a terminal error ([d74eb38](https://github.com/radio-garden/react-native-audio-browser/commit/d74eb3898457be7e49484bf7b95d50c192d82f2a))
* **android:** thread the chase deadline through every fetch ([8ca7e48](https://github.com/radio-garden/react-native-audio-browser/commit/8ca7e48328934f89f90c604ab86c8f82dc39ca0f))
* **android:** time out a play no remote output reports playing ([63101b2](https://github.com/radio-garden/react-native-audio-browser/commit/63101b208d93b7067c9f9a5db31a6ec3b605c78d))
* **android:** time out only an item a remote output never starts, and end on removing the last ([b23d2b1](https://github.com/radio-garden/react-native-audio-browser/commit/b23d2b1fbc5970d88c4c2dccf3bc71b8a50a8717))
* **android:** unregister the system volume receiver on dispose ([c8f88f5](https://github.com/radio-garden/react-native-audio-browser/commit/c8f88f5a857449cdcffdfe6fd22a7fd611742c1c))
* **android:** use onPlaybackResumption(isForPlayback) to avoid network at boot ([f1968e3](https://github.com/radio-garden/react-native-audio-browser/commit/f1968e3d97cfe0eff83d579e87c496ec1bc99cc0))
* **android:** use per-call unique temp file for artwork cache writes (close concurrent-producer race) ([f514e5a](https://github.com/radio-garden/react-native-audio-browser/commit/f514e5a7857c52a3f29d3d3bbe99cef519ee77fa))
* **android:** warn when remote outputs are on without MediaTransferReceiver ([b34e65d](https://github.com/radio-garden/react-native-audio-browser/commit/b34e65d70a6476329046c57ae4bbc9992f90adcc))
* **android:** word every Android Auto tile through formatNavigationError ([eaf209e](https://github.com/radio-garden/react-native-audio-browser/commit/eaf209e273c78351db71ed0e73ece45c47b72dbf))
* **api:** setQueue should not start playback ([328bb54](https://github.com/radio-garden/react-native-audio-browser/commit/328bb5470a9de5cb4881baec3b01c6430e7f72c4))
* **apps:** drop the track title from browse row keys ([6d906a9](https://github.com/radio-garden/react-native-audio-browser/commit/6d906a9998f1aabc4f866baa05328d3076dab96e))
* **browse:** abort queue expansion when the tapped id is gone ([c91c2c6](https://github.com/radio-garden/react-native-audio-browser/commit/c91c2c641856f2470bdcdc20bbc9ab87e9f6f5e1))
* **browse:** exempt image-row tracks from the url/src child validation ([2b1515b](https://github.com/radio-garden/react-native-audio-browser/commit/2b1515ba09ce13394eebcc9651aac72e61dbb210))
* **browser/android:** apply resolved request layer to media, artwork, and search ([0896310](https://github.com/radio-garden/react-native-audio-browser/commit/08963103fb5702cdc1b701a296f10abef7a0d386))
* **browser/ios:** apply resolved request layer to media and artwork too ([0b05f8b](https://github.com/radio-garden/react-native-audio-browser/commit/0b05f8bd4448e1e3643d13fc81d75ecd097242b0))
* **browser/ios:** pass requestResolver/browseResolver to default config init ([7838dbd](https://github.com/radio-garden/react-native-audio-browser/commit/7838dbd8fed40b2abe93cef4d09fa7d1c0c9b3b2))
* **browser/web:** apply resolved request layer to artwork and tabs too ([2b19f04](https://github.com/radio-garden/react-native-audio-browser/commit/2b19f0497cadc4d597a029727dbdc208d7ee9306))
* **browser/web:** retry on resolver rejection; tidy docs and async test ([1aaef03](https://github.com/radio-garden/react-native-audio-browser/commit/1aaef032f51fab0baf3f9e365143ff8b252e6b18))
* **build:** declare the emitted declarations CommonJS ([2307144](https://github.com/radio-garden/react-native-audio-browser/commit/230714404944a52dee36722750bda127408f01f1))
* **carplay:** clamp now-playing buttons to the template cap; guard empty image rows ([b1d3388](https://github.com/radio-garden/react-native-audio-browser/commit/b1d33889fe9899dc0670afcc60fb36520c0d56e2)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** downsample list artwork to the car display scale ([855ee9d](https://github.com/radio-garden/react-native-audio-browser/commit/855ee9d653598855cd6cddadabec7e94169b0883)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** exception-safe template-stack mutations; pop now-playing to front ([4012b61](https://github.com/radio-garden/react-native-audio-browser/commit/4012b6143126084c10ab0dec36605489a2fc00ca)), closes [radiogarden/mono#3306](https://github.com/radiogarden/mono/issues/3306)
* **carplay:** gate page renders message as enhanced section header above the button row ([f70b20f](https://github.com/radio-garden/react-native-audio-browser/commit/f70b20f8fb8c9297f6152b08a955c46823feb710))
* **carplay:** gate pages must be CPListTemplates, not CPInformationTemplates ([dfa5d4d](https://github.com/radio-garden/react-native-audio-browser/commit/dfa5d4d0e49e9592560859a98707dbcff5a8a954))
* **carplay:** guard the template-stack depth limit in safePush ([957b960](https://github.com/radio-garden/react-native-audio-browser/commit/957b96048f79f6afa632d045a8e4b996f1611222))
* **carplay:** remove default tab images ([5a5750d](https://github.com/radio-garden/react-native-audio-browser/commit/5a5750dd78337047420cae5fb4af46960565daa1))
* **carplay:** render placeholders and the favorite glyph at car sizes ([f970ebd](https://github.com/radio-garden/react-native-audio-browser/commit/f970ebd18e20a9c38a911296492ac9754de6ebf2)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** render sections in source order ([642048b](https://github.com/radio-garden/react-native-audio-browser/commit/642048bf088c3427c6a0dbba884f2e533a144941))
* **carplay:** render the loading hint at subtitle size ([436ad81](https://github.com/radio-garden/react-native-audio-browser/commit/436ad814db5eb596b62abf8c9736648167d71c5c))
* **carplay:** show the empty-content page when tabs empty out at runtime ([a029336](https://github.com/radio-garden/react-native-audio-browser/commit/a029336dc8f08fee25077ae522df5f61ec766426)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** text-only gate header button via transparent placeholder image ([21cba7d](https://github.com/radio-garden/react-native-audio-browser/commit/21cba7d5d39069ce30113f3618b138429214201c))
* **ci:** fetch all branch refs in release workflow for semantic-release ([9e15592](https://github.com/radio-garden/react-native-audio-browser/commit/9e1559288da54537a866b388117af695ac4bcc9c))
* **ci:** make the SwiftFormat version pin actually take effect ([577f138](https://github.com/radio-garden/react-native-audio-browser/commit/577f138958aad36afd74c5ea248e01c424ea6b95))
* clarify children is optional in unclassifiable-route warning ([0e3247d](https://github.com/radio-garden/react-native-audio-browser/commit/0e3247d6c25f6043062653b514f0edf5edadfced))
* classify artwork-only RouteConfig and sparse request configs correctly ([270dc54](https://github.com/radio-garden/react-native-audio-browser/commit/270dc54838af8353c27909cefd4474028f686cde))
* clear the previous track's now-playing state before the track change event ([9d2fb87](https://github.com/radio-garden/react-native-audio-browser/commit/9d2fb874a73b5f6cdef615f74c2cd0d549182500))
* complete regenerated bindings for setSleepTimer fadeDuration ([872c265](https://github.com/radio-garden/react-native-audio-browser/commit/872c2656342f692a6d7e2e25b52b3dd429437088))
* drop a page in flight across invalidateContentCache of its path ([831249b](https://github.com/radio-garden/react-native-audio-browser/commit/831249bb9c3f8db6d21bdba3d456b6fd6be4109a))
* drop stale JS callbacks when the runtime reloads ([d841d55](https://github.com/radio-garden/react-native-audio-browser/commit/d841d558d02b8f96a01d3e9fc505515668f9b06e)), closes [mrousavy/nitro#1481](https://github.com/mrousavy/nitro/issues/1481)
* **example:** Android Studio builds find node via NODE_BINARY ([9a21cc9](https://github.com/radio-garden/react-native-audio-browser/commit/9a21cc9d82200f26cf4634a8cf3160237a0ac68c))
* **example:** build the Android release variant on React Native 0.88 ([d59d829](https://github.com/radio-garden/react-native-audio-browser/commit/d59d8299533a0d0fd2c8f09ad8a8fef57d7ed6ed)), closes [#218](https://github.com/radio-garden/react-native-audio-browser/issues/218)
* **gate-android:** atomic gate-state snapshot, fail-closed on resolver error ([b0d59ad](https://github.com/radio-garden/react-native-audio-browser/commit/b0d59ada9b4bf5b197345cfeeb5a70520d30bbd1))
* **gate-android:** conform to button-less NativeGate spec ([223b095](https://github.com/radio-garden/react-native-audio-browser/commit/223b095b4cb974711d03c9a0bb43f281aeb0a4cc))
* **gate-ios:** fail-closed on resolver error, serialize tab-bar builds, doc fixes ([0a6ab0e](https://github.com/radio-garden/react-native-audio-browser/commit/0a6ab0eb3e8dfc46c606bea8a701e6ea430667f8))
* **gate-ios:** remove gate button, fail-closed init default, generation token covers clear ([26327f6](https://github.com/radio-garden/react-native-audio-browser/commit/26327f6687392eeb5a3cdbc18ceb22ccc485123c))
* **gate:** rip out gate button entirely; TS hardening; web fail-closed default + codegen ([447363e](https://github.com/radio-garden/react-native-audio-browser/commit/447363eadc8a35ddb20baae46527c61ef26f0e45))
* getNowPlaying and onNowPlayingChanged carry the formatter's lines ([ec69560](https://github.com/radio-garden/react-native-audio-browser/commit/ec695609c8ff1e78fac835472d02e807ddbe5c87)), closes [#178](https://github.com/radio-garden/react-native-audio-browser/issues/178)
* hooks read the current value, not the last event, and iOS re-setup emits its reset state ([fbda2e9](https://github.com/radio-garden/react-native-audio-browser/commit/fbda2e994d8b26305d7cb7b0f92ea5c9538df526))
* hooks read the getter once per mount, and emitters drop lastValue ([5fcaca7](https://github.com/radio-garden/react-native-audio-browser/commit/5fcaca7a0164790f60516548d49cc830a037cf32))
* **ios:** a 2xx status in the error log leaves retrying to the error chain ([ed94acc](https://github.com/radio-garden/react-native-audio-browser/commit/ed94accbccdb0e33f3b36b44a1c01199d2795c10))
* **ios:** a live stream that ends goes through the retry loop ([b26c500](https://github.com/radio-garden/react-native-audio-browser/commit/b26c500f17ab2aed62dcb5938fbe5b3a07129671))
* **ios:** a media-services reset during a pending retry reloads once ([c2b40d2](https://github.com/radio-garden/react-native-audio-browser/commit/c2b40d2fed5db49df58bd7ac71dab5da1107687a))
* **ios:** a paused live stream holds no connection ([175443e](https://github.com/radio-garden/react-native-audio-browser/commit/175443efe2f55c446b53969b1e4c86920420b9a5))
* **ios:** a played-to-end that arrives during a load starts no retry ([88362f1](https://github.com/radio-garden/react-native-audio-browser/commit/88362f110a45fe2b5f954afd46844b7eac49e68a))
* **ios:** a resume while the state held buffering starts a stall watch ([de6f58f](https://github.com/radio-garden/react-native-audio-browser/commit/de6f58f5de2f04a461b290cbcf1c6a0af0df5a4e))
* **ios:** a retry after the AVPlayer itself failed reloads on a new one ([9a35adb](https://github.com/radio-garden/react-native-audio-browser/commit/9a35adbaf096b0455ce1d2fab1b6bbaa959efdf1))
* **ios:** a stall that outlasts a timeout goes through the retry loop ([63f6484](https://github.com/radio-garden/react-native-audio-browser/commit/63f6484b501582e629fea499040d90d799231a67))
* **ios:** a terminal error leaves nothing that can play ([bd077d6](https://github.com/radio-garden/react-native-audio-browser/commit/bd077d6119dcb19c4a91e738bd3674de99e42a5d))
* **ios:** activate and release the audio session off the main thread ([63f58ce](https://github.com/radio-garden/react-native-audio-browser/commit/63f58cee5b44ec68d3c4b8d62ee9faeeee4eade9)), closes [#163](https://github.com/radio-garden/react-native-audio-browser/issues/163)
* **ios:** activate the audio session on play, not at setup ([3d37cce](https://github.com/radio-garden/react-native-audio-browser/commit/3d37cce1698c90e5ec6597ab43bf8c4dc167c662))
* **ios:** align media/artwork resolution with the web stub and Android ([c31fbd1](https://github.com/radio-garden/react-native-audio-browser/commit/c31fbd1edb8d35bff0656223ebcf90494602d195))
* **ios:** an on-demand item that reports played-to-end has ended ([ad4804a](https://github.com/radio-garden/react-native-audio-browser/commit/ad4804a50a1b50b02c3aba84f3d37a4e4987c521))
* **ios:** an on-demand track that ends short goes through the retry loop ([e3f8c11](https://github.com/radio-garden/react-native-audio-browser/commit/e3f8c11cf5bbd33d846b2692c1a12dbd4e161705))
* **ios:** answer Siri's play-media intent within its time budget ([7b85d8d](https://github.com/radio-garden/react-native-audio-browser/commit/7b85d8de935d4a6b56978513a3b9beff98a368e1))
* **ios:** apply every audio session category the options name ([8b3a4bf](https://github.com/radio-garden/react-native-audio-browser/commit/8b3a4bf945160feb3aa70a2c9885660795427090))
* **ios:** ask for CarPlay's album path again after a nil answer ([cfd47a3](https://github.com/radio-garden/react-native-audio-browser/commit/cfd47a37b280a7a34cba92cf7faea95410714fe3))
* **ios:** ask for CarPlay's album path once per track ([9a028dc](https://github.com/radio-garden/react-native-audio-browser/commit/9a028dc70db017e5fa05fbed4cc92e6b7f5da48e))
* **ios:** break the LRU cache's node cycle ([25dc942](https://github.com/radio-garden/react-native-audio-browser/commit/25dc942cf06c10d7fb3d6b2f38dcb4cf51980359))
* **ios:** Browse Gate no longer blocks playback resume ([70f210e](https://github.com/radio-garden/react-native-audio-browser/commit/70f210eca4894d6491cf78b88edbe4009137dac9))
* **ios:** cancel CarPlay's album-path resolve on the next track change ([53cb5f6](https://github.com/radio-garden/react-native-audio-browser/commit/53cb5f64e090143acccb2d01d9ed7467e82f22b8))
* **ios:** cap a paused seekable live item's forward buffer ([f7f2b64](https://github.com/radio-garden/react-native-audio-browser/commit/f7f2b64aab0badb068e1b71e9c6a73b35002bcda))
* **ios:** CarPlay list-item factory compile errors ([f1df5cf](https://github.com/radio-garden/react-native-audio-browser/commit/f1df5cf978a200cc14d136f9e3240ee9619ae5dd))
* **ios:** claim the system now-playing surface when the first load fails ([7f653fa](https://github.com/radio-garden/react-native-audio-browser/commit/7f653fabc50d91d00d663edfafe37c43f56fae3a))
* **ios:** classify playback failures in one table ([aecd1ba](https://github.com/radio-garden/react-native-audio-browser/commit/aecd1ba8b9654b90122833a11ec940cf89ba7567))
* **ios:** clear cached pages and the last search on a new configuration ([fdc023a](https://github.com/radio-garden/react-native-audio-browser/commit/fdc023a7f5eda7802f8a4aa763c1da6e6c1e75cb))
* **ios:** clear CarPlay navigation guard when pushTemplate fails ([6dee688](https://github.com/radio-garden/react-native-audio-browser/commit/6dee688ee2f67da377e4a96ab61ae0640a18af14))
* **ios:** clear pendingRetryTask when the retry completes ([3d9c3c4](https://github.com/radio-garden/react-native-audio-browser/commit/3d9c3c4d6ed077ca44f4d20b98bba4164763df88))
* **ios:** clear the stream's title on stop ([35cce5f](https://github.com/radio-garden/react-native-audio-browser/commit/35cce5f8a955f06fb7330006cb4b475d5fb4b82f))
* **ios:** connect a live track queued, then played, without a paused between ([5378209](https://github.com/radio-garden/react-native-audio-browser/commit/537820965089494acc64bba47dc36711cca0bfb6))
* **ios:** connectivity returning to a stalled stream retries through the loop ([b2cebfe](https://github.com/radio-garden/react-native-audio-browser/commit/b2cebfe53e8e3b7c1d73e1700a06d97d0c047794))
* **ios:** correct next/previous availability under shuffle ([8feec5d](https://github.com/radio-garden/react-native-audio-browser/commit/8feec5d9d7c0747a42015c7646c6a375524ac401))
* **ios:** do not automaticaly play completed content ([897d932](https://github.com/radio-garden/react-native-audio-browser/commit/897d932d3b03318e879e5b9eb69cb160a8c21b33))
* **ios:** don't stamp now-playing 'playing' from a terminal state ([45d04c5](https://github.com/radio-garden/react-native-audio-browser/commit/45d04c546310b85278b1200ea4eaaab0629bab63))
* **ios:** drop a browse that outlives invalidateAll ([6b7bd36](https://github.com/radio-garden/react-native-audio-browser/commit/6b7bd3621f3c3dc089db786df6bd2e76138f6830))
* **ios:** drop a formatter result that lands after now-playing is cleared ([15dc4e4](https://github.com/radio-garden/react-native-audio-browser/commit/15dc4e48c2cf9a48b81c7d63100f0cc251c25033))
* **ios:** drop an artwork fetch when now-playing is cleared ([c356a33](https://github.com/radio-garden/react-native-audio-browser/commit/c356a332ad42b8a726474869b8f0c7fd931c8192))
* **ios:** drop play intent when playback ends naturally ([119ee11](https://github.com/radio-garden/react-native-audio-browser/commit/119ee11c0c2c28dc364ff0c8900303523472f9da)), closes [#83](https://github.com/radio-garden/react-native-audio-browser/issues/83)
* **ios:** drop stale item deliveries; re-resolve on play-from-error and live reconnect ([d2a86b9](https://github.com/radio-garden/react-native-audio-browser/commit/d2a86b9a0fd67d33c812b49505ea2c03fc2aa297)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **ios:** drop the rating argument missed by the rating removal ([88ff232](https://github.com/radio-garden/react-native-audio-browser/commit/88ff2322f9c46545e52bd0fad01b54caa5b8cdb9))
* **ios:** emit onOnlineChanged before the player is set up ([641c9a2](https://github.com/radio-garden/react-native-audio-browser/commit/641c9a26e8f7021336f3f6c4aa2f99163028b1c0))
* **ios:** end a cancelled CarPlay page load without an error ([9f4cd5f](https://github.com/radio-garden/react-native-audio-browser/commit/9f4cd5f85e7ddd833f688b28b1389a8f654a6fed))
* **ios:** end the JS callbacks that have a fallback at a timeout ([e26b454](https://github.com/radio-garden/react-native-audio-browser/commit/e26b4543240ae71c5f488a83d5f8ff9f826c07f0))
* **ios:** end the other JS-callback awaits when their caller is cancelled ([4fdc17d](https://github.com/radio-garden/react-native-audio-browser/commit/4fdc17dd0709a5df31da495cc263e4b74e2e0028))
* **ios:** escape query delimiters when building contextual URLs ([70b35f6](https://github.com/radio-garden/react-native-audio-browser/commit/70b35f626383c55fa437a494586f36578ac14ac2))
* **ios:** exclude .stopped from PlayingStateManager's playing computation ([75267a7](https://github.com/radio-garden/react-native-audio-browser/commit/75267a76a209e58fd4ca4f7a838fc3cb3005ea59))
* **ios:** fail a reload of a track without a source ([77773f6](https://github.com/radio-garden/react-native-audio-browser/commit/77773f660cd25b8b4e9f453d5a8193ad437fbb78))
* **ios:** fetch now-playing artwork again once the connection is back ([557d4a6](https://github.com/radio-garden/react-native-audio-browser/commit/557d4a6add1fcc63b4c60fb4faa4b2dae4214ab1))
* **ios:** fire the active track change for a track without a src ([2a0ddc9](https://github.com/radio-garden/react-native-audio-browser/commit/2a0ddc917785098a6a6ea5db148078b2f6ab77ef))
* **ios:** five verified player and browser defects ([e8e2716](https://github.com/radio-garden/react-native-audio-browser/commit/e8e2716c6a70b00db0b995007e3daec90e8bf057))
* **ios:** harden handlePlayMediaIntent for cold Siri launches ([514a00d](https://github.com/radio-garden/react-native-audio-browser/commit/514a00d9600a5315c5d58a159d064e3cb6e2cc0c))
* **ios:** hold a seek made in .error for the restart ([bbe4af9](https://github.com/radio-garden/react-native-audio-browser/commit/bbe4af98cd7866220f09acd9f9f0ba05a13d0b2a))
* **ios:** honor ios.category/mode/options/policy at setup ([62ea149](https://github.com/radio-garden/react-native-audio-browser/commit/62ea149e2ca9c1041a27852a76ea88d17a8256a1))
* **ios:** ignore a NaN or infinite time passed to seek, skip and setQueue ([675fcea](https://github.com/radio-garden/react-native-audio-browser/commit/675fcea3840732b69280767a589360471cd733a6))
* **ios:** isolate HybridAudioBrowser's shared state to the main actor ([aff8fe1](https://github.com/radio-garden/react-native-audio-browser/commit/aff8fe1677c8843cc56d53a674f881798ef9aec1))
* **ios:** isolate the last two racing fields on HybridAudioBrowser ([7955832](https://github.com/radio-garden/react-native-audio-browser/commit/79558323d06e6bfc45e8e561c263627a842c1949))
* **ios:** keep a held start position through a restart from an error or a media-services reset ([9973e16](https://github.com/radio-garden/react-native-audio-browser/commit/9973e16adddc3d508939e6e2f14cf893ed24901a))
* **ios:** keep a pause during a retry paused, and release the session ([9a3d50b](https://github.com/radio-garden/react-native-audio-browser/commit/9a3d50bd7d7f1773a8559691752d433142257ead)), closes [#60](https://github.com/radio-garden/react-native-audio-browser/issues/60)
* **ios:** keep a seek made during a load when the load reloads ([4fd18ab](https://github.com/radio-garden/react-native-audio-browser/commit/4fd18abcb3093ea6213a799fdb998307b6e8c2df))
* **ios:** keep an ended or superseded CarPlay run from acting ([d39e5a3](https://github.com/radio-garden/react-native-audio-browser/commit/d39e5a38980c2b83ca03542e25e672dc300ea6cf))
* **ios:** keep CarPlay browsing stack and survive JS reloads ([36916ea](https://github.com/radio-garden/react-native-audio-browser/commit/36916ea084a861463cab9ce4e68c170d6a259ab0))
* **ios:** keep CarPlay on the live player and its own loads ([53aa0dd](https://github.com/radio-garden/react-native-audio-browser/commit/53aa0dd8bd6dd80c6743f49f71f048a82380686d))
* **ios:** keep queryTabs and reload behaviour through the browser split ([20f73fd](https://github.com/radio-garden/react-native-audio-browser/commit/20f73fde91680fabe5d838f2c7d94bd5b07dd8ca))
* **ios:** keep remote commands enabled when their options change ([d749f7f](https://github.com/radio-garden/react-native-audio-browser/commit/d749f7fda718d4efe7d2b48619a3fd1cc5f7ab2b))
* **ios:** keep the resume snapshot current and JS's callback order ([554e780](https://github.com/radio-garden/react-native-audio-browser/commit/554e780e486d4404bf34447e50d40d5e1859c951))
* **ios:** leave a load that fails while paused to the next play ([988046a](https://github.com/radio-garden/react-native-audio-browser/commit/988046a0bad9a0e391387a3e91fd674ebfd15b3f))
* **ios:** leave a reconnect to the pending retry during an online backoff ([8a6e3a7](https://github.com/radio-garden/react-native-audio-browser/commit/8a6e3a7203e43f07325f7c81b46dc886a5b0f143))
* **ios:** leave the audio session alone until setupPlayer configures it ([4510731](https://github.com/radio-garden/react-native-audio-browser/commit/4510731373f60ca67f93488c0314a3ee614c9956))
* **ios:** leave the shared command center to the host app ([fac5c97](https://github.com/radio-garden/react-native-audio-browser/commit/fac5c97e0317c483c043b815aef02b1b751fed3d))
* **ios:** let a newer configuration or navigation supersede a pending start path ([c817304](https://github.com/radio-garden/react-native-audio-browser/commit/c817304a8be43fbfddec60c644d6f3d6383e5dbe))
* **ios:** log whether retry is disabled or the error is not retryable ([bcfea1e](https://github.com/radio-garden/react-native-audio-browser/commit/bcfea1e491a23443584cc97ecc6f46c7f008fade))
* **ios:** look the player up again after Siri playback awaits ([70cdeb8](https://github.com/radio-garden/react-native-audio-browser/commit/70cdeb8e7790905e62e21be54e7e43e10b16a604))
* **ios:** make CarPlay favorite toggle authoritative and sync the heart ([f34a7e4](https://github.com/radio-garden/react-native-audio-browser/commit/f34a7e4c84834e5d25796dad54c2c5262ff691d8))
* **ios:** make RemoteCommand internal to keep NSNumber out of the C++ header ([9d35415](https://github.com/radio-garden/react-native-audio-browser/commit/9d3541521d20c3d4825c8d38e1fee29d6a25e752))
* **ios:** nine verified player, browser and CarPlay defects ([c0e08d7](https://github.com/radio-garden/react-native-audio-browser/commit/c0e08d73a881bd7f1f88cfebfa941494d5b55fac))
* **ios:** pass Track.id at every ResolvedTrack construction site ([6f9a797](https://github.com/radio-garden/react-native-audio-browser/commit/6f9a797ae37c3830f5b52ad9bc3a37e707dd1f45)), closes [#47](https://github.com/radio-garden/react-native-audio-browser/issues/47)
* **ios:** pause a live track with a DVR window in place ([f70fb9c](https://github.com/radio-garden/react-native-audio-browser/commit/f70fb9cd6e1a2d2eb79e2c3472180e11b7f21cf8))
* **ios:** pause on unplug without a JS output subscriber ([1db7133](https://github.com/radio-garden/react-native-audio-browser/commit/1db71335dd6ba7447eb595eb91f1285fd42ad17a))
* **ios:** pause playback when the output device disappears ([ce6384b](https://github.com/radio-garden/react-native-audio-browser/commit/ce6384b315e542ba0676c4ce0e5e21bd5e77d1b5))
* **ios:** pause the engine when a pause arrives during a load ([7da4579](https://github.com/radio-garden/react-native-audio-browser/commit/7da4579d7e0762f3bdbce53d0deaac09161fd243))
* **ios:** publish queue changes once the queue has settled ([62db1f0](https://github.com/radio-garden/react-native-audio-browser/commit/62db1f03e9bed4f0123b6047bc29770841fd8320))
* **ios:** re-resolve media URL on connectivity-restored reconnect (refresh expired token; align with error-retry path + Android) ([518b897](https://github.com/radio-garden/react-native-audio-browser/commit/518b8976a82930faa2e186d97e7f81f4b08d8f2e))
* **ios:** rebuild get-only RequestConfig via copying() instead of mutating ([0539f6e](https://github.com/radio-garden/react-native-audio-browser/commit/0539f6ee649a07a63978dac244cb90788c8f4b24))
* **ios:** reconnect at once when a stream stalls on a connection the drop killed ([86dd40b](https://github.com/radio-garden/react-native-audio-browser/commit/86dd40b3750aaa9d476546eef9587b224811f1e0))
* **ios:** refetch artwork once its response's max-age has passed ([fbffbf9](https://github.com/radio-garden/react-native-audio-browser/commit/fbffbf9c8e2e570b545f323132c5e3fc9119243f)), closes [#196](https://github.com/radio-garden/react-native-audio-browser/issues/196) [#195](https://github.com/radio-garden/react-native-audio-browser/issues/195)
* **ios:** refill the retry budget after sustained playback ([a9252a8](https://github.com/radio-garden/react-native-audio-browser/commit/a9252a8b93bfca60b9176cd3a78aea24fd066119))
* **ios:** reflect audio-session interruptions in playback state ([3831434](https://github.com/radio-garden/react-native-audio-browser/commit/38314342efbf800db218bcee037c8d0dd5a63bcc))
* **ios:** refuse a track with neither src nor path, as Android does ([8bf1030](https://github.com/radio-garden/react-native-audio-browser/commit/8bf1030da01fb9a82ddeaff0300ba70bb8da62e7)), closes [#190](https://github.com/radio-garden/react-native-audio-browser/issues/190)
* **ios:** refuse Siri playback once its bridge is replaced ([a1d5f43](https://github.com/radio-garden/react-native-audio-browser/commit/a1d5f433d826061441d894e8b71389e87dffb6fc))
* **ios:** refuse Swift compilers older than 6.3 ([53464a6](https://github.com/radio-garden/react-native-audio-browser/commit/53464a60caf2890ff9673d28e820a152a892b2a8)), closes [swiftlang/swift#86829](https://github.com/swiftlang/swift/issues/86829) [#86852](https://github.com/radio-garden/react-native-audio-browser/issues/86852) [#error](https://github.com/radio-garden/react-native-audio-browser/issues/error) [#error](https://github.com/radio-garden/react-native-audio-browser/issues/error)
* **ios:** render a stop with the play intent down ([e5a3f25](https://github.com/radio-garden/react-native-audio-browser/commit/e5a3f25123e2c2a2a70d448a368980849f84d1b1))
* **ios:** render CarPlay browse sections in source order ([fb6e9d5](https://github.com/radio-garden/react-native-audio-browser/commit/fb6e9d564cb5e660a7baac6f7cae545f5c83f54c))
* **ios:** replace a connect that opens and sends nothing ([7e5dd30](https://github.com/radio-garden/react-native-audio-browser/commit/7e5dd309736a28c473ce12381e76cb13e45998b5))
* **ios:** replace the top CarPlay page when a push would exceed the depth limit ([1701606](https://github.com/radio-garden/react-native-audio-browser/commit/1701606ee6d35df5e76faec501ad30b6c9008899)), closes [#90](https://github.com/radio-garden/react-native-audio-browser/issues/90)
* **ios:** report a failed Siri favorite as a failure ([3de8e61](https://github.com/radio-garden/react-native-audio-browser/commit/3de8e61a74374ea57aa84080dc489878a346083a))
* **ios:** report paused for a pause during a retry ([7c82c7c](https://github.com/radio-garden/react-native-audio-browser/commit/7c82c7cdffdad4196698ebeb710f4b5febf23e47))
* **ios:** report the wrapped cause a failure is classified by ([115c3ac](https://github.com/radio-garden/react-native-audio-browser/commit/115c3acd12981eabec1ebfb2d4fc1fa74390e291))
* **ios:** resolve a request's layers once ([c58f8d2](https://github.com/radio-garden/react-native-audio-browser/commit/c58f8d282ed83d508eee37e92ade5cc92169ed0e))
* **ios:** resolve the new config's layers on a retry ([d1536c1](https://github.com/radio-garden/react-native-audio-browser/commit/d1536c1682e51f17f284a962cae13e63f0722ff8))
* **ios:** resolve the request layers before using them ([390b19e](https://github.com/radio-garden/react-native-audio-browser/commit/390b19e58350ee89abc089a285866385e2a7d1c8))
* **ios:** restore now-playing when a CarPlay tap is cut off ([10b9fbd](https://github.com/radio-garden/react-native-audio-browser/commit/10b9fbd23bdd2137d5807feae75016ad26460172))
* **ios:** restore the SPM test-stub build after the artwork variants change ([1d2edad](https://github.com/radio-garden/react-native-audio-browser/commit/1d2edaded7c1fd884eb7eed33e4443e0d284fcf5))
* **ios:** resume a Load from its own position ([d309501](https://github.com/radio-garden/react-native-audio-browser/commit/d309501baef8b2a45b7bdbc3521e6b7816bf5891))
* **ios:** resume an on-demand track after a media-services reset ([e900452](https://github.com/radio-garden/react-native-audio-browser/commit/e90045201158ff3c62d83838485c7c63bcdefc95))
* **ios:** resume from no position when the item's time isn't finite ([3ec03aa](https://github.com/radio-garden/react-native-audio-browser/commit/3ec03aad933743d4bf4d8c79ed0309d8b032d8a5))
* **ios:** retry the failures Android retries ([880037f](https://github.com/radio-garden/react-native-audio-browser/commit/880037fcb4e582cb1ec6abfc800f06310fcb5230)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **ios:** retry-refill kill switch, move()/addAt() pointer corruption, stuck reload, stop-vs-resume ([cbaa9b6](https://github.com/radio-garden/react-native-audio-browser/commit/cbaa9b6535ac3c37bbbf8a228712771ed20648e2))
* **ios:** retry, interruption, and sleep-timer edge cases ([d47ac92](https://github.com/radio-garden/react-native-audio-browser/commit/d47ac926d6e88b7fe938b9e8d9d78cc33d9f1482))
* **ios:** retry() during a pending retry reloads once ([fbd0748](https://github.com/radio-garden/react-native-audio-browser/commit/fbd0748804eb9460621a524502d57a4aba517bc0))
* **ios:** run the request and browse resolvers in sequence ([3c8fb9a](https://github.com/radio-garden/react-native-audio-browser/commit/3c8fb9a8801e19c80c87691da89c9f7c922717fa))
* **ios:** save a queue's start position with its track change ([3e5cdc5](https://github.com/radio-garden/react-native-audio-browser/commit/3e5cdc5cfb3697193788148648c512c3ecc04050))
* **ios:** save the end of a track and publish an error's clear with its state ([f58e471](https://github.com/radio-garden/react-native-audio-browser/commit/f58e4717128babe9dbb65866d81b3423835625c3))
* **ios:** search seeds its config's static path like web and Android ([d52f815](https://github.com/radio-garden/react-native-audio-browser/commit/d52f8155bfadd934b81d997789f9d3d85f324140))
* **ios:** send an artwork config's contentType as Content-Type ([113abf6](https://github.com/radio-garden/react-native-audio-browser/commit/113abf63ea128a0ed9b10e983141906f4ae817e8))
* **ios:** send artworkSource headers with CarPlay's fallback fetch ([9ca543d](https://github.com/radio-garden/react-native-audio-browser/commit/9ca543d147a828502d791931aec0397dae388578))
* **ios:** setQueue swaps the queue atomically and threads startPositionMs ([d879fc4](https://github.com/radio-garden/react-native-audio-browser/commit/d879fc48056645ffaa7f88e9f775af154eea419a))
* **ios:** show correct play/pause state on CarPlay/lock screen ([96d620c](https://github.com/radio-garden/react-native-audio-browser/commit/96d620c00de6eb3e7cdaf3aa204485556393f849))
* **ios:** shuffle-order maintenance, skip-availability freshness, unplug-vs-resume, ended persist, retry cancel window ([e7c86c2](https://github.com/radio-garden/react-native-audio-browser/commit/e7c86c2809047f86c7822aea0fa76c8ca7eeb0a9))
* **ios:** six verified player, browser and CarPlay defects ([c0b173f](https://github.com/radio-garden/react-native-audio-browser/commit/c0b173f899165d67b5a6011c706404ff3f210d55))
* **ios:** skip the gate report on a cancelled Siri decision ([612fac5](https://github.com/radio-garden/react-native-audio-browser/commit/612fac5a89e27241b48387fd00a6c0d6ed20cdf8))
* **ios:** skip the tabs event of the tabs CarPlay was built from ([a345d7a](https://github.com/radio-garden/react-native-audio-browser/commit/a345d7ac5a51de5d9de134399d10d5fa450da0b5))
* **ios:** stale seek-completion generation guard; repeat modes don't end the queue ([51b28bf](https://github.com/radio-garden/react-native-audio-browser/commit/51b28bfafc26123f2df6576b5b874b5e0eeff1da)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **ios:** start a retry's reconnect on a short forward buffer ([cb5fe6e](https://github.com/radio-garden/react-native-audio-browser/commit/cb5fe6e506c299138b501b8dd08162863670b748)), closes [#286](https://github.com/radio-garden/react-native-audio-browser/issues/286)
* **ios:** start over when reload() follows the end or a stop ([2900b72](https://github.com/radio-garden/react-native-audio-browser/commit/2900b721be8613becdda0629e57fb5f84ac5445d))
* **ios:** start shuffled playback from the track being played ([8d0c5aa](https://github.com/radio-garden/react-native-audio-browser/commit/8d0c5aa422e7a311b371920d6549fa72123a8660))
* **ios:** stop nitro promise callbacks inheriting MainActor isolation ([d791026](https://github.com/radio-garden/react-native-audio-browser/commit/d79102608b42f2456b2f323481144ca7638c33ba))
* **ios:** stop redundant now-playing updates that flash CarPlay buttons ([69357d2](https://github.com/radio-garden/react-native-audio-browser/commit/69357d28fd9b6ecfe9f39807437df484de64d119))
* **ios:** stop showing in-app navigation errors on the car screen ([c352ccd](https://github.com/radio-garden/react-native-audio-browser/commit/c352ccd8cc8e4a68ddf020c3446d1771cd1f3beb))
* **ios:** store the toggled favorited on the queued track ([c63f34d](https://github.com/radio-garden/react-native-audio-browser/commit/c63f34d60a8451cb988f38698c6d48d6b7c62924))
* **ios:** suppress avPlayerPaused from .ended ([59dde3b](https://github.com/radio-garden/react-native-audio-browser/commit/59dde3bee4498369807ddc48e285f0f16963832d))
* **ios:** suppress bufferingSufficient from .stopped and .error ([cbc58e3](https://github.com/radio-garden/react-native-audio-browser/commit/cbc58e38bb32a2c4e8b8c40a8b018659bd5df36b)), closes [#83](https://github.com/radio-garden/react-native-audio-browser/issues/83)
* **ios:** the remaining audit findings ([468d7d9](https://github.com/radio-garden/react-native-audio-browser/commit/468d7d997355610f5f7f1dbac8e9c653a2e80d50))
* **ios:** the stall watch fails only a stall that receives no data ([31e3aaa](https://github.com/radio-garden/react-native-audio-browser/commit/31e3aaa0bb471dc066490a79d2d51a03412b1dae))
* **ios:** thread nowPlayingArtwork through BrowserConfig + memberwise init ([a126437](https://github.com/radio-garden/react-native-audio-browser/commit/a12643752fffb72170a8ba59a4721a9aa3eb1b1d))
* **ios:** title a path-less tile shelf in the section header ([20f7b9d](https://github.com/radio-garden/react-native-audio-browser/commit/20f7b9d6eb4dce51f671ee1837ce3d111c837b00)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* **ios:** unregister the player's observers on destroy ([db70992](https://github.com/radio-garden/react-native-audio-browser/commit/db709927c28b4db9c70116ebd7d885ba6d770001))
* **ios:** wait for connectivity on a monitor that reports the current path ([27b8174](https://github.com/radio-garden/react-native-audio-browser/commit/27b81741a1c915a1a69e3adc800ba8edff6c4eac))
* **ios:** with retry off, a live end goes to the error without buffering ([728e7f5](https://github.com/radio-garden/react-native-audio-browser/commit/728e7f5762b5c13b488e54bbd6f51ac0e8e097ed))
* keep configureBrowser JSDoc attached to the function ([736cbea](https://github.com/radio-garden/react-native-audio-browser/commit/736cbea96942c528fcc436756b8d8f6f7d08afd6))
* normalize the offline playback-error code across platforms ([3b1dbe9](https://github.com/radio-garden/react-native-audio-browser/commit/3b1dbe9d6958751f787e04bdb5fc795bff8bb27a))
* nowPlayingArtwork runs for id-less tracks — unfilled {id} left literal ([0e202c4](https://github.com/radio-garden/react-native-audio-browser/commit/0e202c4534e451896cd519a88ef7ab6762c22aa0))
* pass nowPlayingArtwork through toNativeConfig (was dropped JS→native) ([7b38918](https://github.com/radio-garden/react-native-audio-browser/commit/7b38918b1c82446d2f653e911e564a7b0c26ab6e))
* pin queue expansion to the tapped copy of a duplicate identity ([8afeb79](https://github.com/radio-garden/react-native-audio-browser/commit/8afeb79379c67a97856fdd32c1992b48056643f0)), closes [#94](https://github.com/radio-garden/react-native-audio-browser/issues/94)
* play on a toggle after a terminal error ([948a41e](https://github.com/radio-garden/react-native-audio-browser/commit/948a41ef29e1f141dd50ab69149af24c9e32c109))
* **player:** emit READY only while paused so a buffer-while-paused settles ([8c02e2d](https://github.com/radio-garden/react-native-audio-browser/commit/8c02e2dde634e2b9bc044fc2c2eb48858da50d0f)), closes [radiogarden/mono#3325](https://github.com/radiogarden/mono/issues/3325)
* **sleep-timer:** land the fade's silence on the deadline, and make it audible throughout ([0a3b9c1](https://github.com/radio-garden/react-native-audio-browser/commit/0a3b9c1e47c8e4caf635d5a01eaa9a08478487c2))
* **ts:** re-sync the sleep timer hooks before subscribing ([e9b5604](https://github.com/radio-garden/react-native-audio-browser/commit/e9b56047b1de478165baf861067df7fe226a9ece))
* **web:** accept page-object search response shape ([523fef5](https://github.com/radio-garden/react-native-audio-browser/commit/523fef574f044633258504bbc023689ad17b8736))
* **web:** actionable error when a browse endpoint returns a non-page body ([fd80216](https://github.com/radio-garden/react-native-audio-browser/commit/fd802169b9a593911d62323688e9b07dff4a0f81))
* **web:** apply a media config's headers to media requests ([5aef269](https://github.com/radio-garden/react-native-audio-browser/commit/5aef2699fc53bf360efd381d2fa652c34e205523))
* **web:** converge intent semantics and natural-end event order with native ([bcb9f01](https://github.com/radio-garden/react-native-audio-browser/commit/bcb9f012902d24bb560808cd517b3a7580b26475))
* **web:** copy the queue on read; halt before fade-restore in setPlayWhenReady ([da9e516](https://github.com/radio-garden/react-native-audio-browser/commit/da9e5164612a285e1072699cac548013b25303cd))
* **web:** drive playback state through a ported state machine ([82df7b0](https://github.com/radio-garden/react-native-audio-browser/commit/82df7b0c31bcb31a82684dd4cbb2e7fa5c138fd1)), closes [#80](https://github.com/radio-garden/react-native-audio-browser/issues/80) [#80](https://github.com/radio-garden/react-native-audio-browser/issues/80)
* **web:** drop play intent at queue end; emit all playWhenReady writes ([8aa5729](https://github.com/radio-garden/react-native-audio-browser/commit/8aa5729b74c6a3c47008ec5986c996421f0d67b7))
* **web:** emit queue-changed on mutations; regenerate shuffle order on no-current remove ([ee5b23e](https://github.com/radio-garden/react-native-audio-browser/commit/ee5b23ed0a4e187b27f5591f77b0fa233b2eb67f))
* **web:** exclude 'stopped' from derivePlayingState's playing flag ([22933f4](https://github.com/radio-garden/react-native-audio-browser/commit/22933f4553bda6ae6c7d48be2c81e21ff76af3a5))
* **web:** forget the resume position on a fresh load ([53da820](https://github.com/radio-garden/react-native-audio-browser/commit/53da820fdc562141924c91d5ba489dfcf24bce4d))
* **web:** keep the play intent when play() is refused mid-load ([31cf9e1](https://github.com/radio-garden/react-native-audio-browser/commit/31cf9e1fadad77d86863d9eaee680bfe8aa28caa))
* **web:** play on a toggle after a terminal error ([be0938f](https://github.com/radio-garden/react-native-audio-browser/commit/be0938f40833db90c4ba6b7b0b214ee2e4252438))
* **web:** queue insert index, playing-state emission, stale load rejections, skip-while-stopped ([b1374d0](https://github.com/radio-garden/react-native-audio-browser/commit/b1374d026ed14f9f0ae1101c0e9e5c0c486480db))
* **web:** reset the shuffle order on clear(); bound move()'s destination index ([f52e9b6](https://github.com/radio-garden/react-native-audio-browser/commit/f52e9b6e86e404ccd9fe2013bf1d160cb4916daa))
* **web:** reset() emits the emptied queue ([89101ca](https://github.com/radio-garden/react-native-audio-browser/commit/89101caaad31b78267f0236536b49f5e9a9b09d2))
* **web:** resolve artworkSource without an artwork config, as Android does ([af365b8](https://github.com/radio-garden/react-native-audio-browser/commit/af365b8afe6bc1b32cb0dd5e2f6b97eec4517334))
* **web:** resolve media requests and report playback like native ([28bb18b](https://github.com/radio-garden/react-native-audio-browser/commit/28bb18b9034bb7f0120a55b63f1d2d69e615c525))
* **web:** resolve search-result artwork with the resolved request layer ([f51073c](https://github.com/radio-garden/react-native-audio-browser/commit/f51073cc918b9ef94b6700d0cb0d521bd4746950))
* **web:** setPlayWhenReady drives the engine; stop() kills in-flight loads; setQueue position units ([9bdc98f](https://github.com/radio-garden/react-native-audio-browser/commit/9bdc98f46899c329c2066ed34c2efffa8560043a))
* **web:** shuffle-order maintenance, reload re-resolution leak, queue edge cases, now-playing album ([7a055b6](https://github.com/radio-garden/react-native-audio-browser/commit/7a055b6d4ed586c33748c196892ebcacce563e15)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **web:** start playback when a track is selected (parity with iOS/Android) ([5f3c8d8](https://github.com/radio-garden/react-native-audio-browser/commit/5f3c8d8cd18891cc129cff4f3b0afbac6cbc2da5))
* **web:** suppress bufferingSufficient from terminal states ([94dd570](https://github.com/radio-garden/react-native-audio-browser/commit/94dd570aba2487562be0d72afad435c9cecafeae))

### Performance Improvements

* **ios:** resolve a page's artwork concurrently ([e8ec57c](https://github.com/radio-garden/react-native-audio-browser/commit/e8ec57c4f1361b66f19645b4c13849660ad70ae1))
* **ts:** pause usePolledProgress while backgrounded ([1da4c25](https://github.com/radio-garden/react-native-audio-browser/commit/1da4c2588f8678073f193080ea75e5b09fd530be))
* **web:** import shaka's core build, not the UI build ([0f58162](https://github.com/radio-garden/react-native-audio-browser/commit/0f581624566b2a3b9166b370695ba7c7482c1cdb))

### Code Refactors

* add SilenceBudget and ReconnectPacer, tested from one case file ([f2e4b10](https://github.com/radio-garden/react-native-audio-browser/commit/f2e4b101dc5704a51924ec7d44691df528e18e7e))
* **android:** add a cancellable await for JS callbacks ([95a8215](https://github.com/radio-garden/react-native-audio-browser/commit/95a8215296ecda8909b336cede8141ad797ed977))
* **android:** bound retry by silence and pace reconnects in the library's own loop ([87b0aa2](https://github.com/radio-garden/react-native-audio-browser/commit/87b0aa238d6a999061332207b261d2ae73efc93a))
* **android:** BrowserManager owns artwork URL resolution ([9fc3647](https://github.com/radio-garden/react-native-audio-browser/commit/9fc36479555f433ce7daab803b5a1923df02a93a))
* **android:** capture the service across the updateOptions hop ([32791a2](https://github.com/radio-garden/react-native-audio-browser/commit/32791a26671be898dd835d01626b287a09cdd5c8))
* **android:** display-time artwork is Track-first via a resolution registry ([b922ac3](https://github.com/radio-garden/react-native-audio-browser/commit/b922ac3d5cddb12b941da9443b170348c4dd98ba))
* **android:** drop the rebuild's play-intent write ([5cbd826](https://github.com/radio-garden/react-native-audio-browser/commit/5cbd8266bed13c5d0f35ba6a18277e42361e8698))
* **android:** engine construction out of setup() into buildPlayerEngine ([34afb38](https://github.com/radio-garden/react-native-audio-browser/commit/34afb3895046db6d05b8a92883a34731e1e3c0d3))
* **android:** EqualizerController + SleepTimerManager out of Player ([df06495](https://github.com/radio-garden/react-native-audio-browser/commit/df064953bcd8f63121fc8430c5c0ea50ff5dd058))
* **android:** extract CoilArtworkLoader decode core; downsample raster via .size() ([a0c29d9](https://github.com/radio-garden/react-native-audio-browser/commit/a0c29d9b7479eca8a60d1d5461212b96360d1ed0))
* **android:** generalise the Cast switch to a list of remote outputs ([802b015](https://github.com/radio-garden/react-native-audio-browser/commit/802b015dcd254240d98faeb450a29d2766f1f10f))
* **android:** InterceptingPlayer extracted with one dispatch definition ([9ca5780](https://github.com/radio-garden/react-native-audio-browser/commit/9ca578057f2f2e44e8d7a06a79ba95d42ee1d573))
* **android:** make AIA fetcher yield issuer candidates ([8434ed5](https://github.com/radio-garden/react-native-audio-browser/commit/8434ed5a3793d8b928ca52ac7e4c4adc57b12cb0)), closes [PKCS#7](https://github.com/radio-garden/PKCS/issues/7)
* **android:** map a browser exception to its NavigationError in one place ([84b6f4f](https://github.com/radio-garden/react-native-audio-browser/commit/84b6f4f876529915b64f3e8c96bf671b58d948f1))
* **android:** media layer merge delegates to the Transformable overload ([ce9fc69](https://github.com/radio-garden/react-native-audio-browser/commit/ce9fc69654d0fe1fe9dc5a45137fff8bd134bd36))
* **android:** move media URL resolution into BrowserUrlResolution ([6c19c51](https://github.com/radio-garden/react-native-audio-browser/commit/6c19c51a89d1dceb6af95c4e202747683aacd01d))
* **android:** NowPlayingUpdater — now-playing logic behind a NowPlayingSurface seam ([caf28ed](https://github.com/radio-garden/react-native-audio-browser/commit/caf28ed3c857d51e88164f0007a8b72fa3bfe57a))
* **android:** one button definition for session and notification layouts ([8eb9211](https://github.com/radio-garden/react-native-audio-browser/commit/8eb9211c0a19388f078c1a1fc1d7a470cd4a6584))
* **android:** one Capability decision core behind the session commands ([68c9e51](https://github.com/radio-garden/react-native-audio-browser/commit/68c9e510cf33d76d9cf730548bfd5b759efe3334))
* **android:** one teardown for a task swipe's shutdown and onDestroy ([fe664f8](https://github.com/radio-garden/react-native-audio-browser/commit/fe664f84e5fbd123171e04ad022b481c373d969f))
* **android:** one Track→MediaItem conversion; ResolvedTrackFactory deleted ([4aa5f7d](https://github.com/radio-garden/react-native-audio-browser/commit/4aa5f7d84d7eb27f49b5960d6090bd0fad5a6117))
* **android:** PlaybackStateMachine — pure transitions out of onEvents ([67544e6](https://github.com/radio-garden/react-native-audio-browser/commit/67544e6f61151a1d5226da28b338096db8227fc5))
* **android:** Player delegates now-playing to NowPlayingUpdater ([53c077b](https://github.com/radio-garden/react-native-audio-browser/commit/53c077b3fd55ece193a8de211d01ec7eb05b9e9e))
* **android:** rebuild a restamped media item in one place ([e598b85](https://github.com/radio-garden/react-native-audio-browser/commit/e598b85d9f66702c76dc280385cf0407fe10bab9))
* **android:** reduce the retry policy's error classification to one Boolean ([b266603](https://github.com/radio-garden/react-native-audio-browser/commit/b266603b9d0be012f70c5a29180e91f435d050a2))
* **android:** review follow-ups on the Player extractions ([029d9c3](https://github.com/radio-garden/react-native-audio-browser/commit/029d9c38ca441a43177c12ef8fdafecc5624c836))
* **android:** send remote outputs one item at a time, from one controller ([ae6867e](https://github.com/radio-garden/react-native-audio-browser/commit/ae6867ee1af03aa4f9ad8f5101bce4ff5d941f9e)), closes [#210](https://github.com/radio-garden/react-native-audio-browser/issues/210)
* **android:** single definition of transform-wins layer semantics ([b1f4c5a](https://github.com/radio-garden/react-native-audio-browser/commit/b1f4c5a471c13b162c3b25e6c085b22240dc7f15))
* **android:** single writer for PlayingState ([e8b8ffd](https://github.com/radio-garden/react-native-audio-browser/commit/e8b8ffd2d8cac798defdeb9a2ac217395fb0f936))
* **android:** state-machine review follow-ups ([a44baa4](https://github.com/radio-garden/react-native-audio-browser/commit/a44baa4ceb77575bc0afed7443b7b8fc583a6285))
* **android:** unify browse/search request building behind buildApiRequest ([b0dd889](https://github.com/radio-garden/react-native-audio-browser/commit/b0dd889c797d75f46e0342407dd6c4f31f06ab06))
* **carplay:** a code-only NavigationError gets a shorthand ([ceff50f](https://github.com/radio-garden/react-native-audio-browser/commit/ceff50fd7deb78bed6da014df37ef2dcaede8751))
* **events:** one emitter shape for every on* export ([a8ff8dc](https://github.com/radio-garden/react-native-audio-browser/commit/a8ff8dc417c06713b689cbcf14cadb479b5d85d0)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **example-nextjs:** drop the unreachable children fallback ([9e7233f](https://github.com/radio-garden/react-native-audio-browser/commit/9e7233fae427c53681ac2b1caf1a0164cf54a64d))
* extract browser config lowering into private browser-config module ([b406b70](https://github.com/radio-garden/react-native-audio-browser/commit/b406b701ff759347823613f633fe3a1067f1c8db))
* hold the play intent and connectivity in ReconnectPacer, and pin six more cases ([63e9f30](https://github.com/radio-garden/react-native-audio-browser/commit/63e9f306d0ba30f4973ca1b621be9d0884a6a444))
* **ios:** add a cancellable await for JS callbacks ([dd6bdf3](https://github.com/radio-garden/react-native-audio-browser/commit/dd6bdf35e0f61d0994721906a201031eefad030f))
* **ios:** apply the player options in one idempotent applyOptions ([8d0ff6d](https://github.com/radio-garden/react-native-audio-browser/commit/8d0ff6dd8e88111ee6f4690eec50853966d3211a))
* **ios:** ask the track-load handler once in TrackSelector ([cb9dc51](https://github.com/radio-garden/react-native-audio-browser/commit/cb9dc514e40471a99b403f2038ee1f01943c120d))
* **ios:** bound retry by silence and pace reconnects with the units ([ff980a3](https://github.com/radio-garden/react-native-audio-browser/commit/ff980a36537f8c47a44dad847d3fb699ef3c3b67))
* **ios:** build MediaIntentCriteria from the intent's fields alone ([f144079](https://github.com/radio-garden/react-native-audio-browser/commit/f144079c057a0cfda61b3491f15512f44e74f576))
* **ios:** build the player complete before publishing it ([7d783de](https://github.com/radio-garden/react-native-audio-browser/commit/7d783debddea6cfc60b3894055e48cda50a19b83))
* **ios:** build the player from init parameters; NetworkMonitor emits ([49eced8](https://github.com/radio-garden/react-native-audio-browser/commit/49eced83589b6e2a2b6434f86e3577e6dc489543))
* **ios:** call JS where the bridge's own events are emitted ([3b01910](https://github.com/radio-garden/react-native-audio-browser/commit/3b01910adcdd2af42f788142eda1aa71865a0c34))
* **ios:** cancel the CarPlay page watchdog in one place ([6022e94](https://github.com/radio-garden/react-native-audio-browser/commit/6022e94ae42d02b0dd81e1746c02c6365452d538))
* **ios:** claim the silent primer on the Load ([b117031](https://github.com/radio-garden/react-native-audio-browser/commit/b1170312492d4c6ff901f1ca82e94b97ecc99c6c))
* **ios:** compose request layers in one tested place ([120673d](https://github.com/radio-garden/react-native-audio-browser/commit/120673d4ce305464533d5232c4fef4affa0ed125))
* **ios:** cut CarPlay's list item and Now Playing comments to what the code cannot say ([dd5d49f](https://github.com/radio-garden/react-native-audio-browser/commit/dd5d49f4851e85b2f9a48611cd2df7539d52f5f9))
* **ios:** cut the bridge's comments to what the code cannot say ([f470ad0](https://github.com/radio-garden/react-native-audio-browser/commit/f470ad00db87fa0a596e59fe517a757343f5d976))
* **ios:** cut the Player's comments to what the code cannot say ([7fd9256](https://github.com/radio-garden/react-native-audio-browser/commit/7fd9256f0adf9e51ebb8723e822f6dfbc05334a1))
* **ios:** decide CarPlay artwork from the Browser layer's result ([3545453](https://github.com/radio-garden/react-native-audio-browser/commit/35454532c08b653012e1613f7ba6b60c6d6caa2e))
* **ios:** dedupe and simplify the audit fixes ([627dcdb](https://github.com/radio-garden/react-native-audio-browser/commit/627dcdbca4ee42db1184d2373faef0eb7ef426dc))
* **ios:** delete dead browser code and type HttpClient's method ([5209ae5](https://github.com/radio-garden/react-native-audio-browser/commit/5209ae5f06c7c4ed8c9b5359783a7899b6281bb6))
* **ios:** delete the bridge's dead code and identity wrappers ([728ee2a](https://github.com/radio-garden/react-native-audio-browser/commit/728ee2a64405e30c275ccae5c2c12bf4b3f17311))
* **ios:** derive the ErrorStatus from one pure rule ([c15b89b](https://github.com/radio-garden/react-native-audio-browser/commit/c15b89b784cd0d4454034c13fc0b6d74b30fd89e))
* **ios:** dispatch remote commands through one helper ([b1aa907](https://github.com/radio-garden/react-native-audio-browser/commit/b1aa90757890ddf575b96806231581e54dcf6bbd))
* **ios:** drive the publish's media-stack effects through the PlayerEngine ([e195dc0](https://github.com/radio-garden/react-native-audio-browser/commit/e195dc0c4127a668d8931e56e80db4042f247234))
* **ios:** drop iOS 15, make now-playing session-only ([0463d2e](https://github.com/radio-garden/react-native-audio-browser/commit/0463d2ec320b591e82b0d16281ef22d6d607718d))
* **ios:** drop RemoteCommand's payloads ([a670e3f](https://github.com/radio-garden/react-native-audio-browser/commit/a670e3f2aa6e8ee5b1893683bcbc9bf0d7f25d18))
* **ios:** drop the Player's queue pass-throughs ([82b4039](https://github.com/radio-garden/react-native-audio-browser/commit/82b4039c562f2da79c13ae9785601d8139207d2c))
* **ios:** drop the single-implementer protocols and route every failure one way ([d989ccd](https://github.com/radio-garden/react-native-audio-browser/commit/d989ccd0673ff6397aa50bb3bce7d0ceed2c65e3))
* **ios:** drop the unused CPInterfaceController.safePop(animated:) ([43a744e](https://github.com/radio-garden/react-native-audio-browser/commit/43a744e2fa5d06ada0edcb6162b98a852a02427e))
* **ios:** drop the write-only track cache ([2c277ad](https://github.com/radio-garden/react-native-audio-browser/commit/2c277ad1d72b1a8d8ae1f92b138bc74ab0235bb4))
* **ios:** expose BrowserManager's events as emitters ([fc6e72a](https://github.com/radio-garden/react-native-audio-browser/commit/fc6e72a1beb633b9b9543205bac99b08a8e40e29))
* **ios:** fold the bridge's small repetitions ([d852704](https://github.com/radio-garden/react-native-audio-browser/commit/d852704d9e463e28a70d7509289bc554ca79a479))
* **ios:** give each engine event one entry point in the Player ([7c01a57](https://github.com/radio-garden/react-native-audio-browser/commit/7c01a571662e6e4e8d46771f59aff742ff3ce875))
* **ios:** give playback persistence one owner ([fe91fdf](https://github.com/radio-garden/react-native-audio-browser/commit/fe91fdf5bbb3f3740e883a1a62105dc73b3033ce))
* **ios:** give the Browse Gate its own type ([a46e598](https://github.com/radio-garden/react-native-audio-browser/commit/a46e598604d17a231afeb692b2e420f54c5d37c3))
* **ios:** give the Load a type and one place to begin ([09f57f9](https://github.com/radio-garden/react-native-audio-browser/commit/09f57f9dcae342a468586c05a142c878c82ad2c5))
* **ios:** hold favorites in a FavoriteSet value type ([7f26808](https://github.com/radio-garden/react-native-audio-browser/commit/7f26808b63fa2b595aa31a25a5cd32c4c3881c07))
* **ios:** hold the deferred seek as pure state ([39cde22](https://github.com/radio-garden/react-native-audio-browser/commit/39cde22c81c085890c93087b13274ceef0d0418e))
* **ios:** hold the player's error as one ErrorStatus ([fbddccf](https://github.com/radio-garden/react-native-audio-browser/commit/fbddccf01c81b552df7c642bb42070a723845042))
* **ios:** invert the player layer: a Player over a PlayerEngine ([f1bb977](https://github.com/radio-garden/react-native-audio-browser/commit/f1bb9775c3c2587f7d53c7d16ae6d1762f09eb5a))
* **ios:** keep a cancelled CarPlay refresh out of the error log ([b1dde4f](https://github.com/radio-garden/react-native-audio-browser/commit/b1dde4f30e08094389c0bfdce1c7f2d6c19a0332))
* **ios:** keep navigation errors in one state that a newer report wins ([67973f2](https://github.com/radio-garden/react-native-audio-browser/commit/67973f2be371bd1c10b872717c21ad000ead99ea))
* **ios:** keep the now-playing state in NowPlayingUpdater ([ef5a775](https://github.com/radio-garden/react-native-audio-browser/commit/ef5a775ae926967a6a1fe428d9fac55dd05a779c))
* **ios:** let JsonModels' memberwise inits replace the hand-written ones ([792aac3](https://github.com/radio-garden/react-native-audio-browser/commit/792aac36e29d3c4c6b47e4c7891ad785505addbe))
* **ios:** let SleepTimerManager own its VolumeFader ([a1c2208](https://github.com/radio-garden/react-native-audio-browser/commit/a1c22082577e5cec013bf0d06ae1e61a2bab23fe))
* **ios:** load CarPlay artwork as session tasks ([91a8017](https://github.com/radio-garden/react-native-audio-browser/commit/91a8017425671fa1cacec92d7fc340289cc36617))
* **ios:** make CarPlay's concurrent gate decisions and refreshes child tasks ([f0071ae](https://github.com/radio-garden/react-native-audio-browser/commit/f0071aed671d9510466b6302966e8ff6b8858569))
* **ios:** make HttpClient throw, and give its errors readable messages ([dbab0d9](https://github.com/radio-garden/react-native-audio-browser/commit/dbab0d94aa50d1ae891e3fb2ab0cf96918fd0a9f))
* **ios:** make invalidate-all one BrowserManager.invalidateAll() ([8c6266d](https://github.com/radio-garden/react-native-audio-browser/commit/8c6266d0d6662b529f2e9a565ba2123e538422a8))
* **ios:** make SimpleRouter an enum that parses each segment once ([1067811](https://github.com/radio-garden/react-native-audio-browser/commit/106781135df5691dd4cc066e600909e85c7ea10c))
* **ios:** merge the retry policy and its error handling into one RetryLoop ([4076c32](https://github.com/radio-garden/react-native-audio-browser/commit/4076c32ff92742035d55f312ebddfa4dffa1363c))
* **ios:** move a search's query params and cache key onto SearchParams ([1e6213d](https://github.com/radio-garden/react-native-audio-browser/commit/1e6213dca5b7391bfafca3f5e9be213553aae606))
* **ios:** move CarPlay's Now Playing button rules into a tested file ([01ee965](https://github.com/radio-garden/react-native-audio-browser/commit/01ee96541d724d40618300e9cad67e16e7b7db9d))
* **ios:** move contextual-path stamping out of PageResolver ([f4a0cd3](https://github.com/radio-garden/react-native-audio-browser/commit/f4a0cd33e72e2cbd304cb3ed558d65c5dec17c3d))
* **ios:** move MediaIntentCriteria to CarPlay/ ([120fef7](https://github.com/radio-garden/react-native-audio-browser/commit/120fef7992738f2151a3e094f8de2e4990abc9b2))
* **ios:** move queue expansion into SectionScope.queue ([f5ad7d6](https://github.com/radio-garden/react-native-audio-browser/commit/f5ad7d64724a236c040685b499bed30499b9c80f))
* **ios:** move SectionPresentation to CarPlay ([0e6b09a](https://github.com/radio-garden/react-native-audio-browser/commit/0e6b09a471837701c3727695235121e97508cf26))
* **ios:** move Siri playback out of the bridge ([f5009f2](https://github.com/radio-garden/react-native-audio-browser/commit/f5009f2928c5dbf2f4c81ff9bab7ecaf6d03810c))
* **ios:** move the artwork request order into RequestLayer ([550efb1](https://github.com/radio-garden/react-native-audio-browser/commit/550efb1d19e47f2256e30edefbce44d913707337))
* **ios:** move the audio session into AudioSessionController ([56f6ddd](https://github.com/radio-garden/react-native-audio-browser/commit/56f6ddd5bb731c1168e19726e25a3416b569e885))
* **ios:** move the healthy-playback refill into RetryLoop ([37ecc30](https://github.com/radio-garden/react-native-audio-browser/commit/37ecc3021415360077b6f6c1dccc506a7f68e04b))
* **ios:** observe each AVPlayer and AVPlayerItem with one observer ([12f2e4f](https://github.com/radio-garden/react-native-audio-browser/commit/12f2e4f65d4f79b8bc36acb78f30160bc3b26f4c))
* **ios:** parse JsonStyle's shared declarations once ([b683be7](https://github.com/radio-garden/react-native-audio-browser/commit/b683be7a16127be8f00ce4aa36da55826784876a))
* **ios:** preview a tapped track on Now Playing through the Player ([368869a](https://github.com/radio-garden/react-native-audio-browser/commit/368869aa386cfaaf59ce86988682f876703ecf98))
* **ios:** publish the coordinator's state from one diff ([f069e85](https://github.com/radio-garden/react-native-audio-browser/commit/f069e850fdd4ad2f14f8773af1d53eed2bb1ca2f))
* **ios:** put the active-track favorite swap on TrackPlayer ([a21c540](https://github.com/radio-garden/react-native-audio-browser/commit/a21c54047f7904d5d7cdfea165513db764171cba))
* **ios:** rank the now-playing lines in a tested NowPlayingLines ([87c5657](https://github.com/radio-garden/react-native-audio-browser/commit/87c56579eabf42fc1ac504f23f1e0cd134384b04))
* **ios:** remove dead code ([9680289](https://github.com/radio-garden/react-native-audio-browser/commit/9680289f3842b79c5125e4dda0f5830e696acb3c))
* **ios:** remove the unused duration callback ([6332145](https://github.com/radio-garden/react-native-audio-browser/commit/6332145a18cfcbb9322645c850dc01736cd1fa86))
* **ios:** render SF Symbols in one place ([d05073a](https://github.com/radio-garden/react-native-audio-browser/commit/d05073ac86f3dbd87b0ffdde903c1a33bc3ced1d))
* **ios:** replace OnceValue with a main-actor ReadyValue ([4713f5d](https://github.com/radio-garden/react-native-audio-browser/commit/4713f5d0f2799838afd09dfb7b4836d2dcbf6bb9))
* **ios:** require MediaLoader's URL resolver and drop its main-actor hops ([29c893d](https://github.com/radio-garden/react-native-audio-browser/commit/29c893d8fc73a61dfc934964215c3e3193b8494c))
* **ios:** route invalidateAll's failed reload through the bridge's one report ([2d60288](https://github.com/radio-garden/react-native-audio-browser/commit/2d60288be7b74d6a79ed15defa2038564c3a44e9))
* **ios:** route remote commands through one handler ([cefdc05](https://github.com/radio-garden/react-native-audio-browser/commit/cefdc05ce68d22349e5e68aa2a51be5e96b6bed9))
* **ios:** run CarPlay as a session created once the player is ready ([3c3883e](https://github.com/radio-garden/react-native-audio-browser/commit/3c3883ea093a7e0e561a00ab655134e6fef353c7))
* **ios:** set now-playing fields by key ([cfd18c7](https://github.com/radio-garden/react-native-audio-browser/commit/cfd18c7aeb5727461fcad9a640c0f1da4da908f0))
* **ios:** shrink BrowserConfig and call handleTrackLoad on the main actor ([03a5db8](https://github.com/radio-garden/react-native-audio-browser/commit/03a5db8c32e703732a1b4f43057ae5e5671a07d8))
* **ios:** shrink LRUCache to an ordered array ([0ef1dc0](https://github.com/radio-garden/react-native-audio-browser/commit/0ef1dc04efa899544a67bfb7c3ba3ccc142a0c8b))
* **ios:** single source of truth for active-track favorited ([#3245](https://github.com/radio-garden/react-native-audio-browser/issues/3245)) ([caf1a5a](https://github.com/radio-garden/react-native-audio-browser/commit/caf1a5a7ef0965abe5b20e9b1069c5a966f9fe69))
* **ios:** split BrowserManager into a page resolver and a request pipeline ([6c1b166](https://github.com/radio-garden/react-native-audio-browser/commit/6c1b166086e54487779f7e60b0f735bd12bb4659))
* **ios:** split the bridge into files by spec area ([ebbc687](https://github.com/radio-garden/react-native-audio-browser/commit/ebbc687e07c1dd954d9c5be5f7970cf7c9d7166b))
* **ios:** stop writing the now-playing playbackState ([55b4a7b](https://github.com/radio-garden/react-native-audio-browser/commit/55b4a7b929bf049bd29a59b4453413beeeffe9ca))
* **ios:** switch command centers directly and read skip state from the queue ([d95b0cf](https://github.com/radio-garden/react-native-audio-browser/commit/d95b0cff366055dabcc1b94966b71208761be9cc))
* **ios:** tidy media-reset + AirPlay-watchdog wiring ([b374615](https://github.com/radio-garden/react-native-audio-browser/commit/b3746155e948dce5902466ad0f4541a2af623461))
* **ios:** use Subscription in CarPlay and refresh the phase 3 docs ([fd28657](https://github.com/radio-garden/react-native-audio-browser/commit/fd2865721edf2d2d1cdc4804f7a3188af1dc646e))
* **ios:** vend the Siri handlers from one Swift switch ([8f902ce](https://github.com/radio-garden/react-native-audio-browser/commit/8f902ce6cb60885de5e44817767572f276b2c1cd))
* rename setPlaybackInterval → trackPlaybackTime ([d1b8221](https://github.com/radio-garden/react-native-audio-browser/commit/d1b8221db3f78993b46108f771d9736127402050))
* replace nowPlayingUrlTemplate with top-level nowPlayingArtwork config kind ([9c04201](https://github.com/radio-garden/react-native-audio-browser/commit/9c042016e7cd936b8174f03b0ad08549e413dabe))
* **spec:** rename onSearch to search ([5277418](https://github.com/radio-garden/react-native-audio-browser/commit/5277418e298e5fe237857227166f611088792a4e)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **surface:** keep internals out of the runtime export barrel ([1496452](https://github.com/radio-garden/react-native-audio-browser/commit/1496452667ebffd18bd9c9a97b75f35091748459)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **ts:** drop redundant mounted guard in usePolledProgress ([16f6350](https://github.com/radio-garden/react-native-audio-browser/commit/16f6350143c78f0ca362da528cacbeb9b219dc92))
* **types:** seal the native bridge layer from the published types ([b0294d8](https://github.com/radio-garden/react-native-audio-browser/commit/b0294d8f2afb5954a5aaa3875d609d2f0a5d6d6b))
* unify progress + interval timers into shared PlaybackTimer ([ded05f1](https://github.com/radio-garden/react-native-audio-browser/commit/ded05f1e966d088a47417c6e28dc3a9c129d9a97))
* **web:** copy the queue at the API boundary, not in the getter ([3be2495](https://github.com/radio-garden/react-native-audio-browser/commit/3be249531663b7efe98ca850e2f2f597d9aacafa))
* **web:** extract PlaybackTimer for the progress/interval timers ([d1a0844](https://github.com/radio-garden/react-native-audio-browser/commit/d1a08440c903cec5763ce7373c0fe04d511c08e3))
* **web:** extract PlayingState derivation into a tested pure function ([9c5283f](https://github.com/radio-garden/react-native-audio-browser/commit/9c5283faa7733ab93fd7fcd98b05a74c3b7c8bc2))
* **web:** extract pure track-navigation classifier ([7e08ed3](https://github.com/radio-garden/react-native-audio-browser/commit/7e08ed3f1e388f31bc74d8e1218284cccc925041))
* **web:** extract QueueManager from the player inheritance chain ([de47d93](https://github.com/radio-garden/react-native-audio-browser/commit/de47d93b22945280073bcf029d84672ac3032897))
* **web:** rename PlaylistPlayer → QueuePlayer per CONTEXT glossary ([f0b2a90](https://github.com/radio-garden/react-native-audio-browser/commit/f0b2a90f67bd230f081ff7f38bce7de0d7998d66))

### Documentation

* a Track carrying both path and src is treated as playable ([f170b65](https://github.com/radio-garden/react-native-audio-browser/commit/f170b657f9cf884e9283f99a016cad84bf9c9b4a))
* add a hero button that copies agent instructions ([bdc2da0](https://github.com/radio-garden/react-native-audio-browser/commit/bdc2da0e678ab0a883d80f4f8453d7513b74534d))
* add Artwork guide, refresh guides and API reference ([1d63157](https://github.com/radio-garden/react-native-audio-browser/commit/1d631572a1dc0b9f5399b5d41ae0d7151b160265))
* add Browse Gate to the domain glossary ([95d4a54](https://github.com/radio-garden/react-native-audio-browser/commit/95d4a54fcc994f06a638f076b5c8108f4b56d3a2))
* add CONTEXT.md domain glossary ([21a62fa](https://github.com/radio-garden/react-native-audio-browser/commit/21a62fa6809a1077905bd8973afdc10b8e9933ef)), closes [#39](https://github.com/radio-garden/react-native-audio-browser/issues/39) [#40](https://github.com/radio-garden/react-native-audio-browser/issues/40)
* add Favorites guide and align browse-tree vocabulary ([e8ab0ca](https://github.com/radio-garden/react-native-audio-browser/commit/e8ab0cae1f31c9e9ee7b71473a3a19be522e8867))
* add README, contributing/CoC scaffolding, and search-guide pointer ([c80ed2e](https://github.com/radio-garden/react-native-audio-browser/commit/c80ed2efbc5f782ab56ed60fd07635c777ca8609))
* ADR 0002 — voice intents handled in-app via a single play funnel ([a52bc97](https://github.com/radio-garden/react-native-audio-browser/commit/a52bc97d66d5ea8a260b0e18787e88f77dc8bf6f))
* ADR 0007 — the browse-address field is named path ([1a18907](https://github.com/radio-garden/react-native-audio-browser/commit/1a189073ec615e479963fd83e7345505f99d0742))
* ADR 0010 — sections are first-class (proposed) ([1d4f7e8](https://github.com/radio-garden/react-native-audio-browser/commit/1d4f7e89db27a06b46c9cbda8cce920b4d4e67de)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93) [#122](https://github.com/radio-garden/react-native-audio-browser/issues/122)
* **adr:** say what close=N sends in 0014's short-burst consequence ([7030c8d](https://github.com/radio-garden/react-native-audio-browser/commit/7030c8dbf3406a090fd7fdf21719d1bab3c04baf))
* **adr:** web converges with native on contracts, not class structure ([e837295](https://github.com/radio-garden/react-native-audio-browser/commit/e83729521c4d8709bbb33f6492310b77589a0a41)), closes [#82](https://github.com/radio-garden/react-native-audio-browser/issues/82) [#82](https://github.com/radio-garden/react-native-audio-browser/issues/82)
* **ai:** split out and refresh platform architecture docs ([7bfded4](https://github.com/radio-garden/react-native-audio-browser/commit/7bfded4c9f4bffe0e15622deba1250f894e13385))
* **android:** note play()'s prepare() is a no-op unless STATE_IDLE ([1623e1a](https://github.com/radio-garden/react-native-audio-browser/commit/1623e1ac84dc5ede70818b0e3bf0375be30cba4f))
* **android:** rebuild the comments in the Android browse tree ([2e9efff](https://github.com/radio-garden/react-native-audio-browser/commit/2e9effff307828eef5d4913cd88ccc33a957b265))
* **android:** rebuild the comments in the Android entry points and service ([e35894d](https://github.com/radio-garden/react-native-audio-browser/commit/e35894d81436e68f523bea8c91910817685b06e3))
* **android:** rebuild the comments in the Android HTTP and TLS code ([cf119c2](https://github.com/radio-garden/react-native-audio-browser/commit/cf119c23fd130de8304890339fbe0fef1f22e9ac))
* **android:** rebuild the comments in the Android models, extensions, Cast and utilities ([de850d9](https://github.com/radio-garden/react-native-audio-browser/commit/de850d979094f9eb040589bb6ce9ac6649966428))
* **android:** rebuild the comments in the Android player ([ec6d238](https://github.com/radio-garden/react-native-audio-browser/commit/ec6d238c127a9a9f780621d41390574ab623552f))
* **android:** rebuild the comments in the Android remote switch ([de0ab6c](https://github.com/radio-garden/react-native-audio-browser/commit/de0ab6c39f07e199a77c825961f972285bdfd4b6))
* **android:** rebuild the comments in the Android Sonos support ([18ea4a0](https://github.com/radio-garden/react-native-audio-browser/commit/18ea4a0b4223e6578925d18baa83a5c12e704429))
* **android:** record why the play-from-search filter is exported ([94a3997](https://github.com/radio-garden/react-native-audio-browser/commit/94a3997355d49288582386b87e3641277a8dba87)), closes [#96](https://github.com/radio-garden/react-native-audio-browser/issues/96)
* **android:** rework the MediaSessionCallback comments ([d2c28df](https://github.com/radio-garden/react-native-audio-browser/commit/d2c28df71b8d1c0e647329d24d7ec61d4d34559a))
* **android:** say onEvents walks events in constant order ([f6d4339](https://github.com/radio-garden/react-native-audio-browser/commit/f6d4339155b0b6520dcb749d03a691fd9435574a))
* **android:** say only a hidden-API bypass reaches a Sonos room's volume ([0822741](https://github.com/radio-garden/react-native-audio-browser/commit/0822741d1eddfdaaf9839c6504383de734a1e17d))
* **android:** state what installing AIA chasing opts you into ([0ec97b4](https://github.com/radio-garden/react-native-audio-browser/commit/0ec97b47e6a1078410429e3651a8678e180189a9))
* **browse-gate:** make buttonTitle's CarPlay layout-switch explicit ([d47d44f](https://github.com/radio-garden/react-native-audio-browser/commit/d47d44f85697da02ad08f557d148ab8fefb2e2d9))
* **browse-gate:** rewrite gate docs in plainer language ([fe617b2](https://github.com/radio-garden/react-native-audio-browser/commit/fe617b2ddca3013ac5674f5ba1c602adb58c6c7b))
* **browser:** document request/browse resolver option on the public API ([60631a3](https://github.com/radio-garden/react-native-audio-browser/commit/60631a3625282d8a9d7063acba37927da170d898))
* CarPlay SDK capability audit + runnable feature lab ([2a79dac](https://github.com/radio-garden/react-native-audio-browser/commit/2a79dac1e34386ee15d556da79d71a38eaab8398))
* **carplay:** drop the obsolete Intents Extension; document in-app Siri handling ([4352082](https://github.com/radio-garden/react-native-audio-browser/commit/4352082e384a51751a41bf0840d91761c55490f6))
* **CONTEXT:** refine glossary in term-by-term pass ([6ab3523](https://github.com/radio-garden/react-native-audio-browser/commit/6ab3523efe4226ef7e8a7f85189eecd4221421b2))
* **CONTEXT:** tighten glossary after independent review ([d10e5c0](https://github.com/radio-garden/react-native-audio-browser/commit/d10e5c0d8de7b67ef123cf4f6f87b60c6886f5c0)), closes [#41](https://github.com/radio-garden/react-native-audio-browser/issues/41)
* correct route matching, response shapes, artwork headers, and layering docs ([885e7ae](https://github.com/radio-garden/react-native-audio-browser/commit/885e7ae2edad7f1f8cd473e6868859b89aa48d6f))
* correct the ADRs' claims about current code ([cf5f9ab](https://github.com/radio-garden/react-native-audio-browser/commit/cf5f9abfaf788dfb805d4b7afbce3d40100a8a2c))
* correct the guides against the code ([7b92e36](https://github.com/radio-garden/react-native-audio-browser/commit/7b92e36e65db36b081d002254c5db25bf29560f8))
* correct the README, glossary and site pages ([632f68b](https://github.com/radio-garden/react-native-audio-browser/commit/632f68b44e9d74664d19f315592e98b88f5e9617))
* cover in-app search — search(), hasSearch(), navigate-on-tap ([57e65e2](https://github.com/radio-garden/react-native-audio-browser/commit/57e65e2b8c93eb1254ce48e66d2f6c4071605a66))
* cross-link README to guides and API; add Track Player migration callout ([64e1c7a](https://github.com/radio-garden/react-native-audio-browser/commit/64e1c7a511dd88d935a7f62d3881e7e62507c757))
* cut the page banner down to one line ([4f2c810](https://github.com/radio-garden/react-native-audio-browser/commit/4f2c8109f0ba7f0abb3c36e4791bece11fc0af08))
* define Artwork vs image in the glossary ([411d4fb](https://github.com/radio-garden/react-native-audio-browser/commit/411d4fb7e127a234ec1c215b4d3faf5f6865f0ad))
* define Request-Config Layer in the domain glossary ([ac1f07a](https://github.com/radio-garden/react-native-audio-browser/commit/ac1f07a29d8447932eac9c8f0db38e9ac51b5ec9))
* describe Google Cast in the audio output guide ([5948d46](https://github.com/radio-garden/react-native-audio-browser/commit/5948d46e12b7e507faec1279a06c37a741b5ec8f))
* describe how a live track pauses ([7546799](https://github.com/radio-garden/react-native-audio-browser/commit/7546799f1bd0e95db013e7dbf86fc4282df04750))
* describe Sonos in the audio output guide ([e2b4902](https://github.com/radio-garden/react-native-audio-browser/commit/e2b4902c17587ce933d28f228eeacf550a332c05))
* describe the stream server in the contributing guide ([6f0bb11](https://github.com/radio-garden/react-native-audio-browser/commit/6f0bb1111830a62982172a4ff08656fc20d802da))
* design spec for AAOS browse artwork content:// provider ([#63](https://github.com/radio-garden/react-native-audio-browser/issues/63)) ([3f8e012](https://github.com/radio-garden/react-native-audio-browser/commit/3f8e0124aa8c6f6209535b7134a43d795f0e9c80))
* design spec for CarPlay search button ([2d63bea](https://github.com/radio-garden/react-native-audio-browser/commit/2d63bea78c89c42e906a5cccd3af4ab4a5b6e973))
* document retrying errors, the split budgets, and the now-playing election ([3a3ff24](https://github.com/radio-garden/react-native-audio-browser/commit/3a3ff248060381d564e6e188d98c601942d7f5d9))
* drop bookmark from the capability-defaults comment ([0e62894](https://github.com/radio-garden/react-native-audio-browser/commit/0e62894498a3bad3d8b636af2767dab5f3907aa0))
* expand glossary prose guidance; clarify favorites surfacing & setFavorites ([fee9cfe](https://github.com/radio-garden/react-native-audio-browser/commit/fee9cfef55971863330f1b779f8dd8f40b8bfcaa))
* expand now-playing guide — the four metadata layers ([78a8314](https://github.com/radio-garden/react-native-audio-browser/commit/78a8314f34d2a581eb7686a61c60622757715d7b))
* fail the site build on a dead link ([62006ee](https://github.com/radio-garden/react-native-audio-browser/commit/62006eea315fc786cac025e39dafb60a52fb2a66))
* fix configureBrowser example and document reconfigure semantics ([8ab2224](https://github.com/radio-garden/react-native-audio-browser/commit/8ab2224066ce4cf26196d0023c82e2964d8b3f86))
* fix five guide contradictions found in a fresh-reader review ([3745f85](https://github.com/radio-garden/react-native-audio-browser/commit/3745f85a9e52828f0408ff055e26e4d0265e7781))
* fix plan Android test command (apps/example-native/android, ANDROID_HOME) ([df801f6](https://github.com/radio-garden/react-native-audio-browser/commit/df801f6e1b6581311e6b4a5fff4709d3ff17e61c))
* fix stale BrowserSource cross-reference to SearchSource shape ([f5c2ba4](https://github.com/radio-garden/react-native-audio-browser/commit/f5c2ba4b32364982a2d8eb11cdcd0610e245d864))
* fix Track.favorited comment to name the `favorite` capability ([842fd6f](https://github.com/radio-garden/react-native-audio-browser/commit/842fd6f6be2bf157a37ac2611cf798c74a626ac3))
* follow the remote button layout rename ([e083d26](https://github.com/radio-garden/react-native-audio-browser/commit/e083d26a7959a20712cf26f0577f20ebf48a7f9c))
* **gate:** spec to button-less API (drop buttonTitle/onButtonPressed; shouldGate→GateResolver) ([7270116](https://github.com/radio-garden/react-native-audio-browser/commit/727011675af5d0d83feb5c4baecc109b538c8c6f))
* **gate:** state that the gate is iOS and Android only ([918c423](https://github.com/radio-garden/react-native-audio-browser/commit/918c4239178f26e506d627e9ecde65ba0ed03753)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **gate:** task reports (2-3, 4, 6) ([f1e8498](https://github.com/radio-garden/react-native-audio-browser/commit/f1e84988f854c6e44f3a7a21f36426ea420a85f3))
* **gating:** [#61](https://github.com/radio-garden/react-native-audio-browser/issues/61) folded into [#62](https://github.com/radio-garden/react-native-audio-browser/issues/62) (Part 1); update proposal status ([c39e047](https://github.com/radio-garden/react-native-audio-browser/commit/c39e047034c1c73f3dabbc7a53edb1b84e4d5d3d))
* **gating:** link proposal to issues [#61](https://github.com/radio-garden/react-native-audio-browser/issues/61)/[#62](https://github.com/radio-garden/react-native-audio-browser/issues/62); retitle (throw-based) ([b6d3433](https://github.com/radio-garden/react-native-audio-browser/commit/b6d343357dac3dfe7a1be1e998870731a640a0bf))
* **gating:** proposal — throw GatedError mechanism + review outcome (onBrowseGate/[#61](https://github.com/radio-garden/react-native-audio-browser/issues/61), defer rest) ([8de7e41](https://github.com/radio-garden/react-native-audio-browser/commit/8de7e419bbadafe20e5ac41d38cd84fcf59ef066))
* give each glossary term its own heading ([20e5a50](https://github.com/radio-garden/react-native-audio-browser/commit/20e5a50b8ab0c0f5c214338de456ddd76bc94e90))
* how to enable AIA intermediate-cert chasing on Android ([3b3f1c1](https://github.com/radio-garden/react-native-audio-browser/commit/3b3f1c13a7e398c959d19f47e880b29d5b86e759))
* implementation plan for AAOS artwork content:// provider ([#63](https://github.com/radio-garden/react-native-audio-browser/issues/63)) ([23b6b9c](https://github.com/radio-garden/react-native-audio-browser/commit/23b6b9ca47bf4fd448e7dc57035456a243cdd855))
* **ios:** cut comment blocks the compiler already enforces ([546c6dd](https://github.com/radio-garden/react-native-audio-browser/commit/546c6ddd97a80e483fc01fb4d5dd8a828b707c8c)), closes [#SendableClosureCaptures](https://github.com/radio-garden/react-native-audio-browser/issues/SendableClosureCaptures)
* **ios:** describe QueueChange and drop the removed files ([a99c411](https://github.com/radio-garden/react-native-audio-browser/commit/a99c4112511e821a3411bd4a6582dd4af9d9a8d0))
* **ios:** describe the bridge split and the types phase 3 added ([70db29a](https://github.com/radio-garden/react-native-audio-browser/commit/70db29aa988ad523fa01bcf09c7d4ea8c4dbb144))
* **ios:** describe the bridge's new seams ([56b5a3a](https://github.com/radio-garden/react-native-audio-browser/commit/56b5a3ad6986080c305edae4be67d90e6515bd26))
* **ios:** describe the Player's new owners in the architecture docs ([82a57da](https://github.com/radio-garden/react-native-audio-browser/commit/82a57da2c64b68d2a72ccbc767bc023f703cf43a))
* **ios:** drop dead engine settings and stale names ([029912b](https://github.com/radio-garden/react-native-audio-browser/commit/029912b81c8f0a8889628c32d94b9dd08e71cece))
* **ios:** rebuild the comments in the iOS browse tree ([d6e7bfe](https://github.com/radio-garden/react-native-audio-browser/commit/d6e7bfeaeb6c2c301e3305c875950144d9a999b4))
* **ios:** rebuild the comments in the iOS CarPlay support ([fbf61c4](https://github.com/radio-garden/react-native-audio-browser/commit/fbf61c4bc1c22033131be9f2c3ef6e4273c1a803))
* **ios:** rebuild the comments in the iOS entry points and models ([b6139dc](https://github.com/radio-garden/react-native-audio-browser/commit/b6139dc9165a2a12a94d155d9a07142eff746b23))
* **ios:** rebuild the comments in the iOS extensions ([fbd497c](https://github.com/radio-garden/react-native-audio-browser/commit/fbd497c5ea118b83677c82853db7b2cee4bf92d1))
* **ios:** rebuild the comments in the iOS player ([9a0ba04](https://github.com/radio-garden/react-native-audio-browser/commit/9a0ba043c7604acb7a2c451cd38b5832db5e6503))
* **ios:** rebuild the comments in the iOS tests ([5c4f895](https://github.com/radio-garden/react-native-audio-browser/commit/5c4f895a1fef10eaa4a51a9db5f05d64ffda5af4))
* **ios:** rebuild the comments in the iOS utilities ([7b517db](https://github.com/radio-garden/react-native-audio-browser/commit/7b517db88a1d636aae7718cd8b2c3144ab9f104b))
* **ios:** say why the AirPlay nudge stays outside the retry loop ([03150f0](https://github.com/radio-garden/react-native-audio-browser/commit/03150f0fafdc967e4b0c1556aa0de07829692386))
* live streams guide — formats, dropouts, fresh URLs, live edge ([98b7365](https://github.com/radio-garden/react-native-audio-browser/commit/98b7365bc244eaa14d4f7cd01bb115765cc12c79)), closes [#133](https://github.com/radio-garden/react-native-audio-browser/issues/133)
* make the API reference navigable — types in the sidebar, real titles ([ed74511](https://github.com/radio-garden/react-native-audio-browser/commit/ed74511e9640ff889a2e729376d495f779b76ad6))
* match the API doc comments to what each platform does ([0bcf101](https://github.com/radio-garden/react-native-audio-browser/commit/0bcf101f75d2b6799822ef32eecf4cb21d5fa66b))
* **metadata:** mark the three metadata events as native-only ([fcb72f0](https://github.com/radio-garden/react-native-audio-browser/commit/fcb72f05c1a6b48737ded3875b8c1c1285505051)), closes [#118](https://github.com/radio-garden/react-native-audio-browser/issues/118) [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* move the index pointer into the frontmatter ([082639a](https://github.com/radio-garden/react-native-audio-browser/commit/082639ae612714dd8a4e4263b0c4bca774dedcb9))
* name the destination on the agent-instructions button ([fdfbb8a](https://github.com/radio-garden/react-native-audio-browser/commit/fdfbb8aae3f9252c080005781cad18bc6f285870))
* place the index key next to url ([874f98b](https://github.com/radio-garden/react-native-audio-browser/commit/874f98b17eea931fcf8ce8f04a114b22450a0349))
* plainer style vocabulary — roles, advertised layout, parent item ([7b0d553](https://github.com/radio-garden/react-native-audio-browser/commit/7b0d553f9d9b8b55bbb6edaf08f9ac66d343bfd6))
* **plan:** Android Assistant like -> favorites; remove public rating API ([0faca4a](https://github.com/radio-garden/react-native-audio-browser/commit/0faca4a3d276fffd43ef60ee5420b923ce63418f))
* point every Markdown page at the docs index ([9df0ab4](https://github.com/radio-garden/react-native-audio-browser/commit/9df0ab4589135fde138041102f540f4b5e251e79))
* record that a remote plays one item and the switch owns the queue ([427bdd9](https://github.com/radio-garden/react-native-audio-browser/commit/427bdd9fd981586b3cd09f015ee59e59361b3688))
* record the style lab verdicts in the SDK audit ([4846dae](https://github.com/radio-garden/react-native-audio-browser/commit/4846dae01c06f97b1c2f9b1461df58083c11b87b)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* remove TODO.md (triaged into GitHub issues) ([997f707](https://github.com/radio-garden/react-native-audio-browser/commit/997f707f134c13bdedb01b682eee4cc3b82be782))
* rename CONTEXT.md to GLOSSARY.md ([2aa7f5c](https://github.com/radio-garden/react-native-audio-browser/commit/2aa7f5c9fa6171c3f69d33f52d130dfaa0902413))
* rename now-playing-metadata guide to now-playing (scope outgrew the name) ([e1afce6](https://github.com/radio-garden/react-native-audio-browser/commit/e1afce68c60a6ca8671490711df9cce36e9fef20))
* request-pipeline unification implementation plan ([4c7d225](https://github.com/radio-garden/react-native-audio-browser/commit/4c7d225b775feb4ea04ec0ccc77318dabe81abcb))
* restate retry as silence bounds, connects pace (ADR 0014) ([3ce62fd](https://github.com/radio-garden/react-native-audio-browser/commit/3ce62fdd335f095947335a1b5533bcda77f0358c))
* revise AAOS artwork spec after review (exported provider, browse-only rewrite, drop cold-start fallback) ([63db955](https://github.com/radio-garden/react-native-audio-browser/commit/63db95535829df74605b9cce1a914c2acb86d849))
* revise AAOS artwork spec after review (exported provider, browse-only rewrite, drop cold-start fallback) ([c9b4c6c](https://github.com/radio-garden/react-native-audio-browser/commit/c9b4c6cd9a22a425ccae9c49d0a64e9ee8acd96b))
* rewrite internal links in the Markdown pages to their .md twins ([98ea057](https://github.com/radio-garden/react-native-audio-browser/commit/98ea057970d34ac23fb07949f1d73d9de72292e1)), closes [api/features/queue/#setqueue](https://github.com/radio-garden/api/features/queue//issues/setqueue)
* rewrite README intro and Features list ([a603db4](https://github.com/radio-garden/react-native-audio-browser/commit/a603db44de07fb276e3c23528d9d973d0285452b))
* say how a paused seekable live track buffers ([8a4f794](https://github.com/radio-garden/react-native-audio-browser/commit/8a4f7948735587427b2abaf5433317062b95c013))
* say Xcode 27 needs Nitro's [#1824](https://github.com/radio-garden/react-native-audio-browser/issues/1824) fix to launch on iOS below 18 ([39d773b](https://github.com/radio-garden/react-native-audio-browser/commit/39d773b83294c3664b16650c5c728f79b3bf5fa2)), closes [margelo/nitro#1652](https://github.com/margelo/nitro/issues/1652) [margelo/nitro#2052](https://github.com/margelo/nitro/issues/2052)
* **search:** note reference='my' resolution via callback or transform ([adfc9e0](https://github.com/radio-garden/react-native-audio-browser/commit/adfc9e0e86aa7bf667f7eb61d8a91783b422860e))
* **search:** play-funnel reference+SearchMode plan + glossary update ([694c24f](https://github.com/radio-garden/react-native-audio-browser/commit/694c24f02b8f4b99dfaee7786513b18607ed955f))
* section styling design — style as a declaration block (ADR 0011) ([15baab4](https://github.com/radio-garden/react-native-audio-browser/commit/15baab43b93b48df3f7e4087857ee56d670bc98b))
* sections vocabulary, guides, examples; ADR 0010 accepted ([7eb74c3](https://github.com/radio-garden/react-native-audio-browser/commit/7eb74c3575412a60db694a2f6f2920d5636e3a48))
* serve the docs as Markdown for coding agents ([e51cdc9](https://github.com/radio-garden/react-native-audio-browser/commit/e51cdc9e16270427d78b96bea42229d1af88ebc9))
* skip-allowance example for flashNowPlaying ([85ea88e](https://github.com/radio-garden/react-native-audio-browser/commit/85ea88e81a921f8951aab53cd402867f7a8c9c2d))
* **spec:** Android Assistant like -> favorites; remove public rating API ([460e136](https://github.com/radio-garden/react-native-audio-browser/commit/460e136f7793fb2dcaa895d9151f3ee5ae8dd812))
* **src:** state the export rules once, in a CLAUDE.md ([3b237bd](https://github.com/radio-garden/react-native-audio-browser/commit/3b237bd4a7c9716121027998f5dfa73156061cac))
* state each fact once and drop what goes stale ([ba70917](https://github.com/radio-garden/react-native-audio-browser/commit/ba7091759b35fdb710238cf663ffa9219da0a0a5))
* state which tile families take a shape and an accessory ([d105061](https://github.com/radio-garden/react-native-audio-browser/commit/d1050615b68b912e466031965d65974d73d3cf0c)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* style mechanics named — inherited properties, scope override ([71aea0c](https://github.com/radio-garden/react-native-audio-browser/commit/71aea0c2c3ebb1511c912354118edbb7d0491e55))
* the section-header lab session — findings and the reconciliation ([f9f3159](https://github.com/radio-garden/react-native-audio-browser/commit/f9f31595007cacece441cd8129701cc3b735b9b6))
* **ts:** clarify title/subtitle/artist semantics on Track ([1a70167](https://github.com/radio-garden/react-native-audio-browser/commit/1a70167feaaff3e6245163b2054e83fc357e0b9f))
* Unit 1 implementation plan — iOS Siri resume intent ([f5bf6b7](https://github.com/radio-garden/react-native-audio-browser/commit/f5bf6b7cec3d14749da193936a925564c03045ff))
* use optional chaining for routeParams in configureBrowser example ([215b8d0](https://github.com/radio-garden/react-native-audio-browser/commit/215b8d0a5ff2abdc360768154dc5af57c778d8ec))
* v3 AAOS artwork spec - token-gated provider (no arbitrary fetch), scheme passthrough, bounded scope, snapshot caching ([7513bf2](https://github.com/radio-garden/react-native-audio-browser/commit/7513bf2f91b87e9306efb3c165d3b3636cc3d9e3))
* warn that getBrowserConfiguration returns a live reference ([5975d2f](https://github.com/radio-garden/react-native-audio-browser/commit/5975d2fbb2144b0636e84ece54c1a89de2582e95))
* **web:** point artwork-resolution comment at the shared resolveArtworkUrl ([bb0de5d](https://github.com/radio-garden/react-native-audio-browser/commit/bb0de5dacebbd12258f4ca9b5f496f626a0de6a6))
* **website:** add gate & search guides + sidebar entries ([66b9dda](https://github.com/radio-garden/react-native-audio-browser/commit/66b9ddaafdefd341eb5c2f9b4fdffba8ac65e47a))
* **website:** brand the landing page with a live browse demo ([89a56ce](https://github.com/radio-garden/react-native-audio-browser/commit/89a56ce5462791ea83eeea7d03e2903efe92e708))
* **website:** embed live example-web demo and expand docs ([fbc4132](https://github.com/radio-garden/react-native-audio-browser/commit/fbc41320ddae01bb07ee4689a44d440090e153fd))

### Other changes

* add a local stream server that misbehaves on demand ([7760258](https://github.com/radio-garden/react-native-audio-browser/commit/77602583b241c8ea797a9e06095c8ce3a9cc85fd))
* **android:** apply ktfmt formatting drift ([b88c21f](https://github.com/radio-garden/react-native-audio-browser/commit/b88c21f19ca84398dae7c05e9e6001b72597a7ee))
* **android:** compile against nested ios options wire type ([9cf66c0](https://github.com/radio-garden/react-native-audio-browser/commit/9cf66c02a1580683bdeb4731f1da2daccd9c9e23))
* **android:** retire eager SVG byte-embedding now the artwork provider is DHU-verified ([e4f68d1](https://github.com/radio-garden/react-native-audio-browser/commit/e4f68d1ef671ca2e695d5d538edf77c73e4babb6))
* **apps:** add attribution and update metadata for sample HLS stream ([ee5cea0](https://github.com/radio-garden/react-native-audio-browser/commit/ee5cea04e4049631d866fb4997a306b7bbd8abbe))
* **apps:** add authenticated-stream examples and a redirect probe ([117b35f](https://github.com/radio-garden/react-native-audio-browser/commit/117b35fb73d3296effc625cefc7d99c035dcfa12))
* **apps:** update example-nextjs to modern RN and lib API ([04d3e78](https://github.com/radio-garden/react-native-audio-browser/commit/04d3e783f46c7c90ce13c928b7e501f0ee7d3c7c))
* **apps:** upgrade example apps to react-native 0.86.2 ([5835c42](https://github.com/radio-garden/react-native-audio-browser/commit/5835c42d3980c73530ad88c684f381b93ba75219))
* codegen for playback interval ([d666545](https://github.com/radio-garden/react-native-audio-browser/commit/d666545c1d765c05c7cbe1a1e0c65a76b7157aa5))
* **codegen:** regenerate bindings for request/browse resolvers ([8ce1315](https://github.com/radio-garden/react-native-audio-browser/commit/8ce1315cd396cd493eb88b1d3b840d70e9273813))
* drop spent implementation plans ([3411fa0](https://github.com/radio-garden/react-native-audio-browser/commit/3411fa09849cef36aac8f2ed55cd984a598160d9))
* drop spent superpowers plans and review reports ([90d2cc2](https://github.com/radio-garden/react-native-audio-browser/commit/90d2cc2a7d37ebfc9e1cc5bb101dd3e706cd8f23))
* **example-native:** default adb scripts to the connected device ([bd61ee2](https://github.com/radio-garden/react-native-audio-browser/commit/bd61ee2187a02eded445028dd2a3dd989cf5de65))
* **example-native:** remove the unused jest harness ([7f351eb](https://github.com/radio-garden/react-native-audio-browser/commit/7f351ebb64348255b342f9f53c6b9898391a7cf4))
* **example-nextjs:** match the native example's browse rendering ([1e201b8](https://github.com/radio-garden/react-native-audio-browser/commit/1e201b82cf8c46f706adce01192460693502d2ac))
* **example-nextjs:** replace dead demo tracks with real sources ([71fb546](https://github.com/radio-garden/react-native-audio-browser/commit/71fb54669f7dbbcaf21cbfedf4a37799e2dc298d))
* **example:** add a fake speaker for trying remote outputs ([ad0f6b3](https://github.com/radio-garden/react-native-audio-browser/commit/ad0f6b390ae064daf2d53182385b761b5701e48c))
* **example:** add example-web vite app ([513b94b](https://github.com/radio-garden/react-native-audio-browser/commit/513b94bc8112c126cf374efac7a08a6cd55d32a7))
* **example:** install pods with plain `pod install` ([8f554e9](https://github.com/radio-garden/react-native-audio-browser/commit/8f554e99e2ec68f9729c06c43717f3cf0e779c40))
* **example:** make the example app type-check, and check it in CI ([bd171c3](https://github.com/radio-garden/react-native-audio-browser/commit/bd171c3c4206c304b5b44de6937e47aa0b44e9e8))
* **example:** move the native example to react-native 0.88 ([a7d0059](https://github.com/radio-garden/react-native-audio-browser/commit/a7d0059400b7b962f16dde8152daa8f9858144f7))
* **example:** play the stream server's cases from the app ([8062c68](https://github.com/radio-garden/react-native-audio-browser/commit/8062c68f72200259a0044fec07ad9bfbb5a6cb01))
* **example:** raise pod deployment targets to the app's ([c6551fb](https://github.com/radio-garden/react-native-audio-browser/commit/c6551fb8cf7bd0e351ac885a2a2f148512e4c94d))
* **example:** turn retry on ([6ed92da](https://github.com/radio-garden/react-native-audio-browser/commit/6ed92da6cfa203244fdf3c74daaf5a536ef10c46))
* **ios:** delete the unused MediaURL ([fa5595b](https://github.com/radio-garden/react-native-audio-browser/commit/fa5595b6be3f2695d77f6c2002553e22e4bea73a))
* **ios:** pin SwiftFormat in mise.toml and enforce it through a wrapper ([221051f](https://github.com/radio-garden/react-native-audio-browser/commit/221051f02a48f98df2f6eeaaba9f1f94492e0719))
* let the pre-commit hook find the Android SDK without ANDROID_HOME ([89e6798](https://github.com/radio-garden/react-native-audio-browser/commit/89e67986a13d5d739e61d807ce8644444b272c4e))
* move the stream server's default port to 7385 ([379480d](https://github.com/radio-garden/react-native-audio-browser/commit/379480ddd4ce11de3454df922259d4878dcbb1a7))
* move the website out of docs/ into website/ ([aab59da](https://github.com/radio-garden/react-native-audio-browser/commit/aab59da64753244142777bee78796fd9edcc3ae3))
* **package:** describe the library on npm, with keywords and the docs site ([97bb64f](https://github.com/radio-garden/react-native-audio-browser/commit/97bb64fb2f5aaa1f287bcab7beda076f854a92a8))
* regenerate specs with the new vendored nitrogen ([24124e1](https://github.com/radio-garden/react-native-audio-browser/commit/24124e17bf2617a74939b8598f9850984f0c893c))
* **release:** 0.2.0-next.1 [skip ci] ([8b53934](https://github.com/radio-garden/react-native-audio-browser/commit/8b539342b69f69abb79e35f55d0e9c7c9254d018))
* **release:** 0.2.0-next.10 [skip ci] ([904e9ff](https://github.com/radio-garden/react-native-audio-browser/commit/904e9ff08c35937e3e5b9068fadad5c77e296b59))
* **release:** 0.2.0-next.11 [skip ci] ([67f32be](https://github.com/radio-garden/react-native-audio-browser/commit/67f32becaaccd119a865695406b452e8d43e1b6b))
* **release:** 0.2.0-next.12 [skip ci] ([33c1bd5](https://github.com/radio-garden/react-native-audio-browser/commit/33c1bd519703c63383f70616fccff9ccf33cf0dd))
* **release:** 0.2.0-next.13 [skip ci] ([235c074](https://github.com/radio-garden/react-native-audio-browser/commit/235c074e4bf17f6cc5a632969466ebbe18cdcdcd))
* **release:** 0.2.0-next.14 [skip ci] ([70c43e5](https://github.com/radio-garden/react-native-audio-browser/commit/70c43e51531ac92ad29713043b6482f6da98a8a9))
* **release:** 0.2.0-next.15 [skip ci] ([357664e](https://github.com/radio-garden/react-native-audio-browser/commit/357664ebe6faf4add243855d915643166c7de11a))
* **release:** 0.2.0-next.16 [skip ci] ([4fd7d26](https://github.com/radio-garden/react-native-audio-browser/commit/4fd7d268839371258e8b9d4e1a2651b5cf7618bf))
* **release:** 0.2.0-next.17 [skip ci] ([26326c8](https://github.com/radio-garden/react-native-audio-browser/commit/26326c855ecc5bbf6436485752729db846581349))
* **release:** 0.2.0-next.18 [skip ci] ([a75ffde](https://github.com/radio-garden/react-native-audio-browser/commit/a75ffde96cff817de8e6efaaca09ed7fa96a6426))
* **release:** 0.2.0-next.19 [skip ci] ([70f5cf0](https://github.com/radio-garden/react-native-audio-browser/commit/70f5cf023c2851e34b8d9679511658b9c7b3b221))
* **release:** 0.2.0-next.2 [skip ci] ([216b7d2](https://github.com/radio-garden/react-native-audio-browser/commit/216b7d2ab1dfdf9dc4b696ba6dc10c0660699dab))
* **release:** 0.2.0-next.20 [skip ci] ([74491d3](https://github.com/radio-garden/react-native-audio-browser/commit/74491d3f8660a0b5cd2d473db0dfda26a9742460))
* **release:** 0.2.0-next.21 [skip ci] ([5728e76](https://github.com/radio-garden/react-native-audio-browser/commit/5728e76a489cbf6d5cbde827a94e00e7ec20daab))
* **release:** 0.2.0-next.22 [skip ci] ([08ba02d](https://github.com/radio-garden/react-native-audio-browser/commit/08ba02d5e76e9832c89fdfe1efae238bafdda191))
* **release:** 0.2.0-next.23 [skip ci] ([9ce8d83](https://github.com/radio-garden/react-native-audio-browser/commit/9ce8d839f013d1abef2e5159ffcfeffd2a0ade6a))
* **release:** 0.2.0-next.24 [skip ci] ([36fa9a0](https://github.com/radio-garden/react-native-audio-browser/commit/36fa9a0130822217d462d2aa379e09a3d8af7c8a))
* **release:** 0.2.0-next.25 [skip ci] ([19d5e37](https://github.com/radio-garden/react-native-audio-browser/commit/19d5e378b8c7e3ce1a5991be6e462948f8de905a))
* **release:** 0.2.0-next.26 [skip ci] ([0e7afc4](https://github.com/radio-garden/react-native-audio-browser/commit/0e7afc43de00887f1ac8c289306967adb774eccc))
* **release:** 0.2.0-next.27 [skip ci] ([0392bea](https://github.com/radio-garden/react-native-audio-browser/commit/0392beaf3ec6b0f5fac603d7c844f4595f618176))
* **release:** 0.2.0-next.28 [skip ci] ([2858d4f](https://github.com/radio-garden/react-native-audio-browser/commit/2858d4fc201b3140372ba4641d35fcca54359fc5))
* **release:** 0.2.0-next.29 [skip ci] ([13b8e5f](https://github.com/radio-garden/react-native-audio-browser/commit/13b8e5f4ca18f49d3e5299931395e35f0ccae02f))
* **release:** 0.2.0-next.3 [skip ci] ([0ceef3f](https://github.com/radio-garden/react-native-audio-browser/commit/0ceef3f13ae5efb6a33dc3129a6e4f19b145b123))
* **release:** 0.2.0-next.30 [skip ci] ([333b3ea](https://github.com/radio-garden/react-native-audio-browser/commit/333b3ead64273441acb03bc62909e3c1705f129a))
* **release:** 0.2.0-next.31 [skip ci] ([27b545f](https://github.com/radio-garden/react-native-audio-browser/commit/27b545fa8d89ee2c82c9abf8ade1a2ec4ede24f7))
* **release:** 0.2.0-next.32 [skip ci] ([8faae06](https://github.com/radio-garden/react-native-audio-browser/commit/8faae06fc69d6cbfefc97ae859d7b69ec79e8258))
* **release:** 0.2.0-next.33 [skip ci] ([d995c05](https://github.com/radio-garden/react-native-audio-browser/commit/d995c05b1f11806acb67c1f483fc6894671c8b0a))
* **release:** 0.2.0-next.34 [skip ci] ([8c519b6](https://github.com/radio-garden/react-native-audio-browser/commit/8c519b67665c1338244fc571fe21ccd91712442d))
* **release:** 0.2.0-next.35 [skip ci] ([e8acc81](https://github.com/radio-garden/react-native-audio-browser/commit/e8acc81f09950c295231ec1eeca69ce979ce9161))
* **release:** 0.2.0-next.36 [skip ci] ([41d0703](https://github.com/radio-garden/react-native-audio-browser/commit/41d07038264dace8223480bea5404e384db34f98))
* **release:** 0.2.0-next.37 [skip ci] ([29bbc56](https://github.com/radio-garden/react-native-audio-browser/commit/29bbc567e39e8830a7b96c9a65656ff2e94e7737))
* **release:** 0.2.0-next.38 [skip ci] ([6292cad](https://github.com/radio-garden/react-native-audio-browser/commit/6292cada0c9e7d9ea9a5ea0202244338862a62b3))
* **release:** 0.2.0-next.39 [skip ci] ([003c1fd](https://github.com/radio-garden/react-native-audio-browser/commit/003c1fd00095bb0478f69cc3effdf3fb4928daa1))
* **release:** 0.2.0-next.4 [skip ci] ([11542fb](https://github.com/radio-garden/react-native-audio-browser/commit/11542fb62eed131ee377dee0abddd5af5a6aca6a))
* **release:** 0.2.0-next.40 [skip ci] ([7bd1827](https://github.com/radio-garden/react-native-audio-browser/commit/7bd18275af368af6c05d844f4ae481eb1133be9e))
* **release:** 0.2.0-next.41 [skip ci] ([6a514b2](https://github.com/radio-garden/react-native-audio-browser/commit/6a514b24cf5ff9cd2327c409b8c122faffb60fe5))
* **release:** 0.2.0-next.42 [skip ci] ([b54ed23](https://github.com/radio-garden/react-native-audio-browser/commit/b54ed23d44e55a020d7eebdf54fce8c6483cd46e))
* **release:** 0.2.0-next.43 [skip ci] ([ca5a0ee](https://github.com/radio-garden/react-native-audio-browser/commit/ca5a0ee7446b4e7132537afa72f021376a3f6baf))
* **release:** 0.2.0-next.44 [skip ci] ([e71b44c](https://github.com/radio-garden/react-native-audio-browser/commit/e71b44ce6168d8c7b14de83006ae6cb981a3d68d))
* **release:** 0.2.0-next.45 [skip ci] ([c38341b](https://github.com/radio-garden/react-native-audio-browser/commit/c38341b644319d964872a1572462e93225842461))
* **release:** 0.2.0-next.46 [skip ci] ([92f4a52](https://github.com/radio-garden/react-native-audio-browser/commit/92f4a523738af016d6f86bffd2a9587f741a76e0))
* **release:** 0.2.0-next.47 [skip ci] ([2ba767d](https://github.com/radio-garden/react-native-audio-browser/commit/2ba767dc7561ac7dbe9387afdaf59acff1ce2e3e))
* **release:** 0.2.0-next.48 [skip ci] ([55aa159](https://github.com/radio-garden/react-native-audio-browser/commit/55aa15950d0a518807201c8eed3fcbfa4a166542))
* **release:** 0.2.0-next.49 [skip ci] ([cb09ee5](https://github.com/radio-garden/react-native-audio-browser/commit/cb09ee584ddc2e309edf2fe9c58d0f83668bc09e))
* **release:** 0.2.0-next.5 [skip ci] ([2f4f2ac](https://github.com/radio-garden/react-native-audio-browser/commit/2f4f2ac8e949cbd7733e6e8ecd9e995fb37f8a34))
* **release:** 0.2.0-next.50 [skip ci] ([53a61c7](https://github.com/radio-garden/react-native-audio-browser/commit/53a61c7f66192194922f3db0e10929567fe5ec62))
* **release:** 0.2.0-next.51 [skip ci] ([0ff9a06](https://github.com/radio-garden/react-native-audio-browser/commit/0ff9a067130bb7055cd00a0afa08ce08358a59e6))
* **release:** 0.2.0-next.52 [skip ci] ([530ebec](https://github.com/radio-garden/react-native-audio-browser/commit/530ebecc1fddd97f1640f306d7cf4710f0f272ee))
* **release:** 0.2.0-next.53 [skip ci] ([57a77dc](https://github.com/radio-garden/react-native-audio-browser/commit/57a77dc52d012acc377b5471e9327edb187fec76))
* **release:** 0.2.0-next.54 [skip ci] ([e0aa849](https://github.com/radio-garden/react-native-audio-browser/commit/e0aa849b77b64660123ea895a085d011b523f487))
* **release:** 0.2.0-next.55 [skip ci] ([ad3b269](https://github.com/radio-garden/react-native-audio-browser/commit/ad3b26998ab47f6604c571f484fd6e3acdb18922))
* **release:** 0.2.0-next.56 [skip ci] ([e26816c](https://github.com/radio-garden/react-native-audio-browser/commit/e26816c9ff5ef70631aacac485d7e008d78ac70b))
* **release:** 0.2.0-next.57 [skip ci] ([cee5495](https://github.com/radio-garden/react-native-audio-browser/commit/cee54952105b929397a86227f743e062519ec901))
* **release:** 0.2.0-next.58 [skip ci] ([deba5d9](https://github.com/radio-garden/react-native-audio-browser/commit/deba5d9a794b43a54e4f449d42b57ec483db2ba0))
* **release:** 0.2.0-next.59 [skip ci] ([a485be6](https://github.com/radio-garden/react-native-audio-browser/commit/a485be6670966b71b4e59089aa1819588af91401))
* **release:** 0.2.0-next.6 [skip ci] ([428a72a](https://github.com/radio-garden/react-native-audio-browser/commit/428a72afd4a114bb6402836936201e7608c4f69b))
* **release:** 0.2.0-next.60 [skip ci] ([ca42e4b](https://github.com/radio-garden/react-native-audio-browser/commit/ca42e4b78c7a148e5dfc8a67af787280916aab7c))
* **release:** 0.2.0-next.61 [skip ci] ([6b3b2f1](https://github.com/radio-garden/react-native-audio-browser/commit/6b3b2f17bd1ebe9b0f5bc4403ea23090ec69e2cf))
* **release:** 0.2.0-next.62 [skip ci] ([194bef7](https://github.com/radio-garden/react-native-audio-browser/commit/194bef7b59f4428cb7d140d167a9079e77c8f6de))
* **release:** 0.2.0-next.63 [skip ci] ([7e83027](https://github.com/radio-garden/react-native-audio-browser/commit/7e830279375d328a11eb5867114a29a44a23e9b8))
* **release:** 0.2.0-next.64 [skip ci] ([57ad2e4](https://github.com/radio-garden/react-native-audio-browser/commit/57ad2e484366218645bdcc9ec608f5fabfa97b03))
* **release:** 0.2.0-next.65 [skip ci] ([e381149](https://github.com/radio-garden/react-native-audio-browser/commit/e3811492b4a732ecd981b0a73518d4cdc2290426))
* **release:** 0.2.0-next.66 [skip ci] ([f6285dc](https://github.com/radio-garden/react-native-audio-browser/commit/f6285dcee665874bf4f26df7a5ce8b2bafea82f8))
* **release:** 0.2.0-next.67 [skip ci] ([1b30a78](https://github.com/radio-garden/react-native-audio-browser/commit/1b30a781966286904a08ef95bc367776937a8e90))
* **release:** 0.2.0-next.68 [skip ci] ([6676959](https://github.com/radio-garden/react-native-audio-browser/commit/667695989df412c4f64388045fecedea31331774))
* **release:** 0.2.0-next.69 [skip ci] ([37bd362](https://github.com/radio-garden/react-native-audio-browser/commit/37bd362541f3ccbc086812b7f73de9fa3e54493a))
* **release:** 0.2.0-next.7 [skip ci] ([c1ee89c](https://github.com/radio-garden/react-native-audio-browser/commit/c1ee89cc0509f98e1bdde6791fe7c9fe37b2dc89))
* **release:** 0.2.0-next.70 [skip ci] ([870d6c3](https://github.com/radio-garden/react-native-audio-browser/commit/870d6c3be58b500cfb8b67692c695b82825abfbe))
* **release:** 0.2.0-next.71 [skip ci] ([0ae1363](https://github.com/radio-garden/react-native-audio-browser/commit/0ae1363609bec057329494a1cb26e4d584bdc6f8))
* **release:** 0.2.0-next.71 [skip ci] ([4a0b602](https://github.com/radio-garden/react-native-audio-browser/commit/4a0b602ff622264bb94c50d2dede741b8fc6f021))
* **release:** 0.2.0-next.71 [skip ci] ([c8b4cfa](https://github.com/radio-garden/react-native-audio-browser/commit/c8b4cfac4a5c1493775e4f47f8e7a4e1d103acd7))
* **release:** 0.2.0-next.72 [skip ci] ([dc07d69](https://github.com/radio-garden/react-native-audio-browser/commit/dc07d69f8dc219ac3ae0288f5ec2b8fca19d40c1))
* **release:** 0.2.0-next.73 [skip ci] ([24e530d](https://github.com/radio-garden/react-native-audio-browser/commit/24e530d1f3ebdd6ecd99467a5792f8f79470989d))
* **release:** 0.2.0-next.74 [skip ci] ([e169871](https://github.com/radio-garden/react-native-audio-browser/commit/e169871cc1d389d28c669c0d960994c412c8e9c0))
* **release:** 0.2.0-next.75 [skip ci] ([48784b2](https://github.com/radio-garden/react-native-audio-browser/commit/48784b2316902a1975fe806c1422852e493cb8ce))
* **release:** 0.2.0-next.76 [skip ci] ([7ba2451](https://github.com/radio-garden/react-native-audio-browser/commit/7ba2451b38c9124d7678401922ec9388b352ed5a))
* **release:** 0.2.0-next.77 [skip ci] ([cef92c0](https://github.com/radio-garden/react-native-audio-browser/commit/cef92c0c7ce4bc78f9df8863a7d8a8b13811a16f))
* **release:** 0.2.0-next.78 [skip ci] ([a645dbf](https://github.com/radio-garden/react-native-audio-browser/commit/a645dbffcff741edf657b8a203dc8902bfe7913f))
* **release:** 0.2.0-next.79 [skip ci] ([f582cf4](https://github.com/radio-garden/react-native-audio-browser/commit/f582cf4ad8995856b26f5b2545576e3a81962f39))
* **release:** 0.2.0-next.8 [skip ci] ([e0291de](https://github.com/radio-garden/react-native-audio-browser/commit/e0291deca616f23a54beca39e97ee203ae812124))
* **release:** 0.2.0-next.80 [skip ci] ([57a41d7](https://github.com/radio-garden/react-native-audio-browser/commit/57a41d7dfe9499c7ada16c7ce3d48017ff46d2bf))
* **release:** 0.2.0-next.81 [skip ci] ([9c38a87](https://github.com/radio-garden/react-native-audio-browser/commit/9c38a870a7835718f1a6343ca9ce3b78b0724a83))
* **release:** 0.2.0-next.82 [skip ci] ([0541adc](https://github.com/radio-garden/react-native-audio-browser/commit/0541adc9ba1414c630b2a3f682cb12b32e2cb25f))
* **release:** 0.2.0-next.83 [skip ci] ([68be0f7](https://github.com/radio-garden/react-native-audio-browser/commit/68be0f7a345fe09007eaaaad17eb375088554ca5))
* **release:** 0.2.0-next.84 [skip ci] ([e5ebf8a](https://github.com/radio-garden/react-native-audio-browser/commit/e5ebf8a7db5da5d24c9ddb9c284606ceed4c3e5a))
* **release:** 0.2.0-next.85 [skip ci] ([1cfb621](https://github.com/radio-garden/react-native-audio-browser/commit/1cfb62176cd5eb0be1d41966dbf1b86c704a99fc))
* **release:** 0.2.0-next.86 [skip ci] ([a28dbe3](https://github.com/radio-garden/react-native-audio-browser/commit/a28dbe3bfb2eeb663d6d0c073612b98d3282f51b))
* **release:** 0.2.0-next.87 [skip ci] ([63740dd](https://github.com/radio-garden/react-native-audio-browser/commit/63740ddcd93f0b6aee78f5b29eef971ebbcafc64))
* **release:** 0.2.0-next.88 [skip ci] ([16136cf](https://github.com/radio-garden/react-native-audio-browser/commit/16136cf34fa255e655e264394af5a4456e84ff9a))
* **release:** 0.2.0-next.89 [skip ci] ([08551c3](https://github.com/radio-garden/react-native-audio-browser/commit/08551c3220719bf3a335ee6c80779523f2100fa5))
* **release:** 0.2.0-next.9 [skip ci] ([59850a9](https://github.com/radio-garden/react-native-audio-browser/commit/59850a9d015bc073323bcd330d9b14a87f0b369f))
* **release:** 0.2.0-next.90 [skip ci] ([dc50421](https://github.com/radio-garden/react-native-audio-browser/commit/dc5042164079ebd84b09d937244d8c103662a0c4))
* **release:** 0.2.0-next.91 [skip ci] ([0638a41](https://github.com/radio-garden/react-native-audio-browser/commit/0638a41d6aa5cdd1c128a4e23fa30bd164169a5e))
* **release:** 0.2.0-next.92 [skip ci] ([8a63210](https://github.com/radio-garden/react-native-audio-browser/commit/8a6321021e2a4632f5626c5de63d1bb600168b52))
* **release:** 0.2.0-next.93 [skip ci] ([c81630e](https://github.com/radio-garden/react-native-audio-browser/commit/c81630e0da84ec1c0d40826bfe272fd933686aa3))
* **release:** 0.2.0-next.94 [skip ci] ([2421ab3](https://github.com/radio-garden/react-native-audio-browser/commit/2421ab3692d600ff055fdff3447522924c74e0ce))
* **release:** 0.2.0-next.95 [skip ci] ([eb2eb36](https://github.com/radio-garden/react-native-audio-browser/commit/eb2eb36557f0b06e9f7cc85d05e02de76d596d42))
* **release:** 0.2.0-next.96 [skip ci] ([5cf9a03](https://github.com/radio-garden/react-native-audio-browser/commit/5cf9a0345e43033f6413d254dee824851e17152a))
* scripts for the Kotlin and Swift verification commands ([70a06cc](https://github.com/radio-garden/react-native-audio-browser/commit/70a06cc7c0e8a93439085a863cef2447ae82f4b5))
* trim the comments the Cast work added ([24ec16d](https://github.com/radio-garden/react-native-audio-browser/commit/24ec16dc641c642e170f0d0e85c40795197d0146))
* upgrade to react-native 0.88 and nitro 0.37, regenerate specs ([b11069b](https://github.com/radio-garden/react-native-audio-browser/commit/b11069bd5182c7d86624df4b50cf05b35994fdc4)), closes [mrousavy/nitro#1232](https://github.com/mrousavy/nitro/issues/1232)
* vendor nitrogen 0.37.1 with only the Swift traversal fix (margelo/nitro[#1387](https://github.com/radio-garden/react-native-audio-browser/issues/1387)) ([8b76540](https://github.com/radio-garden/react-native-audio-browser/commit/8b76540543557cfeb4982222b383b9a1966785b5)), closes [margelo/nitro#1232](https://github.com/margelo/nitro/issues/1232) [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232) [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232)

## [0.2.0-next.96](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.95...v0.2.0-next.96) (2026-11-16)

### Bug Fixes

* **sleep-timer:** land the fade's silence on the deadline, and make it audible throughout ([0a3b9c1](https://github.com/radio-garden/react-native-audio-browser/commit/0a3b9c1e47c8e4caf635d5a01eaa9a08478487c2))

## [0.2.0-next.95](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.94...v0.2.0-next.95) (2026-11-13)

### Features

* **queue:** add getQueueVersion() ([47ee90c](https://github.com/radio-garden/react-native-audio-browser/commit/47ee90ce72c2f35c7aaaab67225b018d17f5d87b))

## [0.2.0-next.94](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.93...v0.2.0-next.94) (2026-11-13)

### Bug Fixes

* **android:** drop a connection failure report that a seek overtakes ([bc5cdb8](https://github.com/radio-garden/react-native-audio-browser/commit/bc5cdb8d8ef1ea25b59bfd3c8bf289c51a0d8e78)), closes [#311](https://github.com/radio-garden/react-native-audio-browser/issues/311)
* **android:** retry in place a cached file of known length that fails going upstream ([01276d2](https://github.com/radio-garden/react-native-audio-browser/commit/01276d26a8d53d8fc684ad3cc77629ace2cc975b)), closes [#312](https://github.com/radio-garden/react-native-audio-browser/issues/312)

## [0.2.0-next.93](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.92...v0.2.0-next.93) (2026-11-13)

### Bug Fixes

* **android:** pause a live track with a DVR window in place ([d6072c1](https://github.com/radio-garden/react-native-audio-browser/commit/d6072c1ee9236dee4502c6525cb4912f2e4fa774))
* **android:** release a live stream's source on pause ([a964078](https://github.com/radio-garden/react-native-audio-browser/commit/a9640780e5e6175d88ff727675271e8f8be41f0a))
* **ios:** a paused live stream holds no connection ([175443e](https://github.com/radio-garden/react-native-audio-browser/commit/175443efe2f55c446b53969b1e4c86920420b9a5))
* **ios:** cap a paused seekable live item's forward buffer ([f7f2b64](https://github.com/radio-garden/react-native-audio-browser/commit/f7f2b64aab0badb068e1b71e9c6a73b35002bcda))
* **ios:** connect a live track queued, then played, without a paused between ([5378209](https://github.com/radio-garden/react-native-audio-browser/commit/537820965089494acc64bba47dc36711cca0bfb6))
* **ios:** pause a live track with a DVR window in place ([f70fb9c](https://github.com/radio-garden/react-native-audio-browser/commit/f70fb9cd6e1a2d2eb79e2c3472180e11b7f21cf8))
* **ios:** start a retry's reconnect on a short forward buffer ([cb5fe6e](https://github.com/radio-garden/react-native-audio-browser/commit/cb5fe6e506c299138b501b8dd08162863670b748)), closes [#286](https://github.com/radio-garden/react-native-audio-browser/issues/286)

### Documentation

* describe how a live track pauses ([7546799](https://github.com/radio-garden/react-native-audio-browser/commit/7546799f1bd0e95db013e7dbf86fc4282df04750))
* say how a paused seekable live track buffers ([8a4f794](https://github.com/radio-garden/react-native-audio-browser/commit/8a4f7948735587427b2abaf5433317062b95c013))

## [0.2.0-next.92](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.91...v0.2.0-next.92) (2026-11-13)

### Features

* **stream-server:** add a DVR window to live HLS ([72e1a77](https://github.com/radio-garden/react-native-audio-browser/commit/72e1a771069e9a235fd0564bc3a7e3b51b7030ed))

### Bug Fixes

* **android:** play the audio a connection delivered before its end surfaces ([7e01127](https://github.com/radio-garden/react-native-audio-browser/commit/7e01127551dc6016c4e6bfa73d609a2d2452a35c)), closes [#301](https://github.com/radio-garden/react-native-audio-browser/issues/301)

## [0.2.0-next.91](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.90...v0.2.0-next.91) (2026-11-13)

### Features

* give handleTrackLoad the start position a controller asks for ([a5b5961](https://github.com/radio-garden/react-native-audio-browser/commit/a5b596128b47869099c6d8519f1d60e18675f11f))
* **stream-server:** add a slow live stream and live HLS with a dropped segment ([297d1b2](https://github.com/radio-garden/react-native-audio-browser/commit/297d1b2592befd9f5a4b4de60568995a4e7882be))

### Bug Fixes

* **android:** don't report a Sonos room that another app's provider serves ([17f9d5f](https://github.com/radio-garden/react-native-audio-browser/commit/17f9d5fceaadb16faece1f43c59831eed3ce919b))
* **android:** give handleTrackLoad the first index when a request leaves it unset ([b740920](https://github.com/radio-garden/react-native-audio-browser/commit/b74092024c4a6e3f928dc10e0aadd26f28566111))
* **android:** keep the retry loop's give-up out of RetryMaskingTest's reconnect test ([5697ad0](https://github.com/radio-garden/react-native-audio-browser/commit/5697ad0c86bddf3ef3fa9fb9e99ad2e324284437)), closes [#295](https://github.com/radio-garden/react-native-audio-browser/issues/295)
* **android:** raise the rebuffer threshold only after a real underrun ([e5da73c](https://github.com/radio-garden/react-native-audio-browser/commit/e5da73c925d1adcd85b7ca9d3f2df0eaa1980ef2))
* **android:** serve and report only this app's own remote output routes ([124d78b](https://github.com/radio-garden/react-native-audio-browser/commit/124d78b5ee25d1c63f2188fb389f06a1d086fc51))

### Documentation

* **adr:** say what close=N sends in 0014's short-burst consequence ([7030c8d](https://github.com/radio-garden/react-native-audio-browser/commit/7030c8dbf3406a090fd7fdf21719d1bab3c04baf))
* **android:** say only a hidden-API bypass reaches a Sonos room's volume ([0822741](https://github.com/radio-garden/react-native-audio-browser/commit/0822741d1eddfdaaf9839c6504383de734a1e17d))

## [0.2.0-next.90](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.89...v0.2.0-next.90) (2026-11-12)

### Bug Fixes

* **ios:** reconnect at once when a stream stalls on a connection the drop killed ([86dd40b](https://github.com/radio-garden/react-native-audio-browser/commit/86dd40b3750aaa9d476546eef9587b224811f1e0))

## [0.2.0-next.89](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.88...v0.2.0-next.89) (2026-11-11)

### Bug Fixes

* **android:** keep a seek right after a load when remote outputs are on ([bf58217](https://github.com/radio-garden/react-native-audio-browser/commit/bf58217b037fe015ecf3850ec61be04429cc8907))

## [0.2.0-next.88](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.87...v0.2.0-next.88) (2026-11-11)

### Bug Fixes

* **android:** stop telling the session the same state, queue and position on each reconnect ([588a83e](https://github.com/radio-garden/react-native-audio-browser/commit/588a83e3a4e95cd69531cf20581b0d148c4521ac))

## [0.2.0-next.87](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.86...v0.2.0-next.87) (2026-11-11)

### Bug Fixes

* **android:** keep a handleTrackLoad's seek when a controller starts a track ([802c1dd](https://github.com/radio-garden/react-native-audio-browser/commit/802c1dd4011efc4b6399e4a42b77d3955179332f)), closes [#273](https://github.com/radio-garden/react-native-audio-browser/issues/273)

## [0.2.0-next.86](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.85...v0.2.0-next.86) (2026-11-11)

### Features

* **android:** let a live-only app turn off media3's periodic position update ([f523e83](https://github.com/radio-garden/react-native-audio-browser/commit/f523e83277d15bba94200bada1686360a05af573))

## [0.2.0-next.85](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.84...v0.2.0-next.85) (2026-11-11)

### Bug Fixes

* **android:** keep a stream title posted before a stop off the stopped player ([3791cf1](https://github.com/radio-garden/react-native-audio-browser/commit/3791cf1d559244e3efed6cce9b4242e57ee9a57a)), closes [#270](https://github.com/radio-garden/react-native-audio-browser/issues/270)

## [0.2.0-next.84](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.83...v0.2.0-next.84) (2026-11-11)

### Bug Fixes

* **android:** give the retry Wi-Fi lock a backstop and say what the focus hand-over leaves open ([1cff464](https://github.com/radio-garden/react-native-audio-browser/commit/1cff4640cf783741a88dfc5b4c9f84e926a419c1))
* **android:** hold audio focus while the retry loop waits to reconnect ([b65f133](https://github.com/radio-garden/react-native-audio-browser/commit/b65f13365b1da20bd0490554d5df7345fe168630))
* **android:** settle the session after a give-up, keep the device awake and count any network with internet as online during a reconnect wait ([38359ff](https://github.com/radio-garden/react-native-audio-browser/commit/38359ff78db897e82c56f56c31f9bbdb9bbd9d65))

### Code Refactors

* **android:** bound retry by silence and pace reconnects in the library's own loop ([87b0aa2](https://github.com/radio-garden/react-native-audio-browser/commit/87b0aa238d6a999061332207b261d2ae73efc93a))

## [0.2.0-next.83](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.82...v0.2.0-next.83) (2026-11-10)

### Bug Fixes

* **ios:** render a stop with the play intent down ([e5a3f25](https://github.com/radio-garden/react-native-audio-browser/commit/e5a3f25123e2c2a2a70d448a368980849f84d1b1))
* **ios:** replace a connect that opens and sends nothing ([7e5dd30](https://github.com/radio-garden/react-native-audio-browser/commit/7e5dd309736a28c473ce12381e76cb13e45998b5))

## [0.2.0-next.82](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.81...v0.2.0-next.82) (2026-11-10)

### Bug Fixes

* **ios:** answer Siri's play-media intent within its time budget ([7b85d8d](https://github.com/radio-garden/react-native-audio-browser/commit/7b85d8de935d4a6b56978513a3b9beff98a368e1))
* **ios:** ask for CarPlay's album path again after a nil answer ([cfd47a3](https://github.com/radio-garden/react-native-audio-browser/commit/cfd47a37b280a7a34cba92cf7faea95410714fe3))
* **ios:** ask for CarPlay's album path once per track ([9a028dc](https://github.com/radio-garden/react-native-audio-browser/commit/9a028dc70db017e5fa05fbed4cc92e6b7f5da48e))
* **ios:** cancel CarPlay's album-path resolve on the next track change ([53cb5f6](https://github.com/radio-garden/react-native-audio-browser/commit/53cb5f64e090143acccb2d01d9ed7467e82f22b8))
* **ios:** skip the gate report on a cancelled Siri decision ([612fac5](https://github.com/radio-garden/react-native-audio-browser/commit/612fac5a89e27241b48387fd00a6c0d6ed20cdf8))

### Code Refactors

* **ios:** bound retry by silence and pace reconnects with the units ([ff980a3](https://github.com/radio-garden/react-native-audio-browser/commit/ff980a36537f8c47a44dad847d3fb699ef3c3b67))

## [0.2.0-next.81](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.80...v0.2.0-next.81) (2026-11-10)

### Bug Fixes

* **ios:** refuse Swift compilers older than 6.3 ([53464a6](https://github.com/radio-garden/react-native-audio-browser/commit/53464a60caf2890ff9673d28e820a152a892b2a8)), closes [swiftlang/swift#86829](https://github.com/swiftlang/swift/issues/86829) [#86852](https://github.com/radio-garden/react-native-audio-browser/issues/86852) [#error](https://github.com/radio-garden/react-native-audio-browser/issues/error) [#error](https://github.com/radio-garden/react-native-audio-browser/issues/error)

### Documentation

* say Xcode 27 needs Nitro's [#1824](https://github.com/radio-garden/react-native-audio-browser/issues/1824) fix to launch on iOS below 18 ([39d773b](https://github.com/radio-garden/react-native-audio-browser/commit/39d773b83294c3664b16650c5c728f79b3bf5fa2)), closes [margelo/nitro#1652](https://github.com/margelo/nitro/issues/1652) [margelo/nitro#2052](https://github.com/margelo/nitro/issues/2052)

## [0.2.0-next.80](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.79...v0.2.0-next.80) (2026-11-10)

### Bug Fixes

* **ios:** clear the stream's title on stop ([35cce5f](https://github.com/radio-garden/react-native-audio-browser/commit/35cce5f8a955f06fb7330006cb4b475d5fb4b82f))

## [0.2.0-next.79](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.78...v0.2.0-next.79) (2026-11-10)

### Code Refactors

* add SilenceBudget and ReconnectPacer, tested from one case file ([f2e4b10](https://github.com/radio-garden/react-native-audio-browser/commit/f2e4b101dc5704a51924ec7d44691df528e18e7e))
* hold the play intent and connectivity in ReconnectPacer, and pin six more cases ([63e9f30](https://github.com/radio-garden/react-native-audio-browser/commit/63e9f306d0ba30f4973ca1b621be9d0884a6a444))

### Documentation

* restate retry as silence bounds, connects pace (ADR 0014) ([3ce62fd](https://github.com/radio-garden/react-native-audio-browser/commit/3ce62fdd335f095947335a1b5533bcda77f0358c))

## [0.2.0-next.78](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.77...v0.2.0-next.78) (2026-11-10)

### Bug Fixes

* **android:** show a stream's title again after a stop and play ([c789b86](https://github.com/radio-garden/react-native-audio-browser/commit/c789b8632c9d13ef812c3cf6967e1be4e059f60e))

## [0.2.0-next.77](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.76...v0.2.0-next.77) (2026-11-10)

### Bug Fixes

* **android:** clear the stream title when playback stops ([e62b475](https://github.com/radio-garden/react-native-audio-browser/commit/e62b4757e4926830a112f31f10d1f7c70d425554))
* **android:** hold a setup() rebuild through a transient focus loss ([38aceed](https://github.com/radio-garden/react-native-audio-browser/commit/38aceed6e287f4e2c231fd9fcec3503c9c403cbb))
* **android:** keep a remote receiver's title for the outgoing item off the next one ([3238069](https://github.com/radio-garden/react-native-audio-browser/commit/3238069b42889990200f21e9941145b85b760cc6))
* **android:** keep an ended queue ended on prepare() and a skip that doesn't move ([4809459](https://github.com/radio-garden/react-native-audio-browser/commit/48094597857f460670b5f9ad6c8374531522bab3))
* **android:** keep ENDED across a setup() rebuild, so play restarts ([a7ace3e](https://github.com/radio-garden/react-native-audio-browser/commit/a7ace3eca784dcbc330dd10e78aa04580bb684fb))
* **android:** keep the state of an idle engine across a setup() rebuild ([9afb3fc](https://github.com/radio-garden/react-native-audio-browser/commit/9afb3fc9dc6693b9b45aefdf2ba8b3b5c22c905c))
* **android:** load an idle engine on setPlayWhenReady(true), as play() does ([63d327c](https://github.com/radio-garden/react-native-audio-browser/commit/63d327c3667c80baba8940b22521e2a19b5b8ee8))
* **android:** reconnect a live stream that the server closes cleanly ([9d1c5f9](https://github.com/radio-garden/react-native-audio-browser/commit/9d1c5f9b68e5c89f71cbbcb77838928680607de7))
* **android:** replay the track from its start on a play after a stop at its end ([91374d4](https://github.com/radio-garden/react-native-audio-browser/commit/91374d4e080becac9a2f84a8b63ff9eeb035f7da))
* **android:** say in the retry log that the delay can be skipped ([62b179b](https://github.com/radio-garden/react-native-audio-browser/commit/62b179b4cbc3d09a5da996ce4b8194ea2dbfb590))
* **android:** show the session an ended queue on an idle engine as ended ([bd30a8e](https://github.com/radio-garden/react-native-audio-browser/commit/bd30a8ef37c39cb2118ec0e8a01cf87373035f36))
* **android:** tell the session when a stop leaves a terminal error ([d74eb38](https://github.com/radio-garden/react-native-audio-browser/commit/d74eb3898457be7e49484bf7b95d50c192d82f2a))
* **ios:** a 2xx status in the error log leaves retrying to the error chain ([ed94acc](https://github.com/radio-garden/react-native-audio-browser/commit/ed94accbccdb0e33f3b36b44a1c01199d2795c10))
* **ios:** a live stream that ends goes through the retry loop ([b26c500](https://github.com/radio-garden/react-native-audio-browser/commit/b26c500f17ab2aed62dcb5938fbe5b3a07129671))
* **ios:** a media-services reset during a pending retry reloads once ([c2b40d2](https://github.com/radio-garden/react-native-audio-browser/commit/c2b40d2fed5db49df58bd7ac71dab5da1107687a))
* **ios:** a played-to-end that arrives during a load starts no retry ([88362f1](https://github.com/radio-garden/react-native-audio-browser/commit/88362f110a45fe2b5f954afd46844b7eac49e68a))
* **ios:** a resume while the state held buffering starts a stall watch ([de6f58f](https://github.com/radio-garden/react-native-audio-browser/commit/de6f58f5de2f04a461b290cbcf1c6a0af0df5a4e))
* **ios:** a retry after the AVPlayer itself failed reloads on a new one ([9a35adb](https://github.com/radio-garden/react-native-audio-browser/commit/9a35adbaf096b0455ce1d2fab1b6bbaa959efdf1))
* **ios:** a stall that outlasts a timeout goes through the retry loop ([63f6484](https://github.com/radio-garden/react-native-audio-browser/commit/63f6484b501582e629fea499040d90d799231a67))
* **ios:** a terminal error leaves nothing that can play ([bd077d6](https://github.com/radio-garden/react-native-audio-browser/commit/bd077d6119dcb19c4a91e738bd3674de99e42a5d))
* **ios:** an on-demand item that reports played-to-end has ended ([ad4804a](https://github.com/radio-garden/react-native-audio-browser/commit/ad4804a50a1b50b02c3aba84f3d37a4e4987c521))
* **ios:** an on-demand track that ends short goes through the retry loop ([e3f8c11](https://github.com/radio-garden/react-native-audio-browser/commit/e3f8c11cf5bbd33d846b2692c1a12dbd4e161705))
* **ios:** connectivity returning to a stalled stream retries through the loop ([b2cebfe](https://github.com/radio-garden/react-native-audio-browser/commit/b2cebfe53e8e3b7c1d73e1700a06d97d0c047794))
* **ios:** end a cancelled CarPlay page load without an error ([9f4cd5f](https://github.com/radio-garden/react-native-audio-browser/commit/9f4cd5f85e7ddd833f688b28b1389a8f654a6fed))
* **ios:** end the JS callbacks that have a fallback at a timeout ([e26b454](https://github.com/radio-garden/react-native-audio-browser/commit/e26b4543240ae71c5f488a83d5f8ff9f826c07f0))
* **ios:** end the other JS-callback awaits when their caller is cancelled ([4fdc17d](https://github.com/radio-garden/react-native-audio-browser/commit/4fdc17dd0709a5df31da495cc263e4b74e2e0028))
* **ios:** leave a load that fails while paused to the next play ([988046a](https://github.com/radio-garden/react-native-audio-browser/commit/988046a0bad9a0e391387a3e91fd674ebfd15b3f))
* **ios:** log whether retry is disabled or the error is not retryable ([bcfea1e](https://github.com/radio-garden/react-native-audio-browser/commit/bcfea1e491a23443584cc97ecc6f46c7f008fade))
* **ios:** pause the engine when a pause arrives during a load ([7da4579](https://github.com/radio-garden/react-native-audio-browser/commit/7da4579d7e0762f3bdbce53d0deaac09161fd243))
* **ios:** retry() during a pending retry reloads once ([fbd0748](https://github.com/radio-garden/react-native-audio-browser/commit/fbd0748804eb9460621a524502d57a4aba517bc0))
* **ios:** start over when reload() follows the end or a stop ([2900b72](https://github.com/radio-garden/react-native-audio-browser/commit/2900b721be8613becdda0629e57fb5f84ac5445d))
* **ios:** the stall watch fails only a stall that receives no data ([31e3aaa](https://github.com/radio-garden/react-native-audio-browser/commit/31e3aaa0bb471dc066490a79d2d51a03412b1dae))
* **ios:** with retry off, a live end goes to the error without buffering ([728e7f5](https://github.com/radio-garden/react-native-audio-browser/commit/728e7f5762b5c13b488e54bbd6f51ac0e8e097ed))

### Code Refactors

* **ios:** add a cancellable await for JS callbacks ([dd6bdf3](https://github.com/radio-garden/react-native-audio-browser/commit/dd6bdf35e0f61d0994721906a201031eefad030f))

### Documentation

* **ios:** say why the AirPlay nudge stays outside the retry loop ([03150f0](https://github.com/radio-garden/react-native-audio-browser/commit/03150f0fafdc967e4b0c1556aa0de07829692386))

### Other changes

* **example:** install pods with plain `pod install` ([8f554e9](https://github.com/radio-garden/react-native-audio-browser/commit/8f554e99e2ec68f9729c06c43717f3cf0e779c40))
* **example:** make the example app type-check, and check it in CI ([bd171c3](https://github.com/radio-garden/react-native-audio-browser/commit/bd171c3c4206c304b5b44de6937e47aa0b44e9e8))
* let the pre-commit hook find the Android SDK without ANDROID_HOME ([89e6798](https://github.com/radio-garden/react-native-audio-browser/commit/89e67986a13d5d739e61d807ce8644444b272c4e))

## [0.2.0-next.76](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.75...v0.2.0-next.76) (2026-11-10)

### Bug Fixes

* **android:** drop the outgoing stream's metadata that lands after a track change ([0edef07](https://github.com/radio-garden/react-native-audio-browser/commit/0edef07599040c547c041a8c7bee6d1f18fd285b))
* **android:** end a play-from-search when the service scope is cancelled ([36696da](https://github.com/radio-garden/react-native-audio-browser/commit/36696da11a03c3758b66d536907e213990cf11e5))
* **android:** end a waiting play-from-search on a task swipe while AudioBrowser is bound ([d09156a](https://github.com/radio-garden/react-native-audio-browser/commit/d09156abe1f914daaf49c3ee07aea7db37edc6f1))
* **android:** end the JS callbacks that have a fallback at a timeout ([12526d4](https://github.com/radio-garden/react-native-audio-browser/commit/12526d4938b47e9cb15686f8adb841e868164578))
* **android:** end the other JS-callback awaits when their caller is cancelled ([43138dc](https://github.com/radio-garden/react-native-audio-browser/commit/43138dc6d2256dc3848332076eb7d0db4298969f))
* **android:** let a cancelled request config transform or resolve end ([fe1aacc](https://github.com/radio-garden/react-native-audio-browser/commit/fe1aacc909882015a653ddd958bdf1adfb56bb19))
* **android:** let a gate decision's cancelled caller see the cancellation ([0c7c9f3](https://github.com/radio-garden/react-native-audio-browser/commit/0c7c9f3efeb0f474f7c6af0bae2e4727061360a9))

### Code Refactors

* **android:** add a cancellable await for JS callbacks ([95a8215](https://github.com/radio-garden/react-native-audio-browser/commit/95a8215296ecda8909b336cede8141ad797ed977))

### Documentation

* describe the stream server in the contributing guide ([6f0bb11](https://github.com/radio-garden/react-native-audio-browser/commit/6f0bb1111830a62982172a4ff08656fc20d802da))

### Other changes

* add a local stream server that misbehaves on demand ([7760258](https://github.com/radio-garden/react-native-audio-browser/commit/77602583b241c8ea797a9e06095c8ce3a9cc85fd))
* **example:** play the stream server's cases from the app ([8062c68](https://github.com/radio-garden/react-native-audio-browser/commit/8062c68f72200259a0044fec07ad9bfbb5a6cb01))
* **example:** turn retry on ([6ed92da](https://github.com/radio-garden/react-native-audio-browser/commit/6ed92da6cfa203244fdf3c74daaf5a536ef10c46))
* move the stream server's default port to 7385 ([379480d](https://github.com/radio-garden/react-native-audio-browser/commit/379480ddd4ce11de3454df922259d4878dcbb1a7))

## [0.2.0-next.75](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.74...v0.2.0-next.75) (2026-11-09)

### Bug Fixes

* **android:** leave the current track alone when the queue changes on an idle engine ([681b6e0](https://github.com/radio-garden/react-native-audio-browser/commit/681b6e0c927a19d5a194fda46449a94cfe585f73))
* **android:** make a session stop a stop, and tell the session when the paused mask moves ([3e20f88](https://github.com/radio-garden/react-native-audio-browser/commit/3e20f88d320e3056c0fde486e8bdc608c6aa5891))
* **android:** stay paused when a load fails while paused ([fc938ba](https://github.com/radio-garden/react-native-audio-browser/commit/fc938ba0f83f90f246408dff6429912a9bd14d35))
* **ios:** hold a seek made in .error for the restart ([bbe4af9](https://github.com/radio-garden/react-native-audio-browser/commit/bbe4af98cd7866220f09acd9f9f0ba05a13d0b2a))
* **ios:** ignore a NaN or infinite time passed to seek, skip and setQueue ([675fcea](https://github.com/radio-garden/react-native-audio-browser/commit/675fcea3840732b69280767a589360471cd733a6))
* **ios:** resume an on-demand track after a media-services reset ([e900452](https://github.com/radio-garden/react-native-audio-browser/commit/e90045201158ff3c62d83838485c7c63bcdefc95))
* **ios:** resume from no position when the item's time isn't finite ([3ec03aa](https://github.com/radio-garden/react-native-audio-browser/commit/3ec03aad933743d4bf4d8c79ed0309d8b032d8a5))

### Code Refactors

* **android:** one teardown for a task swipe's shutdown and onDestroy ([fe664f8](https://github.com/radio-garden/react-native-audio-browser/commit/fe664f84e5fbd123171e04ad022b481c373d969f))

## [0.2.0-next.74](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.73...v0.2.0-next.74) (2026-11-09)

### Bug Fixes

* **android:** ask for an open-ended range on a progressive read from the start ([f654b7c](https://github.com/radio-garden/react-native-audio-browser/commit/f654b7c4b9cf612f488f7c5fa15a1e6ed0457f36))

## [0.2.0-next.73](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.72...v0.2.0-next.73) (2026-11-09)

### Bug Fixes

* **ios:** keep a held start position through a restart from an error or a media-services reset ([9973e16](https://github.com/radio-garden/react-native-audio-browser/commit/9973e16adddc3d508939e6e2f14cf893ed24901a))

## [0.2.0-next.72](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.71...v0.2.0-next.72) (2026-11-09)

### Bug Fixes

* **android:** re-derive the playing state when setup() rebuilds the engine ([8f6a42b](https://github.com/radio-garden/react-native-audio-browser/commit/8f6a42b87b3f99c32583ee8f0fe5dd884dee0d50))

### Code Refactors

* **android:** drop the rebuild's play-intent write ([5cbd826](https://github.com/radio-garden/react-native-audio-browser/commit/5cbd8266bed13c5d0f35ba6a18277e42361e8698))

## [0.2.0-next.71](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.70...v0.2.0-next.71) (2026-11-09)

### Bug Fixes

* **android:** save the current position when the task is swiped away ([5404299](https://github.com/radio-garden/react-native-audio-browser/commit/540429933ddacb6dbb400c3b9c3f5326f3887740))
* **ios:** fire the active track change for a track without a src ([2a0ddc9](https://github.com/radio-garden/react-native-audio-browser/commit/2a0ddc917785098a6a6ea5db148078b2f6ab77ef))

### Other changes

* **release:** 0.2.0-next.71 [skip ci] ([4a0b602](https://github.com/radio-garden/react-native-audio-browser/commit/4a0b602ff622264bb94c50d2dede741b8fc6f021))
* **release:** 0.2.0-next.71 [skip ci] ([c8b4cfa](https://github.com/radio-garden/react-native-audio-browser/commit/c8b4cfac4a5c1493775e4f47f8e7a4e1d103acd7))

## [0.2.0-next.71](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.70...v0.2.0-next.71) (2026-11-09)

### Bug Fixes

* **android:** save the current position when the task is swiped away ([5404299](https://github.com/radio-garden/react-native-audio-browser/commit/540429933ddacb6dbb400c3b9c3f5326f3887740))
* **ios:** fire the active track change for a track without a src ([2a0ddc9](https://github.com/radio-garden/react-native-audio-browser/commit/2a0ddc917785098a6a6ea5db148078b2f6ab77ef))

### Other changes

* **release:** 0.2.0-next.71 [skip ci] ([c8b4cfa](https://github.com/radio-garden/react-native-audio-browser/commit/c8b4cfac4a5c1493775e4f47f8e7a4e1d103acd7))

## [0.2.0-next.71](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.70...v0.2.0-next.71) (2026-11-09)

### Bug Fixes

* **android:** save the current position when the task is swiped away ([5404299](https://github.com/radio-garden/react-native-audio-browser/commit/540429933ddacb6dbb400c3b9c3f5326f3887740))

## [0.2.0-next.70](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.69...v0.2.0-next.70) (2026-11-09)

### Features

* add getTimedMetadata() and useTimedMetadata() ([9b6cc20](https://github.com/radio-garden/react-native-audio-browser/commit/9b6cc20812e460d3e98a04221450989fe5963df8))

### Bug Fixes

* clear the previous track's now-playing state before the track change event ([9d2fb87](https://github.com/radio-garden/react-native-audio-browser/commit/9d2fb874a73b5f6cdef615f74c2cd0d549182500))

## [0.2.0-next.69](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.68...v0.2.0-next.69) (2026-11-09)

### Bug Fixes

* **web:** play on a toggle after a terminal error ([be0938f](https://github.com/radio-garden/react-native-audio-browser/commit/be0938f40833db90c4ba6b7b0b214ee2e4252438))

## [0.2.0-next.68](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.67...v0.2.0-next.68) (2026-11-08)

### Bug Fixes

* **android:** give up offline within the recovery budget after a stuck player ([24e6d8d](https://github.com/radio-garden/react-native-audio-browser/commit/24e6d8d16339fc91f9de6899a696ccdd4b593aae))

### Code Refactors

* **android:** reduce the retry policy's error classification to one Boolean ([b266603](https://github.com/radio-garden/react-native-audio-browser/commit/b266603b9d0be012f70c5a29180e91f435d050a2))

## [0.2.0-next.67](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.66...v0.2.0-next.67) (2026-11-08)

### Bug Fixes

* **android:** give no session to a client binding after a swipe's shutdown ([ad3d269](https://github.com/radio-garden/react-native-audio-browser/commit/ad3d2697cca84e69c670518b13dd020c3a779953))
* **android:** play the next track after removing a failed one ([97fc6b5](https://github.com/radio-garden/react-native-audio-browser/commit/97fc6b519bed4d78f146223bba70593649481b9a))
* **android:** stop playback on a task swipe while Bluetooth is on ([143c41f](https://github.com/radio-garden/react-native-audio-browser/commit/143c41f7e5ae2d6ed35b76c06c98902851dcdf6f))
* play on a toggle after a terminal error ([948a41e](https://github.com/radio-garden/react-native-audio-browser/commit/948a41ef29e1f141dd50ab69149af24c9e32c109))

### Documentation

* **android:** say onEvents walks events in constant order ([f6d4339](https://github.com/radio-garden/react-native-audio-browser/commit/f6d4339155b0b6520dcb749d03a691fd9435574a))

## [0.2.0-next.66](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.65...v0.2.0-next.66) (2026-11-08)

### Bug Fixes

* **android:** settle every promise after dispose and on a dead binding ([0599c7e](https://github.com/radio-garden/react-native-audio-browser/commit/0599c7e92b68ada3e866dcef5bb69fa3dc0b8a7b))

## [0.2.0-next.65](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.64...v0.2.0-next.65) (2026-11-08)

### Bug Fixes

* **android:** stay paused when a pause lands during a retry ([d208301](https://github.com/radio-garden/react-native-audio-browser/commit/d20830102e288d7fa3f723e66bfeb1578fbeca86))

## [0.2.0-next.64](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.63...v0.2.0-next.64) (2026-11-08)

### Bug Fixes

* **ios:** let a newer configuration or navigation supersede a pending start path ([c817304](https://github.com/radio-garden/react-native-audio-browser/commit/c817304a8be43fbfddec60c644d6f3d6383e5dbe))

## [0.2.0-next.63](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.62...v0.2.0-next.63) (2026-11-08)

### ⚠ BREAKING CHANGES

* the `on*` emitters no longer have `lastValue`. Read the
matching getter (`getOutput`, `getQueue`, …) for the current value. The
favorite, queue-ended and metadata events have no getter: subscribe to them.

### Bug Fixes

* **android:** keep the error state through a pause and clear it with an emptied queue ([e6b469e](https://github.com/radio-garden/react-native-audio-browser/commit/e6b469e04c37d1902b98f88229a19e1382a66319))
* drop a page in flight across invalidateContentCache of its path ([831249b](https://github.com/radio-garden/react-native-audio-browser/commit/831249bb9c3f8db6d21bdba3d456b6fd6be4109a))
* hooks read the current value, not the last event, and iOS re-setup emits its reset state ([fbda2e9](https://github.com/radio-garden/react-native-audio-browser/commit/fbda2e994d8b26305d7cb7b0f92ea5c9538df526))
* hooks read the getter once per mount, and emitters drop lastValue ([5fcaca7](https://github.com/radio-garden/react-native-audio-browser/commit/5fcaca7a0164790f60516548d49cc830a037cf32))
* **ios:** clear cached pages and the last search on a new configuration ([fdc023a](https://github.com/radio-garden/react-native-audio-browser/commit/fdc023a7f5eda7802f8a4aa763c1da6e6c1e75cb))

## [0.2.0-next.62](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.61...v0.2.0-next.62) (2026-11-08)

### Bug Fixes

* **ios:** keep a seek made during a load when the load reloads ([4fd18ab](https://github.com/radio-garden/react-native-audio-browser/commit/4fd18abcb3093ea6213a799fdb998307b6e8c2df))

## [0.2.0-next.61](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.60...v0.2.0-next.61) (2026-11-08)

### Bug Fixes

* **android:** fire the end-of-track sleep timer under repeat-track ([8848251](https://github.com/radio-garden/react-native-audio-browser/commit/884825152c7a617845a3727f6844123ffe40310d))
* **android:** fire the end-of-track sleep timer when a remote output ends a track ([f0dbe86](https://github.com/radio-garden/react-native-audio-browser/commit/f0dbe86049f87a6441ebf44640356765e313ae90))
* **android:** save the position on teardown even when not playing ([e783625](https://github.com/radio-garden/react-native-audio-browser/commit/e783625673deed7c00844dafbb7eec9809e73521))
* **android:** settle every setupPlayer that waits for the service ([ee99afe](https://github.com/radio-garden/react-native-audio-browser/commit/ee99afec7976b4a3c77e6deea7f179ef51635194))
* **ios:** keep a pause during a retry paused, and release the session ([9a3d50b](https://github.com/radio-garden/react-native-audio-browser/commit/9a3d50bd7d7f1773a8559691752d433142257ead)), closes [#60](https://github.com/radio-garden/react-native-audio-browser/issues/60)
* **ios:** leave a reconnect to the pending retry during an online backoff ([8a6e3a7](https://github.com/radio-garden/react-native-audio-browser/commit/8a6e3a7203e43f07325f7c81b46dc886a5b0f143))
* **ios:** report paused for a pause during a retry ([7c82c7c](https://github.com/radio-garden/react-native-audio-browser/commit/7c82c7cdffdad4196698ebeb710f4b5febf23e47))

## [0.2.0-next.60](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.59...v0.2.0-next.60) (2026-11-07)

### Bug Fixes

* **android:** drop a browse that outlives invalidateAllContent, and re-resolve the tabs ([73fca08](https://github.com/radio-garden/react-native-audio-browser/commit/73fca08e85e7e8f05cbef730bdbe36d1c02efbbe))
* **ios:** drop a browse that outlives invalidateAll ([6b7bd36](https://github.com/radio-garden/react-native-audio-browser/commit/6b7bd3621f3c3dc089db786df6bd2e76138f6830))

## [0.2.0-next.59](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.58...v0.2.0-next.59) (2026-11-07)

### Bug Fixes

* **android:** keep the saved position when the task is swiped away ([6b23deb](https://github.com/radio-garden/react-native-audio-browser/commit/6b23deba4bff817a982e4a9c6892c016c693bf34))

## [0.2.0-next.58](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.57...v0.2.0-next.58) (2026-11-07)

### Bug Fixes

* **android:** keep a recovered load's budget, and stay stopped when the network returns ([f75b843](https://github.com/radio-garden/react-native-audio-browser/commit/f75b8436aab2a7c6ef413eb9dfd69e3af7c6188c))

## [0.2.0-next.57](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.56...v0.2.0-next.57) (2026-11-07)

### Bug Fixes

* **android:** serve a car browse only once the browser is configured ([2660962](https://github.com/radio-garden/react-native-audio-browser/commit/2660962a88996941dd00522679b5a5e652dd0537))

## [0.2.0-next.56](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.55...v0.2.0-next.56) (2026-11-06)

### Bug Fixes

* **example:** build the Android release variant on React Native 0.88 ([d59d829](https://github.com/radio-garden/react-native-audio-browser/commit/d59d8299533a0d0fd2c8f09ad8a8fef57d7ed6ed)), closes [#218](https://github.com/radio-garden/react-native-audio-browser/issues/218)

## [0.2.0-next.55](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.54...v0.2.0-next.55) (2026-11-05)

### Documentation

* correct the ADRs' claims about current code ([cf5f9ab](https://github.com/radio-garden/react-native-audio-browser/commit/cf5f9abfaf788dfb805d4b7afbce3d40100a8a2c))
* correct the guides against the code ([7b92e36](https://github.com/radio-garden/react-native-audio-browser/commit/7b92e36e65db36b081d002254c5db25bf29560f8))
* correct the README, glossary and site pages ([632f68b](https://github.com/radio-garden/react-native-audio-browser/commit/632f68b44e9d74664d19f315592e98b88f5e9617))
* fail the site build on a dead link ([62006ee](https://github.com/radio-garden/react-native-audio-browser/commit/62006eea315fc786cac025e39dafb60a52fb2a66))
* match the API doc comments to what each platform does ([0bcf101](https://github.com/radio-garden/react-native-audio-browser/commit/0bcf101f75d2b6799822ef32eecf4cb21d5fa66b))
* state each fact once and drop what goes stale ([ba70917](https://github.com/radio-garden/react-native-audio-browser/commit/ba7091759b35fdb710238cf663ffa9219da0a0a5))

## [0.2.0-next.54](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.53...v0.2.0-next.54) (2026-11-05)

### Documentation

* **android:** rebuild the comments in the Android browse tree ([2e9efff](https://github.com/radio-garden/react-native-audio-browser/commit/2e9effff307828eef5d4913cd88ccc33a957b265))
* **android:** rebuild the comments in the Android entry points and service ([e35894d](https://github.com/radio-garden/react-native-audio-browser/commit/e35894d81436e68f523bea8c91910817685b06e3))
* **android:** rebuild the comments in the Android HTTP and TLS code ([cf119c2](https://github.com/radio-garden/react-native-audio-browser/commit/cf119c23fd130de8304890339fbe0fef1f22e9ac))
* **android:** rebuild the comments in the Android models, extensions, Cast and utilities ([de850d9](https://github.com/radio-garden/react-native-audio-browser/commit/de850d979094f9eb040589bb6ce9ac6649966428))
* **android:** rebuild the comments in the Android player ([ec6d238](https://github.com/radio-garden/react-native-audio-browser/commit/ec6d238c127a9a9f780621d41390574ab623552f))
* **android:** rebuild the comments in the Android remote switch ([de0ab6c](https://github.com/radio-garden/react-native-audio-browser/commit/de0ab6c39f07e199a77c825961f972285bdfd4b6))
* **android:** rebuild the comments in the Android Sonos support ([18ea4a0](https://github.com/radio-garden/react-native-audio-browser/commit/18ea4a0b4223e6578925d18baa83a5c12e704429))
* **ios:** rebuild the comments in the iOS browse tree ([d6e7bfe](https://github.com/radio-garden/react-native-audio-browser/commit/d6e7bfeaeb6c2c301e3305c875950144d9a999b4))
* **ios:** rebuild the comments in the iOS CarPlay support ([fbf61c4](https://github.com/radio-garden/react-native-audio-browser/commit/fbf61c4bc1c22033131be9f2c3ef6e4273c1a803))
* **ios:** rebuild the comments in the iOS entry points and models ([b6139dc](https://github.com/radio-garden/react-native-audio-browser/commit/b6139dc9165a2a12a94d155d9a07142eff746b23))
* **ios:** rebuild the comments in the iOS extensions ([fbd497c](https://github.com/radio-garden/react-native-audio-browser/commit/fbd497c5ea118b83677c82853db7b2cee4bf92d1))
* **ios:** rebuild the comments in the iOS player ([9a0ba04](https://github.com/radio-garden/react-native-audio-browser/commit/9a0ba043c7604acb7a2c451cd38b5832db5e6503))
* **ios:** rebuild the comments in the iOS tests ([5c4f895](https://github.com/radio-garden/react-native-audio-browser/commit/5c4f895a1fef10eaa4a51a9db5f05d64ffda5af4))
* **ios:** rebuild the comments in the iOS utilities ([7b517db](https://github.com/radio-garden/react-native-audio-browser/commit/7b517db88a1d636aae7718cd8b2c3144ab9f104b))

## [0.2.0-next.53](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.52...v0.2.0-next.53) (2026-11-05)

### Bug Fixes

* **android:** play on the phone when a remote output that failed hands back ([d736405](https://github.com/radio-garden/react-native-audio-browser/commit/d73640513bf2746c81d0729fc2ab5a8b8f0f150c))

## [0.2.0-next.52](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.51...v0.2.0-next.52) (2026-11-04)

### Documentation

* give each glossary term its own heading ([20e5a50](https://github.com/radio-garden/react-native-audio-browser/commit/20e5a50b8ab0c0f5c214338de456ddd76bc94e90))
* rename CONTEXT.md to GLOSSARY.md ([2aa7f5c](https://github.com/radio-garden/react-native-audio-browser/commit/2aa7f5c9fa6171c3f69d33f52d130dfaa0902413))

## [0.2.0-next.51](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.50...v0.2.0-next.51) (2026-11-04)

### ⚠ BREAKING CHANGES

* **android:** remoteOutputs is an object with a flag per output;
remoteOutputs: true becomes remoteOutputs: {}.

### Features

* **android:** play on Cast devices selected in the Output Switcher ([f53b9e0](https://github.com/radio-garden/react-native-audio-browser/commit/f53b9e005099506a417316706df8c1f84c547940))
* **android:** play on Sonos rooms selected in the Output Switcher ([7be7081](https://github.com/radio-garden/react-native-audio-browser/commit/7be7081a253378c8a51a85ed5681f304d7f6ceed))

### Bug Fixes

* **android:** hand back before a remote output goes, and report each Cast load's end once ([c44c4d9](https://github.com/radio-garden/react-native-audio-browser/commit/c44c4d9972ee2871f682a20d985513ca69e0fe94))
* **android:** keep a Cast playing report that arrives before the item shows ([2e67eca](https://github.com/radio-garden/react-native-audio-browser/commit/2e67ecad26c098fd52abd427720f384fba35faf0))
* **android:** keep a Cast queue's duration, skips and play intent ([206e202](https://github.com/radio-garden/react-native-audio-browser/commit/206e2023bdbd3504367d8d396c4694b237ac072f))
* **android:** keep a Cast session's queue, errors and controls right ([bcf601e](https://github.com/radio-garden/react-native-audio-browser/commit/bcf601ed5b05031fbbe5132bd332ce22c08db500))
* **android:** keep a Sonos room's errors, stops, tracks and volume right ([f98d09e](https://github.com/radio-garden/react-native-audio-browser/commit/f98d09e4669ed7d7dcb5d84a30050defb6f78c51))
* **android:** leave a Sonos room alone once another app plays there ([46132a9](https://github.com/radio-garden/react-native-audio-browser/commit/46132a9112c91d71d5720bb4196e0bfea462c56b))
* **android:** own the queue on this side while casting ([cb6837e](https://github.com/radio-garden/react-native-audio-browser/commit/cb6837ec87dd2139380b466afc119438cf814cbf))
* **android:** send a Sonos room a track as a file, so it knows its length ([1ae2ee0](https://github.com/radio-garden/react-native-audio-browser/commit/1ae2ee01a690a9e48b1496e814dd71472e1f1aa6))
* **android:** tell a Sonos room's own stream by the URI it was sent ([06c7845](https://github.com/radio-garden/react-native-audio-browser/commit/06c784516317952c3ae4619f3ad2a0672bd50f37))
* **android:** time out a play no remote output reports playing ([63101b2](https://github.com/radio-garden/react-native-audio-browser/commit/63101b208d93b7067c9f9a5db31a6ec3b605c78d))
* **android:** time out only an item a remote output never starts, and end on removing the last ([b23d2b1](https://github.com/radio-garden/react-native-audio-browser/commit/b23d2b1fbc5970d88c4c2dccf3bc71b8a50a8717))

### Code Refactors

* **android:** generalise the Cast switch to a list of remote outputs ([802b015](https://github.com/radio-garden/react-native-audio-browser/commit/802b015dcd254240d98faeb450a29d2766f1f10f))
* **android:** send remote outputs one item at a time, from one controller ([ae6867e](https://github.com/radio-garden/react-native-audio-browser/commit/ae6867ee1af03aa4f9ad8f5101bce4ff5d941f9e)), closes [#210](https://github.com/radio-garden/react-native-audio-browser/issues/210)

### Documentation

* describe Google Cast in the audio output guide ([5948d46](https://github.com/radio-garden/react-native-audio-browser/commit/5948d46e12b7e507faec1279a06c37a741b5ec8f))
* describe Sonos in the audio output guide ([e2b4902](https://github.com/radio-garden/react-native-audio-browser/commit/e2b4902c17587ce933d28f228eeacf550a332c05))
* record that a remote plays one item and the switch owns the queue ([427bdd9](https://github.com/radio-garden/react-native-audio-browser/commit/427bdd9fd981586b3cd09f015ee59e59361b3688))

### Other changes

* trim the comments the Cast work added ([24ec16d](https://github.com/radio-garden/react-native-audio-browser/commit/24ec16dc641c642e170f0d0e85c40795197d0146))

## [0.2.0-next.50](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.49...v0.2.0-next.50) (2026-11-03)

### ⚠ BREAKING CHANGES

* **android:** `OutputType` gains `'remote'`. Code that maps every
`OutputType` exhaustively (a `Record<OutputType, …>` or an exhaustive
`switch`) needs a case for it.

### Features

* **android:** report a remote output selected in the Output Switcher ([17254c8](https://github.com/radio-garden/react-native-audio-browser/commit/17254c814de3007971da96b86c86a0ced1b4b676))

### Bug Fixes

* **android:** announce the phone speaker when a left remote output has no local reading ([cd09bfe](https://github.com/radio-garden/react-native-audio-browser/commit/cd09bfedd8d4db10e71d7ca8d1bb864991d95b58))
* **android:** keep a failed receiver check from stopping remote outputs ([4c46115](https://github.com/radio-garden/react-native-audio-browser/commit/4c461152ad508cfbc59d8fdc5dc62a83ebcbd7c2))
* **android:** leave MediaTransferReceiver to the host app ([f45eecd](https://github.com/radio-garden/react-native-audio-browser/commit/f45eecdc5db79f026de38ddd9a3ccfa5c3d08516))
* **android:** stop reporting a left remote output when the local reading is empty ([d35170c](https://github.com/radio-garden/react-native-audio-browser/commit/d35170ce090055c541550c9cb3969dd08468fcea))
* **android:** warn when remote outputs are on without MediaTransferReceiver ([b34e65d](https://github.com/radio-garden/react-native-audio-browser/commit/b34e65d70a6476329046c57ae4bbc9992f90adcc))

### Other changes

* **example:** add a fake speaker for trying remote outputs ([ad0f6b3](https://github.com/radio-garden/react-native-audio-browser/commit/ad0f6b390ae064daf2d53182385b761b5701e48c))

## [0.2.0-next.49](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.48...v0.2.0-next.49) (2026-11-03)

### Bug Fixes

* **android:** ratings only with favoriting on, and a car favorite control for every track ([fdd2a6d](https://github.com/radio-garden/react-native-audio-browser/commit/fdd2a6d556f037492d656323fcb2b974f4c042be))
* **android:** restamp the heart rating when the favorite capability changes ([03c1680](https://github.com/radio-garden/react-native-audio-browser/commit/03c1680bcc2c783ec6b2c3db0d55f2ef37f8fdd7))
* **android:** restamp the queue's heart ratings in one replacement ([ea8a75c](https://github.com/radio-garden/react-native-audio-browser/commit/ea8a75c4718f05a343b3b02dc9da24b8c76bd910))
* **android:** send Previous and Next as the standard skip actions ([f0d0122](https://github.com/radio-garden/react-native-audio-browser/commit/f0d01225387268ac82da429fc5bcb573663d68f1))

### Code Refactors

* **android:** rebuild a restamped media item in one place ([e598b85](https://github.com/radio-garden/react-native-audio-browser/commit/e598b85d9f66702c76dc280385cf0407fe10bab9))

## [0.2.0-next.48](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.47...v0.2.0-next.48) (2026-11-03)

### Bug Fixes

* **android:** report online from the default network only ([e6633ea](https://github.com/radio-garden/react-native-audio-browser/commit/e6633ea9e25e3e3c26c21117b954840710e2e89c))
* **ios:** emit onOnlineChanged before the player is set up ([641c9a2](https://github.com/radio-garden/react-native-audio-browser/commit/641c9a26e8f7021336f3f6c4aa2f99163028b1c0))

## [0.2.0-next.47](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.46...v0.2.0-next.47) (2026-10-28)

### Bug Fixes

* **android:** apply a legacy controller's heart rating to the favorite ([2701281](https://github.com/radio-garden/react-native-audio-browser/commit/27012817da8ad789158ea3edc6eb4d71f8d8b8c5)), closes [#205](https://github.com/radio-garden/react-native-audio-browser/issues/205)

## [0.2.0-next.46](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.45...v0.2.0-next.46) (2026-10-27)

### Bug Fixes

* **android:** a now-playing screen and browse tiles that Android Automotive OS can show ([649f4c4](https://github.com/radio-garden/react-native-audio-browser/commit/649f4c4c33c9613a60c7efcf55088bcd01db2264)), closes [#200](https://github.com/radio-garden/react-native-audio-browser/issues/200)

## [0.2.0-next.45](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.44...v0.2.0-next.45) (2026-10-27)

### Bug Fixes

* getNowPlaying and onNowPlayingChanged carry the formatter's lines ([ec69560](https://github.com/radio-garden/react-native-audio-browser/commit/ec695609c8ff1e78fac835472d02e807ddbe5c87)), closes [#178](https://github.com/radio-garden/react-native-audio-browser/issues/178)

## [0.2.0-next.44](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.43...v0.2.0-next.44) (2026-10-27)

### Bug Fixes

* **ios:** refetch artwork once its response's max-age has passed ([fbffbf9](https://github.com/radio-garden/react-native-audio-browser/commit/fbffbf9c8e2e570b545f323132c5e3fc9119243f)), closes [#196](https://github.com/radio-garden/react-native-audio-browser/issues/196) [#195](https://github.com/radio-garden/react-native-audio-browser/issues/195)

## [0.2.0-next.43](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.42...v0.2.0-next.43) (2026-10-26)

### Bug Fixes

* **android:** fail load() on an invalid track instead of crashing ([2b9e869](https://github.com/radio-garden/react-native-audio-browser/commit/2b9e869cec89395eca16a78bac94fe9fca32a85a)), closes [#190](https://github.com/radio-garden/react-native-audio-browser/issues/190)
* **ios:** refuse a track with neither src nor path, as Android does ([8bf1030](https://github.com/radio-garden/react-native-audio-browser/commit/8bf1030da01fb9a82ddeaff0300ba70bb8da62e7)), closes [#190](https://github.com/radio-garden/react-native-audio-browser/issues/190)

## [0.2.0-next.42](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.41...v0.2.0-next.42) (2026-10-26)

### Bug Fixes

* **android:** offer no seek bar for a live track ([9e0635f](https://github.com/radio-garden/react-native-audio-browser/commit/9e0635fe6d2f0c8030fd28f2f99149ec5aadd9b8))

## [0.2.0-next.41](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.40...v0.2.0-next.41) (2026-10-26)

### Bug Fixes

* **android:** keep the player when the task is removed while AudioBrowser is bound ([6e53ad7](https://github.com/radio-garden/react-native-audio-browser/commit/6e53ad7c8b2e86f16f04bce132b17f9f0e66a9b6)), closes [#189](https://github.com/radio-garden/react-native-audio-browser/issues/189)

## [0.2.0-next.40](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.39...v0.2.0-next.40) (2026-10-25)

### Bug Fixes

* **android:** read a transient audio focus loss as paused ([168d757](https://github.com/radio-garden/react-native-audio-browser/commit/168d7574f28075ed4fba1fa79a9d19bb34f6c555)), closes [#183](https://github.com/radio-garden/react-native-audio-browser/issues/183)

## [0.2.0-next.39](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.38...v0.2.0-next.39) (2026-10-25)

### Bug Fixes

* **android:** build the player once per change of setup options ([b2c0e2d](https://github.com/radio-garden/react-native-audio-browser/commit/b2c0e2d4b780fa2d1e48bddf1faf8cea204dfac3))

## [0.2.0-next.38](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.37...v0.2.0-next.38) (2026-10-25)

### Bug Fixes

* **android:** run media resolve for every track the player plays ([03b895d](https://github.com/radio-garden/react-native-audio-browser/commit/03b895d420e97cd3b11abebcb6a2bdde042fd550))

## [0.2.0-next.37](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.36...v0.2.0-next.37) (2026-10-25)

### Bug Fixes

* **android:** go foreground at once on a play-from-search or play-key start ([#181](https://github.com/radio-garden/react-native-audio-browser/issues/181)) ([c163526](https://github.com/radio-garden/react-native-audio-browser/commit/c163526262af59d98206b05cead45efdecc3ec42)), closes [#180](https://github.com/radio-garden/react-native-audio-browser/issues/180)

## [0.2.0-next.36](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.35...v0.2.0-next.36) (2026-10-25)

### Bug Fixes

* **android:** align the app's OkHttp modules with the OkHttp BOM ([5c0f6da](https://github.com/radio-garden/react-native-audio-browser/commit/5c0f6da712c4832a3204341c0f844ddf8a521099))

## [0.2.0-next.35](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.34...v0.2.0-next.35) (2026-10-23)

### Code Refactors

* **ios:** build MediaIntentCriteria from the intent's fields alone ([f144079](https://github.com/radio-garden/react-native-audio-browser/commit/f144079c057a0cfda61b3491f15512f44e74f576))
* **ios:** cancel the CarPlay page watchdog in one place ([6022e94](https://github.com/radio-garden/react-native-audio-browser/commit/6022e94ae42d02b0dd81e1746c02c6365452d538))
* **ios:** cut CarPlay's list item and Now Playing comments to what the code cannot say ([dd5d49f](https://github.com/radio-garden/react-native-audio-browser/commit/dd5d49f4851e85b2f9a48611cd2df7539d52f5f9))
* **ios:** drop the unused CPInterfaceController.safePop(animated:) ([43a744e](https://github.com/radio-garden/react-native-audio-browser/commit/43a744e2fa5d06ada0edcb6162b98a852a02427e))
* **ios:** keep a cancelled CarPlay refresh out of the error log ([b1dde4f](https://github.com/radio-garden/react-native-audio-browser/commit/b1dde4f30e08094389c0bfdce1c7f2d6c19a0332))
* **ios:** load CarPlay artwork as session tasks ([91a8017](https://github.com/radio-garden/react-native-audio-browser/commit/91a8017425671fa1cacec92d7fc340289cc36617))
* **ios:** make CarPlay's concurrent gate decisions and refreshes child tasks ([f0071ae](https://github.com/radio-garden/react-native-audio-browser/commit/f0071aed671d9510466b6302966e8ff6b8858569))
* **ios:** move CarPlay's Now Playing button rules into a tested file ([01ee965](https://github.com/radio-garden/react-native-audio-browser/commit/01ee96541d724d40618300e9cad67e16e7b7db9d))
* **ios:** preview a tapped track on Now Playing through the Player ([368869a](https://github.com/radio-garden/react-native-audio-browser/commit/368869aa386cfaaf59ce86988682f876703ecf98))
* **ios:** vend the Siri handlers from one Swift switch ([8f902ce](https://github.com/radio-garden/react-native-audio-browser/commit/8f902ce6cb60885de5e44817767572f276b2c1cd))

## [0.2.0-next.34](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.33...v0.2.0-next.34) (2026-10-23)

### Code Refactors

* **ios:** apply the player options in one idempotent applyOptions ([8d0ff6d](https://github.com/radio-garden/react-native-audio-browser/commit/8d0ff6dd8e88111ee6f4690eec50853966d3211a))
* **ios:** ask the track-load handler once in TrackSelector ([cb9dc51](https://github.com/radio-garden/react-native-audio-browser/commit/cb9dc514e40471a99b403f2038ee1f01943c120d))
* **ios:** build the player from init parameters; NetworkMonitor emits ([49eced8](https://github.com/radio-garden/react-native-audio-browser/commit/49eced83589b6e2a2b6434f86e3577e6dc489543))
* **ios:** call JS where the bridge's own events are emitted ([3b01910](https://github.com/radio-garden/react-native-audio-browser/commit/3b01910adcdd2af42f788142eda1aa71865a0c34))
* **ios:** cut the bridge's comments to what the code cannot say ([f470ad0](https://github.com/radio-garden/react-native-audio-browser/commit/f470ad00db87fa0a596e59fe517a757343f5d976))
* **ios:** delete the bridge's dead code and identity wrappers ([728ee2a](https://github.com/radio-garden/react-native-audio-browser/commit/728ee2a64405e30c275ccae5c2c12bf4b3f17311))
* **ios:** drive the publish's media-stack effects through the PlayerEngine ([e195dc0](https://github.com/radio-garden/react-native-audio-browser/commit/e195dc0c4127a668d8931e56e80db4042f247234))
* **ios:** drop RemoteCommand's payloads ([a670e3f](https://github.com/radio-garden/react-native-audio-browser/commit/a670e3f2aa6e8ee5b1893683bcbc9bf0d7f25d18))
* **ios:** fold the bridge's small repetitions ([d852704](https://github.com/radio-garden/react-native-audio-browser/commit/d852704d9e463e28a70d7509289bc554ca79a479))
* **ios:** route invalidateAll's failed reload through the bridge's one report ([2d60288](https://github.com/radio-garden/react-native-audio-browser/commit/2d60288be7b74d6a79ed15defa2038564c3a44e9))

### Documentation

* **ios:** describe the bridge's new seams ([56b5a3a](https://github.com/radio-garden/react-native-audio-browser/commit/56b5a3ad6986080c305edae4be67d90e6515bd26))

## [0.2.0-next.33](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.32...v0.2.0-next.33) (2026-10-23)

### Bug Fixes

* **ios:** send an artwork config's contentType as Content-Type ([113abf6](https://github.com/radio-garden/react-native-audio-browser/commit/113abf63ea128a0ed9b10e983141906f4ae817e8))

### Code Refactors

* **ios:** delete dead browser code and type HttpClient's method ([5209ae5](https://github.com/radio-garden/react-native-audio-browser/commit/5209ae5f06c7c4ed8c9b5359783a7899b6281bb6))
* **ios:** hold favorites in a FavoriteSet value type ([7f26808](https://github.com/radio-garden/react-native-audio-browser/commit/7f26808b63fa2b595aa31a25a5cd32c4c3881c07))
* **ios:** let JsonModels' memberwise inits replace the hand-written ones ([792aac3](https://github.com/radio-garden/react-native-audio-browser/commit/792aac36e29d3c4c6b47e4c7891ad785505addbe))
* **ios:** make invalidate-all one BrowserManager.invalidateAll() ([8c6266d](https://github.com/radio-garden/react-native-audio-browser/commit/8c6266d0d6662b529f2e9a565ba2123e538422a8))
* **ios:** make SimpleRouter an enum that parses each segment once ([1067811](https://github.com/radio-garden/react-native-audio-browser/commit/106781135df5691dd4cc066e600909e85c7ea10c))
* **ios:** move a search's query params and cache key onto SearchParams ([1e6213d](https://github.com/radio-garden/react-native-audio-browser/commit/1e6213dca5b7391bfafca3f5e9be213553aae606))
* **ios:** move contextual-path stamping out of PageResolver ([f4a0cd3](https://github.com/radio-garden/react-native-audio-browser/commit/f4a0cd33e72e2cbd304cb3ed558d65c5dec17c3d))
* **ios:** move queue expansion into SectionScope.queue ([f5ad7d6](https://github.com/radio-garden/react-native-audio-browser/commit/f5ad7d64724a236c040685b499bed30499b9c80f))
* **ios:** move the artwork request order into RequestLayer ([550efb1](https://github.com/radio-garden/react-native-audio-browser/commit/550efb1d19e47f2256e30edefbce44d913707337))
* **ios:** parse JsonStyle's shared declarations once ([b683be7](https://github.com/radio-garden/react-native-audio-browser/commit/b683be7a16127be8f00ce4aa36da55826784876a))

## [0.2.0-next.32](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.31...v0.2.0-next.32) (2026-10-23)

### Code Refactors

* **ios:** claim the silent primer on the Load ([b117031](https://github.com/radio-garden/react-native-audio-browser/commit/b1170312492d4c6ff901f1ca82e94b97ecc99c6c))
* **ios:** cut the Player's comments to what the code cannot say ([7fd9256](https://github.com/radio-garden/react-native-audio-browser/commit/7fd9256f0adf9e51ebb8723e822f6dfbc05334a1))
* **ios:** derive the ErrorStatus from one pure rule ([c15b89b](https://github.com/radio-garden/react-native-audio-browser/commit/c15b89b784cd0d4454034c13fc0b6d74b30fd89e))
* **ios:** drop the Player's queue pass-throughs ([82b4039](https://github.com/radio-garden/react-native-audio-browser/commit/82b4039c562f2da79c13ae9785601d8139207d2c))
* **ios:** give each engine event one entry point in the Player ([7c01a57](https://github.com/radio-garden/react-native-audio-browser/commit/7c01a571662e6e4e8d46771f59aff742ff3ce875))
* **ios:** let SleepTimerManager own its VolumeFader ([a1c2208](https://github.com/radio-garden/react-native-audio-browser/commit/a1c22082577e5cec013bf0d06ae1e61a2bab23fe))
* **ios:** move the healthy-playback refill into RetryLoop ([37ecc30](https://github.com/radio-garden/react-native-audio-browser/commit/37ecc3021415360077b6f6c1dccc506a7f68e04b))
* **ios:** rank the now-playing lines in a tested NowPlayingLines ([87c5657](https://github.com/radio-garden/react-native-audio-browser/commit/87c56579eabf42fc1ac504f23f1e0cd134384b04))
* **ios:** require MediaLoader's URL resolver and drop its main-actor hops ([29c893d](https://github.com/radio-garden/react-native-audio-browser/commit/29c893d8fc73a61dfc934964215c3e3193b8494c))

### Documentation

* **ios:** describe the Player's new owners in the architecture docs ([82a57da](https://github.com/radio-garden/react-native-audio-browser/commit/82a57da2c64b68d2a72ccbc767bc023f703cf43a))

## [0.2.0-next.31](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.30...v0.2.0-next.31) (2026-10-23)

### Bug Fixes

* **ios:** activate and release the audio session off the main thread ([63f58ce](https://github.com/radio-garden/react-native-audio-browser/commit/63f58cee5b44ec68d3c4b8d62ee9faeeee4eade9)), closes [#163](https://github.com/radio-garden/react-native-audio-browser/issues/163)

## [0.2.0-next.30](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.29...v0.2.0-next.30) (2026-10-23)

### Bug Fixes

* **ios:** fail a reload of a track without a source ([77773f6](https://github.com/radio-garden/react-native-audio-browser/commit/77773f660cd25b8b4e9f453d5a8193ad437fbb78))

## [0.2.0-next.29](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.28...v0.2.0-next.29) (2026-10-23)

### Features

* pass the request kind to formatNavigationError ([764e7bb](https://github.com/radio-garden/react-native-audio-browser/commit/764e7bb365fb5536a7f1d046ab007164513f14ca))

### Bug Fixes

* **ios:** apply every audio session category the options name ([8b3a4bf](https://github.com/radio-garden/react-native-audio-browser/commit/8b3a4bf945160feb3aa70a2c9885660795427090))
* **ios:** classify playback failures in one table ([aecd1ba](https://github.com/radio-garden/react-native-audio-browser/commit/aecd1ba8b9654b90122833a11ec940cf89ba7567))
* **ios:** drop a formatter result that lands after now-playing is cleared ([15dc4e4](https://github.com/radio-garden/react-native-audio-browser/commit/15dc4e48c2cf9a48b81c7d63100f0cc251c25033))
* **ios:** drop an artwork fetch when now-playing is cleared ([c356a33](https://github.com/radio-garden/react-native-audio-browser/commit/c356a332ad42b8a726474869b8f0c7fd931c8192))
* **ios:** fetch now-playing artwork again once the connection is back ([557d4a6](https://github.com/radio-garden/react-native-audio-browser/commit/557d4a6add1fcc63b4c60fb4faa4b2dae4214ab1))
* **ios:** keep an ended or superseded CarPlay run from acting ([d39e5a3](https://github.com/radio-garden/react-native-audio-browser/commit/d39e5a38980c2b83ca03542e25e672dc300ea6cf))
* **ios:** keep CarPlay on the live player and its own loads ([53aa0dd](https://github.com/radio-garden/react-native-audio-browser/commit/53aa0dd8bd6dd80c6743f49f71f048a82380686d))
* **ios:** keep queryTabs and reload behaviour through the browser split ([20f73fd](https://github.com/radio-garden/react-native-audio-browser/commit/20f73fde91680fabe5d838f2c7d94bd5b07dd8ca))
* **ios:** keep the resume snapshot current and JS's callback order ([554e780](https://github.com/radio-garden/react-native-audio-browser/commit/554e780e486d4404bf34447e50d40d5e1859c951))
* **ios:** leave the audio session alone until setupPlayer configures it ([4510731](https://github.com/radio-garden/react-native-audio-browser/commit/4510731373f60ca67f93488c0314a3ee614c9956))
* **ios:** leave the shared command center to the host app ([fac5c97](https://github.com/radio-garden/react-native-audio-browser/commit/fac5c97e0317c483c043b815aef02b1b751fed3d))
* **ios:** look the player up again after Siri playback awaits ([70cdeb8](https://github.com/radio-garden/react-native-audio-browser/commit/70cdeb8e7790905e62e21be54e7e43e10b16a604))
* **ios:** pause on unplug without a JS output subscriber ([1db7133](https://github.com/radio-garden/react-native-audio-browser/commit/1db71335dd6ba7447eb595eb91f1285fd42ad17a))
* **ios:** publish queue changes once the queue has settled ([62db1f0](https://github.com/radio-garden/react-native-audio-browser/commit/62db1f03e9bed4f0123b6047bc29770841fd8320))
* **ios:** refuse Siri playback once its bridge is replaced ([a1d5f43](https://github.com/radio-garden/react-native-audio-browser/commit/a1d5f433d826061441d894e8b71389e87dffb6fc))
* **ios:** report a failed Siri favorite as a failure ([3de8e61](https://github.com/radio-garden/react-native-audio-browser/commit/3de8e61a74374ea57aa84080dc489878a346083a))
* **ios:** report the wrapped cause a failure is classified by ([115c3ac](https://github.com/radio-garden/react-native-audio-browser/commit/115c3acd12981eabec1ebfb2d4fc1fa74390e291))
* **ios:** resolve a request's layers once ([c58f8d2](https://github.com/radio-garden/react-native-audio-browser/commit/c58f8d282ed83d508eee37e92ade5cc92169ed0e))
* **ios:** resolve the new config's layers on a retry ([d1536c1](https://github.com/radio-garden/react-native-audio-browser/commit/d1536c1682e51f17f284a962cae13e63f0722ff8))
* **ios:** resolve the request layers before using them ([390b19e](https://github.com/radio-garden/react-native-audio-browser/commit/390b19e58350ee89abc089a285866385e2a7d1c8))
* **ios:** restore now-playing when a CarPlay tap is cut off ([10b9fbd](https://github.com/radio-garden/react-native-audio-browser/commit/10b9fbd23bdd2137d5807feae75016ad26460172))
* **ios:** resume a Load from its own position ([d309501](https://github.com/radio-garden/react-native-audio-browser/commit/d309501baef8b2a45b7bdbc3521e6b7816bf5891))
* **ios:** run the request and browse resolvers in sequence ([3c8fb9a](https://github.com/radio-garden/react-native-audio-browser/commit/3c8fb9a8801e19c80c87691da89c9f7c922717fa))
* **ios:** save a queue's start position with its track change ([3e5cdc5](https://github.com/radio-garden/react-native-audio-browser/commit/3e5cdc5cfb3697193788148648c512c3ecc04050))
* **ios:** save the end of a track and publish an error's clear with its state ([f58e471](https://github.com/radio-garden/react-native-audio-browser/commit/f58e4717128babe9dbb65866d81b3423835625c3))
* **ios:** send artworkSource headers with CarPlay's fallback fetch ([9ca543d](https://github.com/radio-garden/react-native-audio-browser/commit/9ca543d147a828502d791931aec0397dae388578))
* **ios:** skip the tabs event of the tabs CarPlay was built from ([a345d7a](https://github.com/radio-garden/react-native-audio-browser/commit/a345d7ac5a51de5d9de134399d10d5fa450da0b5))
* **ios:** stop showing in-app navigation errors on the car screen ([c352ccd](https://github.com/radio-garden/react-native-audio-browser/commit/c352ccd8cc8e4a68ddf020c3446d1771cd1f3beb))
* **ios:** wait for connectivity on a monitor that reports the current path ([27b8174](https://github.com/radio-garden/react-native-audio-browser/commit/27b81741a1c915a1a69e3adc800ba8edff6c4eac))

### Performance Improvements

* **ios:** resolve a page's artwork concurrently ([e8ec57c](https://github.com/radio-garden/react-native-audio-browser/commit/e8ec57c4f1361b66f19645b4c13849660ad70ae1))

### Code Refactors

* **ios:** build the player complete before publishing it ([7d783de](https://github.com/radio-garden/react-native-audio-browser/commit/7d783debddea6cfc60b3894055e48cda50a19b83))
* **ios:** compose request layers in one tested place ([120673d](https://github.com/radio-garden/react-native-audio-browser/commit/120673d4ce305464533d5232c4fef4affa0ed125))
* **ios:** decide CarPlay artwork from the Browser layer's result ([3545453](https://github.com/radio-garden/react-native-audio-browser/commit/35454532c08b653012e1613f7ba6b60c6d6caa2e))
* **ios:** dispatch remote commands through one helper ([b1aa907](https://github.com/radio-garden/react-native-audio-browser/commit/b1aa90757890ddf575b96806231581e54dcf6bbd))
* **ios:** drop the single-implementer protocols and route every failure one way ([d989ccd](https://github.com/radio-garden/react-native-audio-browser/commit/d989ccd0673ff6397aa50bb3bce7d0ceed2c65e3))
* **ios:** expose BrowserManager's events as emitters ([fc6e72a](https://github.com/radio-garden/react-native-audio-browser/commit/fc6e72a1beb633b9b9543205bac99b08a8e40e29))
* **ios:** give playback persistence one owner ([fe91fdf](https://github.com/radio-garden/react-native-audio-browser/commit/fe91fdf5bbb3f3740e883a1a62105dc73b3033ce))
* **ios:** give the Browse Gate its own type ([a46e598](https://github.com/radio-garden/react-native-audio-browser/commit/a46e598604d17a231afeb692b2e420f54c5d37c3))
* **ios:** give the Load a type and one place to begin ([09f57f9](https://github.com/radio-garden/react-native-audio-browser/commit/09f57f9dcae342a468586c05a142c878c82ad2c5))
* **ios:** hold the deferred seek as pure state ([39cde22](https://github.com/radio-garden/react-native-audio-browser/commit/39cde22c81c085890c93087b13274ceef0d0418e))
* **ios:** hold the player's error as one ErrorStatus ([fbddccf](https://github.com/radio-garden/react-native-audio-browser/commit/fbddccf01c81b552df7c642bb42070a723845042))
* **ios:** invert the player layer: a Player over a PlayerEngine ([f1bb977](https://github.com/radio-garden/react-native-audio-browser/commit/f1bb9775c3c2587f7d53c7d16ae6d1762f09eb5a))
* **ios:** keep navigation errors in one state that a newer report wins ([67973f2](https://github.com/radio-garden/react-native-audio-browser/commit/67973f2be371bd1c10b872717c21ad000ead99ea))
* **ios:** keep the now-playing state in NowPlayingUpdater ([ef5a775](https://github.com/radio-garden/react-native-audio-browser/commit/ef5a775ae926967a6a1fe428d9fac55dd05a779c))
* **ios:** make HttpClient throw, and give its errors readable messages ([dbab0d9](https://github.com/radio-garden/react-native-audio-browser/commit/dbab0d94aa50d1ae891e3fb2ab0cf96918fd0a9f))
* **ios:** merge the retry policy and its error handling into one RetryLoop ([4076c32](https://github.com/radio-garden/react-native-audio-browser/commit/4076c32ff92742035d55f312ebddfa4dffa1363c))
* **ios:** move MediaIntentCriteria to CarPlay/ ([120fef7](https://github.com/radio-garden/react-native-audio-browser/commit/120fef7992738f2151a3e094f8de2e4990abc9b2))
* **ios:** move SectionPresentation to CarPlay ([0e6b09a](https://github.com/radio-garden/react-native-audio-browser/commit/0e6b09a471837701c3727695235121e97508cf26))
* **ios:** move Siri playback out of the bridge ([f5009f2](https://github.com/radio-garden/react-native-audio-browser/commit/f5009f2928c5dbf2f4c81ff9bab7ecaf6d03810c))
* **ios:** move the audio session into AudioSessionController ([56f6ddd](https://github.com/radio-garden/react-native-audio-browser/commit/56f6ddd5bb731c1168e19726e25a3416b569e885))
* **ios:** observe each AVPlayer and AVPlayerItem with one observer ([12f2e4f](https://github.com/radio-garden/react-native-audio-browser/commit/12f2e4f65d4f79b8bc36acb78f30160bc3b26f4c))
* **ios:** publish the coordinator's state from one diff ([f069e85](https://github.com/radio-garden/react-native-audio-browser/commit/f069e850fdd4ad2f14f8773af1d53eed2bb1ca2f))
* **ios:** put the active-track favorite swap on TrackPlayer ([a21c540](https://github.com/radio-garden/react-native-audio-browser/commit/a21c54047f7904d5d7cdfea165513db764171cba))
* **ios:** remove dead code ([9680289](https://github.com/radio-garden/react-native-audio-browser/commit/9680289f3842b79c5125e4dda0f5830e696acb3c))
* **ios:** remove the unused duration callback ([6332145](https://github.com/radio-garden/react-native-audio-browser/commit/6332145a18cfcbb9322645c850dc01736cd1fa86))
* **ios:** render SF Symbols in one place ([d05073a](https://github.com/radio-garden/react-native-audio-browser/commit/d05073ac86f3dbd87b0ffdde903c1a33bc3ced1d))
* **ios:** replace OnceValue with a main-actor ReadyValue ([4713f5d](https://github.com/radio-garden/react-native-audio-browser/commit/4713f5d0f2799838afd09dfb7b4836d2dcbf6bb9))
* **ios:** route remote commands through one handler ([cefdc05](https://github.com/radio-garden/react-native-audio-browser/commit/cefdc05ce68d22349e5e68aa2a51be5e96b6bed9))
* **ios:** run CarPlay as a session created once the player is ready ([3c3883e](https://github.com/radio-garden/react-native-audio-browser/commit/3c3883ea093a7e0e561a00ab655134e6fef353c7))
* **ios:** set now-playing fields by key ([cfd18c7](https://github.com/radio-garden/react-native-audio-browser/commit/cfd18c7aeb5727461fcad9a640c0f1da4da908f0))
* **ios:** shrink BrowserConfig and call handleTrackLoad on the main actor ([03a5db8](https://github.com/radio-garden/react-native-audio-browser/commit/03a5db8c32e703732a1b4f43057ae5e5671a07d8))
* **ios:** shrink LRUCache to an ordered array ([0ef1dc0](https://github.com/radio-garden/react-native-audio-browser/commit/0ef1dc04efa899544a67bfb7c3ba3ccc142a0c8b))
* **ios:** split BrowserManager into a page resolver and a request pipeline ([6c1b166](https://github.com/radio-garden/react-native-audio-browser/commit/6c1b166086e54487779f7e60b0f735bd12bb4659))
* **ios:** split the bridge into files by spec area ([ebbc687](https://github.com/radio-garden/react-native-audio-browser/commit/ebbc687e07c1dd954d9c5be5f7970cf7c9d7166b))
* **ios:** stop writing the now-playing playbackState ([55b4a7b](https://github.com/radio-garden/react-native-audio-browser/commit/55b4a7b929bf049bd29a59b4453413beeeffe9ca))
* **ios:** switch command centers directly and read skip state from the queue ([d95b0cf](https://github.com/radio-garden/react-native-audio-browser/commit/d95b0cff366055dabcc1b94966b71208761be9cc))
* **ios:** use Subscription in CarPlay and refresh the phase 3 docs ([fd28657](https://github.com/radio-garden/react-native-audio-browser/commit/fd2865721edf2d2d1cdc4804f7a3188af1dc646e))

### Documentation

* **ios:** describe QueueChange and drop the removed files ([a99c411](https://github.com/radio-garden/react-native-audio-browser/commit/a99c4112511e821a3411bd4a6582dd4af9d9a8d0))
* **ios:** describe the bridge split and the types phase 3 added ([70db29a](https://github.com/radio-garden/react-native-audio-browser/commit/70db29aa988ad523fa01bcf09c7d4ea8c4dbb144))
* **ios:** drop dead engine settings and stale names ([029912b](https://github.com/radio-garden/react-native-audio-browser/commit/029912b81c8f0a8889628c32d94b9dd08e71cece))

## [0.2.0-next.28](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.27...v0.2.0-next.28) (2026-10-20)

### Bug Fixes

* **android:** reject setupPlayer when the service bind failed ([bf3d211](https://github.com/radio-garden/react-native-audio-browser/commit/bf3d211f803fc42b124259dbe68a0fa7d516e63c)), closes [#157](https://github.com/radio-garden/react-native-audio-browser/issues/157)

## [0.2.0-next.27](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.26...v0.2.0-next.27) (2026-10-20)

### Other changes

* regenerate specs with the new vendored nitrogen ([24124e1](https://github.com/radio-garden/react-native-audio-browser/commit/24124e17bf2617a74939b8598f9850984f0c893c))
* vendor nitrogen 0.37.1 with only the Swift traversal fix (margelo/nitro[#1387](https://github.com/radio-garden/react-native-audio-browser/issues/1387)) ([8b76540](https://github.com/radio-garden/react-native-audio-browser/commit/8b76540543557cfeb4982222b383b9a1966785b5)), closes [margelo/nitro#1232](https://github.com/margelo/nitro/issues/1232) [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232) [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232)

## [0.2.0-next.26](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.25...v0.2.0-next.26) (2026-10-20)

### Other changes

* **example:** move the native example to react-native 0.88 ([a7d0059](https://github.com/radio-garden/react-native-audio-browser/commit/a7d0059400b7b962f16dde8152daa8f9858144f7))
* upgrade to react-native 0.88 and nitro 0.37, regenerate specs ([b11069b](https://github.com/radio-garden/react-native-audio-browser/commit/b11069bd5182c7d86624df4b50cf05b35994fdc4)), closes [mrousavy/nitro#1232](https://github.com/mrousavy/nitro/issues/1232)

## [0.2.0-next.25](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.24...v0.2.0-next.25) (2026-10-20)

### Bug Fixes

* **android:** answer without a player instead of throwing, as iOS does ([f975163](https://github.com/radio-garden/react-native-audio-browser/commit/f975163eb715de553c13922195e074fe23f5ba5e))

## [0.2.0-next.24](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.23...v0.2.0-next.24) (2026-10-19)

### Features

* pass the request kind to formatNavigationError ([765dc5c](https://github.com/radio-garden/react-native-audio-browser/commit/765dc5cffd460cd76a5bd65e80d70fbca485c25e))

## [0.2.0-next.23](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.22...v0.2.0-next.23) (2026-10-01)

### Bug Fixes

* **ios:** replace the top CarPlay page when a push would exceed the depth limit ([1701606](https://github.com/radio-garden/react-native-audio-browser/commit/1701606ee6d35df5e76faec501ad30b6c9008899)), closes [#90](https://github.com/radio-garden/react-native-audio-browser/issues/90)

## [0.2.0-next.22](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.21...v0.2.0-next.22) (2026-10-01)

### Features

* add gridTile 'image', the ImageGridElement family ([9d1eb70](https://github.com/radio-garden/react-native-audio-browser/commit/9d1eb7089fafbda6983e8c89772c7ae4a7617ed5)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* **example:** add the style lab ([43be533](https://github.com/radio-garden/react-native-audio-browser/commit/43be5336260be6760683c2741af04cc77322a382)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* **ios:** render a plain wrapping grid as row elements ([38cb435](https://github.com/radio-garden/react-native-audio-browser/commit/38cb43508574580cf088187c9f6d4514f6ebd8a9)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)

### Bug Fixes

* **ios:** title a path-less tile shelf in the section header ([20f7b9d](https://github.com/radio-garden/react-native-audio-browser/commit/20f7b9d6eb4dce51f671ee1837ce3d111c837b00)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)

### Documentation

* record the style lab verdicts in the SDK audit ([4846dae](https://github.com/radio-garden/react-native-audio-browser/commit/4846dae01c06f97b1c2f9b1461df58083c11b87b)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)
* state which tile families take a shape and an accessory ([d105061](https://github.com/radio-garden/react-native-audio-browser/commit/d1050615b68b912e466031965d65974d73d3cf0c)), closes [#153](https://github.com/radio-garden/react-native-audio-browser/issues/153)

### Other changes

* **example:** raise pod deployment targets to the app's ([c6551fb](https://github.com/radio-garden/react-native-audio-browser/commit/c6551fb8cf7bd0e351ac885a2a2f148512e4c94d))

## [0.2.0-next.21](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.20...v0.2.0-next.21) (2026-09-30)

### Other changes

* **apps:** add attribution and update metadata for sample HLS stream ([ee5cea0](https://github.com/radio-garden/react-native-audio-browser/commit/ee5cea04e4049631d866fb4997a306b7bbd8abbe))

## [0.2.0-next.20](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.19...v0.2.0-next.20) (2026-09-30)

### Bug Fixes

* **web:** forget the resume position on a fresh load ([53da820](https://github.com/radio-garden/react-native-audio-browser/commit/53da820fdc562141924c91d5ba489dfcf24bce4d))
* **web:** keep the play intent when play() is refused mid-load ([31cf9e1](https://github.com/radio-garden/react-native-audio-browser/commit/31cf9e1fadad77d86863d9eaee680bfe8aa28caa))
* **web:** resolve search-result artwork with the resolved request layer ([f51073c](https://github.com/radio-garden/react-native-audio-browser/commit/f51073cc918b9ef94b6700d0cb0d521bd4746950))

## [0.2.0-next.19](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.18...v0.2.0-next.19) (2026-09-30)

### Bug Fixes

* **android:** drop every caller header on a cross-origin redirect ([33f568e](https://github.com/radio-garden/react-native-audio-browser/commit/33f568eda7436cbf997b2737b6a1481e062b800f))
* **android:** stop re-sending media headers across a redirect ([3318f0f](https://github.com/radio-garden/react-native-audio-browser/commit/3318f0feaf3b4074c67d59673ebb924480ddd221))
* **web:** apply a media config's headers to media requests ([5aef269](https://github.com/radio-garden/react-native-audio-browser/commit/5aef2699fc53bf360efd381d2fa652c34e205523))
* **web:** resolve artworkSource without an artwork config, as Android does ([af365b8](https://github.com/radio-garden/react-native-audio-browser/commit/af365b8afe6bc1b32cb0dd5e2f6b97eec4517334))
* **web:** resolve media requests and report playback like native ([28bb18b](https://github.com/radio-garden/react-native-audio-browser/commit/28bb18b9034bb7f0120a55b63f1d2d69e615c525))

### Other changes

* **apps:** add authenticated-stream examples and a redirect probe ([117b35f](https://github.com/radio-garden/react-native-audio-browser/commit/117b35fb73d3296effc625cefc7d99c035dcfa12))
* **example-nextjs:** match the native example's browse rendering ([1e201b8](https://github.com/radio-garden/react-native-audio-browser/commit/1e201b82cf8c46f706adce01192460693502d2ac))
* **example-nextjs:** replace dead demo tracks with real sources ([71fb546](https://github.com/radio-garden/react-native-audio-browser/commit/71fb54669f7dbbcaf21cbfedf4a37799e2dc298d))

## [0.2.0-next.18](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.17...v0.2.0-next.18) (2026-09-22)

### Features

* **android:** serve an empty browse level or search as an empty-content tile ([a58c2a7](https://github.com/radio-garden/react-native-audio-browser/commit/a58c2a7200f988ea95f64bfd14acfe25edf43716))

### Bug Fixes

* a failed search rejects instead of resolving empty ([729afdf](https://github.com/radio-garden/react-native-audio-browser/commit/729afdf77508a349d3a7dd93f85016e9886ad2e0))
* **android:** bound the formatNavigationError hop ([00cecb1](https://github.com/radio-garden/react-native-audio-browser/commit/00cecb1b07ab738956beffdd21fe75fc01631e0b))
* **android:** guard search against offline and re-run it when connectivity returns ([6e185d8](https://github.com/radio-garden/react-native-audio-browser/commit/6e185d83540e11234c9588fb7e01b83ed7b01a8e))
* **android:** word every Android Auto tile through formatNavigationError ([eaf209e](https://github.com/radio-garden/react-native-audio-browser/commit/eaf209e273c78351db71ed0e73ece45c47b72dbf))

### Code Refactors

* **android:** map a browser exception to its NavigationError in one place ([84b6f4f](https://github.com/radio-garden/react-native-audio-browser/commit/84b6f4f876529915b64f3e8c96bf671b58d948f1))

## [0.2.0-next.17](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.16...v0.2.0-next.17) (2026-09-21)

### Bug Fixes

* **android:** make connectedService @Volatile ([6730f39](https://github.com/radio-garden/react-native-audio-browser/commit/6730f390e6f70e1bf4722bc2769b1a9c44e7601c)), closes [#138](https://github.com/radio-garden/react-native-audio-browser/issues/138)
* **build:** declare the emitted declarations CommonJS ([2307144](https://github.com/radio-garden/react-native-audio-browser/commit/230714404944a52dee36722750bda127408f01f1))

### Documentation

* **android:** rework the MediaSessionCallback comments ([d2c28df](https://github.com/radio-garden/react-native-audio-browser/commit/d2c28df71b8d1c0e647329d24d7ec61d4d34559a))

## [0.2.0-next.16](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.15...v0.2.0-next.16) (2026-09-21)

### Features

* **track:** add icyCharset for legacy-encoded ICY StreamTitle ([c0c342a](https://github.com/radio-garden/react-native-audio-browser/commit/c0c342a347da48e4bd6f0b99aff1899daabdef72)), closes [#145](https://github.com/radio-garden/react-native-audio-browser/issues/145)

### Bug Fixes

* **android:** re-decode ICY titles by their Latin-1 shape, not raw bytes ([ac960c8](https://github.com/radio-garden/react-native-audio-browser/commit/ac960c8c2c6679b18575647f29ee18f0fe630527))

## [0.2.0-next.15](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.14...v0.2.0-next.15) (2026-08-19)

### Bug Fixes

* **android, ios:** fix runtime and build failures with iOS and Android on modern versions of RN ([c78ab51](https://github.com/radio-garden/react-native-audio-browser/commit/c78ab513f3721f35a71fc76d16eed80e3ef4129d))
* **apps:** drop the track title from browse row keys ([6d906a9](https://github.com/radio-garden/react-native-audio-browser/commit/6d906a9998f1aabc4f866baa05328d3076dab96e))

### Code Refactors

* **android:** capture the service across the updateOptions hop ([32791a2](https://github.com/radio-garden/react-native-audio-browser/commit/32791a26671be898dd835d01626b287a09cdd5c8))
* **example-nextjs:** drop the unreachable children fallback ([9e7233f](https://github.com/radio-garden/react-native-audio-browser/commit/9e7233fae427c53681ac2b1caf1a0164cf54a64d))

### Documentation

* **ios:** cut comment blocks the compiler already enforces ([546c6dd](https://github.com/radio-garden/react-native-audio-browser/commit/546c6ddd97a80e483fc01fb4d5dd8a828b707c8c)), closes [#SendableClosureCaptures](https://github.com/radio-garden/react-native-audio-browser/issues/SendableClosureCaptures)

### Other changes

* **apps:** update example-nextjs to modern RN and lib API ([04d3e78](https://github.com/radio-garden/react-native-audio-browser/commit/04d3e783f46c7c90ce13c928b7e501f0ee7d3c7c))
* **apps:** upgrade example apps to react-native 0.86.2 ([5835c42](https://github.com/radio-garden/react-native-audio-browser/commit/5835c42d3980c73530ad88c684f381b93ba75219))
* **example-native:** remove the unused jest harness ([7f351eb](https://github.com/radio-garden/react-native-audio-browser/commit/7f351ebb64348255b342f9f53c6b9898391a7cf4))
* **ios:** pin SwiftFormat in mise.toml and enforce it through a wrapper ([221051f](https://github.com/radio-garden/react-native-audio-browser/commit/221051f02a48f98df2f6eeaaba9f1f94492e0719))

## [0.2.0-next.14](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.13...v0.2.0-next.14) (2026-08-19)

### ⚠ BREAKING CHANGES

* `Section.subtitle` is removed. A section's view-all row
is titled by the `viewMoreTitle` browser option instead, and a section
with a `path` now gets that row at every `display`, not only grids.

### Features

* replace Section.subtitle with a global viewMoreTitle option ([b7bbdea](https://github.com/radio-garden/react-native-audio-browser/commit/b7bbdea50ceb0970aed0e0b501afacf0992b3ccf))

## [0.2.0-next.13](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.12...v0.2.0-next.13) (2026-08-17)

### Features

* gridTile card and condensed — the tile-family style vocabulary ([77cd1c1](https://github.com/radio-garden/react-native-audio-browser/commit/77cd1c107c9f1d6b2f08750411323a646d920816))
* imageShape and accessorySymbol — inherited style item properties ([b39cd7a](https://github.com/radio-garden/react-native-audio-browser/commit/b39cd7ad42007a205d26fe926403c2b544dee64c))
* **ios:** navigating to a tab's path selects that tab ([f7e91a5](https://github.com/radio-garden/react-native-audio-browser/commit/f7e91a523c69da1c11ce4a3a38e9f7928c25de70))
* the inert-declaration diagnostic — warn on style that can never render ([9f50e45](https://github.com/radio-garden/react-native-audio-browser/commit/9f50e4542e0e1bf71169be49f43e1c7f01f87428)), closes [#if](https://github.com/radio-garden/react-native-audio-browser/issues/if)

### Bug Fixes

* **android,web:** four defects the iOS audit surfaced on the other platforms ([b5b2006](https://github.com/radio-garden/react-native-audio-browser/commit/b5b2006adfa239aefef710d919dd4b70f82fda95))
* **ios:** CarPlay list-item factory compile errors ([f1df5cf](https://github.com/radio-garden/react-native-audio-browser/commit/f1df5cf978a200cc14d136f9e3240ee9619ae5dd))
* **ios:** five verified player and browser defects ([e8e2716](https://github.com/radio-garden/react-native-audio-browser/commit/e8e2716c6a70b00db0b995007e3daec90e8bf057))
* **ios:** nine verified player, browser and CarPlay defects ([c0e08d7](https://github.com/radio-garden/react-native-audio-browser/commit/c0e08d73a881bd7f1f88cfebfa941494d5b55fac))
* **ios:** six verified player, browser and CarPlay defects ([c0b173f](https://github.com/radio-garden/react-native-audio-browser/commit/c0b173f899165d67b5a6011c706404ff3f210d55))
* **ios:** the remaining audit findings ([468d7d9](https://github.com/radio-garden/react-native-audio-browser/commit/468d7d997355610f5f7f1dbac8e9c653a2e80d50))

### Code Refactors

* **ios:** dedupe and simplify the audit fixes ([627dcdb](https://github.com/radio-garden/react-native-audio-browser/commit/627dcdbca4ee42db1184d2373faef0eb7ef426dc))

### Documentation

* add a hero button that copies agent instructions ([bdc2da0](https://github.com/radio-garden/react-native-audio-browser/commit/bdc2da0e678ab0a883d80f4f8453d7513b74534d))
* cut the page banner down to one line ([4f2c810](https://github.com/radio-garden/react-native-audio-browser/commit/4f2c8109f0ba7f0abb3c36e4791bece11fc0af08))
* drop bookmark from the capability-defaults comment ([0e62894](https://github.com/radio-garden/react-native-audio-browser/commit/0e62894498a3bad3d8b636af2767dab5f3907aa0))
* move the index pointer into the frontmatter ([082639a](https://github.com/radio-garden/react-native-audio-browser/commit/082639ae612714dd8a4e4263b0c4bca774dedcb9))
* name the destination on the agent-instructions button ([fdfbb8a](https://github.com/radio-garden/react-native-audio-browser/commit/fdfbb8aae3f9252c080005781cad18bc6f285870))
* place the index key next to url ([874f98b](https://github.com/radio-garden/react-native-audio-browser/commit/874f98b17eea931fcf8ce8f04a114b22450a0349))
* point every Markdown page at the docs index ([9df0ab4](https://github.com/radio-garden/react-native-audio-browser/commit/9df0ab4589135fde138041102f540f4b5e251e79))
* rewrite internal links in the Markdown pages to their .md twins ([98ea057](https://github.com/radio-garden/react-native-audio-browser/commit/98ea057970d34ac23fb07949f1d73d9de72292e1)), closes [api/features/queue/#setqueue](https://github.com/radio-garden/api/features/queue//issues/setqueue)
* serve the docs as Markdown for coding agents ([e51cdc9](https://github.com/radio-garden/react-native-audio-browser/commit/e51cdc9e16270427d78b96bea42229d1af88ebc9))
* the section-header lab session — findings and the reconciliation ([f9f3159](https://github.com/radio-garden/react-native-audio-browser/commit/f9f31595007cacece441cd8129701cc3b735b9b6))

### Other changes

* scripts for the Kotlin and Swift verification commands ([70a06cc](https://github.com/radio-garden/react-native-audio-browser/commit/70a06cc7c0e8a93439085a863cef2447ae82f4b5))

## [0.2.0-next.12](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.11...v0.2.0-next.12) (2026-08-15)

### ⚠ BREAKING CHANGES

* Section.style and Track.style are declaration blocks
(objects), not strings — 'rail' is now display: 'grid' with
gridWrap: false, and there is no string shorthand. Track.childrenStyle
is replaced by style.display on the browsable track.
Track.artworkCarPlayTinted is replaced by
style.artworkRendering: 'stencil'.
* `groupTitle` and `imageRow`/`ImageRowItem` are removed
from the Track model. Group tracks with `sections` on a resolved page
(`Section { title?, subtitle?, style?: 'list' | 'grid' | 'grid-row',
path?, children }`); a flat `children` list is still accepted as sugar
for one untitled section. Pages that used `imageRow` become sections
with `style: 'grid-row'`.
* onPlaybackActiveTrackChanged and onPlaybackQueueChanged
no longer fire when a track's favorited state changes in place. Consumers
reacting to favorite toggles must subscribe to onFavoriteChanged (or use
the useActiveTrack/useQueue hooks, which handle both).
* `FavoritesMatchMode` and `FavoriteConfig` are
removed — the `favorite` capability is `boolean` and `setFavorites`
ids are matched exactly against a track's identity (`id` when set,
falling back to `src`). Store favorites as the value you put in
`Track.id`. Set ids consistently across surfaces: a row carrying an
`id` no longer src-matches a track without one.
* the Track/ResolvedTrack/ImageRowItem field `url` is
now `path`, and `albumUrl`/`resolveAlbumUrl` are
`albumPath`/`resolveAlbumPath` — in both the TS API and the browse
JSON wire format. Update your types and rename the keys your browse
endpoints emit.

### Features

* **android:** flatten sections at the Media3 boundary ([ddd3e77](https://github.com/radio-garden/react-native-audio-browser/commit/ddd3e77616bd0bdbfaec73e6c496a1831c5655a4)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **carplay:** configurable list playing-indicator location ([8efd51c](https://github.com/radio-garden/react-native-audio-browser/commit/8efd51c084082e6c93e6573776ae26c35738d08c)), closes [#92](https://github.com/radio-garden/react-native-audio-browser/issues/92)
* export getTrackIdentity ([407533e](https://github.com/radio-garden/react-native-audio-browser/commit/407533e15a903704c58c6c790e668f30a28c8680))
* **ios:** render and scope pages from first-class sections ([15e116b](https://github.com/radio-garden/react-native-audio-browser/commit/15e116b32fa38c5d286764c63af9fddc332eeb2a)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* onPlaybackActiveTrackChanged fires on transitions only ([a5e5c7d](https://github.com/radio-garden/react-native-audio-browser/commit/a5e5c7d02a2d293add63d35755d10ae2814912b2)), closes [#38](https://github.com/radio-garden/react-native-audio-browser/issues/38) [#42](https://github.com/radio-garden/react-native-audio-browser/issues/42) [#43](https://github.com/radio-garden/react-native-audio-browser/issues/43) [#44](https://github.com/radio-garden/react-native-audio-browser/issues/44)
* rename the grid-row section style to rail ([17b688f](https://github.com/radio-garden/react-native-audio-browser/commit/17b688f40b7a3dc672378907ff83344c14f74bc7))
* rename Track.url to Track.path, albumUrl to albumPath ([5b7bbf3](https://github.com/radio-garden/react-native-audio-browser/commit/5b7bbf3dbe00e2f01e4dbe3aa0575244cec44a51))
* Section replaces groupTitle adjacency and imageRow in the spec ([c73f91f](https://github.com/radio-garden/react-native-audio-browser/commit/c73f91fbb103d2cb0b46b8dc2bdc96e8e0d8bd73)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* style is a declaration block (TrackStyle / SectionStyle) ([ac9480c](https://github.com/radio-garden/react-native-audio-browser/commit/ac9480c89dc702d11e81677bb6f66115645d0f84)), closes [#132](https://github.com/radio-garden/react-native-audio-browser/issues/132)
* track identity is id, falling back to src ([4889ca6](https://github.com/radio-garden/react-native-audio-browser/commit/4889ca60bbcd77aacbed9b09829eeb945d62ad43)), closes [#42](https://github.com/radio-garden/react-native-audio-browser/issues/42)
* **web:** resolve pages to sections and scope the queue to the tapped section ([192950f](https://github.com/radio-garden/react-native-audio-browser/commit/192950fad0776c0796705376602d00847fc6ee97))

### Bug Fixes

* **android:** expand image rows in search results ([b856d78](https://github.com/radio-garden/react-native-audio-browser/commit/b856d78ab81b7e23e51975536dc9402332149eca))
* **android:** report INVALID_STATE when a heart tap applies to nothing ([7d7af6e](https://github.com/radio-garden/react-native-audio-browser/commit/7d7af6ec9cb5088ba8305e1bf6244a52414c5b55))
* **android:** run the artwork transform on image-row items ([2d0f464](https://github.com/radio-garden/react-native-audio-browser/commit/2d0f4648a7affbccd7a988de3a3c6728a2ee227e))
* **carplay:** downsample list artwork to the car display scale ([855ee9d](https://github.com/radio-garden/react-native-audio-browser/commit/855ee9d653598855cd6cddadabec7e94169b0883)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** render placeholders and the favorite glyph at car sizes ([f970ebd](https://github.com/radio-garden/react-native-audio-browser/commit/f970ebd18e20a9c38a911296492ac9754de6ebf2)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** show the empty-content page when tabs empty out at runtime ([a029336](https://github.com/radio-garden/react-native-audio-browser/commit/a029336dc8f08fee25077ae522df5f61ec766426)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* drop stale JS callbacks when the runtime reloads ([d841d55](https://github.com/radio-garden/react-native-audio-browser/commit/d841d558d02b8f96a01d3e9fc505515668f9b06e)), closes [mrousavy/nitro#1481](https://github.com/mrousavy/nitro/issues/1481)
* **ios:** escape query delimiters when building contextual URLs ([70b35f6](https://github.com/radio-garden/react-native-audio-browser/commit/70b35f626383c55fa437a494586f36578ac14ac2))
* **ios:** store the toggled favorited on the queued track ([c63f34d](https://github.com/radio-garden/react-native-audio-browser/commit/c63f34d60a8451cb988f38698c6d48d6b7c62924))
* nowPlayingArtwork runs for id-less tracks — unfilled {id} left literal ([0e202c4](https://github.com/radio-garden/react-native-audio-browser/commit/0e202c4534e451896cd519a88ef7ab6762c22aa0))
* pin queue expansion to the tapped copy of a duplicate identity ([8afeb79](https://github.com/radio-garden/react-native-audio-browser/commit/8afeb79379c67a97856fdd32c1992b48056643f0)), closes [#94](https://github.com/radio-garden/react-native-audio-browser/issues/94)

### Code Refactors

* **carplay:** a code-only NavigationError gets a shorthand ([ceff50f](https://github.com/radio-garden/react-native-audio-browser/commit/ceff50fd7deb78bed6da014df37ef2dcaede8751))

### Documentation

* a Track carrying both path and src is treated as playable ([f170b65](https://github.com/radio-garden/react-native-audio-browser/commit/f170b657f9cf884e9283f99a016cad84bf9c9b4a))
* ADR 0007 — the browse-address field is named path ([1a18907](https://github.com/radio-garden/react-native-audio-browser/commit/1a189073ec615e479963fd83e7345505f99d0742))
* ADR 0010 — sections are first-class (proposed) ([1d4f7e8](https://github.com/radio-garden/react-native-audio-browser/commit/1d4f7e89db27a06b46c9cbda8cce920b4d4e67de)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93) [#122](https://github.com/radio-garden/react-native-audio-browser/issues/122)
* CarPlay SDK capability audit + runnable feature lab ([2a79dac](https://github.com/radio-garden/react-native-audio-browser/commit/2a79dac1e34386ee15d556da79d71a38eaab8398))
* cover in-app search — search(), hasSearch(), navigate-on-tap ([57e65e2](https://github.com/radio-garden/react-native-audio-browser/commit/57e65e2b8c93eb1254ce48e66d2f6c4071605a66))
* define Artwork vs image in the glossary ([411d4fb](https://github.com/radio-garden/react-native-audio-browser/commit/411d4fb7e127a234ec1c215b4d3faf5f6865f0ad))
* fix five guide contradictions found in a fresh-reader review ([3745f85](https://github.com/radio-garden/react-native-audio-browser/commit/3745f85a9e52828f0408ff055e26e4d0265e7781))
* live streams guide — formats, dropouts, fresh URLs, live edge ([98b7365](https://github.com/radio-garden/react-native-audio-browser/commit/98b7365bc244eaa14d4f7cd01bb115765cc12c79)), closes [#133](https://github.com/radio-garden/react-native-audio-browser/issues/133)
* make the API reference navigable — types in the sidebar, real titles ([ed74511](https://github.com/radio-garden/react-native-audio-browser/commit/ed74511e9640ff889a2e729376d495f779b76ad6))
* plainer style vocabulary — roles, advertised layout, parent item ([7b0d553](https://github.com/radio-garden/react-native-audio-browser/commit/7b0d553f9d9b8b55bbb6edaf08f9ac66d343bfd6))
* section styling design — style as a declaration block (ADR 0011) ([15baab4](https://github.com/radio-garden/react-native-audio-browser/commit/15baab43b93b48df3f7e4087857ee56d670bc98b))
* sections vocabulary, guides, examples; ADR 0010 accepted ([7eb74c3](https://github.com/radio-garden/react-native-audio-browser/commit/7eb74c3575412a60db694a2f6f2920d5636e3a48))
* style mechanics named — inherited properties, scope override ([71aea0c](https://github.com/radio-garden/react-native-audio-browser/commit/71aea0c2c3ebb1511c912354118edbb7d0491e55))

### Other changes

* drop spent superpowers plans and review reports ([90d2cc2](https://github.com/radio-garden/react-native-audio-browser/commit/90d2cc2a7d37ebfc9e1cc5bb101dd3e706cd8f23))

## [0.2.0-next.11](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.10...v0.2.0-next.11) (2026-08-12)

### Bug Fixes

* **android:** bound the chase itself, not just each fetch ([6aa429e](https://github.com/radio-garden/react-native-audio-browser/commit/6aa429e5dc20e501a07b5083da15e3200ecfd3a8))
* **android:** chase AIA only when the chain is actually missing something ([d9d7d6d](https://github.com/radio-garden/react-native-audio-browser/commit/d9d7d6d15ecae8df7d8903efbd560c20142a2fc6))
* **android:** put the whole AIA fetch inside one budget ([d138342](https://github.com/radio-garden/react-native-audio-browser/commit/d13834204abe63744df242a882e3fe4a190a7624))
* **android:** thread the chase deadline through every fetch ([8ca7e48](https://github.com/radio-garden/react-native-audio-browser/commit/8ca7e48328934f89f90c604ab86c8f82dc39ca0f))

### Documentation

* **android:** state what installing AIA chasing opts you into ([0ec97b4](https://github.com/radio-garden/react-native-audio-browser/commit/0ec97b47e6a1078410429e3651a8678e180189a9))

## [0.2.0-next.10](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.9...v0.2.0-next.10) (2026-08-12)

### Bug Fixes

* **android:** actually run the teardown, and finish it ([d6299a5](https://github.com/radio-garden/react-native-audio-browser/commit/d6299a51a34c42eea8bc791a25d06a81e9012bd5))
* **android:** cap the AIA certificate fetch at 1 MiB ([fd770a7](https://github.com/radio-garden/react-native-audio-browser/commit/fd770a7280c2847159e99490eae7352d5a52fb71)), closes [PKCS#7](https://github.com/radio-garden/PKCS/issues/7)
* **android:** harden the AIA fetch against the server that supplied the URL ([d411c63](https://github.com/radio-garden/react-native-audio-browser/commit/d411c63bca29cdad7d1b00fca7ef3a24ada37c29))
* **android:** keep the platform's hostname-aware trust path ([9c2f6fe](https://github.com/radio-garden/react-native-audio-browser/commit/9c2f6fe685f5cf6ca3a5c698ba073e78be4beab9))
* **android:** stop a crafted AIA extension from hanging the handshake ([cba13ea](https://github.com/radio-garden/react-native-audio-browser/commit/cba13eac0a6c06b5d746a80df638a1aa8a4f6f39))
* **android:** stop logging request and response bodies in release ([a70f611](https://github.com/radio-garden/react-native-audio-browser/commit/a70f611691ad73bd191cdbb6b7580ecae39a25ae))
* **android:** stop sleeping 300ms on the JS thread in reset() ([c326970](https://github.com/radio-garden/react-native-audio-browser/commit/c3269707c2bcee805be4b95a09528b6cf7f2e19a)), closes [#96](https://github.com/radio-garden/react-native-audio-browser/issues/96)
* **ios:** break the LRU cache's node cycle ([25dc942](https://github.com/radio-garden/react-native-audio-browser/commit/25dc942cf06c10d7fb3d6b2f38dcb4cf51980359))
* **ios:** retry the failures Android retries ([880037f](https://github.com/radio-garden/react-native-audio-browser/commit/880037fcb4e582cb1ec6abfc800f06310fcb5230)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **ios:** start shuffled playback from the track being played ([8d0c5aa](https://github.com/radio-garden/react-native-audio-browser/commit/8d0c5aa422e7a311b371920d6549fa72123a8660))
* **ios:** unregister the player's observers on destroy ([db70992](https://github.com/radio-garden/react-native-audio-browser/commit/db709927c28b4db9c70116ebd7d885ba6d770001))
* **ts:** re-sync the sleep timer hooks before subscribing ([e9b5604](https://github.com/radio-garden/react-native-audio-browser/commit/e9b56047b1de478165baf861067df7fe226a9ece))

### Code Refactors

* **ios:** drop the write-only track cache ([2c277ad](https://github.com/radio-garden/react-native-audio-browser/commit/2c277ad1d72b1a8d8ae1f92b138bc74ab0235bb4))
* **spec:** rename onSearch to search ([5277418](https://github.com/radio-garden/react-native-audio-browser/commit/5277418e298e5fe237857227166f611088792a4e)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)

### Documentation

* **android:** record why the play-from-search filter is exported ([94a3997](https://github.com/radio-garden/react-native-audio-browser/commit/94a3997355d49288582386b87e3641277a8dba87)), closes [#96](https://github.com/radio-garden/react-native-audio-browser/issues/96)
* **gate:** state that the gate is iOS and Android only ([918c423](https://github.com/radio-garden/react-native-audio-browser/commit/918c4239178f26e506d627e9ecde65ba0ed03753)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **metadata:** mark the three metadata events as native-only ([fcb72f0](https://github.com/radio-garden/react-native-audio-browser/commit/fcb72f05c1a6b48737ded3875b8c1c1285505051)), closes [#118](https://github.com/radio-garden/react-native-audio-browser/issues/118) [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **src:** state the export rules once, in a CLAUDE.md ([3b237bd](https://github.com/radio-garden/react-native-audio-browser/commit/3b237bd4a7c9716121027998f5dfa73156061cac))

### Other changes

* **ios:** delete the unused MediaURL ([fa5595b](https://github.com/radio-garden/react-native-audio-browser/commit/fa5595b6be3f2695d77f6c2002553e22e4bea73a))

## [0.2.0-next.9](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.8...v0.2.0-next.9) (2026-08-12)

### Bug Fixes

* **android:** release everything dispose() registered ([40a07bb](https://github.com/radio-garden/react-native-audio-browser/commit/40a07bbb73416ee0d0486baaab83e63b229c691d))
* **ci:** make the SwiftFormat version pin actually take effect ([577f138](https://github.com/radio-garden/react-native-audio-browser/commit/577f138958aad36afd74c5ea248e01c424ea6b95))
* **ios:** isolate HybridAudioBrowser's shared state to the main actor ([aff8fe1](https://github.com/radio-garden/react-native-audio-browser/commit/aff8fe1677c8843cc56d53a674f881798ef9aec1))
* **ios:** isolate the last two racing fields on HybridAudioBrowser ([7955832](https://github.com/radio-garden/react-native-audio-browser/commit/79558323d06e6bfc45e8e561c263627a842c1949))

## [0.2.0-next.8](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.7...v0.2.0-next.8) (2026-08-12)

### Bug Fixes

* **ios:** keep remote commands enabled when their options change ([d749f7f](https://github.com/radio-garden/react-native-audio-browser/commit/d749f7fda718d4efe7d2b48619a3fd1cc5f7ab2b))

### Code Refactors

* **events:** one emitter shape for every on* export ([a8ff8dc](https://github.com/radio-garden/react-native-audio-browser/commit/a8ff8dc417c06713b689cbcf14cadb479b5d85d0)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)
* **surface:** keep internals out of the runtime export barrel ([1496452](https://github.com/radio-garden/react-native-audio-browser/commit/1496452667ebffd18bd9c9a97b75f35091748459)), closes [radio-garden/react-native-audio-browser#97](https://github.com/radio-garden/react-native-audio-browser/issues/97)

## [0.2.0-next.7](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.6...v0.2.0-next.7) (2026-08-11)

### Documentation

* declare a canonical URL ([eaea018](https://github.com/radio-garden/react-native-audio-browser/commit/eaea01841371ddb406e4286cbee0d27135ffd83e))

## [0.2.0-next.6](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.5...v0.2.0-next.6) (2026-08-11)

### Documentation

* follow the remote button layout rename ([e083d26](https://github.com/radio-garden/react-native-audio-browser/commit/e083d26a7959a20712cf26f0577f20ebf48a7f9c))

## [0.2.0-next.5](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.4...v0.2.0-next.5) (2026-08-11)

### ⚠ BREAKING CHANGES

* **android:** `android.notificationButtons` is now
`android.remoteButtonLayout`, and its `backSecondary` / `forwardSecondary`
fields are gone — no Android surface ever rendered them. The type
`NotificationButtonLayout` is now `RemoteButtonLayout` and
`NotificationButton` is now `RemoteButton`; nothing in this path is
notification-specific, which is what disguised the bug. Buttons that
previously named a secondary slot should move to `overflow`.

All three fields of the layout are now required, so a layout always describes the whole arrangement — use
`undefined` for an empty position and `[]` for no overflow. Omit
`remoteButtonLayout` (or set it to `null`) to derive one from
capabilities.

### Bug Fixes

* **android:** publish one button layout to every surface ([3463e27](https://github.com/radio-garden/react-native-audio-browser/commit/3463e2734484075e53cad156486f486c080a10aa)), closes [#107](https://github.com/radio-garden/react-native-audio-browser/issues/107)

## [0.2.0-next.4](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.3...v0.2.0-next.4) (2026-08-11)

### Documentation

* emit clean URLs without the .html suffix ([10b6f1b](https://github.com/radio-garden/react-native-audio-browser/commit/10b6f1b0fcd226aaa9c4b0cc04890ceb068585b5))

## [0.2.0-next.3](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.2...v0.2.0-next.3) (2026-08-11)

### Features

* **docs:** add DOCS_NOINDEX to keep non-canonical builds out of search ([4ec28f2](https://github.com/radio-garden/react-native-audio-browser/commit/4ec28f21cc3239bde4bd2a17ba755981a34a3498))

### Bug Fixes

* **docs:** escape generics in prose copied into api/_media ([66b1320](https://github.com/radio-garden/react-native-audio-browser/commit/66b132094030d777874712eb98615dece9332c6e))

### Code Refactors

* **docs:** rename the docs workspace to website ([5428667](https://github.com/radio-garden/react-native-audio-browser/commit/542866761b6e930b4e7c8e0e5d1e88b1fccf10b4))

## [0.2.0-next.2](https://github.com/radio-garden/react-native-audio-browser/compare/v0.2.0-next.1...v0.2.0-next.2) (2026-08-11)

### Bug Fixes

* **android:** strip ICY metadata on radio livestreams to fix audio chirping ([a6e5360](https://github.com/radio-garden/react-native-audio-browser/commit/a6e5360171fae9cdd180928f77e15942a6d4c8c0))
* **ios:** do not automaticaly play completed content ([9c18944](https://github.com/radio-garden/react-native-audio-browser/commit/9c189449bd2f6ef4e856cb77552a16ed302a03ce))

### Other changes

* **release:** 0.1.1 [skip ci] ([80c2037](https://github.com/radio-garden/react-native-audio-browser/commit/80c20373d70bb3db7d4f34f4c3ab7385c7702fc6))

## [0.2.0-next.1](https://github.com/radio-garden/react-native-audio-browser/compare/v0.1.0...v0.2.0-next.1) (2026-08-11)

### ⚠ BREAKING CHANGES

* `Track.artwork` is `string | ArtworkVariants` rather than
`string`. Setting a URL is unchanged; reading the field now needs narrowing.
`artworkSource` is unaffected and stays a single resolved `ImageSource`.
* **errors:** `PlaybackError` gains a required `kind`, so code that
constructs one (fixtures, mocks) must be updated — it is output-only in the
public API, so reading it is unaffected. iOS `code` values change: two new
values, and failures that reported `failed-to-load`/`playback-failed` may now
report something narrower. `not-connected-to-internet` is preserved. Android
and web `code` values are unchanged.
* **queue:** setQueue(tracks, startIndex, startPositionMs) is now
setQueue(tracks, startIndex, startPosition) with the position in
seconds. Callers passing milliseconds must divide by 1000.
* **setup:** - autoUpdateNowPlaying setup option renamed to nowPlaying.
- keepSessionAliveOnError now defaults to true (Android matches iOS out of the
  box; pass false to opt back into session teardown on terminal errors).
- Wire types renamed: PartialSetupPlayerOptions → NativeSetupPlayerOptions,
  Partial{Android,IOS}SetupPlayerOptions → Native{Android,IOS}SetupOptions.
- In setup, ios.playbackRates replaces the flat iosPlaybackRates field.
- shuffle removed from AndroidUpdateOptions/AndroidOptions — it is player
  state, owned by setShuffleEnabled().
- Options (getOptions / onOptionsChanged) no longer carries repeatMode (use
  getRepeatMode()); android.ratingType is now optional; iosPlaybackRates added.
- RetryConfig.maxRetries is now optional — omit it to retry without an attempt
  cap, bounded only by maxRetryDurationMs.
- Removed: deprecated no-op autoUpdateMetadata, dead exports
  AndroidSetupPlayerOptions / IOSSetupPlayerOptions / PlayerOptions /
  FeedbackOptions, and the stale likeOptions doc examples.

Verified: vitest 64/64, tsc/oxlint clean, Android JVM suite 153/153, swift
test 391/391, example iOS app builds.
* **android:** display-time artwork is Track-first via a resolution registry
* **ios:** minimum iOS deployment target is now 16.0 (was 15.1).
* the browse-list detail line no longer falls back to `artist` when `subtitle` is empty — it shows `subtitle` only, and `artist` is reserved for the now-playing secondary line. Consumers that relied on `artist` appearing in browse rows should set `subtitle` instead.
* the `favorite` capability now defaults to `false` (was
`true`). Apps that relied on the default now-playing heart must opt in with
`updateOptions({ capabilities: { favorite: true } })`.

### Features

* add a `timeout` NavigationError code; route the browse watchdog through it ([5d89039](https://github.com/radio-garden/react-native-audio-browser/commit/5d890390890e6a864a51c0a491f7e2c1d2937ef3))
* add ArtworkRequestConfig.nowPlayingUrlTemplate (now-playing-only) ([c2831c6](https://github.com/radio-garden/react-native-audio-browser/commit/c2831c66205c653d9f930c3069c9cfeb0f9a020c))
* add carPlayLoadingTitle for CarPlay loading screens ([fdce2f3](https://github.com/radio-garden/react-native-audio-browser/commit/fdce2f3610677820e3cc2d9a95991fd60c155e80))
* add getBrowserConfiguration() to read back the public-shape config ([a0d6ff5](https://github.com/radio-garden/react-native-audio-browser/commit/a0d6ff5bc48f2175d5a88c165256459eaa67a46e))
* add invalidateAllContent and run request.transform for browse ([4f265b1](https://github.com/radio-garden/react-native-audio-browser/commit/4f265b14ca92c699a4912ec08c97a61d09d7e5ad))
* add seekToLiveEdge() playback primitive ([b380fd2](https://github.com/radio-garden/react-native-audio-browser/commit/b380fd26648ef21e6fc09f52028481cb1b931241))
* add Track.request per-track request override (type + codegen) ([6f33e44](https://github.com/radio-garden/react-native-audio-browser/commit/6f33e4434e42402866cef065528d23009739b64f))
* album joins the now-playing render pipeline (NowPlayingUpdate.album) ([f010ac0](https://github.com/radio-garden/react-native-audio-browser/commit/f010ac0d77262b43c4a580eefa1e85bbc39334d6))
* allow artwork to differ between light and dark appearances ([db05df3](https://github.com/radio-garden/react-native-audio-browser/commit/db05df311fcc4d5451021fc55a78c17646e30273))
* allow browser config callbacks to return sync or async ([9b0f045](https://github.com/radio-garden/react-native-audio-browser/commit/9b0f0455d47dc2e22b14a6185d8371d80e92754d))
* allow media.resolve to return sync or async (RequestConfig | Promise<RequestConfig>) ([89ec484](https://github.com/radio-garden/react-native-audio-browser/commit/89ec4846dd57df708142ec2160d9264d6ec22f4b))
* **android:** add RatingFavorites helper mapping heart rating to favorite intent ([88cafaf](https://github.com/radio-garden/react-native-audio-browser/commit/88cafaf7c89bb2f15045412d6513f1ff48fb0c79))
* **android:** add StuckRecoveryPolicy recovery cap for stuck-player recovery ([8c77bdc](https://github.com/radio-garden/react-native-audio-browser/commit/8c77bdcf767d880cef43e4039b42e2da9ded5716))
* **android:** ArtworkUris token-based content URI build/parse ([6877f43](https://github.com/radio-garden/react-native-audio-browser/commit/6877f43430c99b787e2fb47f48cfa8f2bc2cfacb))
* **android:** BrowseArtworkRegistry (plain-data token store for the artwork provider) ([bbd1c1d](https://github.com/radio-garden/react-native-audio-browser/commit/bbd1c1d26a64174c5b56760f31ef3b5f1c95f70a))
* **android:** chase missing intermediate certs via AIA ([421faaf](https://github.com/radio-garden/react-native-audio-browser/commit/421faafde7ec260e651643d857214eee77aef8cb))
* **android:** CoilArtworkLoaderHolder (process-wide provider deps, identity-guarded clear) ([9f690a0](https://github.com/radio-garden/react-native-audio-browser/commit/9f690a09860f603af6eb6f29b14b1c5336016971))
* **android:** exported token-gated ArtworkContentProvider with bounded streaming + LRU ([a0d70d7](https://github.com/radio-garden/react-native-audio-browser/commit/a0d70d710449738ed32bc65d69955c107b7bb32b))
* **android:** playback interval tick manager + wiring ([3d43784](https://github.com/radio-garden/react-native-audio-browser/commit/3d43784e9c9f192fd44d5153f5f1053e478f6de4))
* **android:** re-resolve media URL on retry to refresh expired tokens ([d26f972](https://github.com/radio-garden/react-native-audio-browser/commit/d26f9729d40703efa3216172fba9abe20ce06fcc))
* **android:** real car-connection signal; unify API as isCarConnected ([4dbd5f8](https://github.com/radio-garden/react-native-audio-browser/commit/4dbd5f8608be3095b4d6a356894ea7c99918440d))
* **android:** recover from StuckPlayerException with proof-of-life budget refill ([f186ea0](https://github.com/radio-garden/react-native-audio-browser/commit/f186ea0dfeb15eb36e80341d81434935802e7576))
* **android:** render the Browse Gate on Android Auto as a message tile ([3879e0e](https://github.com/radio-garden/react-native-audio-browser/commit/3879e0e08d3e1793ae28a39f0c21572e634f4dcc)), closes [androidx/media#2901](https://github.com/androidx/media/issues/2901)
* **android:** resolve now-playing artwork from nowPlayingArtwork ({id} token) ([51228dd](https://github.com/radio-garden/react-native-audio-browser/commit/51228dd3db2ba0acb2826d16057e49c02ddc530c))
* **android:** route Assistant heart rating to favorites via RatingFavorites ([d7ec342](https://github.com/radio-garden/react-native-audio-browser/commit/d7ec342d3dcfe1cf92a5652d208f12e62dfce6d6))
* **android:** route browse-delivery (children/item/search) artwork through the content provider ([f3a9d63](https://github.com/radio-garden/react-native-audio-browser/commit/f3a9d63564fac5189bff845ae7b29d02e6892b3f))
* **android:** surface browse errors in Android Auto ([4560e5a](https://github.com/radio-garden/react-native-audio-browser/commit/4560e5a1107b724606431ef52c41cd8e3a1deda3))
* **android:** TrackFactory.toBrowseMediaItem (content:// for http(s), passthrough otherwise) ([78e5af2](https://github.com/radio-garden/react-native-audio-browser/commit/78e5af27f3528ad3196e9950ec77d82f4bea5fca))
* **android:** trim mode to verticals + always-unknown reference; serialize reference=my (all platforms) ([9560353](https://github.com/radio-garden/react-native-audio-browser/commit/9560353c8bc62784966e1c2b46c39fd261b1e44a))
* **android:** wire artwork provider holder/registry/scope lifecycle in Service ([9d35895](https://github.com/radio-garden/react-native-audio-browser/commit/9d35895c9af07c41fab73bf26264e68270b187b2))
* Browse Gate (full-page external-surface gate) + CarPlay connection state ([5e684aa](https://github.com/radio-garden/react-native-audio-browser/commit/5e684aa5b3e1c701e4e13d6df99bd2a00bcf094a))
* **browse:** image rows expand to a grid group on Android Auto; url-less rows are pure previews ([1a421ec](https://github.com/radio-garden/react-native-audio-browser/commit/1a421ec8e633bd192c639d272edfd49ec28b5adc))
* **browse:** playable image-row thumbnails via ImageRowItem.src ([53f29b5](https://github.com/radio-garden/react-native-audio-browser/commit/53f29b5b091830b984538b0a17541da7e639a648))
* **browser/android:** carry request/browse resolvers in BrowserConfig ([e81801e](https://github.com/radio-garden/react-native-audio-browser/commit/e81801e12c3fe75c54bf68ac6b18ec3ff8f1e9b1))
* **browser/android:** resolve request/browse thunks once per generation, cached ([21cb0dd](https://github.com/radio-garden/react-native-audio-browser/commit/21cb0ddba1733e47f621b61365d33f01efe69886))
* **browser/ios:** carry request/browse resolvers in BrowserConfig ([80e3469](https://github.com/radio-garden/react-native-audio-browser/commit/80e346936fd55e00672907899cf3e358ddf1b6f6))
* **browser/ios:** resolve request/browse thunks once per generation, cached ([7bad573](https://github.com/radio-garden/react-native-audio-browser/commit/7bad5733306cf7c8c26ec1a08a30715793fd7100))
* **browser/web:** resolve request/browse thunks once per generation, cached ([269d75f](https://github.com/radio-garden/react-native-audio-browser/commit/269d75fb8a1016861965aa49ab1815061553f935))
* **browser:** add RequestConfigResolver and widen request/browse layers ([9eca4f7](https://github.com/radio-garden/react-native-audio-browser/commit/9eca4f714b4d2ae39631758d28d4f3b2ccee9743))
* **browser:** lower request/browse resolver union into native sibling fields ([84f030d](https://github.com/radio-garden/react-native-audio-browser/commit/84f030dc22b073dd8006fd7cd20555dbf8c667a4))
* **browse:** scope queue expansion to the tapped section ([d624fe1](https://github.com/radio-garden/react-native-audio-browser/commit/d624fe1a918d21cc6e1b4d20a4044aa24e26c9fe)), closes [#93](https://github.com/radio-garden/react-native-audio-browser/issues/93)
* **car:** match the now-playing row indicator by stable track id ([e13cf57](https://github.com/radio-garden/react-native-audio-browser/commit/e13cf5738b2df47c9afbd872e5389bc3c6b1efdc))
* **carplay:** gate page as centered empty-view text + nav-bar button ([196135a](https://github.com/radio-garden/react-native-audio-browser/commit/196135a3f68da0a83511cb4a65f14bbb1595e548))
* **carplay:** gate page as row-less enhanced header with titled CPButton ([b4fd6c9](https://github.com/radio-garden/react-native-audio-browser/commit/b4fd6c9f02e705a5fe445fbc286cbbe97f9718f8))
* classify now-playing stalls as buffering vs offline + reconnect on restore ([bf7f3f1](https://github.com/radio-garden/react-native-audio-browser/commit/bf7f3f1b91d145648cb542357eca6fd45850f35a))
* configurable favorites match mode, favorite as the single switch ([a3203a3](https://github.com/radio-garden/react-native-audio-browser/commit/a3203a3ea8f59dc37be6408433bfb4c6597e5ed9))
* dev-mode validation warnings for browser configuration ([c0998d1](https://github.com/radio-garden/react-native-audio-browser/commit/c0998d15331505ff6cfeaa8a8280d4c260b3658e))
* **errors:** classify playback failures into a cross-platform kind ([caaf655](https://github.com/radio-garden/react-native-audio-browser/commit/caaf6556e182beb428dfbb5867dec5a46901db78))
* **errors:** surface classified playback failures while retrying ([7be7c90](https://github.com/radio-garden/react-native-audio-browser/commit/7be7c90e9b6080b7c1754708d8b08c68679aa63d))
* fade out the sleep timer before pausing ([afa5dc4](https://github.com/radio-garden/react-native-audio-browser/commit/afa5dc4f203f26c23268afb0909e2ae9a8e287b6))
* **gate:** nitro spec + gate.ts (overloads, resolver mapping, onGate, built-in fallback) ([6c8e81c](https://github.com/radio-garden/react-native-audio-browser/commit/6c8e81cd8f9d645d863bc181501efae708cc3d57))
* **ios:** add playback-stalled to cross-platform error vocabulary ([293a23f](https://github.com/radio-garden/react-native-audio-browser/commit/293a23f4a835ef33e13e5682871a75276ce97441))
* **ios:** apply nowPlayingUrlTemplate on the now-playing artwork path ([88f64dc](https://github.com/radio-garden/react-native-audio-browser/commit/88f64dc18309e7839c1970c96e3a3ced2e20316c))
* **ios:** consolidate iOS player-UI options under ios update bag (TS) ([29c8dfb](https://github.com/radio-garden/react-native-audio-browser/commit/29c8dfb4c687a94c1e1d9da1e8909b5876e658e8))
* **ios:** grey out next/previous when the queue has nowhere to skip ([7947f7f](https://github.com/radio-garden/react-native-audio-browser/commit/7947f7f3944164838704387c5ddc719f1ed81387))
* **ios:** implement the now-playing formatter ([b4dc460](https://github.com/radio-garden/react-native-audio-browser/commit/b4dc460ab0c89f4abb8c15b8e6e503af17e84eae))
* **ios:** map reference + mediaType verticals into SearchParams (+ wire serialization) ([a315ea8](https://github.com/radio-garden/react-native-audio-browser/commit/a315ea84c400f6803bb7bd0451fef43e11c63ce4))
* **ios:** media-services-reset recovery + AirPlay stall watchdog ([8e15525](https://github.com/radio-garden/react-native-audio-browser/commit/8e15525f909150d0567624915d27330279f936ba))
* **ios:** MediaIntentCriteria reference enum + mode-from-mediaType only ([a3e8458](https://github.com/radio-garden/react-native-audio-browser/commit/a3e84584d799e0952a63fb80feeec22a021aa1e9))
* **ios:** playback interval tick manager + wiring ([76d5c67](https://github.com/radio-garden/react-native-audio-browser/commit/76d5c67ac45413b2966f0784ed6068c98f060e62))
* **ios:** playback reliability — stall recovery, spurious-EOF guard, interruption filter ([1689087](https://github.com/radio-garden/react-native-audio-browser/commit/168908737b2a95addadfcaff2e9ce8433e356f38))
* **ios:** read CarPlay options + playbackRates from PlayerUpdateOptions ([ce7b075](https://github.com/radio-garden/react-native-audio-browser/commit/ce7b075af7231f90eefcc8d9bca22efe88d0264c))
* **ios:** refresh CarPlay now-playing buttons on updateOptions ([4e839ac](https://github.com/radio-garden/react-native-audio-browser/commit/4e839ac8eae63729098cf153cf170857a35c9546))
* **ios:** release the audio session on stop so other apps resume ([#60](https://github.com/radio-garden/react-native-audio-browser/issues/60)) ([7dbcc7f](https://github.com/radio-garden/react-native-audio-browser/commit/7dbcc7fdcc56173769114ae07d450fa2ea80775f))
* **ios:** resolve now-playing artwork from config.nowPlayingArtwork ({id} token) ([309fe2a](https://github.com/radio-garden/react-native-audio-browser/commit/309fe2a2f0ba84fe8b9b9cbf943d54c63b5dcf01))
* **ios:** show CarPlay Now Playing instantly with metadata on track tap ([39e0184](https://github.com/radio-garden/react-native-audio-browser/commit/39e01845c9a1e97ae15084d50e33f6cb6f3b3b22))
* make FormattedNavigationError.message optional; drop hardcoded "Loading…" ([cee6532](https://github.com/radio-garden/react-native-audio-browser/commit/cee65328fe9710d688ba0b3ea4b6999ba176c1e9))
* model an empty browse result as a navigation error ([5a67a47](https://github.com/radio-garden/react-native-audio-browser/commit/5a67a47095d0909e97e697a831ebea3702b107e0))
* native flashNowPlaying/clearNowPlayingFlash (transient now-playing line) ([0e7d1a0](https://github.com/radio-garden/react-native-audio-browser/commit/0e7d1a0ff8c2bc29f217980daebcf5aee0ded1b0))
* now-playing formatter (autoUpdateNowPlaying) + keepSessionAliveOnError ([edc9530](https://github.com/radio-garden/react-native-audio-browser/commit/edc953042dfbd0c6e52b0a4b23eb45e8e4a2c2c6))
* **output:** cross-platform audio output API + Android implementation ([51b66a6](https://github.com/radio-garden/react-native-audio-browser/commit/51b66a61c7b1cacf5ddf755b8d072a9a8db774ce))
* **player:** split the retry budget on whether the load ever played ([c39f0d8](https://github.com/radio-garden/react-native-audio-browser/commit/c39f0d89e7c7cf6d645cffdcb952239a88b5368b))
* **queue:** setQueue start position is now seconds ([e5309f9](https://github.com/radio-garden/react-native-audio-browser/commit/e5309f97cad24a6c094440b2964ab575bd8f0b15)), closes [#74](https://github.com/radio-garden/react-native-audio-browser/issues/74)
* **queue:** thread startIndex/startPositionMs through setQueue and start playback ([9df3143](https://github.com/radio-garden/react-native-audio-browser/commit/9df31436ce6670d9e81d763ef986dca4e614ecc4))
* render now-playing from `artist`, browse-list line from `subtitle` ([7f8c427](https://github.com/radio-garden/react-native-audio-browser/commit/7f8c42713ae09ed95f116a44f211f69826fc7b68))
* resolve every request kind through a layered request → kind → route chain ([601691d](https://github.com/radio-garden/react-native-audio-browser/commit/601691d68a6fe05652da0576e227883a893bc7ff))
* round-trip an opaque Track.id ([#47](https://github.com/radio-garden/react-native-audio-browser/issues/47)) ([cec53e0](https://github.com/radio-garden/react-native-audio-browser/commit/cec53e002402a0332ad943983610d04658eb4cf1))
* **search:** reshape SearchMode to container verticals + add reference axis (TS + codegen) ([05590f7](https://github.com/radio-garden/react-native-audio-browser/commit/05590f727fa0ee10313fdf073e6b693585ef74e2))
* **setup:** atomic single-call setupPlayer — the full launch description on the wire ([80f24c0](https://github.com/radio-garden/react-native-audio-browser/commit/80f24c06bf4d383e70943a145019a37a974a7a38))
* **spec:** add onPlaybackInterval tick + setPlaybackIntervalEnabled ([b43bf30](https://github.com/radio-garden/react-native-audio-browser/commit/b43bf302c41a19a89cf4b70512a84cd7f37b2598))
* tappable album line on CarPlay Now Playing (albumUrl / resolveAlbumUrl) ([63721aa](https://github.com/radio-garden/react-native-audio-browser/commit/63721aa24cc61991572df98e4e4dd40580e51100)), closes [radio-garden/react-native-audio-browser#54](https://github.com/radio-garden/react-native-audio-browser/issues/54)
* **ts:** single-call setupPlayer — launch options (capabilities, playWhenReady, repeatMode) in setup ([7982fdc](https://github.com/radio-garden/react-native-audio-browser/commit/7982fdc1f86052cf0df8de5524938b376311810c))
* **web:** mirror now-playing to the browser Media Session API ([ecbbdea](https://github.com/radio-garden/react-native-audio-browser/commit/ecbbdea00538abca011fe1bb3f3d73131c85a684))
* **web:** playback interval tick in web stub ([84beda8](https://github.com/radio-garden/react-native-audio-browser/commit/84beda83675f105caef637d2673961cc907500b5))

### Bug Fixes

* **android:** announce the equalizer once an audio session exists ([fabca5c](https://github.com/radio-garden/react-native-audio-browser/commit/fabca5c5ae76ea3132c5315a3132df9cde64f62d))
* **android:** artwork resolution registry lifecycle + header fallback ([1879d76](https://github.com/radio-garden/react-native-audio-browser/commit/1879d76c9206950e9de6e6c6ff77954fa3b403ff))
* **android:** bound artwork disk cache + reject failed PNG encode + trim load timeout ([cf282dd](https://github.com/radio-garden/react-native-audio-browser/commit/cf282dd37933eee605d0af4790e7ea2e12b2c591))
* **android:** continuous retry refill, teardown save leak, buffer defaults, audioOffload crash, cache re-setup ([67b3191](https://github.com/radio-garden/react-native-audio-browser/commit/67b3191a4efe484fea2f412b3ff20c8ac76d295c)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** converge intent semantics and natural-end event order with native ([5bc6298](https://github.com/radio-garden/react-native-audio-browser/commit/5bc62989de7d9cbbc72b8f5f2d24a650eb9395ca))
* **android:** correct stale JNI descriptor for the AudioBrowser hybrid ([0d7513c](https://github.com/radio-garden/react-native-audio-browser/commit/0d7513c597e831c13c5c1839fc94d942ff725151))
* **android:** dedupe favorite events from MediaSession ([#38](https://github.com/radio-garden/react-native-audio-browser/issues/38)) ([c3c29dc](https://github.com/radio-garden/react-native-audio-browser/commit/c3c29dc17469a17ce2a2815895e68a815b83a754))
* **android:** don't clobber the queue-end position reset ([716a686](https://github.com/radio-garden/react-native-audio-browser/commit/716a6863a37675e7c301869a61db3dacb8ca68d3)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** drop play intent when playback ends naturally ([cf4b912](https://github.com/radio-garden/react-native-audio-browser/commit/cf4b912e16899f63c98b0aba088c972d82fa6a0d))
* **android:** emit stop() state change; exclude STOPPED from playing ([b8f28ac](https://github.com/radio-garden/react-native-audio-browser/commit/b8f28ac7a61c72f7cf6b000cd4ecc9576d30bea8))
* **android:** expose request layer for now-playing artwork when no artwork config set ([071e0e9](https://github.com/radio-garden/react-native-audio-browser/commit/071e0e92ce35345ff32aa32bb8c308d6f043a880))
* **android:** forward ICY response headers and harden stream recovery ([79dbbd1](https://github.com/radio-garden/react-native-audio-browser/commit/79dbbd17b9d2d7976dac16cebaab5d7a22560967))
* **android:** guard post-gate artwork re-check open against concurrent prune (no uncaught FileNotFoundException) ([1f9e684](https://github.com/radio-garden/react-native-audio-browser/commit/1f9e68491e95c51c6ecfec4d7d2c71b3d51033bf))
* **android:** harden Android Auto media session integration ([5c6959f](https://github.com/radio-garden/react-native-audio-browser/commit/5c6959f36b8a309490ada80e12cfd39d73e8a5bf))
* **android:** pass nowPlayingArtwork in default NativeBrowserConfiguration ([c124f52](https://github.com/radio-garden/react-native-audio-browser/commit/c124f522fe8005fc80d21498e8226c0707233f13))
* **android:** push commands to connected controllers, destroy sleep timer, intercept setPlayWhenReady ([1e9d43f](https://github.com/radio-garden/react-native-audio-browser/commit/1e9d43ffd2b9932bc0372f95495d076c3bce859f)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **android:** queue-ended event fires for shuffled queues ([d0af950](https://github.com/radio-garden/react-native-audio-browser/commit/d0af95036feb5f8199f99823a3022511c80c4848)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** re-setup caches, pause eager write, stale sleep timer, reset state ([2d823f6](https://github.com/radio-garden/react-native-audio-browser/commit/2d823f66d0c5033955c51537fda5ec2e3a6b43dc)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** refill the load-error retry window on healthy playback ([f726a7d](https://github.com/radio-garden/react-native-audio-browser/commit/f726a7ddb1c957f419cc2012d35cfdc5d0e51d66)), closes [#86](https://github.com/radio-garden/react-native-audio-browser/issues/86)
* **android:** repeat modes don't end the queue; resumption info query is side-effect free ([1b86bb8](https://github.com/radio-garden/react-native-audio-browser/commit/1b86bb89f5899af15a7020bf104df49e7f68fbcf)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **android:** Request-Config Layers carry the base path, matching iOS/web ([d439eb8](https://github.com/radio-garden/react-native-audio-browser/commit/d439eb88b39590b220f9fe6ea6cad7203d03566e))
* **android:** resolve configureBrowser JS-thread deadlock in default-path resolution ([5445e92](https://github.com/radio-garden/react-native-audio-browser/commit/5445e9283024451347c0727d36e541c4fb761d53))
* **android:** resolve init-order NPE in MediaSessionCommandManager ([7a0bbf3](https://github.com/radio-garden/react-native-audio-browser/commit/7a0bbf3213759c4a82b6cd1a3b204a96ece2a425))
* **android:** resolver-produced-nothing only clears artwork without an artwork URL ([4a41925](https://github.com/radio-garden/react-native-audio-browser/commit/4a419251cdd437f1f29f17cd1ef2ab5a29284542))
* **android:** send SessionError alongside Android Auto browse-error tiles ([d3656c3](https://github.com/radio-garden/react-native-audio-browser/commit/d3656c3315bff393d26f0bb98e3882492a7e2483)), closes [androidx/media#2901](https://github.com/androidx/media/issues/2901)
* **android:** serve browse artwork as seekable file FDs (fix pipe FD-leak, permit-wedge, re-encode; bound concurrency) ([1d94bcf](https://github.com/radio-garden/react-native-audio-browser/commit/1d94bcfc9337712655519324f6c935c6e649b761))
* **android:** stale formatter result no longer overwrites an active flash ([61e9aa7](https://github.com/radio-garden/react-native-audio-browser/commit/61e9aa7092fc8ba5e6a793ae1d5e67fd96497094))
* **android:** tear down artwork provider scope before player.destroy() on all paths ([dca7e42](https://github.com/radio-garden/react-native-audio-browser/commit/dca7e4233b8ebe1dfdec2c021eec3201c31a16cf))
* **android:** unregister the system volume receiver on dispose ([c8f88f5](https://github.com/radio-garden/react-native-audio-browser/commit/c8f88f5a857449cdcffdfe6fd22a7fd611742c1c))
* **android:** use onPlaybackResumption(isForPlayback) to avoid network at boot ([f1968e3](https://github.com/radio-garden/react-native-audio-browser/commit/f1968e3d97cfe0eff83d579e87c496ec1bc99cc0))
* **android:** use per-call unique temp file for artwork cache writes (close concurrent-producer race) ([f514e5a](https://github.com/radio-garden/react-native-audio-browser/commit/f514e5a7857c52a3f29d3d3bbe99cef519ee77fa))
* **api:** setQueue should not start playback ([328bb54](https://github.com/radio-garden/react-native-audio-browser/commit/328bb5470a9de5cb4881baec3b01c6430e7f72c4))
* **browse:** abort queue expansion when the tapped id is gone ([c91c2c6](https://github.com/radio-garden/react-native-audio-browser/commit/c91c2c641856f2470bdcdc20bbc9ab87e9f6f5e1))
* **browse:** exempt image-row tracks from the url/src child validation ([2b1515b](https://github.com/radio-garden/react-native-audio-browser/commit/2b1515ba09ce13394eebcc9651aac72e61dbb210))
* **browser/android:** apply resolved request layer to media, artwork, and search ([0896310](https://github.com/radio-garden/react-native-audio-browser/commit/08963103fb5702cdc1b701a296f10abef7a0d386))
* **browser/ios:** apply resolved request layer to media and artwork too ([0b05f8b](https://github.com/radio-garden/react-native-audio-browser/commit/0b05f8bd4448e1e3643d13fc81d75ecd097242b0))
* **browser/ios:** pass requestResolver/browseResolver to default config init ([7838dbd](https://github.com/radio-garden/react-native-audio-browser/commit/7838dbd8fed40b2abe93cef4d09fa7d1c0c9b3b2))
* **browser/web:** apply resolved request layer to artwork and tabs too ([2b19f04](https://github.com/radio-garden/react-native-audio-browser/commit/2b19f0497cadc4d597a029727dbdc208d7ee9306))
* **browser/web:** retry on resolver rejection; tidy docs and async test ([1aaef03](https://github.com/radio-garden/react-native-audio-browser/commit/1aaef032f51fab0baf3f9e365143ff8b252e6b18))
* **carplay:** clamp now-playing buttons to the template cap; guard empty image rows ([b1d3388](https://github.com/radio-garden/react-native-audio-browser/commit/b1d33889fe9899dc0670afcc60fb36520c0d56e2)), closes [#91](https://github.com/radio-garden/react-native-audio-browser/issues/91)
* **carplay:** exception-safe template-stack mutations; pop now-playing to front ([4012b61](https://github.com/radio-garden/react-native-audio-browser/commit/4012b6143126084c10ab0dec36605489a2fc00ca)), closes [radiogarden/mono#3306](https://github.com/radiogarden/mono/issues/3306)
* **carplay:** gate page renders message as enhanced section header above the button row ([f70b20f](https://github.com/radio-garden/react-native-audio-browser/commit/f70b20f8fb8c9297f6152b08a955c46823feb710))
* **carplay:** gate pages must be CPListTemplates, not CPInformationTemplates ([dfa5d4d](https://github.com/radio-garden/react-native-audio-browser/commit/dfa5d4d0e49e9592560859a98707dbcff5a8a954))
* **carplay:** guard the template-stack depth limit in safePush ([957b960](https://github.com/radio-garden/react-native-audio-browser/commit/957b96048f79f6afa632d045a8e4b996f1611222))
* **carplay:** remove default tab images ([5a5750d](https://github.com/radio-garden/react-native-audio-browser/commit/5a5750dd78337047420cae5fb4af46960565daa1))
* **carplay:** render sections in source order ([642048b](https://github.com/radio-garden/react-native-audio-browser/commit/642048bf088c3427c6a0dbba884f2e533a144941))
* **carplay:** render the loading hint at subtitle size ([436ad81](https://github.com/radio-garden/react-native-audio-browser/commit/436ad814db5eb596b62abf8c9736648167d71c5c))
* **carplay:** text-only gate header button via transparent placeholder image ([21cba7d](https://github.com/radio-garden/react-native-audio-browser/commit/21cba7d5d39069ce30113f3618b138429214201c))
* **ci:** fetch all branch refs in release workflow for semantic-release ([9e15592](https://github.com/radio-garden/react-native-audio-browser/commit/9e1559288da54537a866b388117af695ac4bcc9c))
* clarify children is optional in unclassifiable-route warning ([0e3247d](https://github.com/radio-garden/react-native-audio-browser/commit/0e3247d6c25f6043062653b514f0edf5edadfced))
* classify artwork-only RouteConfig and sparse request configs correctly ([270dc54](https://github.com/radio-garden/react-native-audio-browser/commit/270dc54838af8353c27909cefd4474028f686cde))
* complete regenerated bindings for setSleepTimer fadeDuration ([872c265](https://github.com/radio-garden/react-native-audio-browser/commit/872c2656342f692a6d7e2e25b52b3dd429437088))
* **example:** Android Studio builds find node via NODE_BINARY ([9a21cc9](https://github.com/radio-garden/react-native-audio-browser/commit/9a21cc9d82200f26cf4634a8cf3160237a0ac68c))
* **gate-android:** atomic gate-state snapshot, fail-closed on resolver error ([b0d59ad](https://github.com/radio-garden/react-native-audio-browser/commit/b0d59ada9b4bf5b197345cfeeb5a70520d30bbd1))
* **gate-android:** conform to button-less NativeGate spec ([223b095](https://github.com/radio-garden/react-native-audio-browser/commit/223b095b4cb974711d03c9a0bb43f281aeb0a4cc))
* **gate-ios:** fail-closed on resolver error, serialize tab-bar builds, doc fixes ([0a6ab0e](https://github.com/radio-garden/react-native-audio-browser/commit/0a6ab0eb3e8dfc46c606bea8a701e6ea430667f8))
* **gate-ios:** remove gate button, fail-closed init default, generation token covers clear ([26327f6](https://github.com/radio-garden/react-native-audio-browser/commit/26327f6687392eeb5a3cdbc18ceb22ccc485123c))
* **gate:** rip out gate button entirely; TS hardening; web fail-closed default + codegen ([447363e](https://github.com/radio-garden/react-native-audio-browser/commit/447363eadc8a35ddb20baae46527c61ef26f0e45))
* **ios:** activate the audio session on play, not at setup ([3d37cce](https://github.com/radio-garden/react-native-audio-browser/commit/3d37cce1698c90e5ec6597ab43bf8c4dc167c662))
* **ios:** align media/artwork resolution with the web stub and Android ([c31fbd1](https://github.com/radio-garden/react-native-audio-browser/commit/c31fbd1edb8d35bff0656223ebcf90494602d195))
* **ios:** Browse Gate no longer blocks playback resume ([70f210e](https://github.com/radio-garden/react-native-audio-browser/commit/70f210eca4894d6491cf78b88edbe4009137dac9))
* **ios:** claim the system now-playing surface when the first load fails ([7f653fa](https://github.com/radio-garden/react-native-audio-browser/commit/7f653fabc50d91d00d663edfafe37c43f56fae3a))
* **ios:** clear CarPlay navigation guard when pushTemplate fails ([6dee688](https://github.com/radio-garden/react-native-audio-browser/commit/6dee688ee2f67da377e4a96ab61ae0640a18af14))
* **ios:** clear pendingRetryTask when the retry completes ([3d9c3c4](https://github.com/radio-garden/react-native-audio-browser/commit/3d9c3c4d6ed077ca44f4d20b98bba4164763df88))
* **ios:** correct next/previous availability under shuffle ([8feec5d](https://github.com/radio-garden/react-native-audio-browser/commit/8feec5d9d7c0747a42015c7646c6a375524ac401))
* **ios:** do not automaticaly play completed content ([897d932](https://github.com/radio-garden/react-native-audio-browser/commit/897d932d3b03318e879e5b9eb69cb160a8c21b33))
* **ios:** don't stamp now-playing 'playing' from a terminal state ([45d04c5](https://github.com/radio-garden/react-native-audio-browser/commit/45d04c546310b85278b1200ea4eaaab0629bab63))
* **ios:** drop play intent when playback ends naturally ([119ee11](https://github.com/radio-garden/react-native-audio-browser/commit/119ee11c0c2c28dc364ff0c8900303523472f9da)), closes [#83](https://github.com/radio-garden/react-native-audio-browser/issues/83)
* **ios:** drop stale item deliveries; re-resolve on play-from-error and live reconnect ([d2a86b9](https://github.com/radio-garden/react-native-audio-browser/commit/d2a86b9a0fd67d33c812b49505ea2c03fc2aa297)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **ios:** drop the rating argument missed by the rating removal ([88ff232](https://github.com/radio-garden/react-native-audio-browser/commit/88ff2322f9c46545e52bd0fad01b54caa5b8cdb9))
* **ios:** exclude .stopped from PlayingStateManager's playing computation ([75267a7](https://github.com/radio-garden/react-native-audio-browser/commit/75267a76a209e58fd4ca4f7a838fc3cb3005ea59))
* **ios:** harden handlePlayMediaIntent for cold Siri launches ([514a00d](https://github.com/radio-garden/react-native-audio-browser/commit/514a00d9600a5315c5d58a159d064e3cb6e2cc0c))
* **ios:** honor ios.category/mode/options/policy at setup ([62ea149](https://github.com/radio-garden/react-native-audio-browser/commit/62ea149e2ca9c1041a27852a76ea88d17a8256a1))
* **ios:** keep CarPlay browsing stack and survive JS reloads ([36916ea](https://github.com/radio-garden/react-native-audio-browser/commit/36916ea084a861463cab9ce4e68c170d6a259ab0))
* **ios:** make CarPlay favorite toggle authoritative and sync the heart ([f34a7e4](https://github.com/radio-garden/react-native-audio-browser/commit/f34a7e4c84834e5d25796dad54c2c5262ff691d8))
* **ios:** make RemoteCommand internal to keep NSNumber out of the C++ header ([9d35415](https://github.com/radio-garden/react-native-audio-browser/commit/9d3541521d20c3d4825c8d38e1fee29d6a25e752))
* **ios:** pass Track.id at every ResolvedTrack construction site ([6f9a797](https://github.com/radio-garden/react-native-audio-browser/commit/6f9a797ae37c3830f5b52ad9bc3a37e707dd1f45)), closes [#47](https://github.com/radio-garden/react-native-audio-browser/issues/47)
* **ios:** pause playback when the output device disappears ([ce6384b](https://github.com/radio-garden/react-native-audio-browser/commit/ce6384b315e542ba0676c4ce0e5e21bd5e77d1b5))
* **ios:** re-resolve media URL on connectivity-restored reconnect (refresh expired token; align with error-retry path + Android) ([518b897](https://github.com/radio-garden/react-native-audio-browser/commit/518b8976a82930faa2e186d97e7f81f4b08d8f2e))
* **ios:** rebuild get-only RequestConfig via copying() instead of mutating ([0539f6e](https://github.com/radio-garden/react-native-audio-browser/commit/0539f6ee649a07a63978dac244cb90788c8f4b24))
* **ios:** refill the retry budget after sustained playback ([a9252a8](https://github.com/radio-garden/react-native-audio-browser/commit/a9252a8b93bfca60b9176cd3a78aea24fd066119))
* **ios:** reflect audio-session interruptions in playback state ([3831434](https://github.com/radio-garden/react-native-audio-browser/commit/38314342efbf800db218bcee037c8d0dd5a63bcc))
* **ios:** render CarPlay browse sections in source order ([fb6e9d5](https://github.com/radio-garden/react-native-audio-browser/commit/fb6e9d564cb5e660a7baac6f7cae545f5c83f54c))
* **ios:** restore the SPM test-stub build after the artwork variants change ([1d2edad](https://github.com/radio-garden/react-native-audio-browser/commit/1d2edaded7c1fd884eb7eed33e4443e0d284fcf5))
* **ios:** retry-refill kill switch, move()/addAt() pointer corruption, stuck reload, stop-vs-resume ([cbaa9b6](https://github.com/radio-garden/react-native-audio-browser/commit/cbaa9b6535ac3c37bbbf8a228712771ed20648e2))
* **ios:** retry, interruption, and sleep-timer edge cases ([d47ac92](https://github.com/radio-garden/react-native-audio-browser/commit/d47ac926d6e88b7fe938b9e8d9d78cc33d9f1482))
* **ios:** search seeds its config's static path like web and Android ([d52f815](https://github.com/radio-garden/react-native-audio-browser/commit/d52f8155bfadd934b81d997789f9d3d85f324140))
* **ios:** setQueue swaps the queue atomically and threads startPositionMs ([d879fc4](https://github.com/radio-garden/react-native-audio-browser/commit/d879fc48056645ffaa7f88e9f775af154eea419a))
* **ios:** show correct play/pause state on CarPlay/lock screen ([96d620c](https://github.com/radio-garden/react-native-audio-browser/commit/96d620c00de6eb3e7cdaf3aa204485556393f849))
* **ios:** shuffle-order maintenance, skip-availability freshness, unplug-vs-resume, ended persist, retry cancel window ([e7c86c2](https://github.com/radio-garden/react-native-audio-browser/commit/e7c86c2809047f86c7822aea0fa76c8ca7eeb0a9))
* **ios:** stale seek-completion generation guard; repeat modes don't end the queue ([51b28bf](https://github.com/radio-garden/react-native-audio-browser/commit/51b28bfafc26123f2df6576b5b874b5e0eeff1da)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **ios:** stop nitro promise callbacks inheriting MainActor isolation ([d791026](https://github.com/radio-garden/react-native-audio-browser/commit/d79102608b42f2456b2f323481144ca7638c33ba))
* **ios:** stop redundant now-playing updates that flash CarPlay buttons ([69357d2](https://github.com/radio-garden/react-native-audio-browser/commit/69357d28fd9b6ecfe9f39807437df484de64d119))
* **ios:** suppress avPlayerPaused from .ended ([59dde3b](https://github.com/radio-garden/react-native-audio-browser/commit/59dde3bee4498369807ddc48e285f0f16963832d))
* **ios:** suppress bufferingSufficient from .stopped and .error ([cbc58e3](https://github.com/radio-garden/react-native-audio-browser/commit/cbc58e38bb32a2c4e8b8c40a8b018659bd5df36b)), closes [#83](https://github.com/radio-garden/react-native-audio-browser/issues/83)
* **ios:** thread nowPlayingArtwork through BrowserConfig + memberwise init ([a126437](https://github.com/radio-garden/react-native-audio-browser/commit/a12643752fffb72170a8ba59a4721a9aa3eb1b1d))
* keep configureBrowser JSDoc attached to the function ([736cbea](https://github.com/radio-garden/react-native-audio-browser/commit/736cbea96942c528fcc436756b8d8f6f7d08afd6))
* normalize the offline playback-error code across platforms ([3b1dbe9](https://github.com/radio-garden/react-native-audio-browser/commit/3b1dbe9d6958751f787e04bdb5fc795bff8bb27a))
* pass nowPlayingArtwork through toNativeConfig (was dropped JS→native) ([7b38918](https://github.com/radio-garden/react-native-audio-browser/commit/7b38918b1c82446d2f653e911e564a7b0c26ab6e))
* **player:** emit READY only while paused so a buffer-while-paused settles ([8c02e2d](https://github.com/radio-garden/react-native-audio-browser/commit/8c02e2dde634e2b9bc044fc2c2eb48858da50d0f)), closes [radiogarden/mono#3325](https://github.com/radiogarden/mono/issues/3325)
* **web:** accept page-object search response shape ([523fef5](https://github.com/radio-garden/react-native-audio-browser/commit/523fef574f044633258504bbc023689ad17b8736))
* **web:** actionable error when a browse endpoint returns a non-page body ([fd80216](https://github.com/radio-garden/react-native-audio-browser/commit/fd802169b9a593911d62323688e9b07dff4a0f81))
* **web:** converge intent semantics and natural-end event order with native ([bcb9f01](https://github.com/radio-garden/react-native-audio-browser/commit/bcb9f012902d24bb560808cd517b3a7580b26475))
* **web:** copy the queue on read; halt before fade-restore in setPlayWhenReady ([da9e516](https://github.com/radio-garden/react-native-audio-browser/commit/da9e5164612a285e1072699cac548013b25303cd))
* **web:** drive playback state through a ported state machine ([82df7b0](https://github.com/radio-garden/react-native-audio-browser/commit/82df7b0c31bcb31a82684dd4cbb2e7fa5c138fd1)), closes [#80](https://github.com/radio-garden/react-native-audio-browser/issues/80) [#80](https://github.com/radio-garden/react-native-audio-browser/issues/80)
* **web:** drop play intent at queue end; emit all playWhenReady writes ([8aa5729](https://github.com/radio-garden/react-native-audio-browser/commit/8aa5729b74c6a3c47008ec5986c996421f0d67b7))
* **web:** emit queue-changed on mutations; regenerate shuffle order on no-current remove ([ee5b23e](https://github.com/radio-garden/react-native-audio-browser/commit/ee5b23ed0a4e187b27f5591f77b0fa233b2eb67f))
* **web:** exclude 'stopped' from derivePlayingState's playing flag ([22933f4](https://github.com/radio-garden/react-native-audio-browser/commit/22933f4553bda6ae6c7d48be2c81e21ff76af3a5))
* **web:** queue insert index, playing-state emission, stale load rejections, skip-while-stopped ([b1374d0](https://github.com/radio-garden/react-native-audio-browser/commit/b1374d026ed14f9f0ae1101c0e9e5c0c486480db))
* **web:** reset the shuffle order on clear(); bound move()'s destination index ([f52e9b6](https://github.com/radio-garden/react-native-audio-browser/commit/f52e9b6e86e404ccd9fe2013bf1d160cb4916daa))
* **web:** reset() emits the emptied queue ([89101ca](https://github.com/radio-garden/react-native-audio-browser/commit/89101caaad31b78267f0236536b49f5e9a9b09d2))
* **web:** setPlayWhenReady drives the engine; stop() kills in-flight loads; setQueue position units ([9bdc98f](https://github.com/radio-garden/react-native-audio-browser/commit/9bdc98f46899c329c2066ed34c2efffa8560043a))
* **web:** shuffle-order maintenance, reload re-resolution leak, queue edge cases, now-playing album ([7a055b6](https://github.com/radio-garden/react-native-audio-browser/commit/7a055b6d4ed586c33748c196892ebcacce563e15)), closes [radio-garden/react-native-audio-browser#87](https://github.com/radio-garden/react-native-audio-browser/issues/87)
* **web:** start playback when a track is selected (parity with iOS/Android) ([5f3c8d8](https://github.com/radio-garden/react-native-audio-browser/commit/5f3c8d8cd18891cc129cff4f3b0afbac6cbc2da5))
* **web:** suppress bufferingSufficient from terminal states ([94dd570](https://github.com/radio-garden/react-native-audio-browser/commit/94dd570aba2487562be0d72afad435c9cecafeae))

### Performance Improvements

* **ts:** pause usePolledProgress while backgrounded ([1da4c25](https://github.com/radio-garden/react-native-audio-browser/commit/1da4c2588f8678073f193080ea75e5b09fd530be))
* **web:** import shaka's core build, not the UI build ([0f58162](https://github.com/radio-garden/react-native-audio-browser/commit/0f581624566b2a3b9166b370695ba7c7482c1cdb))

### Code Refactors

* **android:** BrowserManager owns artwork URL resolution ([9fc3647](https://github.com/radio-garden/react-native-audio-browser/commit/9fc36479555f433ce7daab803b5a1923df02a93a))
* **android:** display-time artwork is Track-first via a resolution registry ([b922ac3](https://github.com/radio-garden/react-native-audio-browser/commit/b922ac3d5cddb12b941da9443b170348c4dd98ba))
* **android:** engine construction out of setup() into buildPlayerEngine ([34afb38](https://github.com/radio-garden/react-native-audio-browser/commit/34afb3895046db6d05b8a92883a34731e1e3c0d3))
* **android:** EqualizerController + SleepTimerManager out of Player ([df06495](https://github.com/radio-garden/react-native-audio-browser/commit/df064953bcd8f63121fc8430c5c0ea50ff5dd058))
* **android:** extract CoilArtworkLoader decode core; downsample raster via .size() ([a0c29d9](https://github.com/radio-garden/react-native-audio-browser/commit/a0c29d9b7479eca8a60d1d5461212b96360d1ed0))
* **android:** InterceptingPlayer extracted with one dispatch definition ([9ca5780](https://github.com/radio-garden/react-native-audio-browser/commit/9ca578057f2f2e44e8d7a06a79ba95d42ee1d573))
* **android:** make AIA fetcher yield issuer candidates ([8434ed5](https://github.com/radio-garden/react-native-audio-browser/commit/8434ed5a3793d8b928ca52ac7e4c4adc57b12cb0)), closes [PKCS#7](https://github.com/radio-garden/PKCS/issues/7)
* **android:** media layer merge delegates to the Transformable overload ([ce9fc69](https://github.com/radio-garden/react-native-audio-browser/commit/ce9fc69654d0fe1fe9dc5a45137fff8bd134bd36))
* **android:** move media URL resolution into BrowserUrlResolution ([6c19c51](https://github.com/radio-garden/react-native-audio-browser/commit/6c19c51a89d1dceb6af95c4e202747683aacd01d))
* **android:** NowPlayingUpdater — now-playing logic behind a NowPlayingSurface seam ([caf28ed](https://github.com/radio-garden/react-native-audio-browser/commit/caf28ed3c857d51e88164f0007a8b72fa3bfe57a))
* **android:** one button definition for session and notification layouts ([8eb9211](https://github.com/radio-garden/react-native-audio-browser/commit/8eb9211c0a19388f078c1a1fc1d7a470cd4a6584))
* **android:** one Capability decision core behind the session commands ([68c9e51](https://github.com/radio-garden/react-native-audio-browser/commit/68c9e510cf33d76d9cf730548bfd5b759efe3334))
* **android:** one Track→MediaItem conversion; ResolvedTrackFactory deleted ([4aa5f7d](https://github.com/radio-garden/react-native-audio-browser/commit/4aa5f7d84d7eb27f49b5960d6090bd0fad5a6117))
* **android:** PlaybackStateMachine — pure transitions out of onEvents ([67544e6](https://github.com/radio-garden/react-native-audio-browser/commit/67544e6f61151a1d5226da28b338096db8227fc5))
* **android:** Player delegates now-playing to NowPlayingUpdater ([53c077b](https://github.com/radio-garden/react-native-audio-browser/commit/53c077b3fd55ece193a8de211d01ec7eb05b9e9e))
* **android:** review follow-ups on the Player extractions ([029d9c3](https://github.com/radio-garden/react-native-audio-browser/commit/029d9c38ca441a43177c12ef8fdafecc5624c836))
* **android:** single definition of transform-wins layer semantics ([b1f4c5a](https://github.com/radio-garden/react-native-audio-browser/commit/b1f4c5a471c13b162c3b25e6c085b22240dc7f15))
* **android:** single writer for PlayingState ([e8b8ffd](https://github.com/radio-garden/react-native-audio-browser/commit/e8b8ffd2d8cac798defdeb9a2ac217395fb0f936))
* **android:** state-machine review follow-ups ([a44baa4](https://github.com/radio-garden/react-native-audio-browser/commit/a44baa4ceb77575bc0afed7443b7b8fc583a6285))
* **android:** unify browse/search request building behind buildApiRequest ([b0dd889](https://github.com/radio-garden/react-native-audio-browser/commit/b0dd889c797d75f46e0342407dd6c4f31f06ab06))
* extract browser config lowering into private browser-config module ([b406b70](https://github.com/radio-garden/react-native-audio-browser/commit/b406b701ff759347823613f633fe3a1067f1c8db))
* **ios:** drop iOS 15, make now-playing session-only ([0463d2e](https://github.com/radio-garden/react-native-audio-browser/commit/0463d2ec320b591e82b0d16281ef22d6d607718d))
* **ios:** single source of truth for active-track favorited ([#3245](https://github.com/radio-garden/react-native-audio-browser/issues/3245)) ([caf1a5a](https://github.com/radio-garden/react-native-audio-browser/commit/caf1a5a7ef0965abe5b20e9b1069c5a966f9fe69))
* **ios:** tidy media-reset + AirPlay-watchdog wiring ([b374615](https://github.com/radio-garden/react-native-audio-browser/commit/b3746155e948dce5902466ad0f4541a2af623461))
* rename setPlaybackInterval → trackPlaybackTime ([d1b8221](https://github.com/radio-garden/react-native-audio-browser/commit/d1b8221db3f78993b46108f771d9736127402050))
* replace nowPlayingUrlTemplate with top-level nowPlayingArtwork config kind ([9c04201](https://github.com/radio-garden/react-native-audio-browser/commit/9c042016e7cd936b8174f03b0ad08549e413dabe))
* **ts:** drop redundant mounted guard in usePolledProgress ([16f6350](https://github.com/radio-garden/react-native-audio-browser/commit/16f6350143c78f0ca362da528cacbeb9b219dc92))
* **types:** seal the native bridge layer from the published types ([b0294d8](https://github.com/radio-garden/react-native-audio-browser/commit/b0294d8f2afb5954a5aaa3875d609d2f0a5d6d6b))
* unify progress + interval timers into shared PlaybackTimer ([ded05f1](https://github.com/radio-garden/react-native-audio-browser/commit/ded05f1e966d088a47417c6e28dc3a9c129d9a97))
* **web:** copy the queue at the API boundary, not in the getter ([3be2495](https://github.com/radio-garden/react-native-audio-browser/commit/3be249531663b7efe98ca850e2f2f597d9aacafa))
* **web:** extract PlaybackTimer for the progress/interval timers ([d1a0844](https://github.com/radio-garden/react-native-audio-browser/commit/d1a08440c903cec5763ce7373c0fe04d511c08e3))
* **web:** extract PlayingState derivation into a tested pure function ([9c5283f](https://github.com/radio-garden/react-native-audio-browser/commit/9c5283faa7733ab93fd7fcd98b05a74c3b7c8bc2))
* **web:** extract pure track-navigation classifier ([7e08ed3](https://github.com/radio-garden/react-native-audio-browser/commit/7e08ed3f1e388f31bc74d8e1218284cccc925041))
* **web:** extract QueueManager from the player inheritance chain ([de47d93](https://github.com/radio-garden/react-native-audio-browser/commit/de47d93b22945280073bcf029d84672ac3032897))
* **web:** rename PlaylistPlayer → QueuePlayer per CONTEXT glossary ([f0b2a90](https://github.com/radio-garden/react-native-audio-browser/commit/f0b2a90f67bd230f081ff7f38bce7de0d7998d66))

### Documentation

* add Artwork guide, refresh guides and API reference ([1d63157](https://github.com/radio-garden/react-native-audio-browser/commit/1d631572a1dc0b9f5399b5d41ae0d7151b160265))
* add Browse Gate to the domain glossary ([95d4a54](https://github.com/radio-garden/react-native-audio-browser/commit/95d4a54fcc994f06a638f076b5c8108f4b56d3a2))
* add CONTEXT.md domain glossary ([21a62fa](https://github.com/radio-garden/react-native-audio-browser/commit/21a62fa6809a1077905bd8973afdc10b8e9933ef)), closes [#39](https://github.com/radio-garden/react-native-audio-browser/issues/39) [#40](https://github.com/radio-garden/react-native-audio-browser/issues/40)
* add Favorites guide and align browse-tree vocabulary ([e8ab0ca](https://github.com/radio-garden/react-native-audio-browser/commit/e8ab0cae1f31c9e9ee7b71473a3a19be522e8867))
* add README, contributing/CoC scaffolding, and search-guide pointer ([c80ed2e](https://github.com/radio-garden/react-native-audio-browser/commit/c80ed2efbc5f782ab56ed60fd07635c777ca8609))
* ADR 0002 — voice intents handled in-app via a single play funnel ([a52bc97](https://github.com/radio-garden/react-native-audio-browser/commit/a52bc97d66d5ea8a260b0e18787e88f77dc8bf6f))
* **adr:** web converges with native on contracts, not class structure ([e837295](https://github.com/radio-garden/react-native-audio-browser/commit/e83729521c4d8709bbb33f6492310b77589a0a41)), closes [#82](https://github.com/radio-garden/react-native-audio-browser/issues/82) [#82](https://github.com/radio-garden/react-native-audio-browser/issues/82)
* **ai:** split out and refresh platform architecture docs ([7bfded4](https://github.com/radio-garden/react-native-audio-browser/commit/7bfded4c9f4bffe0e15622deba1250f894e13385))
* **android:** note play()'s prepare() is a no-op unless STATE_IDLE ([1623e1a](https://github.com/radio-garden/react-native-audio-browser/commit/1623e1ac84dc5ede70818b0e3bf0375be30cba4f))
* **browse-gate:** make buttonTitle's CarPlay layout-switch explicit ([d47d44f](https://github.com/radio-garden/react-native-audio-browser/commit/d47d44f85697da02ad08f557d148ab8fefb2e2d9))
* **browse-gate:** rewrite gate docs in plainer language ([fe617b2](https://github.com/radio-garden/react-native-audio-browser/commit/fe617b2ddca3013ac5674f5ba1c602adb58c6c7b))
* **browser:** document request/browse resolver option on the public API ([60631a3](https://github.com/radio-garden/react-native-audio-browser/commit/60631a3625282d8a9d7063acba37927da170d898))
* **carplay:** drop the obsolete Intents Extension; document in-app Siri handling ([4352082](https://github.com/radio-garden/react-native-audio-browser/commit/4352082e384a51751a41bf0840d91761c55490f6))
* **CONTEXT:** refine glossary in term-by-term pass ([6ab3523](https://github.com/radio-garden/react-native-audio-browser/commit/6ab3523efe4226ef7e8a7f85189eecd4221421b2))
* **CONTEXT:** tighten glossary after independent review ([d10e5c0](https://github.com/radio-garden/react-native-audio-browser/commit/d10e5c0d8de7b67ef123cf4f6f87b60c6886f5c0)), closes [#41](https://github.com/radio-garden/react-native-audio-browser/issues/41)
* correct route matching, response shapes, artwork headers, and layering docs ([885e7ae](https://github.com/radio-garden/react-native-audio-browser/commit/885e7ae2edad7f1f8cd473e6868859b89aa48d6f))
* cross-link README to guides and API; add Track Player migration callout ([64e1c7a](https://github.com/radio-garden/react-native-audio-browser/commit/64e1c7a511dd88d935a7f62d3881e7e62507c757))
* define Request-Config Layer in the domain glossary ([ac1f07a](https://github.com/radio-garden/react-native-audio-browser/commit/ac1f07a29d8447932eac9c8f0db38e9ac51b5ec9))
* design spec for AAOS browse artwork content:// provider ([#63](https://github.com/radio-garden/react-native-audio-browser/issues/63)) ([3f8e012](https://github.com/radio-garden/react-native-audio-browser/commit/3f8e0124aa8c6f6209535b7134a43d795f0e9c80))
* design spec for CarPlay search button ([2d63bea](https://github.com/radio-garden/react-native-audio-browser/commit/2d63bea78c89c42e906a5cccd3af4ab4a5b6e973))
* document retrying errors, the split budgets, and the now-playing election ([3a3ff24](https://github.com/radio-garden/react-native-audio-browser/commit/3a3ff248060381d564e6e188d98c601942d7f5d9))
* expand glossary prose guidance; clarify favorites surfacing & setFavorites ([fee9cfe](https://github.com/radio-garden/react-native-audio-browser/commit/fee9cfef55971863330f1b779f8dd8f40b8bfcaa))
* expand now-playing guide — the four metadata layers ([78a8314](https://github.com/radio-garden/react-native-audio-browser/commit/78a8314f34d2a581eb7686a61c60622757715d7b))
* fix configureBrowser example and document reconfigure semantics ([8ab2224](https://github.com/radio-garden/react-native-audio-browser/commit/8ab2224066ce4cf26196d0023c82e2964d8b3f86))
* fix plan Android test command (apps/example-native/android, ANDROID_HOME) ([df801f6](https://github.com/radio-garden/react-native-audio-browser/commit/df801f6e1b6581311e6b4a5fff4709d3ff17e61c))
* fix stale BrowserSource cross-reference to SearchSource shape ([f5c2ba4](https://github.com/radio-garden/react-native-audio-browser/commit/f5c2ba4b32364982a2d8eb11cdcd0610e245d864))
* fix Track.favorited comment to name the `favorite` capability ([842fd6f](https://github.com/radio-garden/react-native-audio-browser/commit/842fd6f6be2bf157a37ac2611cf798c74a626ac3))
* **gate:** spec to button-less API (drop buttonTitle/onButtonPressed; shouldGate→GateResolver) ([7270116](https://github.com/radio-garden/react-native-audio-browser/commit/727011675af5d0d83feb5c4baecc109b538c8c6f))
* **gate:** task reports (2-3, 4, 6) ([f1e8498](https://github.com/radio-garden/react-native-audio-browser/commit/f1e84988f854c6e44f3a7a21f36426ea420a85f3))
* **gating:** [#61](https://github.com/radio-garden/react-native-audio-browser/issues/61) folded into [#62](https://github.com/radio-garden/react-native-audio-browser/issues/62) (Part 1); update proposal status ([c39e047](https://github.com/radio-garden/react-native-audio-browser/commit/c39e047034c1c73f3dabbc7a53edb1b84e4d5d3d))
* **gating:** link proposal to issues [#61](https://github.com/radio-garden/react-native-audio-browser/issues/61)/[#62](https://github.com/radio-garden/react-native-audio-browser/issues/62); retitle (throw-based) ([b6d3433](https://github.com/radio-garden/react-native-audio-browser/commit/b6d343357dac3dfe7a1be1e998870731a640a0bf))
* **gating:** proposal — throw GatedError mechanism + review outcome (onBrowseGate/[#61](https://github.com/radio-garden/react-native-audio-browser/issues/61), defer rest) ([8de7e41](https://github.com/radio-garden/react-native-audio-browser/commit/8de7e419bbadafe20e5ac41d38cd84fcf59ef066))
* how to enable AIA intermediate-cert chasing on Android ([3b3f1c1](https://github.com/radio-garden/react-native-audio-browser/commit/3b3f1c13a7e398c959d19f47e880b29d5b86e759))
* implementation plan for AAOS artwork content:// provider ([#63](https://github.com/radio-garden/react-native-audio-browser/issues/63)) ([23b6b9c](https://github.com/radio-garden/react-native-audio-browser/commit/23b6b9ca47bf4fd448e7dc57035456a243cdd855))
* **plan:** Android Assistant like -> favorites; remove public rating API ([0faca4a](https://github.com/radio-garden/react-native-audio-browser/commit/0faca4a3d276fffd43ef60ee5420b923ce63418f))
* remove TODO.md (triaged into GitHub issues) ([997f707](https://github.com/radio-garden/react-native-audio-browser/commit/997f707f134c13bdedb01b682eee4cc3b82be782))
* rename now-playing-metadata guide to now-playing (scope outgrew the name) ([e1afce6](https://github.com/radio-garden/react-native-audio-browser/commit/e1afce68c60a6ca8671490711df9cce36e9fef20))
* request-pipeline unification implementation plan ([4c7d225](https://github.com/radio-garden/react-native-audio-browser/commit/4c7d225b775feb4ea04ec0ccc77318dabe81abcb))
* revise AAOS artwork spec after review (exported provider, browse-only rewrite, drop cold-start fallback) ([63db955](https://github.com/radio-garden/react-native-audio-browser/commit/63db95535829df74605b9cce1a914c2acb86d849))
* revise AAOS artwork spec after review (exported provider, browse-only rewrite, drop cold-start fallback) ([c9b4c6c](https://github.com/radio-garden/react-native-audio-browser/commit/c9b4c6cd9a22a425ccae9c49d0a64e9ee8acd96b))
* rewrite README intro and Features list ([a603db4](https://github.com/radio-garden/react-native-audio-browser/commit/a603db44de07fb276e3c23528d9d973d0285452b))
* **search:** note reference='my' resolution via callback or transform ([adfc9e0](https://github.com/radio-garden/react-native-audio-browser/commit/adfc9e0e86aa7bf667f7eb61d8a91783b422860e))
* **search:** play-funnel reference+SearchMode plan + glossary update ([694c24f](https://github.com/radio-garden/react-native-audio-browser/commit/694c24f02b8f4b99dfaee7786513b18607ed955f))
* skip-allowance example for flashNowPlaying ([85ea88e](https://github.com/radio-garden/react-native-audio-browser/commit/85ea88e81a921f8951aab53cd402867f7a8c9c2d))
* **spec:** Android Assistant like -> favorites; remove public rating API ([460e136](https://github.com/radio-garden/react-native-audio-browser/commit/460e136f7793fb2dcaa895d9151f3ee5ae8dd812))
* **ts:** clarify title/subtitle/artist semantics on Track ([1a70167](https://github.com/radio-garden/react-native-audio-browser/commit/1a70167feaaff3e6245163b2054e83fc357e0b9f))
* Unit 1 implementation plan — iOS Siri resume intent ([f5bf6b7](https://github.com/radio-garden/react-native-audio-browser/commit/f5bf6b7cec3d14749da193936a925564c03045ff))
* use optional chaining for routeParams in configureBrowser example ([215b8d0](https://github.com/radio-garden/react-native-audio-browser/commit/215b8d0a5ff2abdc360768154dc5af57c778d8ec))
* v3 AAOS artwork spec - token-gated provider (no arbitrary fetch), scheme passthrough, bounded scope, snapshot caching ([7513bf2](https://github.com/radio-garden/react-native-audio-browser/commit/7513bf2f91b87e9306efb3c165d3b3636cc3d9e3))
* warn that getBrowserConfiguration returns a live reference ([5975d2f](https://github.com/radio-garden/react-native-audio-browser/commit/5975d2fbb2144b0636e84ece54c1a89de2582e95))
* **web:** point artwork-resolution comment at the shared resolveArtworkUrl ([bb0de5d](https://github.com/radio-garden/react-native-audio-browser/commit/bb0de5dacebbd12258f4ca9b5f496f626a0de6a6))
* **website:** add gate & search guides + sidebar entries ([66b9dda](https://github.com/radio-garden/react-native-audio-browser/commit/66b9ddaafdefd341eb5c2f9b4fdffba8ac65e47a))
* **website:** brand the landing page with a live browse demo ([89a56ce](https://github.com/radio-garden/react-native-audio-browser/commit/89a56ce5462791ea83eeea7d03e2903efe92e708))
* **website:** embed live example-web demo and expand docs ([fbc4132](https://github.com/radio-garden/react-native-audio-browser/commit/fbc41320ddae01bb07ee4689a44d440090e153fd))

### Other changes

* **android:** apply ktfmt formatting drift ([b88c21f](https://github.com/radio-garden/react-native-audio-browser/commit/b88c21f19ca84398dae7c05e9e6001b72597a7ee))
* **android:** compile against nested ios options wire type ([9cf66c0](https://github.com/radio-garden/react-native-audio-browser/commit/9cf66c02a1580683bdeb4731f1da2daccd9c9e23))
* **android:** retire eager SVG byte-embedding now the artwork provider is DHU-verified ([e4f68d1](https://github.com/radio-garden/react-native-audio-browser/commit/e4f68d1ef671ca2e695d5d538edf77c73e4babb6))
* codegen for playback interval ([d666545](https://github.com/radio-garden/react-native-audio-browser/commit/d666545c1d765c05c7cbe1a1e0c65a76b7157aa5))
* **codegen:** regenerate bindings for request/browse resolvers ([8ce1315](https://github.com/radio-garden/react-native-audio-browser/commit/8ce1315cd396cd493eb88b1d3b840d70e9273813))
* drop spent implementation plans ([3411fa0](https://github.com/radio-garden/react-native-audio-browser/commit/3411fa09849cef36aac8f2ed55cd984a598160d9))
* **example-native:** default adb scripts to the connected device ([bd61ee2](https://github.com/radio-garden/react-native-audio-browser/commit/bd61ee2187a02eded445028dd2a3dd989cf5de65))
* **example:** add example-web vite app ([513b94b](https://github.com/radio-garden/react-native-audio-browser/commit/513b94bc8112c126cf374efac7a08a6cd55d32a7))
* move the website out of docs/ into website/ ([aab59da](https://github.com/radio-garden/react-native-audio-browser/commit/aab59da64753244142777bee78796fd9edcc3ae3))

## [0.2.0](https://github.com/radio-garden/react-native-audio-browser/compare/v0.1.1...v0.2.0) (2026-08-12)

### Features

* **docs:** add DOCS_NOINDEX to keep non-canonical builds out of search ([4ec28f2](https://github.com/radio-garden/react-native-audio-browser/commit/4ec28f21cc3239bde4bd2a17ba755981a34a3498))

### Bug Fixes

* **docs:** escape generics in prose copied into api/_media ([66b1320](https://github.com/radio-garden/react-native-audio-browser/commit/66b132094030d777874712eb98615dece9332c6e))

### Code Refactors

* **docs:** rename the docs workspace to website ([5428667](https://github.com/radio-garden/react-native-audio-browser/commit/542866761b6e930b4e7c8e0e5d1e88b1fccf10b4))

### Documentation

* declare a canonical URL ([eaea018](https://github.com/radio-garden/react-native-audio-browser/commit/eaea01841371ddb406e4286cbee0d27135ffd83e))
* emit clean URLs without the .html suffix ([10b6f1b](https://github.com/radio-garden/react-native-audio-browser/commit/10b6f1b0fcd226aaa9c4b0cc04890ceb068585b5))

## [0.1.1](https://github.com/radio-garden/react-native-audio-browser/compare/v0.1.0...v0.1.1) (2026-08-11)

### Bug Fixes

* **android:** strip ICY metadata on radio livestreams to fix audio chirping ([a6e5360](https://github.com/radio-garden/react-native-audio-browser/commit/a6e5360171fae9cdd180928f77e15942a6d4c8c0))
* **ios:** do not automaticaly play completed content ([9c18944](https://github.com/radio-garden/react-native-audio-browser/commit/9c189449bd2f6ef4e856cb77552a16ed302a03ce))

## [0.1.0](https://github.com/radio-garden/react-native-audio-browser/compare/v0.0.0...v0.1.0) (2026-03-20)

### ⚠ BREAKING CHANGES

* **ios:** isIosOutputExternal() replaced with getIosOutput(),
useIosOutputExternal() replaced with useIosOutput()
* metadata callback names and parameter types changed
* capabilities API changed from array to object
* **ts:** useDebug signature changed from (enabled: boolean)
to (options: DebugOptions) and now returns { state, logs, clear }.
useDebugMetadata is removed - use useDebug({ metadata: true }) instead.
* `play` property renamed to `singleTrack` with
inverted boolean semantics (play:'single' -> singleTrack:true)
* **android:** android.notificationCapabilities replaced with
android.notificationButtons
* `set-rating` capability renamed to `favorite`
* `handleRemoteSetRating` handler removed, use `onRemoteSetRating` listener instead
* Removed the `playable` optional boolean field from Track and ResolvedTrack interfaces. Playability is now determined solely by the presence of the `src` field.

Changes:
- Remove `playable?: boolean` from TypeScript Track and ResolvedTrack interfaces
- Simplify playability logic: tracks are playable if and only if `src != null`
- Update Media3 metadata flags to use `src == null` for browsability checks
- Remove helper functions `isBrowsable()` and `isPlayable()` from TrackFactory
- Update error messages to reflect new validation rules
- Regenerate all Nitro bridge code (C++, Swift, Kotlin)

Migration: Replace `playable: true` with an actual `src` value pointing to the media resource.
* implement navigatePath/navigateTrack split and ResolvedTrack model
* RequestConfig query and headers now only accept string values, HttpMethod enum replaces method strings
* acquireWakeLock() and abandonWakeLock() functions removed, NitroUpdateOptions renamed to NativeUpdateOptions

### Features

* add artwork configuration with SVG and size-aware support ([a2fe9d9](https://github.com/radio-garden/react-native-audio-browser/commit/a2fe9d957d7b35dfc2386a4aa840364a4db869c0))
* add artworkCarPlayTinted property for iOS CarPlay tinting ([7837fe6](https://github.com/radio-garden/react-native-audio-browser/commit/7837fe63d3481df192bf0abcb8f1dc4ee8413cfa))
* add browser navigation API and separate player concerns ([7d70e31](https://github.com/radio-garden/react-native-audio-browser/commit/7d70e313557569700a8822d4aa0374182226209c))
* add childrenStyle property for Android Auto folder content styling ([93f0a4d](https://github.com/radio-garden/react-native-audio-browser/commit/93f0a4db5cbe12579142e5104ec83120d851b27e))
* add cross-platform retry support with configurable max duration ([2d0082f](https://github.com/radio-garden/react-native-audio-browser/commit/2d0082fd8c7faa893192ae39a730fae80e22fefb))
* add customizable navigation error formatting ([ab1447d](https://github.com/radio-garden/react-native-audio-browser/commit/ab1447db5ebccf76716a2afaa35a9956a2f02b05))
* add favorites support with heart button in media controllers ([91962cb](https://github.com/radio-garden/react-native-audio-browser/commit/91962cba477eb9ef7cc458713075949e13198e96))
* add groupTitle property for Android Auto section headers ([95dd516](https://github.com/radio-garden/react-native-audio-browser/commit/95dd516e17c1f16330c4ab09eddb54dd5a09d0f6))
* add HTTP client infrastructure and HttpMethod enum ([1d4564c](https://github.com/radio-garden/react-native-audio-browser/commit/1d4564cd3648f5fa30be580f70069e1d7907e61c))
* add imageRow support to Track for horizontal thumbnail rows ([348bfcc](https://github.com/radio-garden/react-native-audio-browser/commit/348bfcc34c584eb48cf08d21a2adbb5c590846c8))
* add live stream indicator support ([f65ba08](https://github.com/radio-garden/react-native-audio-browser/commit/f65ba08e3be391abe0511f5053647a72f8924494))
* add navigation error handling with retry support ([6bd19a3](https://github.com/radio-garden/react-native-audio-browser/commit/6bd19a3724a806cf2451fc8eb3979c0b6daabb4b))
* add none option to RatingType ([06e25c5](https://github.com/radio-garden/react-native-audio-browser/commit/06e25c5f265c5cd4db9c59ff2f547aaa21ab7825))
* add now playing metadata override API ([a655de2](https://github.com/radio-garden/react-native-audio-browser/commit/a655de2c48ccec766f57ba8a8dc0aa44db38cfb8))
* add onPlaybackQueueChanged event and useQueue hook ([f479051](https://github.com/radio-garden/react-native-audio-browser/commit/f479051398c02392738f520a366b15d0756324b6))
* add route parameter support to browser callbacks ([d11e551](https://github.com/radio-garden/react-native-audio-browser/commit/d11e551ecfaf7a5a5e05bc251768d4cb9aacfae3))
* add setFavorites API for syncing app-managed favorites ([213ce71](https://github.com/radio-garden/react-native-audio-browser/commit/213ce713132086eec94964cf7d1c83ffabfaed7d))
* add shuffle mode support ([ef3b3d5](https://github.com/radio-garden/react-native-audio-browser/commit/ef3b3d5002b8f8cdc2a1c0c0116f03cddb79ffe0))
* add structured search parameters for voice commands ([2dedf65](https://github.com/radio-garden/react-native-audio-browser/commit/2dedf6588ce9ccd5cd9bf5fd815f6f9ec9e6c769))
* add system volume monitoring and control ([def8451](https://github.com/radio-garden/react-native-audio-browser/commit/def8451d3a94540d7f3cdacacc6dcd2451620e4f))
* add toggleActiveTrackFavorited and async callback delivery ([9e1a0eb](https://github.com/radio-garden/react-native-audio-browser/commit/9e1a0eb37329212d6536a1c56e4b667943a2cfd2))
* **android, ios, web:** add handleTrackLoad callback ([03b6bcd](https://github.com/radio-garden/react-native-audio-browser/commit/03b6bcd5accb05a22aaa96a78d3b4b5ffcf1c4aa))
* **android:** add automatic buffer management for rebuffer threshold ([d356781](https://github.com/radio-garden/react-native-audio-browser/commit/d356781305a302e900e1b6efdafd2084a6ed24c6))
* **android:** add browse-time artwork URL transformation ([f6947cc](https://github.com/radio-garden/react-native-audio-browser/commit/f6947cc96f47ab74f0c49a10f9cca91986ded26b))
* **android:** add caching and contextual URLs for Media3 integration ([44a1186](https://github.com/radio-garden/react-native-audio-browser/commit/44a11862116ee29364fc800c4dcc8fe175e09fef))
* **android:** add client-side route matching with parameter extraction ([734cef5](https://github.com/radio-garden/react-native-audio-browser/commit/734cef5934ec4f241d38c9a4738ba8f5a61a4323))
* **android:** add Coil-based artwork loading with custom header support ([3e9a8ef](https://github.com/radio-garden/react-native-audio-browser/commit/3e9a8ef4f51c60ab437ed5a85e02a350a9e16be8))
* **android:** add configurable retry policy for load errors ([ea840b3](https://github.com/radio-garden/react-native-audio-browser/commit/ea840b3ef5fdb4cea407a496e7e54985cee96204))
* **android:** add debounced loading state for browser navigation ([912b53c](https://github.com/radio-garden/react-native-audio-browser/commit/912b53cb288283ab25852ca0e8f6f1eb2e33d0d4))
* **android:** add equalizer with presets and custom band levels ([4442caa](https://github.com/radio-garden/react-native-audio-browser/commit/4442caa0df17a37d9ae97138d4e168ae43fc8a5f))
* **android:** add getTabs() method for tab navigation support ([8a10afa](https://github.com/radio-garden/react-native-audio-browser/commit/8a10afac9c9b2430b339150eb66398154ff093dd))
* **android:** add media URL transformation through request config integration ([2384e8e](https://github.com/radio-garden/react-native-audio-browser/commit/2384e8eb7040f27999ee14a72a4c19a91dce440f))
* **android:** add Media3 session service support ([5a35dbc](https://github.com/radio-garden/react-native-audio-browser/commit/5a35dbc07ea5e68db29d60264aaa73a73e725c19))
* **android:** add notifyContentChanged API for external controllers ([7e79946](https://github.com/radio-garden/react-native-audio-browser/commit/7e799460e8f69198241c8bd42d4c237fe189316d))
* **android:** add offline error handling for external controllers ([c6c84e9](https://github.com/radio-garden/react-native-audio-browser/commit/c6c84e90b31d81032afb2eec7824de6fe3239c04))
* **android:** add playback resumption stub to prevent crashes ([c4415f3](https://github.com/radio-garden/react-native-audio-browser/commit/c4415f38dd97adecbc89374270e3415470010f49))
* **android:** add playback resumption via MediaButtonReceiver ([59b9d3a](https://github.com/radio-garden/react-native-audio-browser/commit/59b9d3a64d6b93bc834491cdafe880564bb5a94c))
* **android:** add sleep timer with time and end-of-track modes ([c0fecb2](https://github.com/radio-garden/react-native-audio-browser/commit/c0fecb2aacde10c4d03888204628cf2c8f0a176c))
* **android:** add slot-based notification button layout API ([89a3a4a](https://github.com/radio-garden/react-native-audio-browser/commit/89a3a4a33059b89d0e1fa14ffc68f1986faacb29))
* **android:** add startIndex and startPositionMs params to setQueue ([913550f](https://github.com/radio-garden/react-native-audio-browser/commit/913550fc54771524a9ebd7e00623734f6ac59031))
* **android:** await browser registration for Android Auto cold starts ([42208ee](https://github.com/radio-garden/react-native-audio-browser/commit/42208eecd83c9c002f4b5aca20df7914a859f848))
* **android:** complete Nitro module integration with callback system ([3a3643f](https://github.com/radio-garden/react-native-audio-browser/commit/3a3643f0ef87ccdb33fe71351255dbc0723819a2))
* **android:** enable queue expansion for JS track navigation ([592584a](https://github.com/radio-garden/react-native-audio-browser/commit/592584a9fb02676558bc127897a7e2ae33831d75))
* **android:** implement Android Auto queue expansion ([302ada5](https://github.com/radio-garden/react-native-audio-browser/commit/302ada5fb386c961b00ecd9f23bb87f504a88159))
* **android:** implement AudioBrowser module with TrackPlayer integration ([1814aff](https://github.com/radio-garden/react-native-audio-browser/commit/1814affda162e3c20a509e18c3dbb088954b11ae))
* **android:** implement HTTP API request execution for browser ([214075c](https://github.com/radio-garden/react-native-audio-browser/commit/214075c5bc30b3432a73a1052b38ff7b1bd91c25))
* **android:** implement Media3 search integration with queue expansion ([db3c9fc](https://github.com/radio-garden/react-native-audio-browser/commit/db3c9fc9b0d7a2618f8119964607c86cf43e31c0))
* **android:** implement now playing metadata override ([8a051ee](https://github.com/radio-garden/react-native-audio-browser/commit/8a051ee1a79ca84a4f38cb26878e15934be30ce5))
* **android:** implement null sentinel system for updateOptions API ([f816dc5](https://github.com/radio-garden/react-native-audio-browser/commit/f816dc50d3a3dc06b6564c504aa73baa845f6558))
* **android:** implement PlayConfigurationBehavior for queue expansion ([b4bce8f](https://github.com/radio-garden/react-native-audio-browser/commit/b4bce8fcb8605b86818e1c3820fd39d96385c8a2))
* **android:** implement voice search with intelligent result handling ([f9c0774](https://github.com/radio-garden/react-native-audio-browser/commit/f9c07749a714586318c422ad10632743c43c2b16))
* **android:** integrate BrowserManager into AudioBrowser navigation ([064e60b](https://github.com/radio-garden/react-native-audio-browser/commit/064e60b384181ced00b949555f08c192754c4c83))
* **android:** move routing to browser package and add route parameter support ([70ea312](https://github.com/radio-garden/react-native-audio-browser/commit/70ea312f3322fe034b665bfd95b8394441c423ea))
* **android:** persist and restore playback settings on resumption ([a63b4b6](https://github.com/radio-garden/react-native-audio-browser/commit/a63b4b6172f5f063eb561c4379c237989af7c43c))
* **build:** migrate to ESLint v9 flat config format ([71817ad](https://github.com/radio-garden/react-native-audio-browser/commit/71817ade7872ed0e0d496f13bdf391cf9d538ba6))
* **example:** add Android Auto support configuration ([788a997](https://github.com/radio-garden/react-native-audio-browser/commit/788a9970a06c7290a4df28b81ddbfc87c27bddb2))
* **example:** add Archive.org source, full-screen player, and extract modules ([578ca53](https://github.com/radio-garden/react-native-audio-browser/commit/578ca537beb5dc61b6ec5ef7d0f655a0bf639ad4))
* **example:** add DebugPanel component ([be53e16](https://github.com/radio-garden/react-native-audio-browser/commit/be53e16b4bfab651b4556ba6c9d7fb77279a9643))
* **example:** add DebugPanel to BrowserScreen in dev mode ([ea3f7a9](https://github.com/radio-garden/react-native-audio-browser/commit/ea3f7a9109048dfb5b51fe647d4861d88a1e40d9))
* **example:** add equalizer and sleep timer modals ([a97edd7](https://github.com/radio-garden/react-native-audio-browser/commit/a97edd77b5f76b6594c1a44a6598f6502f0fbd3e))
* **example:** add radio icon drawable for Android ([c727c40](https://github.com/radio-garden/react-native-audio-browser/commit/c727c40af1007b4a4084c4b3b59383ec4d14bd36))
* **example:** add repeat mode toggle and reorganize MiniPlayer controls ([0c209f1](https://github.com/radio-garden/react-native-audio-browser/commit/0c209f1df0b80cda317130e74c63e47eecee3ee7))
* **example:** add search screen and extract TrackListItem component ([75c773c](https://github.com/radio-garden/react-native-audio-browser/commit/75c773ccba8343aedf5b9c365bf170111caea117))
* **example:** add SF Symbol artwork icons to radio station entries ([935c794](https://github.com/radio-garden/react-native-audio-browser/commit/935c7946fc2bda5971905d6d9083063125a56ecc))
* **example:** add SF Symbol artwork to iOS tabs ([81c971f](https://github.com/radio-garden/react-native-audio-browser/commit/81c971f8b139caf9b5a1574acc45e4137bf7aec3))
* **example:** configure play behavior to queue mode ([20dbb1d](https://github.com/radio-garden/react-native-audio-browser/commit/20dbb1d215c96f01cb87124e217358fbe698f283))
* **example:** enable skip-to-next and skip-to-previous capabilities ([e889d27](https://github.com/radio-garden/react-native-audio-browser/commit/e889d276d7254655ecec3b8df26ab5d94b3c436b))
* **example:** enable updateOptions and improve player setup ([3f3b531](https://github.com/radio-garden/react-native-audio-browser/commit/3f3b5310632027edeee333a4d07d48845aa5d49a))
* **example:** expand example app with favorites, metadata, and test server ([54845fd](https://github.com/radio-garden/react-native-audio-browser/commit/54845fd10d94093efd5396e7a0842a2dae501858))
* **example:** mark radio stations as live streams ([483eb67](https://github.com/radio-garden/react-native-audio-browser/commit/483eb6757dacc97695162993c24c5ce5ebced327))
* **example:** use useNowPlaying hook in MiniPlayer ([fd2363f](https://github.com/radio-garden/react-native-audio-browser/commit/fd2363ffdb58fffcd00e09411d26532421be0efe))
* expose network connectivity state to JavaScript ([95aa4b1](https://github.com/radio-garden/react-native-audio-browser/commit/95aa4b16e2cdc4b12d44b3b8e21d36349465a3b9))
* implement navigatePath/navigateTrack split and ResolvedTrack model ([b471d68](https://github.com/radio-garden/react-native-audio-browser/commit/b471d685036b503bd16c76e6147222dd763c4593))
* **ios:** add artwork URL resolution for browsing ([a20ab1b](https://github.com/radio-garden/react-native-audio-browser/commit/a20ab1b700504a09d3dfdc9b9c79a6171f1aa50d))
* **ios:** add CarPlay playing indicators and playback state ([796f831](https://github.com/radio-garden/react-native-audio-browser/commit/796f8312ad8305ecca76b363e781dd9e06c62321))
* **ios:** add CarPlay Siri voice search and assistant cell support ([43ed6e4](https://github.com/radio-garden/react-native-audio-browser/commit/43ed6e49612c46fa09ec9589ac537905e14d1986))
* **ios:** add CarPlay support ([4854e5a](https://github.com/radio-garden/react-native-audio-browser/commit/4854e5aa0036a75c269640a11ab2e104fa3ace9f))
* **ios:** add CarPlay Up Next queue and respect template limits ([657b3fe](https://github.com/radio-garden/react-native-audio-browser/commit/657b3fe547dce0959ae02659c59959a4f66fb8fe))
* **ios:** add CarPlay/lock screen repeat, shuffle, and playback rate controls ([65a163c](https://github.com/radio-garden/react-native-audio-browser/commit/65a163ced63f4cd7354bdfd7173a7c1bcee7fbb7))
* **ios:** add configurable CarPlay playback rates ([a996825](https://github.com/radio-garden/react-native-audio-browser/commit/a99682520742757124d24b839887b7d319667192))
* **ios:** add CPActionSheetTemplate for CarPlay navigation errors ([007b232](https://github.com/radio-garden/react-native-audio-browser/commit/007b232faf6f51fb6d41b5ce397aa037153b9ba3))
* **ios:** add custom CarPlay Now Playing buttons ([0f9e2f2](https://github.com/radio-garden/react-native-audio-browser/commit/0f9e2f2dac477e4f599de0a732cab65b60831912))
* **ios:** add external audio output detection and picker ([fe9bfeb](https://github.com/radio-garden/react-native-audio-browser/commit/fe9bfeb7e1f3dffa8ae21ccd77adb67e8b6e4746))
* **ios:** add image caching for CarPlay using Kingfisher ([4910be5](https://github.com/radio-garden/react-native-audio-browser/commit/4910be522960784cdaa5db85f3a2a6a9e3924744))
* **ios:** add initialIndex parameter to TrackPlayer.add() ([b289e84](https://github.com/radio-garden/react-native-audio-browser/commit/b289e844921f3c09e2f28365d857711a14851a40))
* **ios:** add media URL resolution for playback ([7bc7368](https://github.com/radio-garden/react-native-audio-browser/commit/7bc73685d7cdadad998d7f147affeac23b0eb5cf))
* **ios:** add MPNowPlayingSession for automatic Now Playing publishing on iOS 16+ ([23126a9](https://github.com/radio-garden/react-native-audio-browser/commit/23126a930a6e0e33cb1537857769d6db8fbbcb09))
* **ios:** add setQueue method for atomic queue replacement ([433c511](https://github.com/radio-garden/react-native-audio-browser/commit/433c51165769bbc76cd0444c885bc77cf0d3add5))
* **ios:** add SFSymbolRenderer for sf: artwork with color support ([95f0a6e](https://github.com/radio-garden/react-native-audio-browser/commit/95f0a6ec7d94f7781b591bda79c07f8e0f61e8d7)), closes [#fff](https://github.com/radio-garden/react-native-audio-browser/issues/fff)
* **ios:** expand output API with type and device name ([0147811](https://github.com/radio-garden/react-native-audio-browser/commit/014781135f828a8fc212fb9bb083290c5743fc80))
* **ios:** implement browser navigation and route resolution ([f3d0f87](https://github.com/radio-garden/react-native-audio-browser/commit/f3d0f87afad83189c64c2d6a0ee8730cdcf64585))
* **ios:** implement network connectivity monitoring ([4358cbb](https://github.com/radio-garden/react-native-audio-browser/commit/4358cbbc4d0e0dae3131b1e572cf2791cadcaab4))
* **ios:** implement now playing metadata override ([88e617c](https://github.com/radio-garden/react-native-audio-browser/commit/88e617c4adea108107c30c507d3f5ff13bb5f334))
* **ios:** implement remote commands and player options ([28aaf91](https://github.com/radio-garden/react-native-audio-browser/commit/28aaf918d31ed7af6f2f5545b28df9cad074824c))
* **ios:** implement sleep timer functionality ([3adc883](https://github.com/radio-garden/react-native-audio-browser/commit/3adc8839fd1a21789999a1dd9bee9b2ed5790d86))
* **ios:** implement TrackPlayer and HybridAudioBrowser ([81bb7e3](https://github.com/radio-garden/react-native-audio-browser/commit/81bb7e375359456aa432ac00b30e554f80ba4df0))
* **ios:** refresh CarPlay templates on notifyContentChanged ([d5b38e3](https://github.com/radio-garden/react-native-audio-browser/commit/d5b38e3372f00ae0006883b11569627114c31072))
* **ios:** support CarPlay cold start ([3c84d94](https://github.com/radio-garden/react-native-audio-browser/commit/3c84d947c78142a23e0cea785d7d7efc1e50af7c))
* **ios:** update CarPlay Up Next list when queue changes ([98ace3f](https://github.com/radio-garden/react-native-audio-browser/commit/98ace3f1f45916bcdb501073fc636989e59088b2))
* move buffer options to platform namespaces and add iOS buffer support ([7f901ef](https://github.com/radio-garden/react-native-audio-browser/commit/7f901efb04e1ebd8f788330396722e6e439683f6))
* port TrackPlayer example app ([ec83fb5](https://github.com/radio-garden/react-native-audio-browser/commit/ec83fb5a73e647786f1d9bac7b3fe2f433658086))
* support null for rebufferBuffer to enable automatic mode ([8702b7d](https://github.com/radio-garden/react-native-audio-browser/commit/8702b7dd2420e673db0ecdcce0cb280933d9f858))
* **ts,android:** add battery warning for foreground service restrictions ([e40e747](https://github.com/radio-garden/react-native-audio-browser/commit/e40e7477a95b3165000f7ac57771880f6001966a))
* **ts,android:** add ImageSource type for artwork with headers support ([b5fc817](https://github.com/radio-garden/react-native-audio-browser/commit/b5fc81777577b80c69565b1f3862b8f848c2a772))
* **ts:** add MediaRequestConfig and PlayConfigurationBehavior types ([d7b69a5](https://github.com/radio-garden/react-native-audio-browser/commit/d7b69a5a8ea1bb524cc679fdba744b2cad6f4358))
* **ts:** add useDebug hook for logging state changes ([78f235e](https://github.com/radio-garden/react-native-audio-browser/commit/78f235e2e2e91bcb8b7abdd5d6d05e9a6dfac7ef))
* **ts:** enhance useDebug and add useDebugMetadata hook ([cc16c04](https://github.com/radio-garden/react-native-audio-browser/commit/cc16c044e7556bebbefddbdad0be467f1f9818e2))
* **ts:** improve sleep timer hooks and fix cleanup bug ([15f0e89](https://github.com/radio-garden/react-native-audio-browser/commit/15f0e89489451acf169c28a88868c6ae30f007d6))
* **web, example-nextjs:** add an initial web implementation ([bbad106](https://github.com/radio-garden/react-native-audio-browser/commit/bbad1065d6e1d6ed61b62f171e9005f104f2145b))
* **web:** add 30s request timeout to HttpClient ([f163ad8](https://github.com/radio-garden/react-native-audio-browser/commit/f163ad8c853a6b98d67321de02553b9f6fb4ea07))
* **web:** defer seek events during load until after load has completed ([b4ec7d1](https://github.com/radio-garden/react-native-audio-browser/commit/b4ec7d19f7ab3cc68cb4c5aec67a141122558a5b))

### Bug Fixes

* **android, ios:** prevent progress events from being emitted at startup ([cd69a57](https://github.com/radio-garden/react-native-audio-browser/commit/cd69a578b7446ecd789d1970ca9a762ef4356261))
* **android:** add missing style parameter to Track models ([1190a19](https://github.com/radio-garden/react-native-audio-browser/commit/1190a1939c8a589ec0cd72ac28b6b27c231bf9d1))
* **android:** add required LoadControl interface methods ([cbc3330](https://github.com/radio-garden/react-native-audio-browser/commit/cbc333084fdd71f1ddb9aebba3a43d05187952ce))
* **android:** add timeout to awaitBrowser and use in playFromSearch ([0546fc3](https://github.com/radio-garden/react-native-audio-browser/commit/0546fc3ba1cd0f6fc699b691027fc03562bed8fd))
* **android:** always regenerate contextual URLs for playable tracks ([4b1e039](https://github.com/radio-garden/react-native-audio-browser/commit/4b1e03924082df5fdf4d0d492c8d5ea613d07bb1))
* **android:** cancel pending navigation when new navigation starts ([b44bd95](https://github.com/radio-garden/react-native-audio-browser/commit/b44bd9564c83e881a1196052bf0936731499106f))
* **android:** correct return type for filtered search results ([18c2970](https://github.com/radio-garden/react-native-audio-browser/commit/18c2970508ba31422e4f748fe5680a5816d1c2ac))
* **android:** correct variable name in buffer calculation ([2049633](https://github.com/radio-garden/react-native-audio-browser/commit/2049633173ed6849946f296fb17e22b05656a402))
* **android:** defer equalizer init until valid audio session ID ([49ee514](https://github.com/radio-garden/react-native-audio-browser/commit/49ee514730ad2ee5a772f2811321c060f42f886e))
* **android:** export MediaLibraryService for Android Auto support ([3043a77](https://github.com/radio-garden/react-native-audio-browser/commit/3043a77413006611bd9ab05b78b3338fa605c3e4))
* **android:** filter non-playable tracks from search results ([4bd0189](https://github.com/radio-garden/react-native-audio-browser/commit/4bd018967ee229b6c1cebee980f6c542d6329f16))
* **android:** fix ANR deadlock when calling seekTo immediately after load ([e8a6cb4](https://github.com/radio-garden/react-native-audio-browser/commit/e8a6cb4d1d357c3b07a1821ef713b94ab1fa8e96))
* **android:** fix issues that can arise from useing multiple libraries that depend on media3 ([6f7bb0d](https://github.com/radio-garden/react-native-audio-browser/commit/6f7bb0d36e0c5735c093fb27a3cb54bdc949cdb0))
* **android:** improve URL handling and media request transformation ([40cd16d](https://github.com/radio-garden/react-native-audio-browser/commit/40cd16dbbcd4ef8dc5e50ceeb5de9ae5838d00a1))
* **android:** move HybridReactNativeAudioBrowser to correct Nitro package ([592cfd9](https://github.com/radio-garden/react-native-audio-browser/commit/592cfd91bde5d60fb94ad38869df38cb16c2a1a6))
* **android:** preserve URL structure in ContextualUrlHelper.stripTrackId ([ed602b9](https://github.com/radio-garden/react-native-audio-browser/commit/ed602b9ae0c5ed0501d5d489eb5e0da1d238fd61))
* **android:** prevent navigation race conditions ([3aadb16](https://github.com/radio-garden/react-native-audio-browser/commit/3aadb165faa0814831ed516cbb5f6a9d1ff88f4d))
* **android:** recover from live window errors during streaming ([a4060fc](https://github.com/radio-garden/react-native-audio-browser/commit/a4060fc25d585fc7469c03b7e525241539d3ad54))
* **android:** refresh browser content when notifyContentChanged matches current path ([666dfa9](https://github.com/radio-garden/react-native-audio-browser/commit/666dfa90319a92926dacc362ed400274b615ba70))
* **android:** remove exitProcess(0) from onTaskRemoved ([2123f1d](https://github.com/radio-garden/react-native-audio-browser/commit/2123f1df800b22661be9527f7c83da0b6a910f68))
* **android:** reserve skip button slots in media notification ([501f284](https://github.com/radio-garden/react-native-audio-browser/commit/501f284f68abdfc0b3909deed9f61a758681ecd8))
* **android:** resolve multiple compilation errors ([2dd2496](https://github.com/radio-garden/react-native-audio-browser/commit/2dd249671ee3453e653e86ef0df29ffa80dc891e))
* **android:** resolve rating type mismatch with RatingFactory ([2f5e52a](https://github.com/radio-garden/react-native-audio-browser/commit/2f5e52acdfdb460c69b9bfa88e05b68a3cb72cf3))
* **android:** return success result for handled custom commands ([260a685](https://github.com/radio-garden/react-native-audio-browser/commit/260a685a78d8bfbb5a68c42f4b925a70863ad74d))
* **android:** run lifecycle observer registration on main thread ([5844295](https://github.com/radio-garden/react-native-audio-browser/commit/58442959540fbcaf754449d5f6d3278bc9c7ee63))
* **android:** skip queue re-expansion when selecting from same source ([b04db4a](https://github.com/radio-garden/react-native-audio-browser/commit/b04db4a375df17624d618bce4d220c3d23791f0c))
* **android:** unbind HeadlessTaskService on destroy to prevent leak ([99ecb44](https://github.com/radio-garden/react-native-audio-browser/commit/99ecb445cff956dddbe8a40e4202800ae248bd9d))
* **android:** update Track browsable/playable logic for Media3 ([429077a](https://github.com/radio-garden/react-native-audio-browser/commit/429077a23ebd7c47664fb72beca24f68906135dc))
* **android:** use thread-safe cache for playWhenReady in retry policy ([c949174](https://github.com/radio-garden/react-native-audio-browser/commit/c949174be0d612ec19b2a9a75a62d758ecaf8499))
* **build:** add prepare script and apply Android package path fix ([aa4b0ce](https://github.com/radio-garden/react-native-audio-browser/commit/aa4b0ce12b9acd2403d7ca81206ff36c765e4b8a))
* **ci:** cap breaking changes to minor while pre-1.0 ([d82b79c](https://github.com/radio-garden/react-native-audio-browser/commit/d82b79cfe82368ccd8b103651dd62d170327bead))
* **ci:** enable corepack before setup-node in release workflow ([6bf87bf](https://github.com/radio-garden/react-native-audio-browser/commit/6bf87bf7a397cd728996fabc614bb6c880d9cf92))
* **ci:** upgrade iOS build to macOS 26 with Xcode 26.2 ([3c3fe3e](https://github.com/radio-garden/react-native-audio-browser/commit/3c3fe3e17268955f5d782ebac489d2ee4c5afb30))
* **ci:** use generic iOS Simulator destination for Xcode builds ([de89602](https://github.com/radio-garden/react-native-audio-browser/commit/de89602752656f75cbc7f118ee1d99fb3184d38c))
* **ci:** use generic simulator destination for macOS 26 runner ([f752bb5](https://github.com/radio-garden/react-native-audio-browser/commit/f752bb5235e78051718c98b4669538063bff2c19))
* correct function name reference in usePlayback hook ([334ac4f](https://github.com/radio-garden/react-native-audio-browser/commit/334ac4f4a8fbf2e47e4b032dca473eb8a84935af))
* default jumpForward and jumpBackward capabilities to false ([8be64c2](https://github.com/radio-garden/react-native-audio-browser/commit/8be64c2dac9e4d5b1d2702b59b9c005f0d3c0fc3))
* **docs:** add file extension to ESM import ([b8edb0d](https://github.com/radio-garden/react-native-audio-browser/commit/b8edb0d1038f198d1657eaa2250fb1c5f7148164))
* **example-native:** allow for cold start from Android Auto ([71fa3a6](https://github.com/radio-garden/react-native-audio-browser/commit/71fa3a61e45c5a13f47a9844207efc3c72c16c0f))
* **example:** add copy button to DebugPanel logs tab ([b1c4fbd](https://github.com/radio-garden/react-native-audio-browser/commit/b1c4fbd62c3932e0b2548398c62006aff8da1579))
* **example:** add missing eslint dependency to enable yarn lint ([8445927](https://github.com/radio-garden/react-native-audio-browser/commit/84459277cf145d66677a0f5637e00e63bbde1e74))
* **example:** align repeat mode cycle order with now playing screen ([ef1f263](https://github.com/radio-garden/react-native-audio-browser/commit/ef1f26328346d7f7bd6afe70cddee7933ae48753))
* **example:** auto-configure NODE_BINARY for Gradle builds ([2c70247](https://github.com/radio-garden/react-native-audio-browser/commit/2c702476dd09d53429eeb8f5ca2662df7f0635e2))
* **example:** correct Android package name in npm scripts ([087df8c](https://github.com/radio-garden/react-native-audio-browser/commit/087df8cf677940db57038b4d0f905d429167061c))
* **example:** correct import path for configurePlayer ([83df6b1](https://github.com/radio-garden/react-native-audio-browser/commit/83df6b1f7eb815f325280b36618aad77d77b8ded))
* **example:** force single resolution for react-native-nitro-modules ([b056dfa](https://github.com/radio-garden/react-native-audio-browser/commit/b056dfaab70fd940da9ce416b0c0f5a83f4cea05))
* **example:** handle multi-word queries in voice search script ([6636d22](https://github.com/radio-garden/react-native-audio-browser/commit/6636d22fefb47df369dbf24327b14584ffe2512c))
* **example:** hide equalizer button when unsupported ([fff233d](https://github.com/radio-garden/react-native-audio-browser/commit/fff233dedb69c5dc9842cfa0fd3afee618db42e1))
* **example:** improve equalizer toggle UX and preset state visibility ([7d41c10](https://github.com/radio-garden/react-native-audio-browser/commit/7d41c1078c6ffb1921c830a4ccebef889e64efed))
* **example:** improve safe area handling and header layout ([7c979ea](https://github.com/radio-garden/react-native-audio-browser/commit/7c979ea55a786e2b130a7c394ffed6dc4724c97d))
* **ios:** add [@preconcurrency](https://github.com/preconcurrency) to Intents import for Swift 6 sendability ([051895a](https://github.com/radio-garden/react-native-audio-browser/commit/051895ac38f994687933171f98aae6cc31b129b7))
* **ios:** add @MainActor to PlayingStateManager ([6996955](https://github.com/radio-garden/react-native-audio-browser/commit/6996955094509dc1dc183fd0d4737a2142954bff))
* **ios:** add generation counter to prevent stale retries after reset ([37bff32](https://github.com/radio-garden/react-native-audio-browser/commit/37bff32538fdb609e0e613f1256d645583ae81a3))
* **ios:** add missing artworkCarPlayTinted parameter to constructors ([2a162ca](https://github.com/radio-garden/react-native-audio-browser/commit/2a162ca5b2b864829aabf56d18bdb6538d6afa2e))
* **ios:** add missing thread safety assertions to TrackPlayer ([c5dbf56](https://github.com/radio-garden/react-native-audio-browser/commit/c5dbf560d8992870e0e79aaee4be6bdff30ac96d))
* **ios:** add query params and fix route config priority in BrowserManager ([782e4b9](https://github.com/radio-garden/react-native-audio-browser/commit/782e4b96673c0b718319770dfc36d352fa82b6b4))
* **ios:** add Swift 6 Sendable conformance annotations ([d9bfa8a](https://github.com/radio-garden/react-native-audio-browser/commit/d9bfa8ada95103154c3678ff927a0bb8566b7a76))
* **ios:** auto-play when selecting track from CarPlay Up Next list ([31a72f6](https://github.com/radio-garden/react-native-audio-browser/commit/31a72f6d338fb854a41f46cb23a1c3f65bc2fe86))
* **ios:** deduplicate CarPlay item selection and prevent nowPlaying crash ([1aa3689](https://github.com/radio-garden/react-native-audio-browser/commit/1aa36897b44c4eeb7cc4670a975919b9d13428cc)), closes [#36](https://github.com/radio-garden/react-native-audio-browser/issues/36)
* **ios:** defer play/pause during async track loading ([3019680](https://github.com/radio-garden/react-native-audio-browser/commit/3019680a58a7a1bb934494ab8607424bf3807647)), closes [#33](https://github.com/radio-garden/react-native-audio-browser/issues/33)
* **ios:** disable BUILD_LIBRARY_FOR_DISTRIBUTION for Kingfisher ([1efe7ed](https://github.com/radio-garden/react-native-audio-browser/commit/1efe7eda8a9b69d35cce493398b959d59129f56b))
* **ios:** disambiguate PlaybackState.none from Optional.none in state machine ([c242e9b](https://github.com/radio-garden/react-native-audio-browser/commit/c242e9b95c87aae332e24acf9a61e2b8bd26b2de))
* **ios:** dispatch Nitro bridge callbacks to MainActor to prevent noexcept crashes ([6b4fe31](https://github.com/radio-garden/react-native-audio-browser/commit/6b4fe31c39eb1cbc535ad67a0cd3bcfc752474f0))
* **ios:** enable content cache on navigate to match Android behavior ([2b746b4](https://github.com/radio-garden/react-native-audio-browser/commit/2b746b4490f1ce155bdf74cc9644b8e4695ed768))
* **ios:** ensure CarPlay tabs always display with images ([eb4cb96](https://github.com/radio-garden/react-native-audio-browser/commit/eb4cb96232209a4d09e390ddb511515fe1b8cdc2))
* **ios:** ensure CarPlay UI updates run on MainActor ([b1e8de0](https://github.com/radio-garden/react-native-audio-browser/commit/b1e8de0c1ef489b1ef2acd8f584ed9c3cab75ead))
* **ios:** fire onPlaybackActiveTrackChanged when toggling favorite ([60c436e](https://github.com/radio-garden/react-native-audio-browser/commit/60c436ed3842e6257b9c857172a55b6fea051f91))
* **ios:** fix an issue preventing progress update events from being sent ([b4095e9](https://github.com/radio-garden/react-native-audio-browser/commit/b4095e99278ffc0688b0c850ee9b1588c2f909c0))
* **ios:** fix an issue with iOS where playback rate wasn't persisted between play/pause ([3e4ae37](https://github.com/radio-garden/react-native-audio-browser/commit/3e4ae3753d022592e55be168e1e6d99f2518fd47))
* **ios:** fix seekTo race condition during track loading ([8f594e8](https://github.com/radio-garden/react-native-audio-browser/commit/8f594e8cde06f2bac699d0cb202892a3c47fe0e5))
* **ios:** fix Track.copying() compilation and expand to all fields ([80e71d9](https://github.com/radio-garden/react-native-audio-browser/commit/80e71d970de1ae5b79afdcefbf3d6e1da7994ad9))
* **ios:** improve CarPlay Now Playing button state management ([b0a7795](https://github.com/radio-garden/react-native-audio-browser/commit/b0a7795c004dc43fe714f27cdcc22043fc1d7eda))
* **ios:** only increment attemptCount when retry actually fires ([5a2c30d](https://github.com/radio-garden/react-native-audio-browser/commit/5a2c30defe005344b2deab6c0b46c95b14b60cca))
* **ios:** present AVRoutePickerView on topmost view controller ([f1cd396](https://github.com/radio-garden/react-native-audio-browser/commit/f1cd396bac28733e8f4b99dcdbc43241e868cab9))
* **ios:** prevent navigation race conditions and hydrate search favorites ([84cdc56](https://github.com/radio-garden/react-native-audio-browser/commit/84cdc56a22034f6aca75f49be4063a1a6bed2a96))
* **ios:** prevent Nitro bridge memory corruption in URL transforms ([8788e86](https://github.com/radio-garden/react-native-audio-browser/commit/8788e8613c3a3203262c8062ade2bea3a6d18598))
* **ios:** prevent out-of-order NetworkMonitor dispatch ([5595ef1](https://github.com/radio-garden/react-native-audio-browser/commit/5595ef1b7c868e09fb71c502283f7cf9e8169aaf))
* **ios:** prevent stale errors and deadlock when switching tracks ([8670441](https://github.com/radio-garden/react-native-audio-browser/commit/8670441cdfb34f22d83b219e15c2f801073c52f5))
* **ios:** propagate skipTo errors in navigateTrack instead of swallowing them ([37e6363](https://github.com/radio-garden/react-native-audio-browser/commit/37e6363f4cc68f5ff0bc490d034cf90336544441))
* **ios:** remove MainActor.run wrapper causing media transform deadlock ([bfbc86b](https://github.com/radio-garden/react-native-audio-browser/commit/bfbc86b05c98a577a752d509ffa44050e52a1a6b))
* **ios:** replace withCheckedContinuation with cancellable polling in RetryManager ([03c9911](https://github.com/radio-garden/react-native-audio-browser/commit/03c99118f45e20fc3a5a34fdd41832b8effc528c))
* **ios:** resize CarPlay favorite button image to max allowed size ([0936000](https://github.com/radio-garden/react-native-audio-browser/commit/0936000223944cce477490cefe18afb35e08e573))
* **ios:** resolve MainActor isolation in SVGProcessor ([108b4dd](https://github.com/radio-garden/react-native-audio-browser/commit/108b4ddc682a37fdb5d987ce2ef7b401f3848f20))
* **ios:** resolve SF Symbol artwork before passing to JS and Kingfisher ([456d710](https://github.com/radio-garden/react-native-audio-browser/commit/456d7105725cf312b7c4a40a5bb9f42f85068733))
* **ios:** resolve Swift 6 Sendable and MainActor concurrency warnings ([d6466cc](https://github.com/radio-garden/react-native-audio-browser/commit/d6466ccb9027f59c55823feeded953e0515cb1d7))
* **ios:** send variant null instead of nil for sleep timer cleared state ([3773c9d](https://github.com/radio-garden/react-native-audio-browser/commit/3773c9d4289311ab290a3fb97751fefb607f8016))
* **ios:** skip queue re-expansion when selecting from same source ([b1476e2](https://github.com/radio-garden/react-native-audio-browser/commit/b1476e27461f9dc364e9802d21b27c188c9ee931))
* **ios:** start playback when AVPlayerItem becomes ready ([c96b5ab](https://github.com/radio-garden/react-native-audio-browser/commit/c96b5abb1aa15b814e097b37b135616802ea1466))
* **ios:** stop old player on JS runtime reload to prevent dual audio ([0710483](https://github.com/radio-garden/react-native-audio-browser/commit/0710483c145ad695c5f29a6533ca2ae58e646b6f))
* **ios:** update isPlaying for CarPlay Up Next list items ([40d9c5b](https://github.com/radio-garden/react-native-audio-browser/commit/40d9c5b70dead73272df9521299dc6da730bf636))
* **ios:** update track in player queue when favorite changes ([e8da8a3](https://github.com/radio-garden/react-native-audio-browser/commit/e8da8a32fdd2d579b8a86efdc0b197799dafbf50))
* **ios:** use initialIndex in CarPlay track selection ([ea2baf2](https://github.com/radio-garden/react-native-audio-browser/commit/ea2baf2091d68645dc1cbae0ec8dcbb06994e627))
* **ios:** use non-deprecated allowBluetoothHFP audio session option ([a776fb6](https://github.com/radio-garden/react-native-audio-browser/commit/a776fb6bc2b8df05a3641e314ebaa410909ba3cb))
* **ios:** use raw ID3 frame keys instead of non-existent AVMetadataIdentifier properties ([ffd6ff2](https://github.com/radio-garden/react-native-audio-browser/commit/ffd6ff2289a58f595e33079115e35e5cabc9ecd1))
* **ios:** widen playbackError setter access for extension files ([10cd7ef](https://github.com/radio-garden/react-native-audio-browser/commit/10cd7efe5fcf3785ea2bb040fa2fd23bb610c4d3))
* sync nitrogen and nitro-modules to 0.34.1 ([e7ddb89](https://github.com/radio-garden/react-native-audio-browser/commit/e7ddb89481a59e82e1c3bb67a37b76861fc9c8a9))
* **ts:** correct event subscription API usage ([64e5375](https://github.com/radio-garden/react-native-audio-browser/commit/64e5375f06ea333e242dc36716c0ca066d70b149))
* **ts:** handle eventKey in useNativeUpdatedValue effect ([7fd4882](https://github.com/radio-garden/react-native-audio-browser/commit/7fd488206696a0fd7170e90ead835e2cb624788e))
* use updateSegmentCounts return value in tail wildcard branch ([e985fe2](https://github.com/radio-garden/react-native-audio-browser/commit/e985fe292ad063764f0da30ef06a7230553b772c)), closes [#27](https://github.com/radio-garden/react-native-audio-browser/issues/27)
* **web:** adjust currentIndex when removing tracks from playlist ([32e7282](https://github.com/radio-garden/react-native-audio-browser/commit/32e7282d5d51879b671150dffa884fb5029ffe1b))
* **web:** align PlayingState, progress updates, load(), and setQueue() with Android ([d770860](https://github.com/radio-garden/react-native-audio-browser/commit/d770860bc07c9c1f7ba0249cd8138e6bd0bc06dc))
* **web:** await response.json() so parse errors are caught by try/catch ([2b4aa6d](https://github.com/radio-garden/react-native-audio-browser/commit/2b4aa6da436f09e711dc498325fcc376d95d16ba))
* **web:** compare error state by code and message instead of reference ([89aeaa7](https://github.com/radio-garden/react-native-audio-browser/commit/89aeaa769f514e121ed76e72699e57ce17cbad95))
* **web:** fix NullSentinel typo in OptionsManager error message ([73a5b4f](https://github.com/radio-garden/react-native-audio-browser/commit/73a5b4faa1d64bf7d6c61794f83e7c5d550ab2aa))
* **web:** fix PlaylistPlayer index management and allow moving current track ([3a43dc1](https://github.com/radio-garden/react-native-audio-browser/commit/3a43dc15eb4922c77ab89290aef7af21a4afbadf))
* **web:** include description, mediaId, and genre in now playing metadata ([6cdff45](https://github.com/radio-garden/react-native-audio-browser/commit/6cdff458dd60fa29a25b1d2983660b5f70e33494))
* **web:** keep current track on stop so play() can resume ([eeb5b1b](https://github.com/radio-garden/react-native-audio-browser/commit/eeb5b1b00772c8369ff97bbe8d45dcdd8483aff5))
* **web:** remove duplicate play() call when loading via goToIndex() ([f6efa23](https://github.com/radio-garden/react-native-audio-browser/commit/f6efa230bb55688f283b9940476bf7606abd2d5c))
* **web:** report actual buffered progress instead of hardcoded zero ([ccd0ae9](https://github.com/radio-garden/react-native-audio-browser/commit/ccd0ae93939fda052b6200dfd36adafcff12ebd0))
* **web:** route load errors through state setter for consistency ([0439289](https://github.com/radio-garden/react-native-audio-browser/commit/0439289649222f9f59a267b5f774ff1df3d4e7d4))
* **web:** use handleNavigationError in navigate() catch block ([ccd4085](https://github.com/radio-garden/react-native-audio-browser/commit/ccd4085039da5a752bbbca352767d16c2b902aa2))
* **web:** use resolveSearchContent for search query expansion in playback ([2770573](https://github.com/radio-garden/react-native-audio-browser/commit/2770573a9039c3fa18acf84b5a75ae0b2adf2535))

### Performance Improvements

* **android:** cache resolved content for faster tab switching and back navigation ([178ebd5](https://github.com/radio-garden/react-native-audio-browser/commit/178ebd5020ee0acfba3be89a873fa59185dbc575))
* **ios:** cancel in-flight artwork loads on track change ([cdd123f](https://github.com/radio-garden/react-native-audio-browser/commit/cdd123fdf737f1f24d570316d4e174200869a0e3))
* **ios:** fix UI freeze when switching tracks ([d62cf36](https://github.com/radio-garden/react-native-audio-browser/commit/d62cf3611f95223095fb5792d0da1a5d7a981467))
* **ios:** lazy load CarPlay tab content for faster UI display ([8cf6cf1](https://github.com/radio-garden/react-native-audio-browser/commit/8cf6cf11b2cd8b9552256420c9e603d2d55750b1))
* **ios:** remove hot-path debug logging from NowPlayingInfoController.performUpdate() ([956ac95](https://github.com/radio-garden/react-native-audio-browser/commit/956ac9537429ff35d750eae4294a9af22b7d6846))
* **ios:** use O(1) doubly-linked list for LRUCache ([8fe496e](https://github.com/radio-garden/react-native-audio-browser/commit/8fe496ec291262785e880f94a72d4bf720772907))

### Code Refactors

* **android:** add default artwork size for notifications ([7d231e4](https://github.com/radio-garden/react-native-audio-browser/commit/7d231e4683fc1fa68f1940f181d53a8175720705))
* **android:** adopt PlayerCapabilities struct for capability checks ([28bd8f6](https://github.com/radio-garden/react-native-audio-browser/commit/28bd8f6501e09819be7820e8a56ee8cc2333ea93))
* **android:** consolidate path utilities in BrowserPathHelper ([50225a1](https://github.com/radio-garden/react-native-audio-browser/commit/50225a177799386f27588542979c25c29f57d9aa))
* **android:** eliminate custom Track model in favor of direct Nitro types ([23c3585](https://github.com/radio-garden/react-native-audio-browser/commit/23c3585bf73d93a04d3a250fc62c41290968ab42))
* **android:** extract MediaSession callback and playing state logic ([570126d](https://github.com/radio-garden/react-native-audio-browser/commit/570126d42d6d61bc16db655b7c46f49fa1be0f64))
* **android:** improve callback clarity in AudioBrowser ([8375821](https://github.com/radio-garden/react-native-audio-browser/commit/83758218c737729e940642d34e45cd4ab1335968))
* **android:** improve playback state persistence and caching ([ffb56ef](https://github.com/radio-garden/react-native-audio-browser/commit/ffb56efd1c9f40b75e57687ee9dedbddf2d752b5))
* **android:** improve rating system with bidirectional conversion ([136e208](https://github.com/radio-garden/react-native-audio-browser/commit/136e2081b097c4502b8e24f833adac70b46e77b7))
* **android:** inline audio attributes setup and add clarity comment ([cbe70b9](https://github.com/radio-garden/react-native-audio-browser/commit/cbe70b9f0ca7d19e5241fc618f2a0f282489887b))
* **android:** inline audio offload configuration in setup method ([21e9eea](https://github.com/radio-garden/react-native-audio-browser/commit/21e9eea03a3f24ecfc2606a26d4921f22f997372))
* **android:** inline cache initialization into Player class ([7e91ac8](https://github.com/radio-garden/react-native-audio-browser/commit/7e91ac86dc4897f7e2cb8869226a564cd0e56f91))
* **android:** inline isBrowsable check in searchPlayable ([9fae228](https://github.com/radio-garden/react-native-audio-browser/commit/9fae228954621c3030cf0d94084f9181cb520f38))
* **android:** inline SearchParams construction ([6595491](https://github.com/radio-garden/react-native-audio-browser/commit/6595491384eafc20fa0d60ef7122a2734075cff4))
* **android:** migrate from TrackPlayer to AudioBrowser package structure ([1e308bb](https://github.com/radio-garden/react-native-audio-browser/commit/1e308bb8851367e07161252f5d8890fae32d27e3))
* **android:** move Player class to dedicated player package ([2bf6048](https://github.com/radio-garden/react-native-audio-browser/commit/2bf604851a963a892330b4ba8ace1c21f0e91d7b))
* **android:** remove intermediate AudioContentType enum wrapper ([3b569bd](https://github.com/radio-garden/react-native-audio-browser/commit/3b569bd83f7fee8dd9d34ec18a31b6ae1539b3fb))
* **android:** remove NullSentinel in favor of Nitro's NullType ([989ee87](https://github.com/radio-garden/react-native-audio-browser/commit/989ee87a814204e9aa7177ea60ccff00cc3262dc))
* **android:** remove redundant AudioBrowser prefixes from class names ([c365b6e](https://github.com/radio-garden/react-native-audio-browser/commit/c365b6e57f9d98dd7b19fdee90bd9b693c6991ef))
* **android:** remove SVG tinting from artwork loading ([e16b1e7](https://github.com/radio-garden/react-native-audio-browser/commit/e16b1e7a89755a0d49fd8b72e3ca61ca0d5d99df))
* **android:** remove unused CacheConfig data class ([b1c7db8](https://github.com/radio-garden/react-native-audio-browser/commit/b1c7db892d97bd3ceb806fb37a35c38c99d2e032))
* **android:** remove unused HeadlessJsMediaService abstract class ([1f94579](https://github.com/radio-garden/react-native-audio-browser/commit/1f945798044ac9f5e0c7be06f53aeb5ac8bce4c1))
* **android:** remove unused toNitro method from AudioContentType enum ([b5e5f68](https://github.com/radio-garden/react-native-audio-browser/commit/b5e5f686f0ad955098698918930360953489c243))
* **android:** rename and move MediaSessionManager to player package ([6f95b1a](https://github.com/radio-garden/react-native-audio-browser/commit/6f95b1ae998c54984ee764c467fca1d93841de13))
* **android:** rename ContextualUrlHelper.normalize to stripTrackId ([d1ecac8](https://github.com/radio-garden/react-native-audio-browser/commit/d1ecac89aca34f25ea8902459136a6a3cbbeb87c))
* **android:** rename TrackFactory methods and clean up imports ([2d97c4c](https://github.com/radio-garden/react-native-audio-browser/commit/2d97c4c0e41bc7e424e43cba036de1669986c8f4))
* **android:** replace custom events with direct Nitro types ([dbbea41](https://github.com/radio-garden/react-native-audio-browser/commit/dbbea41916e98a1ba95b16bfb913ef856f9be292))
* **android:** replace custom model classes with direct Nitro types ([9d8e36d](https://github.com/radio-garden/react-native-audio-browser/commit/9d8e36d08e023dc1bf9a586fd779c4d379e4cbb9))
* **android:** simplify DynamicLoadControl and reduce log noise ([ad9d56d](https://github.com/radio-garden/react-native-audio-browser/commit/ad9d56d61142511001659066b9d3eb6f8927cfd6))
* **android:** simplify MediaFactory to use automatic media source detection ([0374c09](https://github.com/radio-garden/react-native-audio-browser/commit/0374c09247fc60b27b39b1377064859ae4df9287))
* **android:** simplify notification URI scheme to audiobrowser://notification ([0a3b6eb](https://github.com/radio-garden/react-native-audio-browser/commit/0a3b6eb3b04a8ce70ca67d045c076d0da72f1d61))
* **android:** unify content sources into route-based system ([1ae5974](https://github.com/radio-garden/react-native-audio-browser/commit/1ae5974833bc710eb952e53fe2848d7b7a718193))
* **android:** update playback state API implementation ([574487d](https://github.com/radio-garden/react-native-audio-browser/commit/574487d0ef94eec756cd1996b2ab7397d584b876))
* **android:** update PlayerUpdateOptions to use NullSentinel types ([b6a659e](https://github.com/radio-garden/react-native-audio-browser/commit/b6a659e03f93d8ead43cd4c80f684c63e31da9db))
* **android:** update TrackFactory to use browser track format ([357833a](https://github.com/radio-garden/react-native-audio-browser/commit/357833a8a0f52c1f9bb52a514d72228e932e9aee))
* **android:** use DefaultMediaSourceFactory for automatic format detection ([03761f9](https://github.com/radio-garden/react-native-audio-browser/commit/03761f9cbf568be967de4bcfd59f7e50cc4c69e6))
* **android:** use ExoPlayer listener for repeat mode change events ([14cad8e](https://github.com/radio-garden/react-native-audio-browser/commit/14cad8e4839b0fac6fc9ea18a55c87f87a3f3b92))
* bring back isLiveStream ([70de21e](https://github.com/radio-garden/react-native-audio-browser/commit/70de21e5c469ca985c22ed9993562e532684fb66))
* consolidate ESLint config and disable annoying rules ([c26edb5](https://github.com/radio-garden/react-native-audio-browser/commit/c26edb5de3ba411d695c85787d9828c2137f2162))
* delete types ([8a49c3e](https://github.com/radio-garden/react-native-audio-browser/commit/8a49c3ec894d710d3038405a23ce66144c9821ae))
* **docs:** extract shared base-name logic and convert plugin to TypeScript ([9ac31c2](https://github.com/radio-garden/react-native-audio-browser/commit/9ac31c252a2ec0cd7f08be25b38da516212a8a33))
* **docs:** share prefix regex between sidebar scripts ([55aaa36](https://github.com/radio-garden/react-native-audio-browser/commit/55aaa36105d0611ea9e056494b163126ef5b7f5c))
* **example:** adapt to browser track types and clean up structure ([f855aab](https://github.com/radio-garden/react-native-audio-browser/commit/f855aabda4e2e5d0cccc31665f721f39a1a341c3))
* **example:** clean up component code and simplify handlers ([78ca34d](https://github.com/radio-garden/react-native-audio-browser/commit/78ca34d604a882b356dc86d9e1d4cf258c12bf0e))
* **example:** extract browser history into useBrowserHistory hook ([533bb4b](https://github.com/radio-garden/react-native-audio-browser/commit/533bb4bd9466f9bff9e751f8a6f66a8a4d0f3703))
* **example:** extract MiniPlayer component from BrowserScreen ([8633656](https://github.com/radio-garden/react-native-audio-browser/commit/863365613fe87de3d79646121d805d1e7a4e5094))
* **example:** improve TrackListItem conditional rendering ([2be892f](https://github.com/radio-garden/react-native-audio-browser/commit/2be892f7cdbc225a112434ba283623699573ab28))
* **example:** inline track data and remove external JSON file ([35753fa](https://github.com/radio-garden/react-native-audio-browser/commit/35753fab523893d53fef5f0a7a0dfd5550c57685))
* **example:** move track artwork to left side with placeholder ([4aef21b](https://github.com/radio-garden/react-native-audio-browser/commit/4aef21b84ade82f71079988145794734832fab5d))
* **example:** refactor structure of the example app to allow for more examples ([6a67c16](https://github.com/radio-garden/react-native-audio-browser/commit/6a67c16fdabdbdf5835556e25ad653a94a28d712))
* **example:** remove redundant capabilities from updateOptions ([ef5f7ea](https://github.com/radio-garden/react-native-audio-browser/commit/ef5f7eab22bdba93fc35a2b1009918dd87ffce6e))
* **example:** remove unnecessary void operators from navigate calls ([8dc38d2](https://github.com/radio-garden/react-native-audio-browser/commit/8dc38d29bcbd3522c5f4a6f0ba64f37c3998281d))
* **example:** remove unused equalizer state and UI ([2883ed0](https://github.com/radio-garden/react-native-audio-browser/commit/2883ed0b48b95092bed6523425259db3d726e55f))
* **example:** replace player example with browser-focused UI ([8e04dd7](https://github.com/radio-garden/react-native-audio-browser/commit/8e04dd7b861b666328db16ec06761f85dd426e90))
* **example:** simplify package identifiers to com.example.audiobrowser ([157c640](https://github.com/radio-garden/react-native-audio-browser/commit/157c64035a22630fbd32e2a45d8617c06cb1d0cd))
* **example:** use artworkSource for track list images ([a79b6ce](https://github.com/radio-garden/react-native-audio-browser/commit/a79b6ce502df189c4907b1eaa88941ee59560464))
* **example:** use useFormattedNavigationError for error display ([f5d5442](https://github.com/radio-garden/react-native-audio-browser/commit/f5d5442371031e5bfe91a6435c046b4ff648587a))
* improve playback state API naming clarity ([51161c8](https://github.com/radio-garden/react-native-audio-browser/commit/51161c89a0127a0aed004be1b14e7c76a58b75d4))
* improve repeat mode event callback typing and assignment ([c629d02](https://github.com/radio-garden/react-native-audio-browser/commit/c629d026de9b37202f7dfee818968f034a0b01f7))
* introduce NativeUpdatedValue and LazyNativeEmitter for event handling ([2446e15](https://github.com/radio-garden/react-native-audio-browser/commit/2446e1530ab423d5a4fd39201788c7ecaf0f1b06))
* **ios:** add Track.copying() to replace fragile 18-field copy pattern ([3fe9c4e](https://github.com/radio-garden/react-native-audio-browser/commit/3fe9c4ec9aad6a6fa1af03a3133c7d0d93719a00))
* **ios:** adopt MainActor isolation for concurrency safety ([3c20f61](https://github.com/radio-garden/react-native-audio-browser/commit/3c20f61b3a0e768299f282192b4692a06712c4a5))
* **ios:** change CarPlay playback rate button to cycle through rates ([6472ddd](https://github.com/radio-garden/react-native-audio-browser/commit/6472ddd51122debc10c33e85dbcf671d0365b87d))
* **ios:** consolidate artwork image loading into ArtworkImageFetcher ([514c7e3](https://github.com/radio-garden/react-native-audio-browser/commit/514c7e332831da26cd63c5ea1bc056852b183973))
* **ios:** derive Now Playing artwork size from screen dimensions ([36ca833](https://github.com/radio-garden/react-native-audio-browser/commit/36ca833f3edfcce5cf0c4c049b0cf3aaf14bcb45))
* **ios:** extract CarPlayImageLoader, CarPlayNowPlayingManager, and CarPlayArtworkResolver from CarPlayController ([4332d55](https://github.com/radio-garden/react-native-audio-browser/commit/4332d557df8769d22fe2d0373c701c25cbb0d580))
* **ios:** extract CarPlayListItemFactory and improve listener cleanup ([76bd7ff](https://github.com/radio-garden/react-native-audio-browser/commit/76bd7ff55eb1ecf30b68e102eb42eea9c464ac7d))
* **ios:** extract MediaLoader, NowPlayingUpdater, and LoadSeekCoordinator from TrackPlayer ([8c597b0](https://github.com/radio-garden/react-native-audio-browser/commit/8c597b07fdc1ca204fd1957bf9e28e3abe89d0e2))
* **ios:** extract PlaybackCoordinator from TrackPlayer ([c37d870](https://github.com/radio-garden/react-native-audio-browser/commit/c37d87096ccfd87190cfeb856de6c0820b345338))
* **ios:** extract QueueManager from TrackPlayer ([d01ce51](https://github.com/radio-garden/react-native-audio-browser/commit/d01ce5114b1ad978759deb5364e6bf507e175cad))
* **ios:** extract TrackSelector with protocol-based testability ([b69e695](https://github.com/radio-garden/react-native-audio-browser/commit/b69e695d7ef9266d24605bad9caafefb37c74129))
* **ios:** extract URL resolution from BrowserManager and deduplicate ([f828d7a](https://github.com/radio-garden/react-native-audio-browser/commit/f828d7acefb0ac913341a46571a8fe6d9cadabed))
* **ios:** let Kingfisher handle local file artwork loading ([41ecc78](https://github.com/radio-garden/react-native-audio-browser/commit/41ecc784505910c8c20f3187247d4ffec6cc9e03))
* **ios:** make all four observers @MainActor and fix seekTo completion threading ([a82214a](https://github.com/radio-garden/react-native-audio-browser/commit/a82214aebc0d1f982947499d7334dcbe601dcaa8))
* **ios:** make BrowserManager @MainActor instead of [@unchecked](https://github.com/unchecked) Sendable ([79b5d14](https://github.com/radio-garden/react-native-audio-browser/commit/79b5d14738461d2137ed148a9456a69bec388c89))
* **ios:** make NowPlayingInfoController @MainActor ([f2621fa](https://github.com/radio-garden/react-native-audio-browser/commit/f2621fa1db4433beb96c20f404a13bba379295d4))
* **ios:** make SleepTimerManager and PlaybackProgressUpdateManager @MainActor ([2bb187a](https://github.com/radio-garden/react-native-audio-browser/commit/2bb187aae36dcf986448d6dfde5b6d7a241f02c6))
* **ios:** migrate observers to block-based KVO ([356eb52](https://github.com/radio-garden/react-native-audio-browser/commit/356eb52250d61d62dcbc04527a36525e5d1fc478))
* **ios:** move MainActor dispatch from TrackPlayer into observers ([1cfeaa7](https://github.com/radio-garden/react-native-audio-browser/commit/1cfeaa7a0c3744365a25a1f72419197634d98997))
* **ios:** remove debug logging for artwork size requests ([b955b97](https://github.com/radio-garden/react-native-audio-browser/commit/b955b976b841d1e786f9515768cd664c7025dbd4))
* **ios:** remove nonisolated(unsafe) from browserManager ([d1955f8](https://github.com/radio-garden/react-native-audio-browser/commit/d1955f85c3c1cee60ab629705d9cfa2a97d57298))
* **ios:** remove unused icon field from JsonTrack models ([4fc71ef](https://github.com/radio-garden/react-native-audio-browser/commit/4fc71efad36e1995c20208502165966defb58e9a))
* **ios:** remove unused onExternalContentChanged callback ([58900b5](https://github.com/radio-garden/react-native-audio-browser/commit/58900b50812d80c609eab195a6f51f0efc17845d))
* **ios:** rename setTrack to replace and remove silent guard ([89d3d60](https://github.com/radio-garden/react-native-audio-browser/commit/89d3d60860df994a4c814c77e1bc549f2ffec56d))
* **ios:** replace callback hijacking with multi-listener emitter system ([7fd3d7b](https://github.com/radio-garden/react-native-audio-browser/commit/7fd3d7b517329ef5b530bd82e8f2f8764cd49204))
* **ios:** replace debug prints with os.log in HybridAudioBrowser ([e1b4227](https://github.com/radio-garden/react-native-audio-browser/commit/e1b4227a60f6e2dea59dff615f1b9dbebffceeff))
* **ios:** replace didSet state management with explicit state machine ([42bb2a7](https://github.com/radio-garden/react-native-audio-browser/commit/42bb2a75a8b0f2337cbae43814b7a8466e21bcf8))
* **ios:** simplify NowPlayingInfoController to serial dispatch queue ([10e2dc1](https://github.com/radio-garden/react-native-audio-browser/commit/10e2dc1b672fb68e1c97633cc8f4c453274724ca))
* **ios:** switch from Kingfisher to SDWebImage for CarPlay images ([26a5601](https://github.com/radio-garden/react-native-audio-browser/commit/26a5601bcede0631b9a051d156475fa2b800b37c))
* **ios:** use Kingfisher for artwork loading with async/await ([bc97e6a](https://github.com/radio-garden/react-native-audio-browser/commit/bc97e6a4b54402f39799a1feae825bd40431cd82))
* **ios:** use modern CMTime initializer syntax ([a7f9307](https://github.com/radio-garden/react-native-audio-browser/commit/a7f93076c55323024e5d78ec6b3d9d7e21cbfd3c))
* **ios:** use OnceValue async primitive for CarPlay initialization ([2d7cc72](https://github.com/radio-garden/react-native-audio-browser/commit/2d7cc722bee0c27d02a7bedf066471a7e3d2b458))
* merge AudioPlayer into AudioBrowser ([e8697fe](https://github.com/radio-garden/react-native-audio-browser/commit/e8697fe317d4ec2b6e85ddafacf917660ade6e3c))
* remove intermediate PlayerCapability enum wrapper and extend Nitro Capability ([23f4307](https://github.com/radio-garden/react-native-audio-browser/commit/23f4307f02b568f7723a3a0bd9e34021e474915b))
* remove legacy Android Auto media provider ([2531a1f](https://github.com/radio-garden/react-native-audio-browser/commit/2531a1f63f37d126982ffe74eb1f4dc06399bd8f))
* remove metadata helpers and update functions ([49dd1db](https://github.com/radio-garden/react-native-audio-browser/commit/49dd1db5ced28521d9c4ce4af62085adaa21e33a))
* remove playable field from Track types ([e45756c](https://github.com/radio-garden/react-native-audio-browser/commit/e45756c5b90ab1d587618deef9895005fb84ad85))
* remove unused dislike and bookmark remote commands ([09e0f44](https://github.com/radio-garden/react-native-audio-browser/commit/09e0f44bc998c62f895423b0f48fede97dc335e6))
* remove unused PlaybackActiveTrackEvent interface ([eda0622](https://github.com/radio-garden/react-native-audio-browser/commit/eda0622f5478b3b5c76309eb23bb99533dc69382))
* rename native module export to nativeAudioBrowser ([d0ba4f3](https://github.com/radio-garden/react-native-audio-browser/commit/d0ba4f303f575581b419aedb721a74726db848c9))
* rename project from ReactNativeAudioBrowser to AudioBrowser ([e42e1c0](https://github.com/radio-garden/react-native-audio-browser/commit/e42e1c037763f7a166b93c4239bcd99cdd616b0d))
* replace capabilities array with PlayerCapabilities struct ([d573391](https://github.com/radio-garden/react-native-audio-browser/commit/d5733914e0040aeafbdaebd5d3217c77060c3ade))
* replace play enum with singleTrack boolean ([5985169](https://github.com/radio-garden/react-native-audio-browser/commit/59851699ef908adaec136639a7e785c4d1969ad7))
* simplify metadata event API with direct types ([ca09728](https://github.com/radio-garden/react-native-audio-browser/commit/ca097285ee86aed21e7fc6720c2758fa1f1b2c5d))
* **ts:** extract exports to AudioBrowser module file ([985bb12](https://github.com/radio-garden/react-native-audio-browser/commit/985bb129c39900d8835d1f82513f760c36176102))
* **ts:** move favorite event types to favorites feature ([2c8a37e](https://github.com/radio-garden/react-native-audio-browser/commit/2c8a37e3eac2c77c2ff03e8f3855fee245ed3e77))
* **ts:** move native types to internal module ([697b0a7](https://github.com/radio-garden/react-native-audio-browser/commit/697b0a7d2c755c24499b0751d6bf481241c53492))
* **ts:** remove NullSentinel workaround from updateOptions ([44b70a5](https://github.com/radio-garden/react-native-audio-browser/commit/44b70a53b2bfeb7ad85008fe5e052445d2b2b16c))
* **ts:** remove unused Browser type ([c2387c8](https://github.com/radio-garden/react-native-audio-browser/commit/c2387c83ad3b34ad818041daf295e1bc0d96c88d))
* **ts:** remove unused BrowserItem import ([d05b89c](https://github.com/radio-garden/react-native-audio-browser/commit/d05b89c8c8feda147ff335e2a396e5d5b0532f73))
* **ts:** reorder Track interface fields ([6691184](https://github.com/radio-garden/react-native-audio-browser/commit/6691184bee88840f2db622b0c2fb84e11d184991))
* **ts:** reorganize features into playback, player, and queue subdirectories ([e7256a0](https://github.com/radio-garden/react-native-audio-browser/commit/e7256a0ab79beddf24122206bf4c94eef2bb31cd))
* **ts:** start moving to browser track types ([398d570](https://github.com/radio-garden/react-native-audio-browser/commit/398d570919f8330ed8b2599d7da4dd3a3bbeac7c))
* **ts:** unify useDebug and useDebugMetadata into single hook ([621a1d5](https://github.com/radio-garden/react-native-audio-browser/commit/621a1d5bd0d13769042c2bb80cfb40306126eb9f))
* **ts:** update useDebug to use simplified metadata event API ([72301fe](https://github.com/radio-garden/react-native-audio-browser/commit/72301fe005a43c17fe6079aaca113a35f6cda506))
* use params object for formatNavigationError callback ([5b29269](https://github.com/radio-garden/react-native-audio-browser/commit/5b2926983cb022e2172e6fc858859dccd89af45f))
* **web:** remove as const assertions from State values ([7f0b8df](https://github.com/radio-garden/react-native-audio-browser/commit/7f0b8df21d4020bf7eb2c300da083983fcc2e76a))
* **web:** replace non-null assertions with runtime checks ([050f39f](https://github.com/radio-garden/react-native-audio-browser/commit/050f39fd0ad7ef5883234a39df16c43eb0d21f3b))

### Documentation

* add alpha notice to README ([3c62871](https://github.com/radio-garden/react-native-audio-browser/commit/3c628714b93d61d08c15fd72f0143645746e1354))
* add API reference landing page ([af840cf](https://github.com/radio-garden/react-native-audio-browser/commit/af840cf61eb5720281227ec451e97898da3969f9))
* add future ideas for animated artwork and extensible Now Playing buttons ([a3738f2](https://github.com/radio-garden/react-native-audio-browser/commit/a3738f2aedadf67478af07dd849619cc5d86c498))
* add future ideas for CarPlay and localization ([3648a0b](https://github.com/radio-garden/react-native-audio-browser/commit/3648a0b00965c331b274153209b5d29cd1aecfb3))
* add mermaid diagrams and Basic Usage guide ([07648a5](https://github.com/radio-garden/react-native-audio-browser/commit/07648a5ddcaef670217f39a06e79d44c93b8daef))
* add TODO file for future improvements ([8ffccd4](https://github.com/radio-garden/react-native-audio-browser/commit/8ffccd4f4adee55769d6039b1b84ecb791185a43))
* add TODO for Android Auto cold start issue ([8e7c01c](https://github.com/radio-garden/react-native-audio-browser/commit/8e7c01c691df9433cc75de89f294b1f476b653e2))
* add TODO for MediaSession search implementation ([a1265ea](https://github.com/radio-garden/react-native-audio-browser/commit/a1265ea4bad357023d9f8934098d094a41a2b199))
* add TypeDoc API generation and new guide pages ([69756d8](https://github.com/radio-garden/react-native-audio-browser/commit/69756d8d7df4e08bbfc3ad6d28d367999df84e92))
* add TypeDoc configuration file ([5883b83](https://github.com/radio-garden/react-native-audio-browser/commit/5883b83ba884698c2fe2814fc1bf1717ad528e53))
* add VitePress documentation site ([74185e2](https://github.com/radio-garden/react-native-audio-browser/commit/74185e2692e5f6a9f7c7858cba7da29ae2e60f22))
* **ai:** add Android build command ([9bdb836](https://github.com/radio-garden/react-native-audio-browser/commit/9bdb8369ac2c30be3435ddfff12b444019ac91e8))
* **ai:** add breaking changes policy for alpha product ([05ab655](https://github.com/radio-garden/react-native-audio-browser/commit/05ab6556f67b6505ebda3ce50f2f5cb50b643e49))
* **ai:** add codegen build instructions ([c5e2bdd](https://github.com/radio-garden/react-native-audio-browser/commit/c5e2bddb3e5856205f5c526bb82392500fc0909d))
* **ai:** add comprehensive Nitro documentation for AI assistance ([b027fcf](https://github.com/radio-garden/react-native-audio-browser/commit/b027fcf28f2a097b63309ca5ae565bbd95bb3d66))
* **ai:** add Kotlin import style guidelines ([baee46d](https://github.com/radio-garden/react-native-audio-browser/commit/baee46d28aec9c9594646c7bfa8c8986032a89e1))
* **ai:** add todo commit type to commit command ([a377d64](https://github.com/radio-garden/react-native-audio-browser/commit/a377d64a09473b8eb7e45fc62cb7283ffad93058))
* **ai:** update android architecture documentation ([f0c52a9](https://github.com/radio-garden/react-native-audio-browser/commit/f0c52a9898bd45afa084c519c80926490ab1d1ba))
* **ai:** update iOS architecture diagram and documentation ([5e09881](https://github.com/radio-garden/react-native-audio-browser/commit/5e098815e4fca209a954a4f5f8a1f47403d3f750))
* **android:** add architecture overview and system diagram ([18a719b](https://github.com/radio-garden/react-native-audio-browser/commit/18a719b5849bf2bb9084d2c5f6e0adc2fe2b7a65))
* **android:** add TODO for proper cache implementation ([c09b8f7](https://github.com/radio-garden/react-native-audio-browser/commit/c09b8f7e78082f08e8e5c4329d4d341f649e9baf))
* **android:** update architecture diagram to reflect current codebase ([43d7e49](https://github.com/radio-garden/react-native-audio-browser/commit/43d7e4909ba5844247d28c4777bc6c0a4bb18058))
* **android:** update architecture diagram with caching system ([e6f69e0](https://github.com/radio-garden/react-native-audio-browser/commit/e6f69e074ac623feea6df5981967884ff1f5dc5e))
* **example:** add troubleshooting hint to android:dhu script ([501ccc5](https://github.com/radio-garden/react-native-audio-browser/commit/501ccc524e36950e531df5832c7bce52558bb56e))
* **ios:** add iOS development guide with architecture diagram ([645fb15](https://github.com/radio-garden/react-native-audio-browser/commit/645fb15be464503f7c0f37d1b1061de22985e3bd))
* **ios:** clarify equalizer methods are unsupported no-ops ([e60d8bc](https://github.com/radio-garden/react-native-audio-browser/commit/e60d8bcdc8b26210e178b6cc678fd8cf7be6a40b))
* **ios:** move architecture diagram to separate ARCHITECTURE.md file ([d71c5c1](https://github.com/radio-garden/react-native-audio-browser/commit/d71c5c1620d04724f0239394bf9da4b1f2a88e36))
* **ios:** update architecture diagram and file tree ([53cbcc9](https://github.com/radio-garden/react-native-audio-browser/commit/53cbcc9aefa16beaaa383e4bf11033257c64db3f))
* **ios:** update architecture diagram for QueueManager and state machine ([8484788](https://github.com/radio-garden/react-native-audio-browser/commit/848478817746a4ed56daa7bd8fc08d17c768f8ab))
* mark CarPlay as available ([df7ba58](https://github.com/radio-garden/react-native-audio-browser/commit/df7ba583f545ec5a121cf5e65cc01e81e8260729))
* remove dual browsable/playable item note ([a56fa13](https://github.com/radio-garden/react-native-audio-browser/commit/a56fa13355f75f38e8a503311b464e20c822e8f0))
* remove implemented items from FUTURE.md ([891e9cf](https://github.com/radio-garden/react-native-audio-browser/commit/891e9cfad3042a92c131dc8dd27751c0dbb1c7b1))
* remove outdated README content for alpha phase ([43acec8](https://github.com/radio-garden/react-native-audio-browser/commit/43acec8b149fb00bcf55155e7c0abdf942a162bb))
* simplify API landing page ([bd76a15](https://github.com/radio-garden/react-native-audio-browser/commit/bd76a1554d98a7fd63f7dad3c687f23840656a2e))
* **ts:** add [@see](https://github.com/see) links to search and retry functions ([3c40df5](https://github.com/radio-garden/react-native-audio-browser/commit/3c40df52264eabab51e5bfec95b56420776801c7))
* **ts:** add documentation for browser configuration types ([0b3fe46](https://github.com/radio-garden/react-native-audio-browser/commit/0b3fe464fec9d5e25ab07b7aac0d9ae4173f6d02))
* **ts:** add JSDoc to RequestConfig.path property ([62b5134](https://github.com/radio-garden/react-native-audio-browser/commit/62b513436c14f4f66adc0d96bbd06ae1638a121f))
* **ts:** clarify CarPlay Now Playing buttons configuration ([9a47539](https://github.com/radio-garden/react-native-audio-browser/commit/9a4753933edb5d46f914586af37f82c0fe7d49da))
* **ts:** document sf: artwork format for iOS SF Symbols ([5490f5f](https://github.com/radio-garden/react-native-audio-browser/commit/5490f5f60942df6b01cfa362a6665fe14a7c28f1))
* **ts:** fix typo in Track.artworkSource example ([0925afb](https://github.com/radio-garden/react-native-audio-browser/commit/0925afb2d54f72a9e27434b21a8b1cca7e1e16b9))
* **ts:** improve Track interface field documentation ([1df59d7](https://github.com/radio-garden/react-native-audio-browser/commit/1df59d7c0269a3a89f00a97317f9bcee016d5b13))
* update TODO with completed search features and refactoring tasks ([2012cff](https://github.com/radio-garden/react-native-audio-browser/commit/2012cff4634a33cf75954f7dc50c0af032485504))

### Other changes

* add mise configuration for Node.js version management ([77a342c](https://github.com/radio-garden/react-native-audio-browser/commit/77a342c0a36e4fd152c7a6473f7a977b2322ea9c))
* add VS Code workspace settings for oxfmt ([75dad59](https://github.com/radio-garden/react-native-audio-browser/commit/75dad593eb20547a710b803574709a511abdbca8))
* **ai:** add Claude Code configuration and commands ([4a54eec](https://github.com/radio-garden/react-native-audio-browser/commit/4a54eec66cb957974a4edbd5c9d03f60b1a769d0))
* **ai:** add slash command for idiomatic Kotlin refactoring ([c2c9c92](https://github.com/radio-garden/react-native-audio-browser/commit/c2c9c92f48c18ed5639f27f610b826bae5bce52e))
* **ai:** add slash command for referencing staged changes ([e9715ec](https://github.com/radio-garden/react-native-audio-browser/commit/e9715ec9ac5e0438b242ae9044f2caa53d4d9234))
* **ai:** remove types over interfaces guideline ([2ee38dc](https://github.com/radio-garden/react-native-audio-browser/commit/2ee38dc0ae7a6a03a78c2d0c703095da0a6754ff))
* **ai:** reorganize slash commands with platform prefix naming ([cb06162](https://github.com/radio-garden/react-native-audio-browser/commit/cb0616234d2884864641bab17b8c5b410e201ee6))
* **android:** add TODOs for search support in MediaSession ([00328e3](https://github.com/radio-garden/react-native-audio-browser/commit/00328e396eb9878fd86b5ae794498f2d38afca10))
* **build:** add Nitro generated files for cross-platform bindings ([9771c1d](https://github.com/radio-garden/react-native-audio-browser/commit/9771c1daa2e6dafe643e0a1e7d08cc9865360a9b))
* **build:** standardize development workflow and tooling ([b4477b5](https://github.com/radio-garden/react-native-audio-browser/commit/b4477b59292c22afec82a590fe3bf131ad7ea05c))
* **ci:** add nightly schedule for next prereleases ([8aca0bc](https://github.com/radio-garden/react-native-audio-browser/commit/8aca0bc4f8e541bfc34cd9d49d1af8b2f4088030))
* **ci:** upgrade to Node 24, fix corepack ordering, drop NPM_TOKEN ([fc2afc7](https://github.com/radio-garden/react-native-audio-browser/commit/fc2afc7dced5f88cdd8eb1be57d308a8e3dfe875))
* **codegen:** update Nitro generated code ([89e777c](https://github.com/radio-garden/react-native-audio-browser/commit/89e777c7cf03cab9b83ad5604c05da324dfd9c0b))
* **codegen:** update Nitro generated code for playback state API refactoring ([72c2088](https://github.com/radio-garden/react-native-audio-browser/commit/72c20886cb5dd9b6e1713dcad92355afcca60d34))
* configure oxfmt import sorting rules ([6c3f291](https://github.com/radio-garden/react-native-audio-browser/commit/6c3f291a3e7131c172462939744a937dfa49af5d))
* delegate iOS scripts to example workspace ([eea55a1](https://github.com/radio-garden/react-native-audio-browser/commit/eea55a1b665faae574baebbb1b76b4effe7247a5))
* disable Dependabot ([8d89812](https://github.com/radio-garden/react-native-audio-browser/commit/8d898120d86e6566dcc3c78e775a0d1c4ee1f88c))
* disable require-await eslint rule ([90bdf26](https://github.com/radio-garden/react-native-audio-browser/commit/90bdf268b8be5638f4f946b9af77ce72113d712c))
* **docs:** add docs to yarn workspaces ([191a1f1](https://github.com/radio-garden/react-native-audio-browser/commit/191a1f18862b29f0d7f06ac0cf6c9c7656b65c9b))
* **example:** add Android development and testing scripts ([6a35fff](https://github.com/radio-garden/react-native-audio-browser/commit/6a35fff677cd290cf28ba4afb0cb16b5ab72ecdd))
* **example:** add slider dependency ([4e66bfc](https://github.com/radio-garden/react-native-audio-browser/commit/4e66bfcba72a5e92af1e6e88ea204880578bb66f))
* **example:** consolidate format and lint scripts ([e288e36](https://github.com/radio-garden/react-native-audio-browser/commit/e288e36b8224ca7c2334ddd24346eb9fa85e10da))
* **example:** consolidate prettier configuration ([3b6b39f](https://github.com/radio-garden/react-native-audio-browser/commit/3b6b39feaa6a7120c5a0227e8d2289b7f9b93fb3))
* **example:** disable HLS track with Android TODO ([5f1a825](https://github.com/radio-garden/react-native-audio-browser/commit/5f1a825b7e23b6f6e51e77e457296b43e4a5e230))
* **example:** set default repeat mode to queue in example app ([691a7ab](https://github.com/radio-garden/react-native-audio-browser/commit/691a7abe2b912f3eb60b78ebc74c6c726e76fa67))
* **example:** update Podfile.lock checksums ([5054914](https://github.com/radio-garden/react-native-audio-browser/commit/505491445a0442901f7d2661546ecb8abe04e3e2))
* **example:** update yarn.lock after removing dependencies ([f39ee93](https://github.com/radio-garden/react-native-audio-browser/commit/f39ee9373dda1c70577e38165dc09805ec6ff8a4))
* **example:** use wildcard for audio-browser peer dependency ([7270418](https://github.com/radio-garden/react-native-audio-browser/commit/72704181b50c82169681a10af05eaf6fb2603d3b))
* **example:** use yarn instead of bun in ios:rebuild script ([d0c7e7d](https://github.com/radio-garden/react-native-audio-browser/commit/d0c7e7d50dfafb1dcf3d210fe1d614ce10011660))
* exclude next-env.d.ts and .next from oxlint ([daaaa09](https://github.com/radio-garden/react-native-audio-browser/commit/daaaa09d486ff1aea8f9c60b9edddede2c66dfef))
* extract prettier config to dedicated files ([895e2be](https://github.com/radio-garden/react-native-audio-browser/commit/895e2be0137662013fc71d4614d55c5eca3a0074))
* fix workspace references after monorepo restructuring ([1b477ea](https://github.com/radio-garden/react-native-audio-browser/commit/1b477eac2edf72b86fffb09c7e9cb6cf0bfcc146))
* **ios:** add debug logging to NowPlayingInfo and RemoteCommand controllers ([9c28c82](https://github.com/radio-garden/react-native-audio-browser/commit/9c28c822958675501eac19dd54645ed939ef904c))
* **ios:** exclude test files from podspec ([eb47be5](https://github.com/radio-garden/react-native-audio-browser/commit/eb47be52aa0ba006d07e17bb67faa043d49dd9ad))
* **ios:** remove verbose CarPlay headless mode log ([99aa966](https://github.com/radio-garden/react-native-audio-browser/commit/99aa966e63857a8a19f9bbf27b0c726fbb6c7900))
* **ios:** update Podfile.lock for nitro-modules 0.34.1 ([b702f11](https://github.com/radio-garden/react-native-audio-browser/commit/b702f11ab4f9870ad2eabf594affb6d30e8caba2))
* migrate from yarn to bun ([9a5e3a0](https://github.com/radio-garden/react-native-audio-browser/commit/9a5e3a09ffe9c6bc7d0dd344345d98b211ed5e71))
* **package.json:** add ios:test script for SPM unit tests ([59079da](https://github.com/radio-garden/react-native-audio-browser/commit/59079dab6d7be82b7458b7358f705ccbab00d642))
* remove completed TODO items for error handling and search ([ccfdd6a](https://github.com/radio-garden/react-native-audio-browser/commit/ccfdd6a9393efa7046b5c70cf841e7ae5499aaa4))
* remove emojis from release notes section titles ([299d4d0](https://github.com/radio-garden/react-native-audio-browser/commit/299d4d0b55af05909a0cbd8ac69085b241794614))
* remove research directory ([f4e9e72](https://github.com/radio-garden/react-native-audio-browser/commit/f4e9e726b3aeff8a5828246be7c9f4c1b58ca8af))
* remove unused common-app package ([341ff4a](https://github.com/radio-garden/react-native-audio-browser/commit/341ff4a8393294c25b6b54405210ba2f01a8c41c))
* remove unused resolveAssetSource utilities ([a440e5c](https://github.com/radio-garden/react-native-audio-browser/commit/a440e5ce45616846ede7464405f4ec2c6d2fbc4f))
* replace eslint with oxlint ([a6ec3d7](https://github.com/radio-garden/react-native-audio-browser/commit/a6ec3d722ce1a561f2ed48a0dce0dd8ab93b4a30))
* replace prettier with oxfmt ([c9f1db7](https://github.com/radio-garden/react-native-audio-browser/commit/c9f1db713f932fb4bfe51c1c2125cdaff8df9a7c))
* **ts:** remove commented legacy player types ([9f52b4e](https://github.com/radio-garden/react-native-audio-browser/commit/9f52b4e23a6f5b8e80c7a9e8e7117107adb67efe))
* **ts:** remove redundant tsconfig options ([34086c5](https://github.com/radio-garden/react-native-audio-browser/commit/34086c5c301b4328366228597f463a3fe86aee55))
* update dependencies and add bunfig.toml ([98c725b](https://github.com/radio-garden/react-native-audio-browser/commit/98c725b4349934d2a565028c2be1d4d8b75b29c7))
* update Nitro Modules to 0.31.6 and fix null type handling ([fbd3289](https://github.com/radio-garden/react-native-audio-browser/commit/fbd32898b3ba1e991e601cbb7d0b2ace52db1963))
* update npm scripts for monorepo structure ([b67b4dd](https://github.com/radio-garden/react-native-audio-browser/commit/b67b4dd8027baae7148baa0973613d78c51d6e13))
* update react-native-nitro-modules to 0.34.1 ([d528bc2](https://github.com/radio-garden/react-native-audio-browser/commit/d528bc205e5c1925ba9858738b5e0f5bd84b8569))
* update repo URLs to radio-garden org and bump release deps ([bebee0a](https://github.com/radio-garden/react-native-audio-browser/commit/bebee0a0042a2629f45ca462e74b3c4be586dd51))
* update TrackPlayer references to AudioBrowser throughout codebase ([d769da5](https://github.com/radio-garden/react-native-audio-browser/commit/d769da5c1854a02659a769ff4b16a6a84808753f))
* update vendored nitrogen codegen to fix/cyclic-struct-references (PR [#1232](https://github.com/radio-garden/react-native-audio-browser/issues/1232)) ([48fa421](https://github.com/radio-garden/react-native-audio-browser/commit/48fa421f1b750c4ffbfa736fe39d05f00ef237b3))
* upgrade nitro ([6011e2d](https://github.com/radio-garden/react-native-audio-browser/commit/6011e2d23993373589abff429ba655db36184c3b))
* upgrade nitro to 0.35.0 and regenerate specs ([7f9afbc](https://github.com/radio-garden/react-native-audio-browser/commit/7f9afbc05ae99cf182c74e8f7050355409d0ade2))
* upgrade react-native to 0.83.0 ([65289b2](https://github.com/radio-garden/react-native-audio-browser/commit/65289b2376ccb08601b38d6f4687f79d37f73b80))
* **yarn:** add yarn.lock and update package manager configuration ([672fb29](https://github.com/radio-garden/react-native-audio-browser/commit/672fb2964c2d1b5d097612674d9b50f8f662d94a))

* refactor\!: simplify player options API and remove manual wake lock management ([4324578](https://github.com/radio-garden/react-native-audio-browser/commit/43245789a98b7be63422d99f2eed87dc87ff1d66))
