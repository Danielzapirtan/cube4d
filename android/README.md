# Hypercube for Android

This is the native Kotlin implementation of the 4D twisty puzzle. It models the same 81 cubies, eight colored hyperfaces, and 4D slab turns as the browser version.

The single-screen interface uses an eight-face picker to display one hyperface at a time, with its three depth layers shown together. Select a face and one of its three valid rotation planes, then turn clockwise or counterclockwise. Undo, scramble, and reset are always available.

Build the debug APK from this directory:

```sh
ANDROID_HOME=/path/to/Android/Sdk ./gradlew assembleDebug
```

Set `ANDROID_HOME` to your Android SDK location (or configure `sdk.dir` in `local.properties`). The APK is created at `app/build/outputs/apk/debug/app-debug.apk`.
