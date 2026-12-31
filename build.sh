#!/bin/bash
# Build codloader-android APK.
# The system symbol tables are built into the app. Do not package the
# simulator .cod files; a leftover copy would hide the built-in tables.
set -e
cd "$(dirname "$0")"

ASSETS_SYSLIBS="app/src/main/assets/syslibs"
mkdir -p "$ASSETS_SYSLIBS"
for builtin in \
    net_rim_cldc.cod \
    net_rim_ui_alpha.cod \
    net_rim_os.cod \
    net_rim_media_api.cod \
    net_rim_bb_framework_api.cod \
    net_rim_device_api_games.cod \
    net_rim_bb_browser.cod
do
    rm -f "$ASSETS_SYSLIBS/$builtin"
done
echo "System symbol .cod files are built in; none copied into $ASSETS_SYSLIBS"

if [ -z "$ANDROID_HOME" ] && [ -z "$ANDROID_SDK_ROOT" ] && [ -d "$HOME/Android/Sdk" ]; then
    export ANDROID_HOME="$HOME/Android/Sdk"
fi

GRADLE_BIN=""
for g in "$HOME"/.gradle/wrapper/dists/gradle-8.*/*/gradle-8.*/bin/gradle; do
    if [ -x "$g" ]; then
        GRADLE_BIN="$g"
        break
    fi
done
if [ -z "$GRADLE_BIN" ]; then
    GRADLE_BIN="gradle"
fi

"$GRADLE_BIN" assembleDebug
mkdir -p out
cp app/build/outputs/apk/debug/app-debug.apk out/codloader-android.apk
echo "Build OK: out/codloader-android.apk ($(du -h out/codloader-android.apk | cut -f1))"
