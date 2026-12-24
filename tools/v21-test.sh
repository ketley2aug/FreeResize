#!/usr/bin/env bash
# Download/verify the exact CI milestone test APKs; install only with --install.
# Start with the official host closed. Never uninstall, clear data, or touch the official package.
set -euo pipefail
REPO="${FREESIZE_REPO:-ketley2aug/FreeResize}"
install=0
preview_run=""
preview_sha=""
while [ "$#" -gt 0 ]; do
    case "$1" in
        --install) install=1; shift;;
        --preview) [ "$#" -ge 3 ] || { echo "--preview requires RUN_ID SOURCE_SHA"; exit 2; }
                   preview_run="$2"; preview_sha="$3"; shift 3;;
        *) echo "Usage: bash tools/v21-test.sh [--install] [--preview RUN_ID SOURCE_SHA]"; exit 2;;
    esac
done
command -v gh >/dev/null || { echo "GitHub CLI is required."; exit 1; }
command -v shasum >/dev/null || { echo "shasum is required."; exit 1; }
gh auth status >/dev/null
OUT=$(mktemp -d "${TMPDIR:-/tmp}/FreeSize-2.1-tests.XXXXXX")
echo "Staging verified APKs in $OUT"
lanes=(a b c d)
download() {
    lane="$1"; run="$2"; sha="$3"
    dir="$OUT/$lane"
    mkdir -p "$dir"
    gh run download "$run" --repo "$REPO" --name "FreeSize-2.1-$lane-TEST" --dir "$dir"
    (cd "$dir" && shasum -a 256 -c SHA256SUMS.txt)
    [ "$(head -n 1 "$dir/build-inputs.txt")" = "$sha" ] || { echo "Unexpected source commit"; exit 1; }
    grep -Fq "package: name='com.freesize.dev.$lane'" "$dir/badging.txt"
    grep -Fq "versionName='2.1.0-dev'" "$dir/badging.txt"
    grep -Fq 'Signer #1 certificate SHA-256 digest:' "$dir/signature.txt"
    if grep -Fiq '65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6' "$dir/signature.txt"; then
        echo "Refusing an official signing certificate in a test artifact."; exit 1
    fi
    apk="$dir/FreeSize-2.1-$lane-TEST.apk"
    test -f "$apk"
    if command -v apksigner >/dev/null; then apksigner verify "$apk"; fi
    if command -v aapt >/dev/null; then
        aapt dump badging "$apk" | grep -F "package: name='com.freesize.dev.$lane'"
    fi
}
download a 51489887855 4a948d322484bccb81fd977a8238dcfb20845194
download b 51489925405 71c1b72ad607331042fb56fe2a71c35bac422c4b
download c 51489883695 3f0ee3bf947be178bcf23f8c07c19d6384571f6a
download d 51489611930 13c3fd5727691ce8a9e52c38cbb3fe3eac840def
if [ -n "$preview_run" ]; then
    download integration "$preview_run" "$preview_sha"
    lanes+=(integration)
fi
echo "All selected artifacts verified. Files: $OUT"
if [ "$install" != 1 ]; then exit 0; fi
command -v adb >/dev/null || { echo "ADB is required for installation."; exit 1; }
device=$(adb devices | awk '$2=="device"{print $1}')
[ "$(printf "%s\n" "$device" | grep -c .)" -eq 1 ] || { echo "Connect exactly one authorized ADB device."; exit 1; }
model=$(adb -s "$device" shell getprop ro.product.model | tr -d '\r')
if [ "$model" != V1231 ]; then
    echo "Expected VITURE Pro Neckband V1231; connected device: $model. No installation attempted."; exit 1
fi
for lane in "${lanes[@]}"; do
    echo "Installing isolated FreeSize test variant $lane"
    adb -s "$device" install -r "$OUT/$lane/FreeSize-2.1-$lane-TEST.apk"
done
echo "Installed test variants only. Open one at a time. Grant Shizuku permissions if prompted."
echo "Official FreeSize data and APK were not modified. Do not run multiple host variants together."
