# FreeSize — resizable Android apps for XR glasses

FreeSize opens an installed Android app in a resizable window on a black background. Designed for external-display Android devices, especially the VITURE Pro Neckband. This is a community project, not affiliated with VITURE, XREAL or Shizuku.

## Download and compatibility

[Download v1.4](https://github.com/ketley2aug/FreeResize/releases/tag/v1.4). Use the release APK, not a CI TEST ONLY artifact. Android 13+ and Shizuku 13+ required. Tested on VITURE Pro Neckband (Android 13), with Bluetooth air mouse and keyboard; other devices are unverified. The CI-built v1.4 passed 23/23 owner hardware tests. See [validation](docs/CI-VALIDATION-v1.4.md).

SHA-256 of original v1.4 release APK: `b3f9a09dcb8e9ec079563a283e87bae35f8dd88a1c4f541b673b9f38fcd083b9`.

## Features

- 30–100% window size, 12 aspect ratios and per-app settings.
- Window positioning presets and sliders; text/icon scaling.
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

Physical Home may require clicking the black area first. Bottom navigation space may remain reserved even at 100% size. Remote shortcut recognition varies by device. Newly installed apps may require restarting FreeSize to appear in the library. This is a single hosted-app resizer, not a spatial multi-window or head-tracking system.

## Privacy and permissions

Shizuku grants shell-level capabilities for virtual displays, app launching and input forwarding. Only grant permission if you trust the app. The v1.4 manifest does not request INTERNET permission. Optional diagnostic logging is off by default; exported logs can contain device names, app identifiers, input event metadata and crash details. Review before sharing. Typed printing characters are intentionally hidden in diagnostic logs. Hosted apps have their own privacy policies. Stop Shizuku or revoke FreeSize permission when not needed.

## Build and development

See [CI validation and build handoff](docs/CI-VALIDATION-v1.4.md). CI uses pinned Shizuku/framework revisions and disposable test signing by default. Do not install test-key APKs over the official release. Gradle configuration is unverified. Keep all signing keys outside Git. Historical tags are imported snapshots; main is the stable baseline and milestone-e is development.

## Licensing

FreeSize's own code is licensed under the [MIT License](LICENSE) (SPDX: MIT), including the owner's original code in historical versions v1.0–v1.4 and subsequent versions unless stated otherwise. Third-party components retain their respective licenses; see [third-party notices](THIRD_PARTY_NOTICES.md). Distributions must include applicable copyright and license notices. The license does not grant access to the official signing key or imply endorsement of modified builds.
