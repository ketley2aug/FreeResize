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
