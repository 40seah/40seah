import contextlib
import datetime
import io
import json
import re
import sqlite3
import tempfile
import unittest
from collections import Counter
from pathlib import Path

from bench import METHODS, ROOT, breakpoint_hit, cycles, frames, history, report, starts

TODAY = datetime.date(2028, 2, 29)
NOON = 1835456400  # 2028-02-29 12:00 in Brooklyn
# One run of `dumpsys gfxinfo`, the lines frames() reads.
RUN = ("Total frames rendered: 211\nJanky frames: 10 (4.74%)\n50th percentile: 9ms\n90th percentile: 23ms\n"
       "95th percentile: 32ms\n99th percentile: 97ms\n")
SCHEMA = ROOT / "store/src/commonMain/sqldelight/app/fortyseah/store/db"


def app_database(path):
    """An empty database with the app's tables, from its .sq files, without SQLDelight's Kotlin types."""
    db = sqlite3.connect(path)
    for sq in ("Entries.sq", "ChangeLog.sq", "Meta.sq"):
        for table in re.findall(r"CREATE TABLE .*?\n\);", (SCHEMA / sq).read_text(), re.S):
            db.execute(re.sub(r" AS [\w.]+", "", table))
    db.execute("INSERT INTO meta VALUES ('device_id', 'bench-test')")
    db.commit()
    return db


class BenchTest(unittest.TestCase):
    def test_each_cycle_is_a_sighting_hefsek_fourteen_slotted_bedikos_and_a_mikvah(self):
        kinds = Counter(kind for kind, _, _ in cycles(TODAY, 1))
        n = kinds["sighting"]
        self.assertEqual(kinds, Counter(sighting=n, hefsek=n, bedikah=14 * n, mikvah=n))
        slots = Counter(payload["slot"] for kind, _, payload in cycles(TODAY, 1) if kind == "bedikah")
        self.assertEqual(slots, Counter({"1": 7 * n, "2": 7 * n}))

    def test_cycles_start_26_to_31_days_apart_and_end_before_today(self):
        entries = list(cycles(TODAY, 2))
        sightings = [at.date() for kind, at, _ in entries if kind == "sighting"]
        self.assertEqual({(b - a).days for a, b in zip(sightings, sightings[1:])}, set(range(26, 32)))
        self.assertLess(max(at.date() for _, at, _ in entries), TODAY)

    def test_history_writes_rows_and_records_as_the_app_would(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = f"{tmp}/history.db"
            app_database(path).close()
            with contextlib.redirect_stdout(io.StringIO()):
                history(path, str(NOON), "1")
            db = sqlite3.connect(path)
            hlcs = [h for (h,) in db.execute("SELECT hlc FROM entries")]
            self.assertTrue(all(re.fullmatch(r"\d{15}:\d{5}", h) for h in hlcs))
            columns = {c[1] for c in db.execute("PRAGMA table_info(entries)")}
            for (contents,) in db.execute("SELECT contents FROM change_log"):
                self.assertEqual(set(json.loads(contents)), columns)
            self.assertEqual(db.execute("SELECT value FROM meta WHERE key = 'hlc'").fetchone()[0], max(hlcs))
            last = db.execute("SELECT max(effective_epoch) FROM entries").fetchone()[0]
            self.assertLess(last, NOON * 1000)
            db.close()

    def test_every_counted_method_is_in_the_kotlin_sources(self):
        # jdb defers a breakpoint on a class it has not seen, so a renamed one would count 0 and say nothing.
        for method in METHODS:
            package, cls, fun = method.rsplit(".", 2)[0], method.split(".")[-2], method.split(".")[-1]
            sources = [f.read_text() for f in ROOT.glob(f"*/src/commonMain/kotlin/{package.replace('.', '/')}/*.kt")]
            self.assertTrue(any(re.search(rf"\b(class|object) {cls}\b", s) and f"fun {fun}(" in s for s in sources),
                            method)

    def test_breakpoint_hit_names_the_method_or_none(self):
        line = 'Breakpoint hit: "thread=main", app.fortyseah.engine.Engine.status(), line=55 bci=0'
        self.assertEqual(breakpoint_hit(line), "app.fortyseah.engine.Engine.status")
        self.assertIsNone(breakpoint_hit("main[1] "))

    def test_starts_reads_each_launch_time(self):
        self.assertEqual(starts("Status: ok\nTotalTime: 1069\nWaitTime: 1071\nTotalTime: 1047\n"), [1069, 1047])

    def test_report_prints_counts_median_start_and_median_frames(self):
        with tempfile.TemporaryDirectory() as tmp:
            Path(f"{tmp}/tabs.counts.json").write_text(json.dumps({"a.Engine.computeTimeline": 5, "a.Engine.status": 2,
                                                                   "a.Settings.halachic": 12, "a.Place.search": 0}))
            Path(f"{tmp}/coldStart.times.txt").write_text("TotalTime: 900\nTotalTime: 1000\nTotalTime: 950\n")
            Path(f"{tmp}/tabs.frames.txt").write_text(f"iteration 1\n{RUN}iteration 2\n{RUN.replace('211', '213')}")
            out = io.StringIO()
            with contextlib.redirect_stdout(out):
                report(tmp)
        lines = out.getvalue().splitlines()
        self.assertEqual(lines[2].split(), ["tabs", "5", "2", "12", "0"])
        self.assertIn("median 950 ms, 900 to 1000 over 3 starts", out.getvalue())
        self.assertEqual(lines[-1].split(), ["tabs", "212", "4.7%", "9", "23", "32", "97"])

    def test_frames_reads_one_row_per_run(self):
        self.assertEqual(frames(f"iteration 1\n{RUN}iteration 2\n{RUN}"), [[211, 4.74, 9, 23, 32, 97]] * 2)

