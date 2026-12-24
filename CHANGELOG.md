# Changelog

## 2.1.0 • version code 8

- Up to three independent apps on the adaptive two-axis workspace, now with orientation-aware Automatic layout and explicit Freeform confirmation.
- Per-window hover toolbar and nine-action workspace dock: original native icons, static frosted capsules, clear spacing, hover/focus highlights and distinct Layout and Workspace Overview icons.
- Context-aware menu anchoring, ratio dropdown, named saved workspaces, app library indicators, persistent skip-all tips and simpler terminology.
- Defaults: bottom-left corner long press, Android-managed focus, always-visible window outlines. Close All Apps requires confirmation.
- Existing app library search, favourites, recents, dynamic refresh and per-app preferences retained.
- Owner accepted the Polish and Visual development builds; 12 automated suites passed on Visual. Final signed installation and extended thermal validation are separate from that acceptance.
- **Known limitation:** severe throttling observed with three media windows at 1920 × 2160. Avoid this workload; stop if hot or warned and allow cooling. [Issue #10](https://github.com/ketley2aug/FreeResize/issues/10) remains open. No thermal fix is claimed.

## 2.0.0-beta.1 • public prerelease • version code 7

**Thermal warning.** Severe throttling interrupted the three-window media run. [Issue #10](https://github.com/ketley2aug/FreeResize/issues/10) blocks stable release.

- Separate per-window positioning from global Workspace settings. Manual adjustments preserve the other windows and avoid overlap.
- Optional 1.25 dp window outlines with Off, While positioning (default) and Always visible modes.

- Three independent display sessions, app selector and library picker.
- Adaptive two-axis canvas, five layouts, edit mode, scrollbars and optional inertia.
- Temporary overview and maximize, independent input and workspace restoration.
- Isolated development APK, pinned D8 and JVM plus hardware smoke tests.

## 1.5 (versionCode 6) - Milestone E: personalization and advanced controls
- Panel opacity default 97%; group labels measured to stay on one line; control panel still has no scrolling.
- Library tabs All Apps / Favourites / Recent (long-press to favourite; recent recorded only on successful launch, max 20, Clear with confirmation, also in Settings).
- Automatic library refresh: package-change receiver (only while the library is visible), cheap getChangedPackages check on return, background scan, icons decoded only for new/updated apps, search/tab/scroll/focus preserved, favourites/recents kept for temporarily uninstalled apps, updates are not treated as uninstalls.
- Custom aspect ratios (Custom tile -> editor with preview; Apply / Save / Edit / Delete / Cancel; validated, normalised, duplicates refused, saved globally, max 20).
- Display scaling: Automatic (= v1.4 Scale ON), Original (= v1.4 Scale OFF), Custom 50-150%. Per app, applied on slider release, Reset scaling. Only the virtual-display density changes.
- Per-app window presets (size, ratio, position, scaling; not input): Save, Apply (one display resize), Update, Rename, Delete; "Open with preset" in the library long-press menu.
- Settings: Appearance (opacity 85-100% with static preview, six accents, reset) and Default window settings for new apps (+ Restore factory defaults).
- Prefs: new keys only (g.def.*, g.ap.*, g.ratios, g.favs, g.recent, per-app /dmode /dval /presets); /scale still written for downgrade; tolerant readers for malformed values.
- Diagnostics lines (still off by default): RATIO, DENS, PRESET, PREF invalid, LIB refresh.
- Fix invisible Edit/Delete ratio controls and maintain editing index after deletion.
- Freeze defaults when an app is first configured; preserve legacy overrides. Apps with no historical settings cannot be distinguished from never-opened apps.
- Cursor customization: deferred (see PROJECT_STATUS).
- Unchanged: InputRouter, GestureEngine, SwipeAnimator, DupFilter, InputConfig, HotspotGesture, ResizeService, Position, Diag, Shortcuts, ShortcutLearn, Sizing.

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
