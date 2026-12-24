# FreeSize 2.1 — B: Workspace navigation

This independent development track is based on the official 2.0.0-beta.1 source.

## Implemented
- Bottom-centre dock reveals on pointer hover, hides on leaving, and has no invisible full-stage touch target. Normal pointer/touch dispatch, the black-area menu, learned remote shortcut, corner hotspot, scrollbars and panning remain in the existing input path. A Workspace Dock button in the old control panel explicitly opens it for D-pad/touch users; only that explicit mode owns navigation keys. Hover can be disabled in Workspace settings.
- Dock actions: previous/next open app (disabled with a single app), Add app (existing library), layout selection, Fit all apps/Actual size, Workspace overview, Workspace settings, Android Home Screen (original normal Android home action), and Global Settings. The dock can scroll horizontally when the display is too narrow for all buttons.
- Layout choice previews use copies of the existing workspace geometry and the same layout algorithm. The overview is a static vector rectangle map, marks the visible workspace area (or selected maximized window) and lets the user centre an app. No screenshots or additional app rendering.
- Lock window positions prevents ordinary editing and Position slider changes; deliberate layout changes and app-size/preset settings are still available.
- The previous Home button has become Workspace Dock; Android Home Screen is accessed there. The original Home intent has not changed.
- UI uses the existing FreeSize native controls/palette. There are no new dependencies, assets, live background animations, virtual displays, or polling loops.

## Integration
The named-workspace manager from track C is not referenced in this independent APK. Once C is accepted, add its `openSavedWorkspaces()` action to the Workspace Dock (and reconcile the switch indices in HostActivity.workspace). A's direct drag handles should respect `ws.locked`. Both tracks may touch the old ControlPanel action row; retain the Workspace Dock fallback after merging. Do not overwrite C's input handling or A's per-window controls.

## Validation
Static Java source parser and shell syntax check passed. The local JRE compiler module ran the 66-check DockPolicyTest plus the existing 2160 workspace and 2160 placement/border tests. These pure-Java tests check the reveal geometry including narrow and unusual displays, corners, outside presses, hover bridge and app cycling; they do not validate native view event routing. The environment lacks the Android SDK and official APK build prerequisites, so CI compilation and actual Android validation remain required.

## Hardware checklist
- [ ] With one, two and three hosted apps, hover near the centre of the lower edge to reveal the dock. Move away and verify it hides; click outside and ensure the app still receives the click.
- [ ] Verify normal mouse/touch clicks, hover, scrolling, dragging, keyboard routing, D-pad, physical Back/Home, corner hotspot, learned shortcut, old black-area menu and scrollbar panning remain usable.
- [ ] Open Workspace Dock via the old control panel with remote/D-pad or touch; verify focus, navigation, activation and Back dismiss. Turn hover off/on and verify manual access works even with hover off.
- [ ] Add app, previous/next, Fit all apps/Actual size, choose each layout, verify overview numbers/app list and centre selected app. Check no unwanted session creation/restarts from these controls.
- [ ] Test Lock window positions, attempt edit or Position panel, unlock, confirm drag/position work.
- [ ] Verify Android Home Screen opens the normal Android launcher, not a hosted application's Home. Reopen FreeSize and verify the previous workspace survives if Android keeps it alive. Test Global Settings and return.
- [ ] Test the dock on 1080p, 1200p, ultrawide, 3840x1080 and 1920x2160 modes including padding and display reconnect. Narrow docks must scroll. Stop if the device overheats or severe throttling appears.

Independent visual canvas zoom beyond baseline Fit All is intentionally deferred: continuous zoom/input scaling and thermal effects need Android lifecycle and physical input verification before introducing that risk.
