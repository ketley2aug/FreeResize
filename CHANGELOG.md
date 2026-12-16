# Changelog

## 1.1 (Milestone A: input foundation)
- Mouse/air-mouse: hover, scroll (vertical and horizontal) and button press/release events are now forwarded (previously only touch-style events were).
- Forwarded events keep their real device id, input source, button state, action button, precision and edge flags (previously device id 0, action button lost).
- D-pad and keyboard keys are now forwarded to the hosted app with repeat count, meta state, device and source preserved. Back, Home, App-switch, Power and volume stay with the system.
- New input diagnostics: off by default, bounded to 3000 lines, no typed characters. Start/stop/clear/export on the main screen; a Log toggle in the control panel.
- Service version bumped to 2 so the updated service is started after install.
- versionCode 2. Package name and signing key unchanged.

## 1.0
- Baseline: virtual-display app window, 12 aspect ratios, 30-100% slider, per-app settings, Shizuku.
