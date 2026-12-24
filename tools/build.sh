#!/usr/bin/env bash
# Manual build without Gradle. Output: $WORK/build/FreeSize.apk
# Requires JDK 17, SDK Build Tools, Python 3, zip, git, curl and a disposable test key.
set -e
R=$(cd "$(dirname "$0")/.." && pwd); W=${WORK:-$R/.work}; B=$W/build; P=$R/app/src/main
KS=${KEYSTORE:?supply a disposable test keystore}
mkdir -p "$W"
SH_REV=5ab1d6f844ca6d24fff691bdaa3bc44c308ce1ca
if [ ! -d "$W/Shizuku-API" ]; then
    git init "$W/Shizuku-API"
    git -C "$W/Shizuku-API" fetch --depth 1 https://github.com/RikkaApps/Shizuku-API.git "$SH_REV"
    git -C "$W/Shizuku-API" checkout --detach FETCH_HEAD
fi
test "$(git -C "$W/Shizuku-API" rev-parse HEAD)" = "$SH_REV"
RAW=https://raw.githubusercontent.com/Reginer/aosp-android-jar/262f6ae931160011572a5adfe4ec6302585e8f60
for api in 33 35; do
    jar="$W/android-$api.jar"
    [ -f "$jar" ] || curl -fsSL --retry 3 "$RAW/android-$api/android.jar" -o "$jar"
done
(cd "$W" && python3 -I - <<'PYTHON'
import hashlib
for api, digest in [(33,"46c79d276c46cb9b32e6567dbe9a9f70c8e236eac0a3e1d8bcf3ff25c16a3805"),
                    (35,"60be6880d7b2b526d654460d4ce6fa81bf23efaa28b02d901d0b63a01ccf4671")]:
    with open("android-%s.jar" % api,"rb") as f:
        if hashlib.sha256(f.read()).hexdigest()!=digest:
            raise SystemExit("Unexpected framework jar for API %s" % api)
PYTHON
)
cp "$W/android-35.jar" "$W/android.jar"
SH=$W/Shizuku-API; J=$W/android.jar
rm -rf "$B"; mkdir -p $B/{gen,shizuku,classes,fw/android/view}
python3 -I "$R/tools/prep.py" "$SH" $B/shizuku
for t in MotionEvent Surface KeyEvent; do echo "package android.view; parcelable $t;" > $B/fw/android/view/$t.aidl; done
aidl -I$B/fw -I$P/aidl -o$B/gen $P/aidl/com/freesize/app/IResizeService.aidl
for f in $SH/aidl/src/main/aidl/moe/shizuku/server/*.aidl; do aidl -p"$R/tools/framework.aidl" -I$SH/aidl/src/main/aidl -o$B/gen $f; done
VC=$(sed -n "s/.*versionCode \([0-9]*\).*/\1/p" "$R/app/build.gradle"); VN=$(sed -n "s/.*versionName '\(.*\)'.*/\1/p" "$R/app/build.gradle")
sed -e "s#<manifest #<manifest package=\"com.freesize.app\" android:versionCode=\"$VC\" android:versionName=\"$VN\" #" \
    -e 's#<queries>#<uses-sdk android:minSdkVersion="33" android:targetSdkVersion="35" />\n    <queries>#' \
    -e 's#${applicationId}#com.freesize.app#' $P/AndroidManifest.xml > $B/AndroidManifest.xml
EXTRA=()
if [ -n "${DEV_VARIANT:-}" ]; then
    # Milestone APKs coexist with each other and the official package.
    # Deliberate allowlist: no arbitrary package/label injection.
    case "$DEV_VARIANT" in
        a) PKG=com.freesize.dev.a; LABEL="FreeSize 2.1-A";;
        b) PKG=com.freesize.dev.b; LABEL="FreeSize 2.1-B";;
        c) PKG=com.freesize.dev.c; LABEL="FreeSize 2.1-C";;
        d) PKG=com.freesize.dev.d; LABEL="FreeSize 2.1-D";;
        polish) PKG=com.freesize.dev.polish; LABEL="FreeSize 2.1 Polish";;
        visual) PKG=com.freesize.dev.visual; LABEL="FreeSize 2.1 Visual";;
        integration) PKG=com.freesize.dev.integration; LABEL="FreeSize 2.1 Dev";;
        *) echo "Unknown development variant" >&2; exit 2;;
    esac
    EXTRA=(--rename-manifest-package "$PKG")
    sed "s/com.freesize.app.shizuku/$PKG.shizuku/;s|@string/app_name|$LABEL|" "$B/AndroidManifest.xml" > "$B/dev.xml"
    mv "$B/dev.xml" "$B/AndroidManifest.xml"
elif [ "${DEV_BUILD:-0}" = 1 ]; then
    EXTRA=(--rename-manifest-package com.freesize.workspace)
    sed 's/com.freesize.app.shizuku/com.freesize.workspace.shizuku/;s|@string/app_name|FreeSize Dev|' "$B/AndroidManifest.xml" > "$B/dev.xml"
    mv "$B/dev.xml" "$B/AndroidManifest.xml"
fi
aapt2 compile --dir $P/res -o $B/res.zip
aapt2 link "${EXTRA[@]}" -I "$W/android-33.jar" --java $B/gen --manifest $B/AndroidManifest.xml -o $B/unaligned.apk $B/res.zip
javac -nowarn --release 8 -classpath $J -d $B/classes $(find $P/java $B/gen $B/shizuku -name '*.java')
DEX=(d8)
if [ -n "${R8_JAR:-}" ]; then DEX=(java -cp "$R8_JAR" com.android.tools.r8.D8); fi
(cd "$B/classes" && jar cf "$B/classes.jar" .)
"${DEX[@]}" --min-api 33 --lib "$J" --output "$B" "$B/classes.jar"
(cd $B && zip -q unaligned.apk classes.dex)
zipalign -f -p 4 $B/unaligned.apk $B/aligned.apk
apksigner sign --ks "$KS" --ks-pass pass:android --out $B/FreeSize.apk $B/aligned.apk
apksigner verify --print-certs $B/FreeSize.apk | grep 'SHA-256'
ls -l $B/FreeSize.apk
