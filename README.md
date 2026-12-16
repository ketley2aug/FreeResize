# FreeSize

Opens an installed Android app inside a resizable window on a black background.
Long-press the black area for a size slider (30-100%) and aspect ratio choices.

Requires Android 13 or later and Shizuku 13 or later.

## Set up
1. Install Shizuku (https://shizuku.rikka.app/download/) and FreeSize.
2. Turn on Developer options, then Wireless debugging (needs Wi-Fi).
3. In Shizuku tap **Pairing**. In Wireless debugging choose **Pair device with pairing code**,
   and type the code into Shizuku's notification.
4. In Shizuku tap **Start** (repeat after every reboot).
5. Open FreeSize, tap **Grant permission**, then tap an app.

On some phones you also need an extra switch for touch to work, e.g. Xiaomi:
Developer options > *USB debugging (Security settings)*. Oppo/OnePlus/Realme:
*Disable permission monitoring*.

## Controls
- Long-press the black area, or (optional, Settings > Menu shortcuts) the invisible corner hotspot or an
  assigned remote button, to open the control panel. Back closes the panel; otherwise Back goes to the app.
- Panel: window size (30-100%), 12 aspect ratios, text/icon scaling, Window position (3x3 presets + sliders,
  saved per app), Input settings, Menu shortcuts, Back / Home / Restart / Close App.
- Settings > Immersive mode hides Android's status and navigation bars (off by default).
- Settings > Reset all app window sizes to 75% (size only).
- 100% means the largest window of the chosen ratio that fits the available area.
- Restart app force-stops the hosted app, so unsaved work in it is lost. Close App closes the hosted app
  and returns to the FreeSize library (it does not exit FreeSize itself).

## How it works
A Shizuku user service (running as the ADB shell user) creates a trusted virtual display
that draws into a view in FreeSize, starts the chosen app on that display, and forwards
your touches to it.

## Limits
- Screens that block screen capture (many banking and streaming apps) may show black.
- Some apps refuse a second display or ignore resizing.
- The keyboard appears on the phone screen, not inside the window.
- Changing size or ratio can make an app reload its current screen.

## Build
Manual build used for every release (Gradle has never been run on this project):

    KEYSTORE=/path/freesize-debug.keystore WORK=/some/dir tools/build.sh   # -> $WORK/build/FreeSize.apk
    ANDROID_JAR=/some/dir/android.jar tools/test.sh                        # pure-Java tests

Needs JDK 17+, aapt2, aidl, dalvik-exchange, zipalign, apksigner, python3, git, curl. The keystore must be the
original FreeSize key (alias debug, password android) so updates install over earlier versions.
The Gradle files are kept for Android Studio but are unverified; an Android Studio build is signed with a
different key, so uninstall first.

## Repository history
The repository name is FreeResize; the Android app remains FreeSize (`com.freesize.app`).
Tags v1.0 through v1.4 are imported original source snapshots, not original development commits.
v1.4 is hardware accepted on VITURE Pro Neckband with known limitations: the bottom navigation area remains reserved, and physical Home may require clicking the black stage first. App library package refresh and personalization are planned for v1.5; fullscreen investigation and reproducible builds are planned for v1.6.
Keep the existing signing key outside Git. The original APKs are distributed separately from source.
