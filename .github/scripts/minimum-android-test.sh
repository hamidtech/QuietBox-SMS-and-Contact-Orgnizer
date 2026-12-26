#!/usr/bin/env bash
# Run the existing minimum-SDK suite without an unbounded Gradle/UTP wait.
set -euo pipefail

diagnostics=build/minimum-android-diagnostics
mkdir -p "$diagnostics"
collect_on_failure() {
  status=$?
  if (( status != 0 )); then
    echo "API 24 verification failed (exit $status); collecting synthetic emulator diagnostics."
    timeout 10s adb devices -l > "$diagnostics/devices.txt" 2>&1 || true
    timeout 15s adb shell dumpsys activity instrumentation > "$diagnostics/instrumentation.txt" 2>&1 || true
    timeout 15s adb logcat -d -t 1500 -v threadtime > "$diagnostics/logcat.txt" 2>&1 || true
  fi
  exit "$status"
}
trap collect_on_failure EXIT

test "$(timeout 10s adb shell getprop sys.boot_completed | tr -d '\r')" = 1
test "$(timeout 10s adb shell getprop ro.build.version.sdk | tr -d '\r')" = 24
echo "Running existing identity and adaptive UI tests on API 24 (8-minute test budget)."
timeout --signal=TERM --kill-after=20s 8m \
  gradle :app:connectedDebugAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.example.AppIdentityTest,com.example.AdaptiveSettingsUiTest \
  --stacktrace --console=plain --info

# A green Gradle exit with no tests (or with assumptions skipping every test)
# must not authorize a permanently signed build.
python3 - <<'PY'
from collections import Counter
from pathlib import Path
import xml.etree.ElementTree as ET

required = {"com.example.AppIdentityTest": 1, "com.example.AdaptiveSettingsUiTest": 5}
passed = Counter()
for path in Path("app/build/outputs/androidTest-results/connected").rglob("TEST-*.xml"):
    for case in ET.parse(path).iter("testcase"):
        if any(case.find(tag) is not None for tag in ("failure", "error", "skipped")):
            raise SystemExit(f"Unexpected failed or skipped test in {path.name}")
        passed[case.get("classname")] += 1
for name, count in required.items():
    if passed[name] < count:
        raise SystemExit(f"Missing test evidence: {name}: {passed[name]}/{count}")
print(f"API 24 test evidence verified: {dict(passed)}")
PY
