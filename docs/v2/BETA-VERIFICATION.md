# FreeSize 2.0.0-beta.1 • publication and cleanup review

[Public prerelease](https://github.com/ketley2aug/FreeResize/releases/tag/v2.0.0-beta.1) · [Source](https://github.com/ketley2aug/FreeResize/commit/25c05e0f006719b9d119f5192c7a9bb961c84e72) · [Public APK](https://github.com/ketley2aug/FreeResize/releases/download/v2.0.0-beta.1/FreeSize-2.0.0-beta.1.apk)

## Artifact

| Check | Verified value |
| --- | --- |
| File | FreeSize-2.0.0-beta.1.apk |
| SHA-256 | `54e77c7309e045a1a829dd9bc68b248d8a5a7efc308c56bfbfd575a0e3dd39b0` |
| Signing certificate SHA-256 | `65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6` |
| APK signature | v3 verified, one signer, matches original v1.5 |
| Manifest | com.freesize.app, version code 7, minimum SDK 33, target SDK 35 |
| Remote tag | v2.0.0-beta.1 → 25c05e0f006719b9d119f5192c7a9bb961c84e72 |
| Release state | Public, prerelease, v1.5 remains latest stable |

Downloaded all four published files over unauthenticated HTTPS. APK, checksum, license and notices matched the staged files byte for byte. Verified the downloaded checksum and certificate, compared permissions and the decoded Android manifest with v1.5, and confirmed only the version fields changed. Public README matched the release tree. Repeat with `bash tools/verify-beta.sh` on the development branch using JDK 17, Android Build Tools, Git, curl and shasum.

## Provenance and testing

- [Development CI](https://github.com/ketley2aug/FreeResize/actions/runs/51413452237) passed. [PR #12](https://github.com/ketley2aug/FreeResize/pull/12) staged the same tree on milestone-e. Main and the v1.5 tag stayed at 10ecbaa.
- [Independent staging build](https://github.com/ketley2aug/FreeResize/actions/runs/51413690963) and [protected signing](https://github.com/ketley2aug/FreeResize/actions/runs/51413693406) passed. GitHub recorded environment approval. The signing job was unchanged from v1.5. The unsigned input, staging build and signed APK had identical application payloads. The local SDK and CI toolchains generate different AIDL helper classes, so no cross-platform byte reproducibility claim is made.
- Four legacy suites and 4,320 layout and placement cases passed. A disposable Android test package retained synthetic preferences during upgrade and restart. The official v1.5 app and Dev remained installed. The official beta was verified offline, without replacing the user's installation.
- [Hardware evidence](../../HARDWARE-VALIDATION.md) separates five wearer-tested modes from three simulated-only sizes. The thermal run stopped early. No heavy retest was run for publication. [Thermal issue #10](https://github.com/ketley2aug/FreeResize/issues/10) blocks stable release. [Issue #11](https://github.com/ketley2aug/FreeResize/issues/11) tracks follow-up checks.

## Local cleanup review

The release tree contains source, build tools, regression tests, screenshots, aggregate measurements and documentation. This follow-up adds the independent verification tool and report. Private reference material, credentials, raw device logs and test keys are excluded from Git. Official signing used the protected environment. The original local keystore was not moved or used.

The dedicated workspace contains reproducible build output, caches, temporary files and checkouts. Preserve the local Dev update identity and unique local test records separately before moving the workspace to Trash. Confirm the repository remains clean and synchronized, stop processes using it, and obtain explicit user confirmation first. No local deletion was performed during publication.
