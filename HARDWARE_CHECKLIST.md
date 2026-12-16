# Hardware checklist - FreeSize 1.2 (install over 1.1: adb install -r)
A. Logging: main screen > record; open Chrome; click/move; Exit; Export. No crash? File in Downloads?
B. Back (Native profile): short press = one Back in app. Hold 0.5 s = panel opens, app does NOT go back. Release = nothing. Back with panel open = panel closes, app unaffected. Test at 40% and 100%.
C. Home: click inside app, press Home. Works? If not: Input settings > Display focus = "Own focus ON", Restart, repeat. Also test panel "Home" button.
D. Focus evidence (if C failed): Input settings > Capture focus state, click inside app, wait 8 s, Exit, Export, send me the log.
E. Smart Mouse (Chrome): click link; click-drag selects text; hold still ~0.5 s then release = right-click menu; hold still then move = page scrolls; wheel scroll; any double clicks?
F. Touch Compatibility (media app): click = tap; hold = long-press; drag = swipe; hold+move = scroll; wheel = scroll.
G. D-pad: Mouse scrolling; Touch swipe scrolling; Vertical-only (Up/Down scroll, Left/Right seek in player). Hold a key: smooth, no stuck touch?
H. Settings: sliders by D-pad; values remembered per app; Reset works.
I. Regression: Chrome clicks, keyboard, ratios, slider, Restart, Exit, black-area long-press.
Report each as pass/fail with the exported log for failures.
