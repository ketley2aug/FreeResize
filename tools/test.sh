#!/usr/bin/env bash
# Runs the pure-Java tests (sizing, gestures, swipes, duplicate filter). Needs only a JDK.
set -e
R=$(cd "$(dirname "$0")/.." && pwd); O=$(mktemp -d); J=$R/app/src/main/java/com/freesize/app
AJ=${ANDROID_JAR:-$R/.work/android.jar}
javac -cp "$AJ" -d "$O" $J/Sizing.java $J/Position.java $J/GestureEngine.java $J/SwipeAnimator.java $J/DupFilter.java $J/HotspotGesture.java $J/Prefs.java $J/Shortcuts.java $R/tools/tests/GestureTest.java $R/tools/tests/HotspotTest.java $R/tools/tests/PositionTest.java
java -cp "$O:$AJ" com.freesize.app.GestureTest
java -cp "$O:$AJ" com.freesize.app.HotspotTest
java -cp "$O:$AJ" com.freesize.app.PositionTest
