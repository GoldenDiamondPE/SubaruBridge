"""Verify and stage locally signed SubaruBridge GitHub release assets."""

import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess


PACKAGE = "org.subarubridge.app"
SIGNER = "16d5d1768793befb74b6b6a4c5a90c86b4121f63c68074e2dfe1fd7b36269fa5"
ROOT = Path(__file__).resolve().parents[1]


def run(tool, *arguments):
    # The Windows SDK ships apksigner as a batch launcher. Its arguments
    # are restricted to ordinary local paths and fixed options.
    paths = (str(tool), *map(str, arguments))
    if tool.suffix.lower() in {".bat", ".cmd"} and any(
        re.search(r'[&|<>^%!\r\n"]', item) for item in paths
    ):
        raise ValueError("Unsupported characters in Windows SDK tool path")
    return subprocess.check_output(paths, text=True, encoding="utf-8", errors="replace")


def verify_badging(badging, version, version_code):
    expected = f"package: name='{PACKAGE}' versionCode='{version_code}' versionName='{version}'"
    if not badging.startswith(expected + " ") and not badging.startswith(expected + "\n"):
        raise ValueError("APK package or version does not match Gradle release metadata")
    if "application-debuggable" in badging:
        raise ValueError("A debuggable APK cannot be staged for public release")


def verify_signer(output):
    fingerprints = re.findall(r"^Signer #\d+ certificate SHA-256 digest: ([a-fA-F0-9]{64})$",
                              output, re.MULTILINE)
    if [item.lower() for item in fingerprints] != [SIGNER]:
        raise ValueError("APK signer differs from the retained distribution certificate")


def package(sdk, output):
    metadata_path = ROOT / "android/build/outputs/apk/release/output-metadata.json"
    metadata = json.loads(metadata_path.read_text(encoding="utf-8"))
    if (metadata["variantName"] != "release" or metadata["applicationId"] != PACKAGE
            or len(metadata["elements"]) != 1 or metadata["elements"][0]["filters"]):
        raise ValueError("Expected one universal SubaruBridge release APK")
    element = metadata["elements"][0]
    version = element["versionName"]
    if not re.fullmatch(r"\d+\.\d+\.\d+", version):
        raise ValueError("A release version such as 0.66.0 is required")
    filename = element["outputFile"]
    if Path(filename).name != filename or not filename.endswith(".apk"):
        raise ValueError("Invalid Gradle APK filename")
    apk = metadata_path.parent / filename
    tools = sdk / "build-tools/36.0.0"
    windows = os.name == "nt"
    signer = tools / ("apksigner.bat" if windows else "apksigner")
    aapt = tools / ("aapt.exe" if windows else "aapt")
    verify_signer(run(signer, "verify", "--print-certs", apk))
    verify_badging(run(aapt, "dump", "badging", apk), version, element["versionCode"])
    notes = ROOT / "docs/android-github-release.md"
    output.mkdir(parents=True, exist_ok=False)
    installer = output / f"SubaruBridge-{version}-android.apk"
    shutil.copyfile(apk, installer)
    shutil.copyfile(notes, output / "RELEASE-NOTES.md")
    digest = hashlib.sha256(installer.read_bytes()).hexdigest()
    (output / "SHA256SUMS.txt").write_text(f"{digest}  {installer.name}\n", encoding="ascii")
    print(f"Verified and staged {installer.name}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--sdk", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    args = parser.parse_args()
    try:
        package(args.sdk.resolve(), args.output)
    except (ValueError, OSError, subprocess.CalledProcessError) as exc:
        parser.exit(1, f"Release packaging failed: {exc}\n")


if __name__ == "__main__":
    main()
