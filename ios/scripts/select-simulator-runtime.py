"""Choose an installed iOS runtime supported by the selected Xcode SDK."""
import json
import sys
from pathlib import Path


def version(value):
    parts = tuple(int(part) for part in value.split('.'))
    if not 1 <= len(parts) <= 3:
        raise ValueError('Unsupported version format')
    return parts + (0,) * (3 - len(parts))


def select(document, sdk):
    maximum = version(sdk)
    candidates = [r for r in document['runtimes']
                  if r.get('isAvailable') and
                  r['identifier'].startswith('com.apple.CoreSimulator.SimRuntime.iOS-') and
                  (17, 0, 0) <= version(r['version']) <= maximum]
    if not candidates:
        raise ValueError('Install an iOS 17+ simulator runtime compatible with the selected Xcode SDK')
    return max(candidates, key=lambda r: version(r['version']))['identifier']


if __name__ == '__main__':
    print(select(json.loads(Path(sys.argv[1]).read_text(encoding='utf-8')), sys.argv[2]))
