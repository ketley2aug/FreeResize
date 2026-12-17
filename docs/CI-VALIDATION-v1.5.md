# v1.5 validation

Tested source: `cd0bc57d148b1e65a82afc833370437b6a24c4eb`.
Official build: https://github.com/ketley2aug/FreeResize/actions/runs/49981309536
Original-signed artifact: 17083051909. APK Signature Scheme v3 verified; certificate SHA-256 `65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6`.

Owner hardware report: VITURE Pro Neckband Android 13, XREAL glasses, Bluetooth air mouse and keyboard. Initial 28-item checklist subsequently corrected to 27 pass / 1 fail (invisible Delete control). PR #8 fixed zero-width Edit/Delete controls. Corrected build retest: 5/5 pass (visibility, edit, delete, active ratio preservation, persistence after restart); no new issues reported. Prior tests covered upgrade, appearance, library refresh, density, presets, defaults and input regressions. Full checklist was not repeated on corrected build.

Known limits: reserved bottom strip, Home focus, remote shortcut recognition, cursor customization deferred, other devices and Gradle unverified. Historical apps with no saved settings cannot be distinguished from new apps. Release uses exact tested APK, not a rebuild.
