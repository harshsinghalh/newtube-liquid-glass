# Yuno Glass 2.0

This phone and tablet build uses the NewTube Android project as the base for Yuno. The application ID is `com.yuno.glass`. It installs beside both upstream apps. Existing accounts, history and downloads in the other apps are not migrated. The upstream installer is disabled. Permissions to install or delete packages and draw over other apps are removed. This build is independent of YouTube, Google and the upstream projects.

## Player

- Tap the picture for controls. The center group offers previous, back ten seconds, play or pause, forward ten seconds and next. In fullscreen, swipe vertically at the left for brightness and the right for volume. Pinch to fit or fill. Tap the lock to block touches and tap the unlock control to return.
- Drag the timeline to seek. A tap on the track alone does not jump. Fast drags animate the thumb. For videos with a compatible YouTube storyboard, the moving preview uses the selected sprite sheet and its timestamps. Live and offline videos may have no preview.
- The glass action strip scrolls horizontally on small screens. It offers audio tracks, quality, playback speed, aspect ratio, equalizer, local commands and chapters. The top controls include Cast, captions and settings. Picture in picture requires system support.
- Audio defaults to the system locale where available, with an original-track fallback. Choosing a track stores the language for later videos. Captions initially follow the system language. Explicit caption changes apply across channels by default. Use the CC control to toggle them or long press for the list. The window brightness set by a swipe, equalizer gains and playback speed are remembered. The equalizer uses Android's current audio session and depends on the output device and driver.
- SponsorBlock defaults to a manual skip button for sponsors, self promotion and interactions. The button is shown only inside an identified segment. Use Undo to return. Settings let you change category behavior. The lookup sends a short hash prefix and matches video IDs locally. An unmarked advertisement cannot be detected by this button.
- Settings → General → Hide Shorts controls the Shorts tab and list filtering. The tab uses NewTube's grid and normal video player. Yuno's vertical Shorts carousel and predownload bank are not included. When the navigation bar is full, Downloads is available under You.
- Open Local commands in the button strip or player settings. Try “pause”, “go back 20 seconds”, “speed 1.5”, “turn on captions”, “skip sponsor”, “audio tracks”, “equalizer”, “volume up” or “next video”. English text is classified locally using a small word and character feature model. Speech requires Android 12+, an available on-device recognizer, a local English language pack and microphone permission. The app does not fall back to a cloud recognizer for player commands. It does not include a generative language model or an accuracy guarantee.

## Architecture and scope

Rust owns stream delivery decisions for live DASH, HLS, progressive, SABR and generated DASH, offline video quality selection, privacy-preserving sponsor queries and parsing, storyboard selection, audio language matching, seek limits and command classification. NewTube and SmartTube still implement networking, authentication, extraction, feeds, casting, media delivery and account sync in Java and Kotlin. Media3 handles playback. The Euthopiar-style controls are adapted for the native Android view hierarchy. The OTT app's source/server picker, accounts and provider clients are intentionally absent. The Sakuga slider spring and motion effects are ported to Android Canvas. The original HTML page is not loaded in a WebView.

## Build from this archive

Use Linux or macOS with JDK 21, Android SDK Platform 37.0, Android Build Tools 36.0.0, NDK r27d, Rust 1.90 or later, Bash and network access for Gradle and Cargo dependencies. Set JAVA_HOME, ANDROID_HOME and ANDROID_NDK_HOME. Clone the release branch with Git. Run prepare.sh to check out the pinned upstream modules and apply the included MediaServiceCore edits. GitHub-generated ZIP archives omit submodules.

```sh
git clone --branch release/yuno-glass-2.0.0 https://github.com/harshsinghalh/newtube-liquid-glass.git Yuno
cd Yuno
./prepare.sh
rustup target add aarch64-linux-android armv7-linux-androideabi x86_64-linux-android i686-linux-android
cargo test --locked --manifest-path yuno-core/Cargo.toml
./gradlew :smarttubetv:testStmobileDebugUnitTest :common:testDebugUnitTest :sabr-media3:testDebugUnitTest
./gradlew :youtubeapi:testDebugUnitTest --tests '*MediaItemFormatInfoImplTest' --tests '*VodDeliveryTest' --tests '*VideoInfoParsingTest' --tests '*LockupShortsTest' --tests '*FormatCacheScopeTest'
./gradlew :smarttubetv:assembleStmobileDebug
./gradlew :smarttubetv:assembleStmobileRelease
```

Gradle runs the Rust builds. Debug builds use the Android debug certificate. Release builds need your own signing key and a private keystore.properties with storeFile, storePassword, keyAlias and keyPassword. Without those release signing settings, sign the unsigned package yourself. The provided APK uses a locally generated certificate and its private key is excluded. A clean build may need extra memory for Gradle and Robolectric. Host tests compile a second copy of the Rust core for the Linux or macOS test runner. The primary APK location is `smarttubetv/build/outputs/apk/stmobile/release/`.

## Sources and notices

- Yuno at https://github.com/danielkanan/Yuno/tree/9e575fe4cff72bbebee4afcd0a5c5bc9110c7e1c provides the launcher artwork, BitmapBoxBlur and the basis for the sponsor privacy design. The combined derivative is distributed under GPLv3. See notices/Yuno-GPL-3.0.txt.
- NewTube at https://github.com/aleixrodriala/newtube/tree/6f96a1b42bb9272935360d7e5aec34d35f2753f0 and SmartTube provide the Android client and media stack. Their MIT notices, third-party notices and upstream README are retained. MediaServiceCore is based on 52fecea0b697987739813cc747148671bed3f49e and SharedModules on 252138054d130b19de9826e45592cfb893f44f86.
- Supplied Euthopiar archive and issue https://github.com/TheARCreactorGUY/Euthopiar/issues/38 provided the control arrangement, glass references and several vector drawables. These third-party assets have no explicit license in the supplied archive. Check permission before public distribution.
- Sakuga VFX slider by Justin Finkelman, see notices/Sakuga-MIT.txt. SponsorBlock data from https://sponsor.ajay.app is licensed CC BY-NC-SA 4.0. Use for noncommercial purposes only.
- The supplied rust-anything archive is a development migration tool. It is not linked into the player.

The upstream README, website, release key, issue tracker, dates and performance measurements describe the original NewTube project. They do not certify this build. Access to third-party services is subject to their terms and availability.
