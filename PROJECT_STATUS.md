# FreeSize - Project status (v1.4)

## Baselines
v1.3 (hardware-tested, functionally accepted) is preserved in `outputs/baseline/` (APK + source). v1.0-v1.2 baselines are there too.

## Architecture
- Screens: `MainActivity` (library), `SettingsActivity` (global), `HostActivity` (black stage + SurfaceView showing the hosted app on a Shizuku virtual display). All extend `BaseActivity` (shortcut-learn hooks + Immersive Mode).
- Panels (`Overlay`: centred glass, fixed header + scrolling body): `ControlPanel`, `PositionPanel`, `InputMenu`, `ShortcutPanel` (wraps `ShortcutSettings`, also used by Settings).
- Design system: `Ui` (all sizes, colours, buttons, switch, `Slider`, `SliderRow`, dialogs), `AppIcons` (circular icons).
- Geometry: `Sizing` (window size), `Position` (placement, pure), `HotspotGesture` (pure). Position = fractions of free space saved per app (`<component>/px`, `/py`).
- Input (unchanged since v1.2/v1.3): `InputRouter`, `GestureEngine`, `SwipeAnimator`, `DupFilter`, `InputConfig`. `ResizeService`/AIDL and `Diag` unchanged.

## Status by category
**Implemented and compiled** (APK built, signed with the v1.2/v1.3 certificate, package `com.freesize.app`, versionCode 5): everything in CHANGELOG 1.4.
**Software-tested (`tools/test.sh`, all pass):** v1.2/v1.3 gesture, swipe, duplicate-filter and hotspot tests; new `PositionTest`: preset origins for all 12 ratios x sizes 30-100% x 9 presets always inside the display, clamping of out-of-range values, fullscreen 16:9 fills 1920x1080, fully occupied axes ignore position, saved position restores after shrinking from 100%, smaller area after an inset change stays valid, coordinate round-trip window<->screen for 2000 random geometries, edges outside the window, preview-picker maths, size-only reset key selection (only `/percent` keys), key classification, no new prefs migration.
**Compiled but not unit-tested (Android glue):** all views and layouts, slider/switch drawing, library grid, icon rendering, panels, Immersive Mode, applying margins, preference writes, dialogs.
**Hardware-unverified: everything new in v1.4.** No device or emulator was available in the build environment, so **no screenshots exist** and none are claimed; layout sizes (e.g. the main panel at about 445 dp tall, about 62% of 720 dp) are calculated, not observed.
**Blocked / limited:**
- Android/VITURE firmware may still draw its grey navigation strip; Immersive Mode uses only the supported WindowInsets APIs.
- Library hover depends on the remote delivering hover events; if it does not, hover cannot highlight (D-pad focus and press feedback still work). Diagnostics log `LIB hover enter/exit` to check.
- Accepted and untouched: physical Home after clicking inside an app, unused remote button, no Back long-press.
- Corner hotspot: short clicks in the corner are delayed by up to the hold time (unchanged).

## Notes / decisions
- Immersive Mode OFF keeps the validated v1.3 host behaviour (host already asked for hidden bars with swipe-to-reveal); ON adds edge-to-edge layout, cutout short-edge mode and also applies to the library and settings. If you wanted OFF to mean fully visible bars in the host, say so.
- With immersive ON and a system bar temporarily showing, the content area shrinks by that bar; window size and position recalculate (no loop: bars are only re-hidden on focus gain).
- Window size/ratio changes recompute position from the saved fraction; the saved fraction is never overwritten by clamping.
- Panels are centred and never dim or resize the hosted app.
- Changes to previously validated files: none in the input engine, hotspot logic, `ResizeService`, AIDL or `Diag`. `HostActivity` changed only for layout geometry (margins), positioning, insets, diagnostics and panel navigation; virtual display creation/resizing code is untouched.
- Gradle build has never been run; the manual `tools/build.sh` is the only verified path.

## Build / test / signing
`KEYSTORE=/path/freesize-debug.keystore WORK=/some/dir tools/build.sh` and `ANDROID_JAR=... tools/test.sh`. Keep the keystore private (alias debug, password android; SHA-256 65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6).

## Next
Wait for v1.4 hardware results. Milestone E (personalisation) and F (optimisation) are not started.
