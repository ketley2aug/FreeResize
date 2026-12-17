# Hardware checklist - FreeSize 1.4 (adb install -r over 1.3)
Mark PASS / FAIL / NOT TESTED. Nothing below has been verified yet.

## Installation and preferences
- Installs over v1.3 without uninstalling
- Existing per-app sizes, ratios, input settings, scaling kept
- Existing global settings, hotspot configuration, display focus kept
- No unwanted migration (apps do not jump back to 75%)
- New apps: 75%, 16:9, Touch Compatibility, Mouse Scrolling, Center position

## App library
- Compact centred panel on black; about 11 columns x 5 rows
- Smaller circular icons, artwork not awkwardly cropped; names readable, long names handled
- Search works; grid scrolls smoothly; dragging does not launch an app
- Air mouse hover highlights the icon under the pointer, moves to the next, clears when leaving
- Click/press/drag never highlights the first icon incorrectly
- Click launches the right app; long-press opens that app's menu (Open / Reset size / Cancel)
- D-pad moves between icons with a clear focus ring; centre OK launches; keyboard navigation works
- Shizuku banner appears only when there is a problem

## Visual quality
- Smoked frosted glass with hairline borders; no Liquid-Glass-style effects
- Same component sizes in every menu; compact spacing; text readable through the glasses
- Thin sliders with small round thumbs everywhere; easy to grab with the air mouse
- Pill switches, capsule buttons; hover, pressed and D-pad focus clearly visible
- No clipped or overlapping controls; no unneeded scrolling; surround pure black; hosted window undecorated

## Main control panel
- Everything fits with no scrolling (header, size, 12 ratios, scaling, Window position / Input / Shortcuts, Back / Home / Restart / Close App)
- Size slider works (mouse and D-pad); all 12 ratios work; grouping and order General / Portrait / Landscape correct
- Scale text and icons works; header shows size, ratio and position
- Close App is labelled correctly, closes the hosted app and returns to the library (FreeSize itself does not exit)
- Back, Home, Restart work; no input leaks into the hosted app while the panel is open; opens/closes smoothly

## Detailed settings
- Input settings is clearly more compact, shows "applies to this app only", conditional options appear correctly, Reset works
- Menu shortcuts compact; remote learn/test/clear flow; hotspot corner picker, size and hold sliders, Preview
- Global settings compact: shortcuts, immersive, display focus, reset sizes, diagnostics, Shizuku, about
- Scrolling only when needed; headers stay fixed; D-pad and air mouse work throughout

## Global size reset
- Settings > Reset all app window sizes to 75% shows a confirmation
- Every app's size returns to 75%; ratios, input, scaling, positions and global settings preserved; persists after restart

## Immersive Mode
- Off by default; turn on: bars hide; turn off: normal bars return
- Swipe from an edge shows bars temporarily; state restores after Home / app switch / dialogs; no flicker or loop
- Window geometry updates correctly when bars appear/disappear

## Fullscreen
- 100% with a matching ratio fills the available area; other ratios keep proportion; no stretching
- Hotspot works at 100%; fullscreen warning still appears; per-app and global size recovery work

## Window positioning
- All nine presets move the window; custom horizontal and vertical sliders work; Reset position returns to Center
- Window always stays inside the display; position kept per app and after FreeSize restart
- Position stays valid after size and ratio changes; saved position returns after leaving 100%
- At 100% movement is limited naturally on any filled axis (panel explains it)

## Input coordinates (test centred, corner and custom positions)
- Chrome clicks, taps, text selection, mouse drag
- Touch Compatibility scrolling, media catalogue scrolling, D-pad Mouse Scrolling, D-pad Touch Swipe
- Media playback controls, Bluetooth keyboard, pointer responsiveness
- Black-area long-press works next to the moved window; corner hotspot stays at the physical display corner (does not move with the window)

## Diagnostics
- Record, clear, export, share, capture focus state
- Log contains GEOM / INSETS / IMMERSIVE / POS / LIB lines; no typed text


# v1.5 additions (all untested)
## Install and visual
- [ ] Installs over v1.4, settings kept. [ ] Panel readable at 97%; General/Portrait/Landscape each on one line; main panel no scrolling.
## Library
- [ ] Tabs work; hover, D-pad, drag-scroll, search still fine; no first-icon highlight bug.
- [ ] Add/Remove favourite persists after restart. [ ] Recent: order, no duplicates, only after successful launch; Clear + confirm.
## Automatic refresh
- [ ] 1 Install an app while FreeSize runs. [ ] 2 Return: it appears. [ ] 3 Uninstall: it disappears.
- [ ] 4 Update an app: entry/icon/label correct, not removed. [ ] 5 Favourites, Recents, search still work. [ ] 6 No restart needed.
## Custom ratios
- [ ] Editor; invalid/duplicate rejected; Apply, Save, Edit, Delete; reusable in another app; delete keeps app's ratio.
## Scaling
- [ ] Automatic = old Scale ON; Original = old Scale OFF; Custom applies on release; window never moves/resizes; Reset scaling.
## Presets
- [ ] Save, Apply (single resize), Update, Rename, Delete; Open with preset; "Reset all sizes" leaves presets.
## Appearance / defaults
- [ ] Opacity preview and slider; six accents; Close App stays red; Reset appearance.
- [ ] Defaults affect only never-opened apps; Restore factory defaults.
## Regression
- [ ] Hotspot, remote shortcut, Back, Immersive, input profiles, fullscreen warning dialog.
