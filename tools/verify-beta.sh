#!/usr/bin/env bash
# Independently fetch public beta.1, verify pinned digests, identity and source.
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p .work
out=$(mktemp -d "$PWD/.work/verify-beta.XXXXXX")
export TMPDIR="$out"
tag=v2.0.0-beta.1
sha=25c05e0f006719b9d119f5192c7a9bb961c84e72
base=https://github.com/ketley2aug/FreeResize
apk=FreeSize-2.0.0-beta.1.apk
digest=54e77c7309e045a1a829dd9bc68b248d8a5a7efc308c56bfbfd575a0e3dd39b0
cert=65639e5306e5dc2dad6b38cc8f85fb0fdabc28b06370435714826d0ee92c16c6
test "$(git ls-remote "$base.git" "refs/tags/$tag" | cut -f1)" = "$sha"
for file in "$apk" SHA256SUMS.txt LICENSE THIRD_PARTY_NOTICES.md; do
    curl --fail --silent --show-error --location --retry 3 "$base/releases/download/$tag/$file" -o "$out/$file"
done
for file in LICENSE THIRD_PARTY_NOTICES.md; do
    git show "$sha:$file" | cmp - "$out/$file"
done
cd "$out"
printf '%s  %s\n' "$digest" "$apk" | cmp - SHA256SUMS.txt
shasum -a 256 -c SHA256SUMS.txt
apksigner verify --verbose --print-certs "$apk" > signature.txt
grep -Fx "Signer #1 certificate SHA-256 digest: $cert" signature.txt
grep -Fx 'Number of signers: 1' signature.txt
grep -Fx 'Verified using v3 scheme (APK Signature Scheme v3): true' signature.txt
aapt dump badging "$apk" > metadata.txt
grep -F "package: name='com.freesize.app' versionCode='7' versionName='2.0.0-beta.1'" metadata.txt
grep -Fx "sdkVersion:'33'" metadata.txt
grep -Fx "targetSdkVersion:'35'" metadata.txt
