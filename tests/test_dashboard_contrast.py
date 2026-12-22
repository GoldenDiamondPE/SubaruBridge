"""Contrast checks on source colors, independent of panel brightness and glare."""
import json
from pathlib import Path
import re
import unittest


UI = Path(__file__).resolve().parents[1] / "android/headunit-ui"
CONFIG = json.loads((UI / "dashboard.json").read_text(encoding="utf-8"))


def luminance(color):
    def linear(channel):
        value = channel / 255
        return value / 12.92 if value <= 0.04045 else ((value + 0.055) / 1.055) ** 2.4

    return sum(weight * linear(channel) for weight, channel in
               zip((0.2126, 0.7152, 0.0722), bytes.fromhex(color[1:])))


def contrast(a, b):
    dark, light = sorted((luminance(a), luminance(b)))
    return (light + 0.05) / (dark + 0.05)


class DashboardContrast(unittest.TestCase):
    def test_text_and_controls(self):
        for name, colors in CONFIG["themes"].items():
            for surface in ("background", "surface", "surfaceRaised", "dock"):
                for role in ("text", "muted", "accent"):
                    with self.subTest(theme=name, surface=surface, role=role):
                        self.assertGreaterEqual(contrast(colors[role], colors[surface]), 6)
            self.assertGreaterEqual(contrast(colors["onAccent"], colors["accent"]), 7, name)

    def test_app_icons_are_distinct_and_legible(self):
        css = (UI / "dashboard.css").read_text(encoding="utf-8")
        css = css.replace("{{accent}}", CONFIG["themes"][CONFIG["defaultTheme"]]["accent"])
        ink = re.search(r"\.app-icon\s*\{[^}]*?\bcolor:\s*(#[0-9a-fA-F]{6})", css).group(1)
        fills = dict(re.findall(r"\.tone-(\w+)\s*\{[^}]*?background:\s*(#[0-9a-fA-F]{6})", css))
        tones = [app["tone"] for app in CONFIG["apps"]]
        self.assertEqual(len({fills[tone].lower() for tone in tones}), len(tones))
        for tone in tones:
            self.assertGreaterEqual(contrast(ink, fills[tone]), 7, tone)
