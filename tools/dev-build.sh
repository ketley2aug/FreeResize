#!/usr/bin/env bash
# Run inside a dedicated checkout. The test identity stays in the ignored .work directory.
set -eu
cd "$(dirname "$0")/.."
mkdir -p .work/tmp
unset DEV_VARIANT
package=com.freesize.workspace
key=dev
if [ "${1:-}" = --polish ]; then
    shift
    export DEV_VARIANT=polish
    package=com.freesize.dev.polish
    key=polish
fi
export DEV_BUILD=1 KEYSTORE="$PWD/.work/$key.jks" TMPDIR="$PWD/.work/tmp" GRADLE_USER_HOME="$PWD/.work/gradle"
if [ ! -f "$KEYSTORE" ]; then
    keytool -genkeypair -keystore "$KEYSTORE" -alias debug -storepass android -keyalg RSA -validity 3650 -dname CN=Dev
fi
bash tools/build.sh
bash tools/test.sh
apk=.work/build/FreeSize.apk
aapt dump badging "$apk" | grep -F "package: name='$package'"
apksigner verify "$apk"
if [ "${1:-}" = --install ]; then
    adb install -r "$apk"
    adb shell am start -n "$package"/com.freesize.app.MainActivity
fi
