# FreeSize 2.1 Visual — acceptance candidate

Base: hardware-accepted Polish commit `c012a482dedbc6978eee7af28072158980f4dd4a`.

- Workspace dock: 42 dp targets, 6 dp gap and outer inset, 22 dp native vectors, thin dividers before Android Home Screen and Close All Apps.
- Window toolbar: 38 dp targets, 4 dp gaps and 5 dp inset, separators after Move and before Close. Narrow windows retain the native overflow menu; its width and hit region are calculated from the same rounded pixel sizes as the actual controls.
- Static frosted capsules respect the existing Appearance opacity. Idle buttons have no individual background; hover/press and keyboard focus have subtle state highlights, with destructive actions tinted red only during interaction.
- Layout uses a divided window; Overview uses a folded map. Fit All and Actual Size use opposing diagonal arrows; Maximize and Restore use distinct corner brackets. No icon font, blur, new library, or added background work.
- All existing callbacks, tooltips, hover/keyboard policies and saved workspace behavior are retained. The separately installed test package is `com.freesize.dev.visual`; it starts with separate app data and may require Shizuku approval. Close other host variants before launching it.
- CI runs the existing regression suites plus the viewport/density chrome test, validates the package and signature with a disposable CI certificate, and requires the APK to be below 250 KiB. No official key or release is involved.

## Wearer review (not yet verified)

1. Check icon legibility, spacing and contrast in the glasses, including hover, focus and disabled Undo.
2. Confirm all nine dock actions, especially Layout vs. Overview, and both states of Fit All.
3. Check full and compact window controls, dragging, menu anchors, maximize/restore and confirmed Close All.
4. Try landscape, ultrawide and portrait display modes with lightweight apps. Avoid the known high-thermal-load multi-media scenario (issue #10).
5. Accept the visual candidate before any integration or release.
