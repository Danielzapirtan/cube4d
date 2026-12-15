# Hypercube — 4D twisty puzzle

A dependency-free, static 4D twisty puzzle in a single HTML file: the four-dimensional analogue of a 3 × 3 Rubik's cube. The puzzle has 81 cubies (3 × 3 × 3 × 3) and eight hyperfaces, each a 3 × 3 × 3 block. A move picks a rotation plane (XY, XZ, XW, YZ, YW, or ZW) and a parallel 3D slab, and quarter-turns that slab in 4D — stickers travel with their cubies; no face is turned as an isolated 2D square.

Three tabbed views share the same in-memory puzzle state and move history:

- **Dashboard** — the eight hyperfaces as grids (three depth layers each), with full controls for plane, fixed slice direction, slab position, and turn direction, plus a move guide and move history.
- **4D View** — an isometric canvas projection of the tesseract with translucent cubies; pick an outer hyperface and one of its three valid rotation planes. Supports fullscreen.
- **Lite** — a compact layout of the eight hyperfaces with the same outer-face controls.

All views offer Undo, Scramble (20 random valid moves), and Reset. State is kept in memory only; reloading the page starts from the solved state.

## Running it

There is no package manifest, build system, or test framework. Open `index.html` directly in a browser, or serve the repository:

```sh
python3 -m http.server 4173
```

Then use `http://localhost:4173/`.

## Native Android app

A native Kotlin version is in `android/`. It uses a single screen with a hyperface picker to keep all eight faces accessible on phone-sized displays. Build the debug APK with:

```sh
cd android
ANDROID_HOME=/path/to/Android/Sdk ./gradlew assembleDebug
```

Set `ANDROID_HOME` to your Android SDK location (or configure `sdk.dir` in `local.properties`). The APK is written to `android/app/build/outputs/apk/debug/app-debug.apk`.

## Structure

Everything lives in `index.html`. The embedded script models cubies as 4-vectors with coordinates 0, 1, or 2, each with a map of stickers keyed by normal direction (`x-`, `x+`, …). `performMove()` permutes cubie coordinates in the chosen plane and rotates sticker normals so stickers stay attached to their cubies; the dashboard, lite view, and canvas projection are all rendered from that state.
