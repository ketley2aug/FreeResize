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
- Long-press the black area: menu.
- Back: goes to the app. If there is no black area large enough to press (for example
  100% with the Screen ratio), Back opens the menu; the menu has its own Back button.
- 100% means the largest window of the chosen ratio that fits your screen.
- Restart app: use if the app looks stretched or letterboxed after a resize, or did not move
  into the window. It force-stops the app, so unsaved work in it is lost.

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
Open this folder in Android Studio and press Run. A build from Android Studio is signed
with a different key from the prebuilt APK, so uninstall the prebuilt one first.
