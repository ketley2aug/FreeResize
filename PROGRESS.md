# Development checkpoint

Isolated 2.0-dev code 7. JDK 17, SDK 35.0.1 D8, workflow-pinned inputs, all four baseline JVM suites and local APK verification passed. DEV_BUILD=1 changes package and provider authority. Push builds use disposable keys. Official signing job and trusted refs unchanged. Next implement independent sessions and geometry. No stable release before hardware acceptance.

## Workspace implementation

Single shell process, separate binder and SurfaceView per slot, geometry and navigation, selector, picker, workspace preferences and edit mode. See HARDWARE-VALIDATION.md. Local Java tests, D8 build and side-by-side installation passed. CI switched to D8 for Java 8 method references. Next test pan, restore, mixed mode, input and cleanup. No official key used.

CI run 51396129042 lacked sdkmanager. Replaced PATH dependency with hash-verified standalone D8 from R8 8.6.27. Local pinned compiler test and APK verification passed. Hardware vertical pan moved the viewport without changing either remaining display ID.

## Hardware checkpoint

Pinned compiler run 51396375006 passed. Added compact workspace dialogs, automatic relaunch, display diagnostics, inertia, optional D-pad switching, responsive library columns, density fix, screenshots, build guidance and repeatable Neckband test. Four legacy suites and 2160 geometry cases passed. See HARDWARE-VALIDATION.md for the distinction between physical and simulated results.

Continue on develop/v2.0. Check latest CI and wearer feedback before more device interaction. The installed development certificate is local to the original workspace. Reuse cache/dev.jks via the local scripts/build there. A different disposable CI signing identity cannot upgrade it. Stable v1.5 and the protected official signing environment remain untouched. No project-specific system installation or global shell edits. The SDK, GitHub CLI, ADB and macOS may maintain their own normal state outside the workspace.

Before release finish physical regression, user acceptance, final version metadata, CI, signing, certificate and upgrade verification. Do not merge, tag or publish while gates remain open. Verify published downloads and preserve a cleanup report before requesting separate Trash confirmation.

## Wearer validation • 24 December

Five modes reported physically tested on two models, recorded in HARDWARE-VALIDATION.md. No acceptance for release. Next separate the selected window controls from workspace settings and add persistent borders. The installed Dev APK matches the last recorded checksum.

## Position and border checkpoint

Window position and Workspace separated. Default transient borders and optional persistent outlines installed on Dev. See HARDWARE-VALIDATION.md for measured results and the early thermal stop. Both Dev and stable remain installed. Four legacy suites, 4,320 combined JVM layout and placement cases, the isolated code 6 → 7 update and Dev update passed. Official signing remains gated. Do not resume the heavy workload automatically. Investigate thermal behavior from a cooled baseline, then complete wearer checks. No main merge, release, tag or cleanup authorized.

## v2.0.0-beta.1

The wearer approved the revised UI and overall experience for a public beta only. This supersedes the previous hold on beta preparation. Stable publication remains blocked by issue #10. Issue #11 tracks additional regression work. All local JVM suites and the isolated Android upgrade fixture passed with beta metadata. Production signing uses the existing protected workflow on milestone-e. Preserve main and the v1.5 release. See docs/v2/RELEASE.md for the release text. Verify GitHub publication and downloaded assets before any cleanup, which requires separate user confirmation.

## Published public beta

[FreeSize v2.0.0-beta.1](https://github.com/ketley2aug/FreeResize/releases/tag/v2.0.0-beta.1) was published as a prerelease from 25c05e0. [Artifact verification and cleanup review](docs/v2/BETA-VERIFICATION.md) records successful independent download, signature and checksum checks. Main and latest stable remain v1.5. Keep the thermal blocker open. No further stress testing or stable release is authorized by this checkpoint.
