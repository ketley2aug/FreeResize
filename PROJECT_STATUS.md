# FreeSize - Project status (v1.3)

## Architecture
- Screens: `MainActivity` (app library), `SettingsActivity` (global), `HostActivity` (black stage + SurfaceView hosting the app on a Shizuku virtual display). All extend `BaseActivity` (shortcut-learning hooks only active during a Learn/Test session).
- Host panels (`Overlay` subclasses): `ControlPanel`, `InputMenu`, `ShortcutPanel` (wraps `ShortcutSettings`, also used in `SettingsActivity`). Dialogs: `Ui.dialog`.
- Design system: `Ui` (+ vector icons, `styles.xml`).
- Input: `InputRouter` + `GestureEngine`, `SwipeAnimator`, `DupFilter` (v1.2, unchanged); new `HotspotGesture`, `Shortcuts` (global settings/matching), `ShortcutLearn`, `Prefs` (migration, defaults), `InputConfig` (per app).
- `ResizeService` (Shizuku user service), `Diag`, `LogExport`.

## Status by category
**Implemented and compiled (APK built, signed, certificate identical to v1.2):** everything in CHANGELOG 1.3.
**Software-tested (`tools/test.sh`, all pass):** v1.2 gesture/swipe/duplicate tests; hotspot geometry and state machine (hover cannot fire, jitter tolerance, short click replay, move cancel, firing swallows release, all four corners with insets); black-area detection used by the fullscreen warning; per-app vs global preference key classification used by the migration.
**Not unit-tested (Android glue):** the migration's actual writes, Back handling, shortcut learn/match, hotspot buffering/replay inside HostActivity, all UI.
**Hardware-unverified: ALL v1.3 behaviour**, including remote-button learning and interception, hotspot, Back change, migration, warning, and every screen. No device or emulator was available; no screenshots exist and none are claimed.
**Blocked / limited:**
- Remote button: FreeSize only sees keys Android delivers to it. If the firmware consumes the button or routes it to another display, it cannot be intercepted. "Test" detects this and captures focus state into the log. The corner hotspot and black-area long-press are independent of it.
- Physical Home/Back reach FreeSize only while display 0 has focus (Own focus ON). Not a cross-display guarantee.
- The attached v1.2 logs contain motion and focus lines but no key events, so they do not reveal which remote button is unused; learning must be done on the device.
- Hotspot: short clicks in the corner are delayed by up to the hold time (replayed after release).
- Hold-then-move in Touch profile cancels the app's long-press (v1.2 behaviour, accepted).

## Known issues
- Gradle build never run (manual script is the verified path).
- Layouts reviewed by reading code only; very small screens (<360 dp) not checked; panel scrolls if taller than the display.
- No intermediate stabilisation APK: Phase 1 logic was tested as pure classes, then built together with the UI.

## Build / test / signing
- `KEYSTORE=/path/freesize-debug.keystore WORK=/some/dir tools/build.sh` (needs JDK, aapt2, aidl, dalvik-exchange, zipalign, apksigner, python3, git, curl). `ANDROID_JAR=... tools/test.sh` for tests.
- Signing key `freesize-debug.keystore` (alias debug, password android), SHA-256 65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6. Must be reused for updates.

## Next
Milestone D (immersive fullscreen, window positioning) after v1.3 hardware results.
