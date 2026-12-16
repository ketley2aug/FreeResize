# FreeSize - Project status

## Architecture
- `MainActivity`: Shizuku status/pairing help, app list and search, diagnostics controls.
- `HostActivity`: black stage with a `SurfaceView` (the app window). Forwards touch, generic motion (hover/scroll/buttons) and key events to the service. Long-press on the black area opens `OptionsMenu`.
- `ResizeService` (Shizuku user service, shell uid): owns the virtual display, launches the app on it, injects input with the display id set.
- `Sizing`: pure window geometry. `Diag`: bounded input log (one copy per process).
- AIDL: `IResizeService`. Native Java, no extra libraries beyond Shizuku API 13.1.5.

## Completed
- v1.0 baseline. Milestone A (v1.1): input forwarding and diagnostics. See CHANGELOG.md.

## Known issues / not verified
- Milestone A is NOT hardware-validated. It compiles and the APK is signed; behaviour on the VITURE Pro Neckband is untested.
- The cause of the Chrome page-click failure was not confirmed. Code review found missing hover, button press/release and scroll forwarding, a zeroed device id and a dropped action button; these are the likely causes. The diagnostic log is how to confirm.
- Diagnostics do not capture display-level focus inside the hosted app, only FreeSize window focus.
- Hidden `MotionEvent.setActionButton` is called by reflection; failure is logged as `ERR setActionButton`.
- Log lives in memory; if Android kills FreeSize the log is lost.
- Secondary mouse button is forwarded as-is; no gesture translation yet.

## Build
- Android Studio project (Gradle, AGP 8.7.3, compileSdk 35, minSdk 33). The Gradle build has never been run.
- The shipped APK was built with a manual script (javac, aidl, dalvik-exchange, aapt2, zipalign, apksigner) because Google/Maven hosts were blocked.

## Signing
- Updates install over the current APK only if signed with the same key: `freesize-debug.keystore` (alias `debug`, password `android`), delivered with this milestone. Keep a copy. Certificate SHA-256: 65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6.
- To sign from Android Studio use this keystore; otherwise uninstall first.

## Next milestone
- Based on your hardware results: fix anything the logs show, then smart remote gesture translation.
