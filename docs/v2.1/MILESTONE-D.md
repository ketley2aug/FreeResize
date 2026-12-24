# Milestone D: usability & accessibility checkpoint

- UI labels use Mouse Mode, Standard Mouse, Smart Mouse, Touch Mode and D-pad Mouse Scrolling. Existing enum values and saved prefs unchanged.
- Global Settings is clearly named, with advanced focus/log settings collapsed by default and Guide & Tips.
- One-time, non-polling contextual hints have Got it and persistent Skip all tips. Manual guide is always available; re-enable explicitly resets the tip history.
- About shows installed package version rather than a hardcoded beta string.
- Native Android views; no new dependency or assets.
- TipState JVM test covers first and second hint, no repetition and global skip. Physical readability/pointer behaviour pending. UI scaling and comprehensive accessibility redesign deferred for integration/feasibility review; no window/display sizing behaviour has been changed.
