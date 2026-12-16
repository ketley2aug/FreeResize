# FreeSize project status - v1.5

Package com.freesize.app, versionName 1.5, versionCode 6, same signing certificate as v1.4 (SHA-256 65639e5306e5...2c16c6).

## Software-verified
- Compiled and signed with tools/build.sh (manual toolchain).
- Pure-Java tests pass: GestureTest, HotspotTest, PositionTest, PersonalizationTest (ratios, density, presets, favourites/recents, appearance, defaults, global reset vs presets, library merge).

## Not verified
- Gradle build has never been run.
- No hardware testing of v1.5. No screenshots exist; visual validation is pending.
- Android-side glue (panels, tabs, receiver, scanning, density on a real virtual display) is compiled only.

## Deferred
- Cursor customization: no safe, testable seam without touching the protected input/hosting path.
- Milestone F (optimisation) waits for v1.5 hardware results.

## Known limitations
- Apps respond differently to density changes (some ignore, some restart a screen).
- Numeric ratio fields with the air-mouse and on-screen keyboard are untested.
- Accepted v1.4 limits unchanged (Home after click inside app, nav strip with Immersive, unrecognised remote button).
- Settings and library recreate when Appearance changes.
