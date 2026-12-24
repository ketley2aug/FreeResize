# FreeSize 2.1.0 build and verification

The supported path is the manual toolchain in .github/workflows/build.yml. Pushes to develop/v2.0 automatically run JVM tests, compile, verify and archive a disposable test APK, build inputs, checksums and licenses. The protected signing environment remains limited by the existing manual trusted-ref job. Do not supply any official credentials to a development run.

Run `bash tools/dev-build.sh` for a new isolated local key and APK, or add `--install` for a matching device install. For a local build use JDK 17, Python 3, Git, curl, zip, Android SDK Build Tools 35.0.1 on PATH and a checkout in a dedicated workspace. Run from the repository root. Reuse the same local disposable key for subsequent installs.

```bash
mkdir -p .work/tmp
export TMPDIR="$PWD/.work/tmp" GRADLE_USER_HOME="$PWD/.work/gradle"
export KEYSTORE="$PWD/.work/dev.jks" DEV_BUILD=1
test -f "$KEYSTORE" || keytool -genkeypair -keystore "$KEYSTORE" -alias debug -storepass android -keyalg RSA -validity 90 -dname CN=Dev
bash tools/build.sh
bash tools/test.sh
aapt dump badging .work/build/FreeSize.apk | head -1
apksigner verify --verbose --print-certs .work/build/FreeSize.apk
```

Verify com.freesize.workspace, version 2.1.0 and a test certificate before installing with adb install -r .work/build/FreeSize.apk. Grant Shizuku separately. The local SDK supplies d8. For exact CI dex inputs use the workflow's checksum-verified R8_JAR. The Gradle path is unverified and does not isolate the application ID.

Run python3 tools/neckband.py with an authorized V1231 at 1080p, English UI, only Calculator and Clock in the Dev workspace, no menu open, black top-left margin, Shizuku visible in the first library page and restoration of their settings already complete. The test temporarily opens Shizuku, fits all windows and closes only Shizuku. It compares resumed display and task IDs without saving UI dumps.

## Official 2.1.0

After development CI passes, use the protected main branch and manual build.yml workflow with original_signing enabled. Keep the official-signing environment and reviewer controls in place. The build job tests with a disposable key. The protected job verifies the unsigned input and signs it separately. Distribute only the verified original-signed APK, checksums and notices. The optional publish_release input is restricted to main and requires original_signing; publication uses only the successfully verified official-signing artifact. Never publish the disposable CI APK.

Verify the APK with `apksigner verify --verbose --print-certs` and `aapt dump badging`. Require com.freesize.app, versionName 2.1.0, code 8, minimum API 33, target 35, v3 signature and the v1.5 signing certificate SHA-256 `65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6`. Match the tag to the workflow commit. Download the published assets and repeat signature and checksum verification.

## Regression tools

* Run bash tools/upgrade-check.sh after a local build in a checkout containing tag v1.5. It builds two disposable test-only APKs from that tag and the current tree under com.freesize.upgradecheck. It seeds synthetic settings, rereads them before and after adb install -r and checks a border preference on restart. It refuses to replace a pre-existing fixture and removes only its own temporary device package. No official credentials are needed.
* python3 tools/soak.py 600 samples an existing Dev workload every 15 seconds. It records task continuity, host PSS, thermal status, frame timestamp changes and active media audio by hosted UID. A frame timestamp does not establish video quality. The monitor exits on a severe or unavailable thermal reading or a session change. It is read-only and cannot end the workload. Supervise it and stop the workload immediately if the device overheats.
