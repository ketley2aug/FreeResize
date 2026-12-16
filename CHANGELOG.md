# Changelog

## 1.4 (Milestone C refinement + Milestone D)
**Preferences:** installs over v1.3 and keeps every per-app and global setting. No new migration (prefs version stays 13).
New keys: per-app position `/px` `/py`, global `g.immersive`.
**Visual redesign (all screens share one design system in `Ui`/`Overlay`)**
- Dark smoked frosted glass, hairline translucent-white borders, capsule buttons (36 dp), pill switches, compact option rows, 12-15 sp type. No blur, shaders or reflections.
- New thin slider everywhere: 3.5 dp rounded track, 14 dp round thumb, 48 dp touch target, hover/pressed/focus states, Left/Right keys. Used for window size, scroll sensitivity, long-press threshold, hotspot size/duration, horizontal/vertical position.
- App library: centred glass panel (84% of the display), target 11 columns x 5 rows, circular icons rendered once from the real app icons (adaptive icons keep their artwork), search and settings inside the panel, slim Shizuku banner only when needed.
- Library hover fix: v1.3 used a `GridView` whose items are not clickable, so Android never sent them hover/pressed states and the grid selected its first item. Each app is now its own clickable, focusable cell (hover, press, D-pad focus per icon; drags scroll without launching).
- Control panel: compact (about 560 dp wide, about 445 dp tall at density 1.5) with no scrolling: header (icon, name, size - ratio - position, close), size slider, three aspect rows with proportional miniatures, scale toggle, Window position / Input settings / Menu shortcuts, Back / Home / Restart / **Close App** (renamed from Exit, subtle red, same action).
- Input settings, Menu shortcuts, Global settings and dialogs rebuilt with the same components; fixed headers with scrolling bodies.
**Milestone D**
- Window positioning: 3x3 presets + custom horizontal/vertical sliders + Reset position, saved per app as fractions of the free space (resolution independent, always inside the display, survives size/ratio changes and fullscreen round-trips). Input coordinates stay window-relative so clicks, hover, drags and scrolls map correctly; gestures in progress are cancelled when geometry changes.
- Immersive mode (global, off by default): edge-to-edge, short-edge cutout mode, system bars hidden with swipe-to-reveal, re-applied only on focus gain. Off keeps the validated v1.3 behaviour in the host screen.
- Settings: Immersive toggle, **Reset all app window sizes to 75%** (confirmation, size only).
- Diagnostics (bounded, off by default): GEOM (display bounds, window, origin, position, preset, clamping, black area, hotspot rect), INSETS, IMMERSIVE, POS, PREF and LIB hover lines.
**Unchanged:** input engine (`InputRouter`, `GestureEngine`, `SwipeAnimator`, `DupFilter`), `HotspotGesture`, `ResizeService`, virtual display creation and Shizuku code. Accepted limits stay accepted (physical Home after clicking inside an app, spare remote button, no Back long-press).
versionCode 5, same package and signing key.

## 1.3
Stabilisation + first redesign. Defaults, one-time migration, remote shortcut, corner hotspot, fullscreen recovery.
## 1.2 / 1.1 / 1.0
Input engine and profiles / input forwarding and diagnostics / baseline.
