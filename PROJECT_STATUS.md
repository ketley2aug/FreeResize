# FreeSize - Project status (v1.2)

## Architecture
- `MainActivity`: Shizuku status, app list/search, diagnostics (record/clear/export).
- `HostActivity`: black stage + SurfaceView. Pointer events -> `InputRouter` (translation) or native forward (v1.1 path). Keys: Back state machine, D-pad/keyboard forwarding. Panels: `OptionsMenu` (size/ratio), `InputMenu` (input settings).
- `InputRouter` (Android) + `GestureEngine`, `SwipeAnimator`, `DupFilter` (pure Java, unit-tested) + `InputConfig` (per-app prefs).
- `ResizeService` (Shizuku user service): virtual display, app launch, input injection, `focusReport` (dumpsys, filtered).
- `Diag`: bounded log (3000 lines), off by default, no typed characters.

## Status by category
**Implemented and compiled (APK built, signed, cert matches v1.1):** everything in CHANGELOG 1.2.
**Software-tested (tools/test.sh, 'all tests passed'):** Smart Mouse click/drag/right-click/hold-scroll/jitter/cancel; Touch tap/long-press/drag/hold-swipe/cancel; no stuck pointers; non-decreasing timestamps; duplicate filter; swipe animator bounds, balance and capping; sizing.
**NOT hardware-verified (all new v1.2 behaviour):** Back long-press, Home button, Smart Mouse, Touch Compatibility, D-pad modes, settings panel, diagnostics crash fix, focus capture. Not run on any device or emulator.
**Not unit-tested:** Android glue (InputRouter event building, HostActivity, menus).
**Blocked / limited by Android or firmware:**
- Physical Home/Back while Android routes keys directly to the virtual display (after clicking inside the app, per your report): FreeSize never receives those keys and cannot intercept them. Home is consumed by the system before any app sees it.
- Therefore the physical Home fix is NOT guaranteed. Workarounds provided: panel Home button, Menu key, and the Own-focus display flag (below).

## Display focus: analysis (hypothesis, not confirmed)
Your symptoms (Home dead until the black area or grey strip is clicked; Back going straight into the app) fit this: injecting input into the virtual display makes it the system's top-focused display, and the system then sends physical keys to it; clicking display 0 gives focus back. Code review: the display was created with the own-focus flag only on Android 14+ (SDK 34), so on Android 13 it would steal focus. v1.2 adds a setting (Input settings > Display focus): Auto (old behaviour), Own focus ON (flag set on any version), OFF. Try ON if Home still fails. Evidence: Input settings > Capture focus state, then click inside the app and wait 8 s; export the log. Look at `mTopFocusedDisplayId` / `FocusedDisplayId` in the two captures.
Existing "fullscreen Back opens panel" behaviour came from `handleBack()` opening the panel when no black margin existed; that and the overlapping key/callback paths (cause of the duplicate Back) are replaced.

## Known issues
- Hold-then-move in Touch profile cancels the app's long-press (a context menu it already opened may stay).
- Centre key that arrives only as a key (not a mouse button) is not turned into gestures; check the log to see what the remote sends.
- Gradle build never run. Log is lost if Android kills FreeSize without a Java crash.

## Build / signing
- `KEYSTORE=/path/freesize-debug.keystore WORK=/some/dir tools/build.sh` (see header for tools). `tools/test.sh` for tests. Gradle project (AGP 8.7.3) included but unverified.
- Signing key `freesize-debug.keystore` (alias debug, password android), SHA-256 65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6. Must be reused for updates.

## Next
Milestone C only after hardware results.
