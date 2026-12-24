#!/usr/bin/env bash
# Runs the pure-Java tests (sizing, gestures, swipes, duplicate filter). Needs only a JDK.
set -e
R=$(cd "$(dirname "$0")/.." && pwd); O=$(mktemp -d); J=$R/app/src/main/java/com/freesize/app
AJ=${ANDROID_JAR:-$R/.work/android.jar}
javac -cp "$AJ" -d "$O" $J/Sizing.java $J/Position.java $J/Ratios.java $J/Density.java $J/Presets.java $J/AppLists.java $J/Appearance.java $J/LibraryMerge.java $J/InputConfig.java $J/Diag.java $J/GestureEngine.java $J/SwipeAnimator.java $J/DupFilter.java $J/HotspotGesture.java $J/Prefs.java $J/Shortcuts.java $R/tools/tests/GestureTest.java $R/tools/tests/HotspotTest.java $R/tools/tests/PositionTest.java $R/tools/tests/PersonalizationTest.java
java -cp "$O:$AJ" com.freesize.app.GestureTest
java -cp "$O:$AJ" com.freesize.app.HotspotTest
java -cp "$O:$AJ" com.freesize.app.PositionTest
java -cp "$O:$AJ" com.freesize.app.PersonalizationTest
javac -cp "$O" -d "$O" "$J/Workspace.java" "$R/tools/tests/WorkspaceTest.java"
java -ea -cp "$O" com.freesize.app.WorkspaceTest
javac -cp "$O" -d "$O" "$J/WindowPlacement.java" "$R/tools/tests/WindowPlacementTest.java"
java -ea -cp "$O" com.freesize.app.WindowPlacementTest
javac -cp "$O" -d "$O" "$J/WindowChromeGeometry.java" "$R/tools/tests/WindowChromeGeometryTest.java"
java -ea -cp "$O" com.freesize.app.WindowChromeGeometryTest
javac -cp "$O" -d "$O" "$J/DockPolicy.java" "$R/tools/tests/DockPolicyTest.java"
java -ea -cp "$O" com.freesize.app.DockPolicyTest
javac -cp "$O" -d "$O" "$J/NamedWorkspaces.java" "$R/tools/tests/NamedWorkspacesTest.java"
java -ea -cp "$O" com.freesize.app.NamedWorkspacesTest
javac -cp "$O" -d "$O" "$J/TipState.java" "$R/tools/tests/TipStateTest.java"
java -ea -cp "$O" com.freesize.app.TipStateTest
javac -cp "$O:$AJ" -d "$O" "$J/MenuAnchor.java" "$J/SessionClose.java" "$R/tools/tests/PolishTest.java"
java -ea -cp "$O:$AJ" com.freesize.app.PolishTest
javac -cp "$O" -d "$O" "$J/ChromeMetrics.java" "$R/tools/tests/ChromeMetricsTest.java"
java -ea -cp "$O" com.freesize.app.ChromeMetricsTest
