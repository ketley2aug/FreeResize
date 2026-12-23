# Development builds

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

Verify com.freesize.workspace, version 2.0-dev and a test certificate before installing with adb install -r .work/build/FreeSize.apk. Grant Shizuku separately. The local SDK supplies d8. For exact CI dex inputs use the workflow's checksum-verified R8_JAR. The Gradle path is unverified and does not isolate the application ID.

Run python3 tools/neckband.py with an authorized V1231 at 1080p, English UI, only Calculator and Clock in the Dev workspace, no menu open, black top-left margin, Shizuku visible in the first library page and restoration of their settings already complete. The test temporarily opens Shizuku, fits all windows and closes only Shizuku. It compares resumed display and task IDs without saving UI dumps.

Before release update the version name, build on an approved trusted ref, verify the original certificate against v1.5, run upgrade tests and obtain explicit acceptance. Do not distribute development artifacts as official releases.
