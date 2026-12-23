#!/usr/bin/env bash
# Run inside a dedicated checkout. The test identity stays in the ignored .work directory.
set -eu
cd "$(dirname "$0")/.."
mkdir -p .work/tmp
export DEV_BUILD=1 KEYSTORE="$PWD/.work/dev.jks" TMPDIR="$PWD/.work/tmp" GRADLE_USER_HOME="$PWD/.work/gradle"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -alias debug -storepass android -keyalg RSA -validity 90 -dname CN=Dev
fi
bash tools/build.sh
bash tools/test.sh
apk=.work/build/FreeSize.apk
aapt dump badging "$apk" | grep "^package: name='com.freesize.workspace'"
apksigner verify "$apk"
if [ "${1:-}" = --install ]; then
    adb install -r "$apk"
    adb shell am start -n com.freesize.workspace/com.freesize.app.MainActivity
fi
