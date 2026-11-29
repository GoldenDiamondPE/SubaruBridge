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
