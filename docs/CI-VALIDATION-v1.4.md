# FreeSize v1.4 CI validation

Owner-reported hardware validation, 2026-12-17: VITURE Pro Neckband, Android 13. 23/23 passed, zero failed or skipped.

- Installation/startup (4/4): in-place upgrade, preferences retained, startup, Shizuku.
- Rendering/input (7/7): Chrome, SmartTube playback, mouse click/hover, scroll, keyboard, D-pad, Back.
- Window management (6/6): size, ratio, position presets, position sliders, scaling, persistence.
- Interface/stability (6/6): 11×5 library, correct hover, black-area menu, corner hotspot, Close App, no new lag/crashes/glitches.

Validated original-key run: https://github.com/ketley2aug/FreeResize/actions/runs/49882069338 (commit d25c96d2a7998557ee7e855742df33743f8e9da8). Certificate SHA-256: 65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6. Historical v1.4 tag remains unchanged.

## Build handoff
Automatic pushes and PRs use disposable signing. Original signing is manual only on main or milestone-e: `gh workflow run build.yml --ref milestone-e -f original_signing=true`. Only trusted maintainers should have write access; repository secrets are not intrinsically branch-scoped. For stronger isolation move the key to a restricted GitHub environment and require approval where supported. Never commit the keystore. Verify certificate and checksum before installation. CI artifacts expire after seven days. OS packages and JDK patch versions are not fully pinned.

Milestone E starts from the validated v1.4 source. Preserve input behavior, preferences, package and signing identity; use versionName 1.5/versionCode 6. Review the incoming source diff before integration. Known Home focus and fullscreen strip limitations remain accepted/deferred. No v1.5 source is included in this infrastructure change.
