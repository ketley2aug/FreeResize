# FreeSize 2.1.0

Owner accepted the 2.1 Polish and Visual development builds and authorized 2.1.0 completion on 24 December 2026. The [thermal investigation](https://github.com/ketley2aug/FreeResize/issues/10) remains an unresolved known limitation, not a verified fix. Official signed device upgrade and sustained thermal validation remain outstanding. See [validation](HARDWARE-VALIDATION.md) and [progress](PROGRESS.md).

## Historical status • v1.5

Package com.freesize.app, versionName 1.5, versionCode 6, same signing certificate as v1.4 (SHA-256 65639e5306e5...2c16c6).

## Software-verified
- Compiled and signed with tools/build.sh (manual toolchain).
- Pure-Java tests pass: GestureTest, HotspotTest, PositionTest, PersonalizationTest (ratios, density, presets, favourites/recents, appearance, defaults, global reset vs presets, library merge).

## Hardware verified
- Owner checklist: 27/28 initially accepted after correction of the reported missing Delete button; all five targeted retests passed on corrected commit cd0bc57.
- Official signing run 49981309536 passed with original certificate and v3 signature.

## Not verified
- Gradle build, other Android devices, and exhaustive long-duration testing.

## Deferred
- Cursor customization: no safe, testable seam without touching the protected input/hosting path.
- Milestone F (optimisation) is next.

## Known limitations
- Apps respond differently to density changes (some ignore, some restart a screen).
- Accepted v1.4 limits unchanged (Home after click inside app, nav strip with Immersive, unrecognised remote button).
- Settings and library recreate when Appearance changes.
