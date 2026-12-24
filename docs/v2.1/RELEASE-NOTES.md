# FreeSize 2.1.0

FreeSize is a lightweight Android 13+ workspace for arranging up to three independent apps on XR glasses.

## New in 2.1.0
- Native floating window toolbars and a nine-icon workspace dock, with consistent spacing, hover highlights and static frosted capsules.
- Automatic layout adapts to landscape and portrait; Freeform is explicit, with confirmation and Undo.
- Context-aware menus follow the selected window or pointer. Aspect ratio dropdown and multiple named saved workspaces.
- Friendly Mouse Mode names, optional Guide & Tips with Skip All, Android Home Screen and confirmed Close All Apps.
- Default bottom-left long press, Android-managed focus and always-visible window borders.
- Existing searchable app library, favourites, recents, dynamic refresh and per-app settings retained.

## Known thermal limitation — please read
Severe Android throttling was observed on a VITURE Pro Neckband with three media windows at 1920 × 2160. The test was stopped; the root cause is unresolved. **Avoid that workload.** Use fewer/lighter apps, stop use if hot or warned, allow cooling and keep Android thermal protections enabled. [Follow issue #10](https://github.com/ketley2aug/FreeResize/issues/10). No claim of sustained thermal safety.

## Installation
Install on Android 13+ with Shizuku. The original signed APK has application ID `com.freesize.app`, version code 8. It is intended to update v1.5 or v2.0 beta without uninstalling; back up important data first and stop if Android rejects the signature. Verify SHA256SUMS.txt. Close other FreeSize variants before starting; their data is separate. Do not install the disposable CI APK over the official app.

Owner accepted the Polish and Visual development builds. Automated regression suites passed; the final original-signed device upgrade and long-duration thermal tests have not been physically verified. Earlier stable v1.5 remains available.
