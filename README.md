# FreeSize 2.0 development

This branch runs up to three Android apps in a flat workspace on XR glasses. The current stable download is still v1.5. The v2 APK is a development build for Android 13 or later with Shizuku 13+. It uses an isolated application ID and a separate test certificate. Leave the stable app installed.

![Clock and Calculator in independent windows on the Neckband](docs/v2/workspace.png)

## Using the workspace

Open FreeSize Dev, grant Shizuku permission and choose an app. Long-press black space to open the panel. Use **Add app** to open the library. A fourth app prompts for a replacement. Click inside a window to focus it or select the app name at the top of the panel. The size slider, aspect ratio, scaling, input, restart and close commands affect the selection. Restart stops that package before relaunching it.

![Selected app controls](docs/v2/controls.png)

* Drag from black space to pan in either direction. Dragging inside an app interacts with it. Hold still on black to open controls. Back returns one menu level or goes to the selected app.
* Under **Workspace**, choose Automatic, Horizontal, Vertical, Mixed or Freeform. Mixed tries a pair next to a third window. Workspace settings apply to all apps.
* Open **Window position** for the selected app. Use the nine presets, horizontal and vertical sliders or **Reset position**. In a multi-app workspace, moving an app switches to Freeform and finds the nearest clear spot if the requested position is occupied. **Edit layout** lets you drag windows. Tap black or press Back to finish.
* Choose **Workspace → Window borders**. **While positioning** is the default. It outlines the selected window while its position panel is open and the moving window during a drag. **Off** hides outlines and **Always visible** outlines all visible windows. Your choice persists.
* Use **Workspace → Fit all apps** for an overview or **Window position → Maximize** for a single app. Repeat the control to restore. **Center selected app** scrolls to the current window.
* Spacing and margin buttons cycle through values. Scrollbars cycle between Auto-hide, Always and Disabled. Only overflowing axes have bars. Move the pointer to the right or bottom edge to reveal hidden bars.
* Optional inertia continues a drag after release. Optional D-pad switching reserves left and right for cycling apps. Enable a corner hotspot or learn a remote shortcut before covering all black space.
* **Restore on launch** reopens the saved apps when starting a fresh workspace. Android controls each app's internal state. **Close all apps** clears the list. To return to stable, close the Dev workspace and open FreeSize from the launcher.

See [build and installation](BUILD.md), [architecture](ARCHITECTURE.md), [hardware results](HARDWARE-VALIDATION.md), [limitations](KNOWN-ISSUES.md) and [progress](PROGRESS.md). A sustained three-app media test reached severe Android thermal throttling at 1920 × 2160. See the hardware report before testing. An official v2 upgrade is pending hardware acceptance. Do not install a CI test APK over stable.

## Stable v1.5 guide

FreeSize opens an installed Android app in a resizable window on a black background. Designed for external-display Android devices, especially the VITURE Pro Neckband. This is a community project, not affiliated with VITURE, XREAL or Shizuku.

## Download and compatibility

[Download v1.5](https://github.com/ketley2aug/FreeResize/releases/tag/v1.5). Use the official release APK, not a CI TEST ONLY artifact. Android 13+ and Shizuku 13+ required. Tested on VITURE Pro Neckband (Android 13), with XREAL glasses, Bluetooth air mouse and keyboard. Other devices are unverified. See [v1.5 validation](docs/CI-VALIDATION-v1.5.md). Verify the APK using SHA256SUMS.txt attached to the release.

## Features

- 30–100% window size, 12 aspect ratios and per-app settings.
- Window positioning presets and sliders; text/icon scaling.
- Custom ratios, density scaling, per-app presets, appearance and new-app defaults.
- Favourites, Recent and automatic app-library refresh.
- Compact 11×5 app library and frosted-style controls.
- Mouse, keyboard and D-pad forwarding; configurable input profiles.
- Optional corner hotspot and remote menu shortcut.

## Set up
1. Install Shizuku (https://shizuku.rikka.app/download/) and FreeSize.
2. Turn on Developer options, then Wireless debugging (needs Wi-Fi).
3. In Shizuku tap **Pairing**. In Wireless debugging choose **Pair device with pairing code**,
   and type the code into Shizuku's notification.
4. In Shizuku tap **Start** (repeat after every reboot).
5. Open FreeSize, tap **Grant permission**, then tap an app.

Other Android devices are untested. Do not disable device security controls merely to run FreeSize.

## Controls
- Long-press the black area, or (optional, Settings > Menu shortcuts) the invisible corner hotspot or an
  assigned remote button, to open the control panel. Back closes the panel; otherwise Back goes to the app.
- Panel: window size (30-100%), 12 aspect ratios, text/icon scaling, Window position (3x3 presets + sliders,
  saved per app), Input settings, Menu shortcuts, Back / Home / Restart / Close App.
- Settings > Immersive mode requests hiding system bars (off by default); the Neckband bottom strip can remain.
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


## Known Neckband limitations

Physical Home may require clicking the black area first. Bottom navigation space may remain reserved even at 100% size. Remote shortcut recognition varies by device. This is a single hosted-app resizer, not a spatial multi-window or head-tracking system.

## Privacy and permissions

Shizuku grants shell-level capabilities for virtual displays, app launching and input forwarding. Only grant permission if you trust the app. The v1.5 manifest does not request INTERNET permission. Optional diagnostic logging is off by default; exported logs can contain device names, app identifiers, input event metadata and crash details. Review before sharing. Typed printing characters are intentionally hidden in diagnostic logs. Hosted apps have their own privacy policies. Stop Shizuku or revoke FreeSize permission when not needed.

## Build and development

See [CI validation and build handoff](docs/CI-VALIDATION-v1.4.md). CI uses pinned Shizuku/framework revisions and disposable test signing by default. Do not install test-key APKs over the official release. Gradle configuration is unverified. Keep all signing keys outside Git. Historical tags are imported snapshots; main is the stable branch.

## Licensing

FreeSize's own code is licensed under the [MIT License](LICENSE) (SPDX: MIT), including the owner's original code in historical versions v1.0–v1.4 and subsequent versions unless stated otherwise. Third-party components retain their respective licenses; see [third-party notices](THIRD_PARTY_NOTICES.md). Distributions must include applicable copyright and license notices. The license does not grant access to the official signing key or imply endorsement of modified builds.
