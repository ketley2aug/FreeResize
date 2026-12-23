# V1231 development validation

Android 13, HDMI 1920 × 1080 at 90 Hz. FreeSize Dev installed alongside v1.5. No physical mode changes.

* Opened Calculator, added Clock, then Shizuku from the library. Three independent 1376 × 774 virtual displays had resumed activities and three SurfaceView layers. Fit all showed all three rendered in one screenshot.
* ADB tap on 7 at reduced scale entered 7. Long press on black opened controls showing Calculator. Closing it removed its display. Clock and Shizuku retained both display and task IDs.
* One three-app sample reported host PSS 153471 KiB and thermal status 0. This excludes app processes and is not a sustained performance test.

The JVM matrix covers eight simulated viewport sizes, five layouts, three counts, three orientation patterns, two gaps and three size profiles. It checks containment, separation, fit, pan limits and contraction after reducing to a small window on a rotated viewport. All 2160 cases passed.

Pending physical checks include air mouse, keyboard, remote, media and audio, display reconnect, longer resource testing, signed upgrade and user acceptance.

## Follow-up development checks

* ADB black-area vertical swipe scrolled Clock above Shizuku, with the same two display and task IDs. Screenshot comparison confirmed movement. Maximize showed only Clock and restore returned to the earlier scroll position.
* Selecting Calculator, switching to 9:16, adjusting to 60% and restarting created a new Calculator task on its existing display at 348 × 618. The other tasks remained intact. Original density changed only Calculator to 240 dpi. Automatic returned it to 144 dpi while Clock stayed at 180 dpi.
* Tested mixed layout, fit, fourth-app chooser and cancellation, freeform drag, selector, horizontal layout and closing the selected app. ADB mouse tap followed by a number key entered the expected digits in Calculator. Back returned from scaling controls to the panel.
* With restore enabled an update of the isolated Dev APK reopened Clock and Shizuku in vertical layout at the saved offset. A later update restored Clock and Calculator with distinct dimensions.
* tools/neckband.py passed twice, including on the latest local APK. Counts were 2, 3, 3 after Fit, then 2. Both original task and display IDs survived each transition. Local APK SHA-256 was 5cf498c5220a441f085e1162b0b7d4356d18ae4b32336c286b01e3bd1891625e. Disposable CI APKs have their own checksum.

The two README images are real device captures using Clock and Calculator. No account apps were needed. Mouse-source ADB events do not validate Bluetooth ergonomics. Air mouse, external keyboard, remote, media, physical display reconnect, sustained load, full upgrade regression and wearer acceptance remain open. The JVM suite used 1920×1080, 1920×1200, 2560×1080, 2560×1200, 3840×1080, 3840×1200, 1920×2160 and 1713×947.

## Wearer report • 24 December 2026

The user physically tested the preceding FreeSize Dev build (6708e85) and reported satisfaction with Horizontal, Vertical, Mixed and Freeform layouts across the testing session. The report did not enumerate individual layout and mode combinations.

| Glasses | Physically user-tested display modes |
| --- | --- |
| XREAL XBX-A01+ | 1920 × 1080 |
| XREAL 1S | 1920 × 1200, 2560 × 1080, 3840 × 1080, 1920 × 2160 (8:9) |

The same five sizes are also in the JVM matrix. **Simulation only** covers 2560 × 1200, 3840 × 1200 and 1713 × 947. The earlier automated 1080p checks are separate evidence. This report does not establish input, audio, playback, thermal, reconnect or upgrade results, validation of later changes, or final acceptance.

## Position and border revision • 24 December 2026

Dev APK SHA-256 `456e5a20db158a64139818aef89f95c2be64d8931ed4b2426b1a5b3aeeda6eb7`. Same Dev signing certificate as the previous install. adb install -r succeeded alongside v1.5. Three existing apps restored. The V1231 reported HDMI 1920 × 2160 at 60 Hz. No mode override was issued. These are automated checks on this revision, separate from the earlier wearer report.

* JVM tests passed for the four existing suites, 2,160 layout combinations, 2,160 selected-window placements, border policy and coordinate checks.
* UI inspection showed different Window position and Workspace controls. Back returned to the main panel. A slider moved only the selected window from x=240 to x=58. An Edit layout drag returned it to x=240. SurfaceFlinger reported unchanged 1440 × 810 surfaces. Restored Vertical layout and the default border setting.
* Edge pixel samples confirmed the positioning outline on the selected app only, disappearance on panel exit, visibility during drag and disappearance on release. Always visible showed edges on all three and Off suppressed the outline even inside Position. Adjacent black pixels remained black. No private screenshots were retained in Git.
* Isolated test-only package update from v1.5 code 6 to v2 code 7 passed on Android 13 under a disposable certificate. Preserved synthetic size, ratio, position, density, input and Recent settings. A raw fixture initially failed because Android XML persisted extra indentation after a newline. Rereading the baseline before the update showed the same stored string across the upgrade and the same parsed app list. A separate process verified the persisted border key. No in-place official package update was attempted.

### Thermal blocker

The planned five-minute three-app run ended early. At the four-minute sample Android thermal status rose from 0 to 3 (severe). The thermal service subsequently reported a skin sensor near 55 °C. The Dev host was stopped via ADB and all three displays and active media tracks disappeared. This is not a stable-run pass. The device had already been in use before sampling. The data does not identify the cause or establish that the border or host caused the heating.

[Aggregate samples](docs/v2/thermal-sample.txt) show the same three task IDs and displays through all 17 observations. Host PSS ranged from 99,878 to 107,583 KiB. At least two layers advanced each sampling interval. A hosted UID had an active media track at 15 of 17 observations. No claim of continuous playback, audible output, synchronization, decoder quality or audio focus follows from this telemetry. Repeat under controlled conditions after cooling, starting with a light baseline. Do not repeat the high-load configuration while severe status persists.

## Beta.1 release preparation

The wearer accepted the latest Dev UI, separate menus, optional outlines and overall multi-app experience. The five physical mode reports above remain specific to Dev. No claims of new physical modes, all-app compatibility, sustained safety or official in-place installation are inferred.

The only app changes after 879d0c5 are the version strings in the package, settings and diagnostics. The manifest, preference schema and native input router match v1.5. The local production-package build reports com.freesize.app, 2.0.0-beta.1, code 7, minimum API 33 and target 35. The four legacy suites, 2,160 layout cases and 2,160 placement cases passed again.

The isolated Android 13 upgrade fixture passed seed, baseline reread, code 6 → 7 update with the beta metadata, and restart. It uses a disposable certificate and a separate test-only package. No official app was removed, overwritten or cleared. High-load testing was excluded. [Thermal issue #10](https://github.com/ketley2aug/FreeResize/issues/10) remains open. The earlier return to thermal status 0 after stopping Dev is evidence of recovery only.
