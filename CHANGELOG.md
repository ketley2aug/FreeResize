# Changelog

## 1.3 (Milestone B stabilisation + Milestone C visual redesign)
**Defaults / preferences**
- New defaults for every app: Touch Compatibility, D-pad Mouse Scrolling, 75% size, 16:9, Own focus ON. Diagnostics, corner hotspot and remote shortcut start off/unassigned.
- One-time versioned migration (prefs version 13) clears old per-app size, ratio, scaling and input overrides and sets Own focus ON. It touches only FreeSize's own preference keys (never other apps' data) and does not repeat.
**Navigation / shortcuts**
- Back long-press removed entirely (timers, menu opening, threshold setting). Back is now one immediate Back per press; with a panel open it closes the panel (submenus go up one level). Repeats are consumed and the system Back callback is de-duplicated.
- New: assignable remote-button shortcut with a temporary Learn session (15 s timeout, cancel, confirm), Test, enable/disable, reassign, clear. Stable identity = keycode + scancode + device descriptor / vendor+product. Works for keys and for extra mouse buttons. Protected: Back, Home, D-pad, centre, Enter, Power, typing keys. Toggles the panel, ignores repeats/release, duplicate-guarded. The old hard-coded Menu/Settings key handler was folded into this.
- New: invisible corner long-press hotspot (off by default; Top Right, 48 dp, 800 ms; corner/size/time adjustable; 3 s outline preview). Only presses starting in the corner are buffered; short clicks and drags are replayed normally.
- Fullscreen warning before a size/ratio change that leaves no black area while no backup shortcut is on (enable hotspot / set up remote / continue anyway / cancel).
- Per-app "Reset window size to 75%" from the app library (long-press an app).
**Visual redesign**
- Design system (Ui, Overlay): pure-black stage, simulated frosted glass (no blur), accent selection, hover/focus/pressed states, 15 sp minimum text, 56 dp targets, 120-170 ms fade/scale transitions only when opening/closing.
- App library: icon grid with responsive columns, search, settings entry, Shizuku banner only when there is a problem.
- Floating control panel: app header, size slider, grouped aspect ratios (General, Portrait, Landscape) with proportional miniatures, text/icon scaling toggle, Input settings, Menu shortcuts, Back/Home/Restart/Exit.
- Input settings (described profiles/modes, conditional controls), Menu Shortcuts settings (with corner picker), global Settings screen (shortcuts, display focus, diagnostics export/share, Shizuku, about).
**Unchanged:** input engine (Native/Smart Mouse/Touch Compatibility, D-pad modes), display creation, Shizuku, diagnostics.
- versionCode 4, same package and signing key.

## 1.2
Input engine (profiles, D-pad modes), diagnostics fix, Back long-press (now removed), focus capture, Own-focus option.
## 1.1 / 1.0
Input forwarding and diagnostics / baseline.
