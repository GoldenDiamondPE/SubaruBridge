"""Choose an installed iOS runtime supported by Xcode and the requested device."""
import json
import sys
from pathlib import Path


def version(value):
    parts = tuple(int(part) for part in value.split('.'))
    if not 1 <= len(parts) <= 3:
        raise ValueError('Unsupported version format')
    return parts + (0,) * (3 - len(parts))


def select(document, sdk, device_type=None):
    maximum = version(sdk)
    candidates = [r for r in document['runtimes']
                  if r.get('isAvailable') and
                  r['identifier'].startswith('com.apple.CoreSimulator.SimRuntime.iOS-') and
                  (17, 0, 0) <= version(r['version']) <= maximum and
                  (device_type is None or any(d['identifier'] == device_type for d in r.get('supportedDeviceTypes', [])))]
    if not candidates:
        raise ValueError('Install an iOS 17+ simulator runtime compatible with the selected Xcode SDK and requested device type')
    return max(candidates, key=lambda r: version(r['version']))['identifier']


if __name__ == '__main__':
    print(select(json.loads(Path(sys.argv[1]).read_text(encoding='utf-8')), sys.argv[2], sys.argv[3] if len(sys.argv) > 3 else None))
