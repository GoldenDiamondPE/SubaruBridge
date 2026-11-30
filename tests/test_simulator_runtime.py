import importlib.util
from pathlib import Path
import unittest

spec = importlib.util.spec_from_file_location('simulator_runtime', Path(__file__).resolve().parents[1] / 'ios/scripts/select-simulator-runtime.py')
runtime = importlib.util.module_from_spec(spec)
spec.loader.exec_module(runtime)


class SimulatorRuntime(unittest.TestCase):
    def fixture(self, *versions):
        return {'runtimes': [dict(identifier='com.apple.CoreSimulator.SimRuntime.iOS-' + v.replace('.', '-'), version=v, isAvailable=True) for v in versions]}

    def test_newer_installed_runtime_is_not_selected(self):
        self.assertTrue(runtime.select(self.fixture('18.5', '26.2'), '18.5').endswith('18-5'))

    def test_current_xcode_uses_current_runtime(self):
        self.assertTrue(runtime.select(self.fixture('18.5', '27.2'), '27.2').endswith('27-2'))

    def test_compatible_older_runtime_is_allowed(self):
        self.assertTrue(runtime.select(self.fixture('18.4', '26.2'), '18.5').endswith('18-4'))

    def test_unavailable_or_too_old_is_rejected(self):
        data = self.fixture('16.4', '18.5', '26.2')
        data['runtimes'][1]['isAvailable'] = False
        with self.assertRaises(ValueError):
            runtime.select(data, '18.5')

    def test_device_specific_variant_does_not_hide_general_runtime(self):
        phone='com.apple.CoreSimulator.SimDeviceType.iPhone-15-Plus'
        data=self.fixture('27.2','27.2')
        data['runtimes'][0].update(identifier='com.apple.CoreSimulator.SimRuntime.iOS-27-2-iPhone19-4',supportedDeviceTypes=[{'identifier':'com.apple.CoreSimulator.SimDeviceType.iPhone-Duo'}])
        data['runtimes'][1]['supportedDeviceTypes']=[{'identifier':phone}]
        self.assertEqual(runtime.select(data,'27.2',phone),'com.apple.CoreSimulator.SimRuntime.iOS-27-2')

    def test_older_compatible_device_runtime_is_allowed(self):
        data=self.fixture('27.0','27.2')
        data['runtimes'][0]['supportedDeviceTypes']=[{'identifier':'phone'}]
        data['runtimes'][1]['supportedDeviceTypes']=[{'identifier':'other'}]
        self.assertTrue(runtime.select(data,'27.2','phone').endswith('27-0'))
        with self.assertRaises(ValueError):
            runtime.select(data,'27.2','missing')
