#!/usr/bin/env bash
# Runs the pure-Java tests (sizing, gestures, swipes, duplicate filter). Needs only a JDK.
set -e
R=$(cd "$(dirname "$0")/.." && pwd); O=$(mktemp -d); J=$R/app/src/main/java/com/freesize/app
javac -d "$O" $J/Sizing.java $J/GestureEngine.java $J/SwipeAnimator.java $J/DupFilter.java $R/tools/tests/GestureTest.java
java -cp "$O" com.freesize.app.GestureTest
