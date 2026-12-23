"""Summarize an Android SubaruBridge diagnostic ZIP locally using metadata only."""

import argparse
from collections import Counter
import json
from pathlib import Path
import re
import zipfile


MAX_JOURNAL = 1024 * 1024
MAX_LINE = 8192
MAX_MEMBERS = 29  # report, twelve recording pairs and four rolling journals
RECORDING = re.compile(
    r"recordings/([0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12})\.(jsonl?)"
)
SOURCES = {"bluetooth", "preview", "selfcheck"}
STATES = {
    "starting", "ready", "waiting", "retrying", "connected",
    "active", "disconnected", "stopped", "pairing required",
}
RECORDING_STATES = {
    "saved", "recording", "interrupted", "storage_error", "storage_limit",
    "time_limit", "system_time_limit", "power_unavailable",
}
OBSERVATIONS = {
    "car_connected", "starlink_opened", "display_visible", "touch_received",
    "error_seen", "disconnected", "reconnected", "note",
}
ROUTES = {
    "touch-check", "touch-button", "touch-link",
    "launcher-lookup", "clock", "launcher", "dashboard-app", "other", "invalid",
    *("/subarubridge-diag/" + route for route in (
        "basic", "dashboard", "settings", "developer", "status", "event", "pattern.png",
    )),
}
ROLLING = {
    "events-private.jsonl", "events-previous-private.jsonl",
    "transport-private.jsonl", "transport-previous-private.jsonl",
}


def json_object(raw):
    try:
        value = json.loads(raw)
    except (ValueError, RecursionError):
        raise ValueError("Invalid diagnostic JSON") from None
    if not isinstance(value, dict):
        raise ValueError("Expected a diagnostic JSON object")
    return value


def check_schema(value):
    if type(value.get("schema")) is not int or value["schema"] != 1:
        raise ValueError("Unsupported diagnostic record schema")


def label(value, choices):
    if isinstance(value, str) and value in choices:
        return value
    return "other"


def http_status(value):
    if type(value) is int and 100 <= value <= 599:
        return str(value)
    return "other"


def recording_summary(archive, header, journal):
    metadata = json_object(archive.read(header))
    check_schema(metadata)
    if (metadata.get("product") != "SubaruBridge"
            or metadata.get("id") != RECORDING.fullmatch(header.filename)[1]):
        raise ValueError("Unexpected recording identity")

    transport_states = Counter()
    observations = Counter()
    http = Counter()
    touches = Counter()
    journal_events = 0
    with archive.open(journal) as stream:
        while raw := stream.readline(MAX_LINE + 1):
            if len(raw) > MAX_LINE:
                raise ValueError("Diagnostic journal line exceeds size limit")
            journal_events += 1
            event = json_object(raw)
            check_schema(event)
            source = label(event.get("source"), SOURCES)
            if event.get("event") == "transport":
                if "state" in event:
                    transport_states[label(event["state"], STATES)] += 1
                elif "route" in event:
                    method = label(event.get("method"), {"GET", "POST", "HEAD"})
                    route = label(event["route"], ROUTES)
                    status = http_status(event.get("status"))
                    http[(source, method, route, status)] += 1
            elif event.get("event") == "observation":
                observations[label(event.get("kind"), OBSERVATIONS)] += 1
            elif (event.get("event") == "connection_check"
                  and event.get("action") == "touch"
                  and event.get("ok") is True
                  and type(event.get("screen")) is int and event["screen"] == 2):
                touches[source] += 1

    expected_events = metadata.get("events")
    return {
        "status": label(metadata.get("status"), RECORDING_STATES),
        "journal_events": journal_events,
        "header_event_count_matches": type(expected_events) is int
        and expected_events == journal_events,
        "transport_states": dict(sorted(transport_states.items())),
        "http": [
            {"source": source, "method": method, "route": route,
             "status": status, "count": count}
            for (source, method, route, status), count in sorted(http.items())
        ],
        "accepted_touch_events_by_source": dict(sorted(touches.items())),
        "user_observations": dict(sorted(observations.items())),
    }


def summarize(path):
    with zipfile.ZipFile(path) as archive:
        members = archive.infolist()
        if len(members) > MAX_MEMBERS:
            raise ValueError("Too many diagnostic archive members")
        names = {member.filename for member in members}
        if len(names) != len(members) or "report.json" not in names:
            raise ValueError("Missing report header or duplicate archive members")
        sessions = {}
        for member in members:
            name = member.filename
            recording = RECORDING.fullmatch(name)
            if recording:
                session, suffix = recording.groups()
                sessions.setdefault(session, {})[suffix] = member
            elif name != "report.json" and name not in ROLLING:
                raise ValueError("Unexpected diagnostic archive member")
            limit = MAX_LINE if name.endswith(".json") else MAX_JOURNAL
            if member.file_size > limit:
                raise ValueError("Diagnostic archive member exceeds size limit")

        report = json_object(archive.read("report.json"))
        if report.get("product") != "SubaruBridge":
            raise ValueError("Unexpected report product")
        summaries = []
        incomplete = 0
        for files in sessions.values():
            if files.keys() != {"json", "jsonl"}:
                incomplete += 1
                continue
            summaries.append(recording_summary(archive, files["json"], files["jsonl"]))
        return {
            "recordings": summaries,
            "incomplete_recordings": incomplete,
            "rolling_journals_skipped": len(names & ROLLING),
        }


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("report", type=Path)
    args = parser.parse_args()
    try:
        value = summarize(args.report)
    except (OSError, ValueError, RuntimeError, EOFError, zipfile.BadZipFile):
        parser.exit(1, "Could not read a supported SubaruBridge diagnostic report.\n")
    print(json.dumps(value, indent=2))


if __name__ == "__main__":
    main()
