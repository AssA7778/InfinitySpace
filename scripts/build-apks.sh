#!/usr/bin/env bash
# Run from the checkout with JDK 17 and the SDK packages listed in docs/BUILD.md.
set -euo pipefail
cd "$(dirname "$0")/.."
out="$PWD/build/phase1"
mkdir -p "$out"
# Do not leave an old APK in the upload directory after a failed rebuild.
rm -f "$out"/InfinitySpace-{arm64-v8a,universal}.apk "$out/SHA256SUMS"
tools="${ANDROID_HOME:?Set ANDROID_HOME}/build-tools/30.0.3"

build() {
    git rev-parse HEAD
    ./gradlew --version
    ./gradlew --console=plain --max-workers=3 :lib:testDebugUnitTest :app:assembleDebug :app:lintDebug :lib:lintDebug
    for module in app lib; do
        tail -n 1 "$module/build/reports/lint-results-debug.txt"
    done
    python3 - <<'PYTEST'
import pathlib
import xml.etree.ElementTree as ET
reports = pathlib.Path('lib/build/test-results/testDebugUnitTest')
tests = [case for f in reports.glob('TEST-*.xml') for case in ET.parse(f).iter('testcase')]
passed = [case for case in tests if not any(case.find(tag) is not None for tag in ('skipped', 'failure', 'error'))]
if not passed or len(passed) != len(tests):
    raise SystemExit('Missing or incomplete test run')
print(f'{len(passed)} unit tests passed')
PYTEST
    for target in arm64-v8a universal; do
        apk="app/build/outputs/apk/debug/InfinitySpace-$target.apk"
        echo "Checking $apk"
        "$tools/apksigner" verify --verbose --print-certs "$apk"
        "$tools/zipalign" -c 4 "$apk"
        "$tools/aapt" dump badging "$apk" | grep -E "^(package:|native-code:|launchable-activity:|targetSdkVersion:|uses-permission:)"
        python3 scripts/verify-apk.py "$apk" "$target" "$tools/aapt"
    done
    cp app/build/outputs/apk/debug/InfinitySpace-{arm64-v8a,universal}.apk "$out/"
    cd "$out"
    sha256sum InfinitySpace-{arm64-v8a,universal}.apk >SHA256SUMS
    sha256sum -c SHA256SUMS
}

build 2>&1 | tee "$out/build.log"
