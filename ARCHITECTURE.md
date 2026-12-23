# FreeSize 2 development audit

Baseline main and v1.5 coincide at 10ecbaa. Installed Android 13 V1231 code 6 matches the official certificate. A copy of the installed APK is held outside Git. Keep stable installed and return to it from the launcher for rollback. No data downgrade is required.

The device advertises a built-in 1080p display at 120/60/48 Hz and external HDMI at 90/60 Hz (90 active), default density 240. Display IDs are runtime values. Activity Manager supports targeted launch. Shizuku server is running and stable has permission. Chrome and Discord are installed.

The v1.5 host owns one SurfaceView and one shell service whose create call releases its previous display. The planned workspace will give each surface a distinct binder in the same service process. Use measured inset-adjusted stage bounds for sizing, Android view transforms for local pointer coordinates and display IDs returned by creation for injection. Keep canvas geometry independent of display allocation.
