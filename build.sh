#!/bin/bash
# Build codloader-android APK.
# Optionally stages BlackBerry OS 7 system symbol .cod files from CODLOADER_LIBDIR.
set -e
cd "$(dirname "$0")"

LIBDIR="${CODLOADER_LIBDIR:-/mnt/c/Users/User/AppData/Local/Research In Motion/BlackBerry Smartphone Simulators 7.1.0/7.1.0.355 (9930)/Java}"
ASSETS_SYSLIBS="app/src/main/assets/syslibs"

if [ -d "$LIBDIR" ]; then
    mkdir -p "$ASSETS_SYSLIBS"
    SYSLIBS=(
        net_rim_cldc.cod
        net_rim_os.cod
        net_rim_media_api.cod
        net_rim_bb_framework_api.cod
        net_rim_device_api_games.cod
        net_rim_ui_alpha.cod
        net_rim_bb_browser.cod
    )
    copied=0
    for f in "${SYSLIBS[@]}"; do
        if [ -f "$LIBDIR/$f" ]; then
            cp -u "$LIBDIR/$f" "$ASSETS_SYSLIBS/$f"
            copied=$((copied + 1))
        fi
    done
    echo "Staged $copied system symbol .cod files into $ASSETS_SYSLIBS"
else
    echo "Note: CODLOADER_LIBDIR not found ($LIBDIR); building without bundled syslibs." >&2
fi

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
