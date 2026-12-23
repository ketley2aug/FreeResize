# V1231 development validation

Android 13, HDMI 1920 × 1080 at 90 Hz. FreeSize Dev installed alongside v1.5. No physical mode changes.

* Opened Calculator, added Clock, then Shizuku from the library. Three independent 1376 × 774 virtual displays had resumed activities and three SurfaceView layers. Fit all showed all three rendered in one screenshot.
* ADB tap on 7 at reduced scale entered 7. Long press on black opened controls showing Calculator. Closing it removed its display. Clock and Shizuku retained both display and task IDs.
* One three-app sample reported host PSS 153471 KiB and thermal status 0. This excludes app processes and is not a sustained performance test.

The JVM matrix covers eight simulated viewport sizes, five layouts, three counts, three orientation patterns, two gaps and three size profiles. It checks containment, separation, fit, pan limits and contraction after reducing to a small window on a rotated viewport. All 2160 cases passed.

Pending physical checks include air mouse, keyboard, remote, media and audio, display reconnect, longer resource testing, signed upgrade and user acceptance. No other physical resolution verified.
