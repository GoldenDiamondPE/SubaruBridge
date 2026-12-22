import contextlib
import io
import json
from pathlib import Path
import sys
import tempfile
import unittest
import warnings
import zipfile


sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "scripts"))
from summarize_starlink_report import MAX_JOURNAL, MAX_LINE, main, summarize


SESSION = "01234567-abcd-1234-5678-0123456789ab"
BASE = f"recordings/{SESSION}"


def row(event, **fields):
    return json.dumps({"schema": 1, "event": event, **fields})


class ReportSummary(unittest.TestCase):
    def setUp(self):
        temporary = tempfile.TemporaryDirectory()
        self.addCleanup(temporary.cleanup)
        self.path = Path(temporary.name) / "synthetic.zip"

    def write(self, *rows, count=None, extras=()):
        header = {
            "schema": 1, "id": SESSION, "product": "SubaruBridge",
            "status": "saved", "events": len(rows) if count is None else count,
        }
        with zipfile.ZipFile(self.path, "w", zipfile.ZIP_DEFLATED) as archive:
            archive.writestr("report.json", '{"product":"SubaruBridge"}')
            archive.writestr(BASE + ".json", json.dumps(header))
            archive.writestr(BASE + ".jsonl", "".join(line + "\n" for line in rows))
            for name, data in extras:
                archive.writestr(name, data)

    def test_separates_preview_bluetooth_and_human_observations(self):
        self.write(
            row("transport", state="connected"),
            row("transport", source="bluetooth", method="GET", route="launcher-lookup", status=200),
            row("transport", source="preview", method="GET", route="launcher-lookup", status=200),
            row("connection_check", source="bluetooth", action="touch", screen=2, ok=True),
            row("connection_check", source="preview", action="touch", screen=2, ok=True),
            row("connection_check", source="bluetooth", action="touch", screen=2, ok=False),
            row("observation", kind="display_visible", note="private free text"),
            extras=[("transport-private.jsonl", "rolling transport journal")],
        )
        result = summarize(self.path)
        recording = result["recordings"][0]
        self.assertTrue(recording["header_event_count_matches"])
        self.assertEqual(recording["transport_states"], {"connected": 1})
        self.assertEqual([entry["source"] for entry in recording["http"]], ["bluetooth", "preview"])
        self.assertEqual(recording["accepted_touch_events_by_source"], {"bluetooth": 1, "preview": 1})
        self.assertEqual(recording["user_observations"], {"display_visible": 1})
        self.assertEqual(result["rolling_journals_skipped"], 1)
        self.assertNotIn("private free text", json.dumps(result))
        self.assertNotIn(SESSION, json.dumps(result))

    def test_unknown_values_are_redacted_and_mismatch_is_visible(self):
        self.write(row("transport", source="private", route="private", method="private", status=[]),
                   row("observation", kind={"private": True}), count=3)
        result = summarize(self.path)["recordings"][0]
        self.assertEqual(result["http"], [
            {"source": "other", "route": "other", "method": "other", "status": "other", "count": 1},
        ])
        self.assertFalse(result["header_event_count_matches"])
        self.assertEqual(result["user_observations"], {"other": 1})

    def test_incomplete_recording_is_counted(self):
        other = "31234567-abcd-1234-5678-0123456789ab"
        self.write(extras=[(f"recordings/{other}.jsonl", "")])
        self.assertEqual(summarize(self.path)["incomplete_recordings"], 1)

    def test_rejects_unexpected_and_duplicate_zip_members(self):
        for name in ("../private.json", "report.json"):
            with self.subTest(name=name), warnings.catch_warnings():
                warnings.simplefilter("ignore", UserWarning)
                self.write(extras=[(name, "{}")])
                with self.assertRaises(ValueError):
                    summarize(self.path)

    def test_rejects_oversized_member_and_journal_line(self):
        self.write(extras=[("events-private.jsonl", b"x" * (MAX_JOURNAL + 1))])
        with self.assertRaisesRegex(ValueError, "member exceeds"):
            summarize(self.path)
        self.write("x" * MAX_LINE)
        with self.assertRaisesRegex(ValueError, "line exceeds"):
            summarize(self.path)

    def test_cli_error_does_not_echo_input(self):
        self.write("private invalid JSON")
        error = io.StringIO()
        with contextlib.redirect_stderr(error), self.assertRaises(SystemExit) as result:
            original = sys.argv
            try:
                sys.argv = ["summarize_starlink_report", str(self.path)]
                main()
            finally:
                sys.argv = original
        self.assertEqual(result.exception.code, 1)
        self.assertNotIn("private", error.getvalue())
        self.assertNotIn(str(self.path), error.getvalue())
