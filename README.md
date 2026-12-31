# codloader-android

Run BlackBerry OS 7 `.cod` applications (such as **BrickBreaker**) natively on Android (API 26+ / Android 8.0+) — no emulator, no ROM, no source code needed.

## How it works

1. **COD Parser (`dev.codloader.cod`)** — parses unmodified BlackBerry `.cod` ZIP containers and raw `DE C0 FF FF` sibling modules, fixup tables, string pools, and type descriptors.
2. **Translator (`dev.codloader.translate`)** — decodes RIM VM bytecode, recovers receiver types via abstract interpretation (`TypeFlow`), and emits JVM bytecode (`Emitter` via ASM).
3. **On-device DEX compilation (`CodClassLoader`)** — converts the translated `.class` files to Android DEX in memory (~500 ms for BrickBreaker's 64 classes) using `dalvik-dx` and loads them directly into ART via `InMemoryDexClassLoader`.
4. **BlackBerry API Shims (`net.rim.**`, `javax.microedition.**`)** — reimplements the BlackBerry OS 7 UI/2D graphics surface directly on Android `Canvas`, `Bitmap`, `Paint`, and `Typeface`.

## Installing & Playing BrickBreaker

1. Download **`codloader-android.apk`** from [Releases](../../releases) and install it on your Android device.
2. Open **CodLoader**:
   - Tap **Open .cod file(s)** and select `net_rim_device_apps_games_brickbreaker.cod` and `net_rim_device_apps_games_brickbreaker480x800Resources_t_r.cod` together (multi-select), **or**
   - Put both `.cod` files in a folder and tap **Open folder of .cod files**, **or**
   - Tap a `.cod` file in your Android file manager and choose **Open with CodLoader** (you can attach a companion resource `.cod` anytime via **+ Res .cod**).
3. **Controls**:
   - **Drag on the Trackpad** (or directly on the 480×800 screen) to steer the BrickBreaker paddle smoothly; **tap** to click. The logical screen is the Torch 9860. It scales to the phone and keeps its aspect ratio, and turns to 800×480 when the phone is landscape.
   - **SPACE** — launch ball / fire.
   - **◀ ▲ ▼ ▶** — directional navigation (hold to repeat).
   - **MENU / BACK** — BlackBerry Menu & Escape keys.
   - Hardware keyboards & D-pads (arrow keys, Enter, Space, Esc) are also supported.

## Building from source

Requires JDK 17, Gradle 8.x, and Android SDK 34 (`ANDROID_HOME`).

The BlackBerry system symbol tables are built in. The APK does not contain `net_rim_cldc.cod`, `net_rim_ui_alpha.cod`, `net_rim_os.cod`, `net_rim_media_api.cod`, `net_rim_bb_framework_api.cod`, `net_rim_device_api_games.cod`, or `net_rim_bb_browser.cod`.

```bash
./build.sh
# Output: out/codloader-android.apk
```

## License

GPL-3.0-or-later. Bundled Noto Sans fonts are under the SIL Open Font License; bundled icons are from Papirus.
