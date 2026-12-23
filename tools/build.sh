#!/usr/bin/env bash
# Manual build without Gradle. Output: $WORK/build/FreeSize.apk
# Needs: JDK 17+, aapt2, aidl, dalvik-exchange (Ubuntu: aapt aidl dalvik-exchange zipalign apksigner),
#        python3, git, curl, and the signing key: KEYSTORE=/path/freesize-debug.keystore (alias debug, pass android).
set -e
R=$(cd "$(dirname "$0")/.." && pwd); W=${WORK:-$R/.work}; B=$W/build; P=$R/app/src/main
KS=${KEYSTORE:?set KEYSTORE to freesize-debug.keystore (must be the key used for v1.0/v1.1)}
mkdir -p "$W"
[ -d "$W/Shizuku-API" ] || git clone -q --depth 1 https://github.com/RikkaApps/Shizuku-API.git "$W/Shizuku-API"
RAW=https://raw.githubusercontent.com/Reginer/aosp-android-jar/main
[ -f "$W/android.jar" ] || curl -sfo "$W/android.jar" $RAW/android-35/android.jar       # compile classpath
[ -f "$W/android-33.jar" ] || curl -sfo "$W/android-33.jar" $RAW/android-33/android.jar # aapt2 link "${EXTRA[@]}" (older aapt2 cannot read 35)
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
if [ "${DEV_BUILD:-0}" = 1 ]; then
    EXTRA=(--rename-manifest-package com.freesize.workspace)
    sed 's/com.freesize.app.shizuku/com.freesize.workspace.shizuku/;s|@string/app_name|FreeSize Dev|' "$B/AndroidManifest.xml" > "$B/dev.xml"
    mv "$B/dev.xml" "$B/AndroidManifest.xml"
fi
aapt2 compile --dir $P/res -o $B/res.zip
aapt2 link "${EXTRA[@]}" -I "$W/android-33.jar" --java $B/gen --manifest $B/AndroidManifest.xml -o $B/unaligned.apk $B/res.zip
javac -nowarn -source 8 -target 8 -bootclasspath $J -d $B/classes $(find $P/java $B/gen $B/shizuku -name '*.java')
if command -v d8 >/dev/null && ! command -v dalvik-exchange >/dev/null; then
    (cd "$B/classes" && jar cf "$B/classes.jar" .)
    d8 --min-api 33 --lib "$J" --output "$B" "$B/classes.jar"
else
dalvik-exchange --dex --min-sdk-version=26 --output=$B/classes.dex $B/classes
fi
(cd $B && zip -q unaligned.apk classes.dex)
zipalign -f -p 4 $B/unaligned.apk $B/aligned.apk
apksigner sign --ks "$KS" --ks-pass pass:android --out $B/FreeSize.apk $B/aligned.apk
apksigner verify --print-certs $B/FreeSize.apk | grep 'SHA-256'
ls -l $B/FreeSize.apk
