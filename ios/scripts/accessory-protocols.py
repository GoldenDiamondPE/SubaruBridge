"""Create a build-only Info.plist from genuinely observed accessory protocols.

Input is a private JSON array of reverse-DNS protocol names. No protocol is
guessed, and the tracked application plist is never modified by this tool.
"""
import argparse
import json
from pathlib import Path
import plistlib
import re


def configure(source, protocols, output):
    if source.resolve() == output.resolve():
        raise ValueError('Choose a separate generated output plist')
    values = json.loads(protocols.read_text(encoding='utf-8-sig'))
    if not isinstance(values, list) or not 1 <= len(values) <= 16:
        raise ValueError('Expected 1 to 16 observed protocol names')
    for value in values:
        if not isinstance(value, str) or not 3 <= len(value.encode('utf-8')) <= 160 or not re.fullmatch(r'[A-Za-z0-9_-]+(?:\.[A-Za-z0-9_-]+)+', value):
            raise ValueError('Invalid reverse-DNS protocol name')
    info = plistlib.loads(source.read_bytes())
    info['UISupportedExternalAccessoryProtocols'] = list(dict.fromkeys(values))
    output.parent.mkdir(parents=True, exist_ok=True)
    output.write_bytes(plistlib.dumps(info, sort_keys=False))
    return len(info['UISupportedExternalAccessoryProtocols'])


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--input', type=Path, required=True)
    parser.add_argument('--protocols', type=Path, required=True)
    parser.add_argument('--output', type=Path, required=True)
    args = parser.parse_args()
    try:
        count = configure(args.input, args.protocols, args.output)
    except (ValueError, OSError, plistlib.InvalidFileException) as error:
        raise SystemExit(str(error))
    print('Generated accessory plist with', count, 'observed protocols')
