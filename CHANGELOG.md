# Changelog

## 1.2 (Milestone A fixes + Milestone B)
**Fixes**
- Diagnostics no longer crash: removed the hidden `InputEvent.getDisplayId()` call (suspected cause), every diagnostic path is guarded against Throwable, device lookup failures log "unavailable". Service log is pulled in 100k-character chunks (no oversized Binder replies). Log is saved on an uncaught exception and recovered on next start. Exceptions also go to logcat.
- Back key: one handler only. Short press = exactly one Back to the app; long press (default 500 ms) = open panel, nothing sent to the app; Back with a panel open = close panel only; repeats and the release after a long press are consumed. Gesture/nav-bar Back is de-duplicated against key Back (400 ms). Back no longer opens the panel just because the window is at 100%.
- Home: new "Home" button (panel and Input settings) opens the Android Home screen on the physical display without depending on the grey strip or on display focus.
- Menu / Settings keys open the panel (alternative shortcut).
**New**
- Input profiles per app: Native (default, unchanged v1.1 forwarding), Smart Mouse, Touch Compatibility.
- D-pad modes per app: Native, Mouse scrolling, Touch swipe scrolling, Vertical-only (mouse or touch). Sensitivity, hold threshold, Back threshold, wheel-to-touch option, reset.
- Duplicate protection: a centre key within 250 ms of a mouse press (either order) is ignored in the non-Native profiles.
- "Capture focus state" (now + 8 s later) logs filtered dumpsys window/input/activity/display focus lines for diagnosis. Display-focus flag selectable (Auto / Own focus ON / OFF), applied to the next window.
- tools/build.sh (reproducible APK build), tools/test.sh (unit tests).
- Service version 3, versionCode 3. Package name and signing key unchanged.

## 1.1
Mouse hover/scroll/button forwarding, key forwarding, diagnostics. Hardware-validated for Chrome clicks, D-pad, keyboard.

## 1.0
Baseline.
