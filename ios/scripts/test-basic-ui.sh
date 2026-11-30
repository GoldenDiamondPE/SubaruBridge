#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
mkdir -p build
swift scripts/render-icon.swift App/Assets.xcassets/AppIcon.appiconset/AppIcon.png
ARCHS="$(uname -m)" bash scripts/build-rust-core.sh iphonesimulator
xcrun simctl list runtimes -j > build/runtimes.json
device_type=com.apple.CoreSimulator.SimDeviceType.iPhone-15-Plus
runtime=$(python3 scripts/select-simulator-runtime.py build/runtimes.json "$(xcrun --sdk iphonesimulator --show-sdk-version)" "$device_type")
device=""
if [ -s build/unified-ui-device ]; then
  device=$(python3 - "$(cat build/unified-ui-device)" "$runtime" <<'PY'
import json,subprocess,sys
devices=json.loads(subprocess.check_output(['xcrun','simctl','list','devices','-j']))
for runtime,group in devices['devices'].items():
    for device in group:
        if device['udid'] == sys.argv[1]:
            assert device['name']=='SubaruBridge Unified QA', 'Refusing to replace an unrelated simulator pointer'
            if runtime == sys.argv[2] and device.get('isAvailable'):
                print(device['udid'])
PY
  )
fi
if [ -z "$device" ]; then
  # Only save a successful create. Retain any prior QA device for inspection.
  device=$(xcrun simctl create 'SubaruBridge Unified QA' "$device_type" "$runtime")
  printf '%s\n' "$device" > build/unified-ui-device
fi
xcrun simctl boot "$device" || true
xcrun simctl bootstatus "$device" -b
python3 - "$device" <<'PY'
import json,subprocess,sys
devices=json.loads(subprocess.check_output(['xcrun','simctl','list','devices','-j']))
device=next(d for group in devices['devices'].values() for d in group if d['udid']==sys.argv[1])
assert device['name']=='SubaruBridge Unified QA', 'Refusing to reset an unrelated simulator app'
PY
# This is our dedicated synthetic fixture, never a physical phone or another simulator.
xcrun simctl uninstall "$device" org.subarubridge.iosresearch || true
result="build/BasicUI-$(date -u +%Y%m%d-%H%M%S).xcresult"
xcodebuild -project SubaruBridge.xcodeproj -scheme SubaruBridge -configuration Debug \
  -destination "platform=iOS Simulator,id=$device" -derivedDataPath build/DerivedData \
  -resultBundlePath "$result" -parallel-testing-enabled NO -jobs 2 ARCHS="$(uname -m)" CODE_SIGNING_ALLOWED=NO test
xcrun simctl launch --terminate-running-process "$device" org.subarubridge.iosresearch
sleep 5
xcrun simctl io "$device" screenshot build/ios-basic-home.png
echo "UI tests passed on the dedicated iPhone 15 Plus simulator. Device remains available for inspection."
