from pathlib import Path
import sys
import unittest

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from package_android_release import SIGNER, verify_badging, verify_signer


class AndroidReleasePackage(unittest.TestCase):
    def test_matching_package_and_non_debuggable(self):
        line = "package: name='org.subarubridge.app' versionCode='66' versionName='0.66.0' compileSdkVersion='36'\n"
        verify_badging(line, "0.66.0", 66)
        for value in (line + "application-debuggable\n", line.replace("versionCode='66'", "versionCode='65'")):
            with self.assertRaises(ValueError):
                verify_badging(value, "0.66.0", 66)

    def test_only_retained_certificate_can_ship(self):
        signer = f"Signer #1 certificate SHA-256 digest: {SIGNER}\n"
        verify_signer(signer)
        for value in ("", signer.replace(SIGNER, "a" * 64), signer + signer):
            with self.assertRaises(ValueError):
                verify_signer(value)
