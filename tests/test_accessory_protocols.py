import importlib.util
import json
from pathlib import Path
import plistlib
import tempfile
import unittest

spec = importlib.util.spec_from_file_location('accessory_protocols', Path(__file__).resolve().parents[1] / 'ios/scripts/accessory-protocols.py')
module = importlib.util.module_from_spec(spec)
spec.loader.exec_module(module)


class AccessoryProtocols(unittest.TestCase):
    def test_generated_capability_preserves_source_and_bundle_fields(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, protocols, output = (root / name for name in ('input.plist', 'observed.json', 'generated.plist'))
            original = plistlib.dumps({'CFBundleIdentifier': 'org.example.fixture', 'UISupportedExternalAccessoryProtocols': []})
            source.write_bytes(original)
            protocols.write_text(json.dumps(['com.example.car', 'com.example.car', 'com.example.second']))
            self.assertEqual(module.configure(source, protocols, output), 2)
            info = plistlib.loads(output.read_bytes())
            self.assertEqual(info['CFBundleIdentifier'], 'org.example.fixture')
            self.assertEqual(info['UISupportedExternalAccessoryProtocols'], ['com.example.car', 'com.example.second'])
            self.assertEqual(source.read_bytes(), original)
            with self.assertRaises(ValueError):
                module.configure(source, protocols, source)

    def test_invalid_protocol_input_does_not_create_a_bundle_plist(self):
        with tempfile.TemporaryDirectory() as directory:
            root = Path(directory)
            source, protocols, output = (root / name for name in ('input.plist', 'observed.json', 'generated.plist'))
            source.write_bytes(plistlib.dumps({}))
            for value in ([], {}, [''], ['com..car'], ['com.example.car\n'], ['com.example.*'], ['4213882b-44b9-45f4-ac4f-2c682bc800a7'], [42], ['com.example.car'] * 17):
                with self.subTest(value=value):
                    protocols.write_text(json.dumps(value))
                    with self.assertRaises(ValueError):
                        module.configure(source, protocols, output)
                    self.assertFalse(output.exists())


if __name__ == '__main__':
    unittest.main()
