# Development checkpoint

Isolated 2.0-dev code 7. JDK 17, SDK 35.0.1 D8, workflow-pinned inputs, all four baseline JVM suites and local APK verification passed. DEV_BUILD=1 changes package and provider authority. Push builds use disposable keys. Official signing job and trusted refs unchanged. Next implement independent sessions and geometry. No stable release before hardware acceptance.

## Workspace implementation

Single shell process, separate binder and SurfaceView per slot, geometry and navigation, selector, picker, workspace preferences and edit mode. See HARDWARE-VALIDATION.md. Local Java tests, D8 build and side-by-side installation passed. CI switched to D8 for Java 8 method references. Next test pan, restore, mixed mode, input and cleanup. No official key used.

CI run 51396129042 lacked sdkmanager. Replaced PATH dependency with hash-verified standalone D8 from R8 8.6.27. Local pinned compiler test and APK verification passed. Hardware vertical pan moved the viewport without changing either remaining display ID.
