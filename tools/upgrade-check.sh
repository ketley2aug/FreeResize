#!/usr/bin/env bash
# Temporary test-only APKs. No launch of the user's host, permissions, or official key.
set -euo pipefail
cd "$(dirname "$0")/.."
root=$PWD
pkg=com.freesize.upgradecheck
adb get-state | grep -qx device
if adb shell pm list packages "$pkg" | grep -Fq "package:$pkg"; then
    echo "Fixture already installed. Leaving it untouched."
    exit 1
fi
mkdir -p .work/tmp
export TMPDIR="$root/.work/tmp"
dir=$(mktemp -d "$TMPDIR/upgrade.XXXXXX")
export WORK="$dir/work" KEYSTORE="$dir/test.jks" DEV_BUILD=1
mkdir "$WORK"
for file in android-33.jar android-35.jar Shizuku-API; do
    test -e "$root/.work/$file"
    ln -s "$root/.work/$file" "$WORK/$file"
done
keytool -genkeypair -keystore "$KEYSTORE" -alias debug -storepass android -keyalg RSA -validity 2 -dname CN=UpgradeFixture > "$dir/keygen.log" 2>&1
assemble_fixture(){
    local src="$dir/$1"
    mkdir "$src"
    if [ "$1" = stable ]; then
        git archive v1.5 app | tar -x -C "$src"
    else
        cp -R app "$src/"
    fi
    cp -R tools "$src/"
    cp tools/tests/UpgradeCheck.java "$src/app/src/main/java/com/freesize/app/"
    python3 - "$src" <<'PY'
from pathlib import Path
import sys
root=Path(sys.argv[1])
build=root/'tools/build.sh'
build.write_text(build.read_text().replace('com.freesize.workspace','com.freesize.upgradecheck'))
manifest=root/'app/src/main/AndroidManifest.xml'
manifest.write_text(manifest.read_text().replace('<application','''<instrumentation android:name="com.freesize.app.UpgradeCheck"
        android:targetPackage="com.freesize.upgradecheck" />
    <application android:testOnly="true"'''))
PY
    bash "$src/tools/build.sh"
    cp "$WORK/build/FreeSize.apk" "$src.apk"
    aapt dump badging "$src.apk" > "$src/badging"
    grep "^package: name='$pkg' versionCode='$2'" "$src/badging"
    apksigner verify "$src.apk"
}
run_probe(){
    adb shell am instrument -w -e phase "$1" "$pkg/com.freesize.app.UpgradeCheck" | tee "$dir/$1.txt"
    grep -Fq "result=PASS $1" "$dir/$1.txt"
}
assemble_fixture stable 6
assemble_fixture candidate 8
adb install -t "$dir/stable.apk"
trap 'adb uninstall com.freesize.upgradecheck' EXIT
run_probe seed
run_probe baseline
adb install -t -r "$dir/candidate.apk"
run_probe upgrade
run_probe restart
