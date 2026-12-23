# FreeSize v2.0.0-beta.1 · Public beta

FreeSize lets you arrange up to three Android apps on a black, two-dimensional workspace in XR glasses. Each app runs on its own virtual display. FreeSize measures the usable viewport, accounts for system insets and follows display changes. Your canvas can extend beyond the visible screen in both directions.

> [!WARNING]
> **Unresolved thermal issue.** A VITURE Pro Neckband running three windows with media activity at 1920 × 2160 reported severe Android throttling and a skin sensor reading near 55 °C. Testing stopped early. Extended thermal validation has **not passed**. Avoid that workload. Stop use if the device becomes hot or reports a thermal warning. Let it cool and follow the manufacturer's guidance. Keep Android protections enabled. [Investigation #10](https://github.com/ketley2aug/FreeResize/issues/10)

[Beta APK and checksums](https://github.com/ketley2aug/FreeResize/releases/tag/v2.0.0-beta.1) · [Stable v1.5](https://github.com/ketley2aug/FreeResize/releases/tag/v1.5) · [Known issues](KNOWN-ISSUES.md)

![Clock and Calculator on the VITURE Pro Neckband](docs/v2/workspace.png)

## Install or update

1. Use Android 13 or newer and [Shizuku 13+](https://shizuku.rikka.app/download/). The tested device is the VITURE Pro Neckband V1231 on Android 13. Other Android hardware is unverified.
2. Download **FreeSize-2.0.0-beta.1.apk** and **SHA256SUMS.txt** from the beta release. Verify the APK checksum before installing. On macOS, run `shasum -a 256 -c SHA256SUMS.txt` in the download folder.
3. For an official v1.5 installation, save work first, open the APK and choose **Update**. Both use `com.freesize.app` and the same original certificate. Version code increases from 6 to 7. Keep the existing app and data. If Android rejects the signature, stop and check the APK source. An Android downgrade to v1.5 may require data loss. Stay on v1.5 if you need a reliable rollback.
4. FreeSize Dev uses a separate package and separate preferences. The beta updates the official app, leaving Dev independent. Only run one host at a time.
5. Start Shizuku. On first setup, enable Wireless debugging in Developer options, choose **Pairing** in Shizuku, pair using Android's pairing code and tap **Start**. Start the service again after reboot. Open FreeSize, grant the Shizuku request and select a light app to begin.

## Arrange apps

Long-press unused black space to open the panel. **Add app** opens the library without closing running windows. When all three slots are full, choose an app to replace or dismiss the prompt. Click a window or use the app name at the top of the panel to select it.

![Size, aspect ratio and controls for the selected app](docs/v2/controls.png)

Both images are real captures from the development build on the Neckband. They illustrate the workspace and main panel.

- **Window position** offers nine presets, horizontal and vertical adjustments, reset, maximize and restore. **Edit layout** lets you drag windows. Tap black or press Back to finish. Adjusting one window in a group switches to Freeform and avoids overlap.
- **Workspace** offers Automatic, Horizontal, Vertical, Mixed and Freeform layouts. Set spacing, margins, snapping and centering. Drag black space horizontally, vertically or diagonally to pan. Auto-hide scrollbars appear near overflowing edges. Inertia is optional.
- **Window borders** in Workspace defaults to **While positioning**. A 1.25 dp outline appears on the selected window in the position panel or during a drag. Choose **Off** or **Always visible** to change it.
- **Fit all apps** gives a temporary overview. **Center selected app** moves to that window. **Restore on launch** reopens available apps and their saved layout. Android controls each app's internal state. **Close all apps** empties the saved list.
- **Size and aspect** apply to the selected app. Choose 30–100% of the largest fitting rectangle, a built-in or custom ratio, display scaling and saved presets. Restart stops the selected package and may discard unsaved work.

## Input and recovery

Drag inside a window to interact with that app. Keyboard and D-pad events received by FreeSize target the selected app. **Input settings** offers native mouse forwarding, Smart Mouse and touch compatibility. Optional D-pad switching reserves left and right for selecting apps. Back returns one menu level or goes to the hosted app. Home, remote buttons and media keys can be routed directly by Android.

Set a corner hotspot or learn a remote menu shortcut before covering all black space. If input stops, reselect the app and check its profile. If launch fails, check Shizuku and permission first. Some apps restrict secondary displays, pause playback or show black protected content. FreeSize does not bypass those restrictions. Close unused windows to reduce load.

## Display evidence

| Glasses or test method | Dimensions |
| --- | --- |
| XREAL XBX-A01+ • wearer tested | 1920 × 1080 |
| XREAL 1S • wearer tested | 1920 × 1200, 2560 × 1080, 3840 × 1080, 1920 × 2160 (8:9) |
| JVM simulation only | 2560 × 1200, 3840 × 1200, 1713 × 947 |

The five physical modes were tested on development builds. The latest UI and multi-app experience were accepted separately. These results do not establish thermal safety or every input and playback combination. See [hardware validation](HARDWARE-VALIDATION.md).

## Privacy and project information

Shizuku supplies shell privileges for display management, launches and input injection. Grant access only to trusted builds. FreeSize does not request Internet permission. Hosted apps have their own permissions. Optional diagnostics can contain device and app identifiers and event metadata. Review exports before sharing.

[Build and verification](BUILD.md) · [Architecture](ARCHITECTURE.md) · [Changes](CHANGELOG.md) · [Follow-up checks](https://github.com/ketley2aug/FreeResize/issues/11)

FreeSize is an independent community project. Original code is distributed under the [MIT license](LICENSE). See [third-party notices](THIRD_PARTY_NOTICES.md) for dependency terms.
