# FreeSize 2.1.0

FreeSize lets you arrange up to three Android apps on a black, two-dimensional workspace in XR glasses. Each app runs on its own virtual display. FreeSize measures the usable viewport, accounts for system insets and follows display changes. Your canvas can extend beyond the visible screen in both directions.

> [!WARNING]
> **Unresolved thermal issue.** A VITURE Pro Neckband running three windows with media activity at 1920 × 2160 reported severe Android throttling and a skin sensor reading near 55 °C. Testing stopped early. Extended thermal validation has **not passed**. Avoid that workload. Stop use if the device becomes hot or reports a thermal warning. Let it cool and follow the manufacturer's guidance. Keep Android protections enabled. [Investigation #10](https://github.com/ketley2aug/FreeResize/issues/10)

[FreeSize 2.1.0 APK and checksums](https://github.com/ketley2aug/FreeResize/releases/tag/v2.1.0) · [Previous v1.5](https://github.com/ketley2aug/FreeResize/releases/tag/v1.5) · [Known issues](KNOWN-ISSUES.md)

![Clock and Calculator on the VITURE Pro Neckband](docs/v2/workspace.png)

## Install or update

1. Use Android 13 or newer and [Shizuku 13+](https://shizuku.rikka.app/download/). The tested device is the VITURE Pro Neckband V1231 on Android 13. Other Android hardware is unverified.
2. Download **FreeSize-2.1.0.apk** and **SHA256SUMS.txt** from the 2.1.0 release. Verify the APK checksum before installing. On macOS, run `shasum -a 256 -c SHA256SUMS.txt` in the download folder.
3. For an official v1.5 installation, save work first, open the APK and choose **Update**. Both use `com.freesize.app` and the same original certificate. Version code increases to 8 (v1.5 was 6; v2.0 beta was 7). Keep the existing app and data. If Android rejects the signature, stop and check the APK source. An Android downgrade to v1.5 may require data loss. Stay on v1.5 if you need a reliable rollback.
4. FreeSize Dev uses a separate package and separate preferences. The official 2.1.0 APK updates the official app, leaving Dev independent. Only run one host at a time.
5. Start Shizuku. On first setup, enable Wireless debugging in Developer options, choose **Pairing** in Shizuku, pair using Android's pairing code and tap **Start**. Start the service again after reboot. Open FreeSize, grant the Shizuku request and select a light app to begin.

## Arrange apps

Long-press unused black space to open the panel. Reveal the bottom workspace dock with the pointer or menu shortcut. **App Library** opens installed apps without closing running windows. Use search, favourites and recents to find an app quickly. When all three slots are full, choose an app to replace or dismiss the prompt. Click a window to select it; hover near the top of each window for its own toolbar.

![Size, aspect ratio and controls for the selected app](docs/v2/controls.png)

Both images are historical captures from the 2.0 development build on the Neckband. The 2.1 dock and toolbar are not shown in these images.

- **Window toolbar:** move, Back, Switch app, Restart, Window settings, Maximize/Restore, Undo and Close. Narrow windows use an overflow menu. Hover to reveal; visibility is configurable.
- **Workspace dock:** App Library, Layout, Fit All/Actual Size, Workspace Overview, Saved Workspaces, Workspace Settings, Android Home Screen, Global Settings and Close All Apps. Close All requires confirmation.
- **Saved Workspaces:** save and reopen multiple named arrangements of up to three apps. Missing apps are skipped; Android manages internal app state.
- **Window position** offers nine presets, horizontal and vertical adjustments, reset, maximize and restore. **Edit layout** lets you drag windows. Tap black or press Back to finish. Manual movement in an automatic layout asks for confirmation before switching to Freeform and supports Undo.
- **Workspace** offers Automatic, Horizontal, Vertical, Mixed and Freeform layouts. Set spacing, margins, snapping and centering. Drag black space horizontally, vertically or diagonally to pan. Auto-hide scrollbars appear near overflowing edges. Inertia is optional.
- **Window borders** in Workspace defaults to **Always visible**. Choose **Off** or **While positioning** to change it.
- **Fit all apps** gives a temporary overview. **Center selected app** moves to that window. **Restore on launch** reopens available apps and their saved layout. Android controls each app's internal state. **Close all apps** empties the saved list.
- **Size and aspect** apply to the selected app. Choose 30–100% of the largest fitting rectangle, a built-in or custom ratio, display scaling and saved presets. Restart stops the selected package and may discard unsaved work.

## Input and recovery

Drag inside a window to interact with that app. Keyboard and D-pad events received by FreeSize target the selected app. **Mouse Mode** offers Standard Mouse, Smart Mouse and Touch Mode. D-pad Mouse Scrolling remains available. Optional D-pad switching reserves left and right for selecting apps. Back returns one menu level or goes to the hosted app. Home, remote buttons and media keys can be routed directly by Android.

Bottom-left corner long press is enabled by default; change it or learn a remote menu shortcut in settings. Android-managed focus is the default. Guide & Tips can be revisited in the menu or skipped entirely. If input stops, reselect the app and check its profile. If launch fails, check Shizuku and permission first. Some apps restrict secondary displays, pause playback or show black protected content. FreeSize does not bypass those restrictions. Close unused windows to reduce load.

## Display evidence

| Glasses or test method | Dimensions |
| --- | --- |
| XREAL XBX-A01+ • wearer tested | 1920 × 1080 |
| XREAL 1S • wearer tested | 1920 × 1200, 2560 × 1080, 3840 × 1080, 1920 × 2160 (8:9) |
| JVM simulation only | 2560 × 1200, 3840 × 1200, 1713 × 947 |

The five physical modes were tested on development builds. The owner accepted the 2.1 Polish and Visual development builds on 24 December 2026; this is not a new physical test of every mode on the final signed APK. These results do not establish thermal safety or every input and playback combination. See [hardware validation](HARDWARE-VALIDATION.md).

## Privacy and project information

Shizuku supplies shell privileges for display management, launches and input injection. Grant access only to trusted builds. FreeSize does not request Internet permission. Hosted apps have their own permissions. Optional diagnostics can contain device and app identifiers and event metadata. Review exports before sharing.

[Build and verification](BUILD.md) · [Architecture](ARCHITECTURE.md) · [Changes](CHANGELOG.md) · [Follow-up checks](https://github.com/ketley2aug/FreeResize/issues/11)

FreeSize is an independent community project. Original code is distributed under the [MIT license](LICENSE). See [third-party notices](THIRD_PARTY_NOTICES.md) for dependency terms.
