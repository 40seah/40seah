"""The parts of docker/dev.sh bench that shell does badly: the synthetic history, call counts and the report.
Usage: bench.py history <db> <phone's epoch seconds> <years> | count <port> <out.json> | report <dir>"""
import datetime
import json
import os
import re
import signal
import sqlite3
import statistics
import subprocess
import sys
import uuid
import zoneinfo
from pathlib import Path

ROOT = Path(os.environ["WORKTREE"])
FIXTURES = ROOT / "testkit/src/commonMain/kotlin/app/fortyseah/testing/Fixtures.kt"
METHODS = [
    "app.fortyseah.engine.Engine.computeTimeline",
    "app.fortyseah.engine.Engine.status",
    "app.fortyseah.data.SettingsRepository.halachic",
    "app.fortyseah.engine.place.OfflineLocationService.search",
]
# The day's two bedikah slots, by BedikahSlot.OfDay key (data/.../StoredEntry.kt), and their hours.
BEDIKOS = (("1", 8), ("2", 15))


def brooklyn():
    """The tests' Brooklyn (TestPlaces in testkit), where the made-up history is: lat, lng, zone, label."""
    m = re.search(r'val brooklyn = Place\(([-\d.]+), ([-\d.]+), "([^"]+)", label = "([^"]+)"\)', FIXTURES.read_text())
    if not m:
        sys.exit("bench.py: TestPlaces.brooklyn is not in Fixtures.kt as it was; update brooklyn()")
    return float(m[1]), float(m[2]), m[3], m[4]


def cycles(today, years):
    """A made-up regular history: cycles 26 to 31 days apart, from [years] before [today] to the last that ends
    before it. Yields (type, local time, payload)."""
    day, n = today - datetime.timedelta(days=round(365.25 * years)), 0

    def at(days, hour, minute=0):
        return datetime.datetime.combine(day + datetime.timedelta(days=days), datetime.time(hour, minute))

    while day + datetime.timedelta(days=12) < today:
        yield "sighting", at(0, 8 + n % 12, 15), {}
        yield "hefsek", at(5, 14), {}
        for d in range(6, 13):
            for slot, hour in BEDIKOS:
                yield "bedikah", at(d, hour), {"slot": slot}
        yield "mikvah", at(12, 21), {}
        day += datetime.timedelta(days=26 + n % 6)
        n += 1


def history(path, epoch, years):
    """Adds the cycles to a database the app made, as LocalStore would: an entries row (EntryRecord in
    data/.../Records.kt) and its change_log record, each stamped by the hybrid clock (Hlc.encode)."""
    lat, lng, tz, label = brooklyn()
    db = sqlite3.connect(path)
    # Folds in what the app left in its write-ahead log, so the one file pushed back holds everything.
    db.execute("PRAGMA journal_mode = DELETE")
    device = db.execute("SELECT value FROM meta WHERE key = 'device_id'").fetchone()[0]
    # The phone's clock, which docker/dev.sh date may have moved, stamps the rows and dates the history.
    now = hlc = int(epoch) * 1000
    today = datetime.datetime.fromtimestamp(int(epoch), zoneinfo.ZoneInfo(tz)).date()
    for n, (kind, local, payload) in enumerate(cycles(today, float(years))):
        hlc += 1
        row = {
            "id": str(uuid.uuid4()), "type": kind,
            "effective_epoch": int(local.replace(tzinfo=zoneinfo.ZoneInfo(tz)).timestamp() * 1000),
            "lat": lat, "lng": lng, "place_label": label, "tz_id": tz, "created_epoch": now, "updated_epoch": now,
            "hlc": f"{hlc:015d}:00000", "device_id": device, "author_role": "wife", "payload": payload,
            "deleted": False,
        }
        if n == 0 and sorted(row) != sorted(c[1] for c in db.execute("PRAGMA table_info(entries)")):
            sys.exit("bench.py: the entries table has changed; update history() to match Entries.sq")
        db.execute(f"INSERT INTO entries({', '.join(row)}) VALUES ({', '.join('?' * len(row))})",
                   [json.dumps(v) if k == "payload" else v for k, v in row.items()])
        db.execute("INSERT INTO change_log(table_name, row_id, hlc, device_id, contents) VALUES (?, ?, ?, ?, ?)",
                   ("entries", row["id"], row["hlc"], device, json.dumps(row, separators=(",", ":"))))
    db.execute("INSERT OR REPLACE INTO meta(key, value) VALUES ('hlc', ?)", (f"{hlc:015d}:00000",))
    db.commit()
    print(db.execute("SELECT count(*) FROM entries").fetchone()[0], "entries")
    db.close()


def breakpoint_hit(line):
    """The method a line of jdb output stopped in, or None."""
    m = re.search(r'Breakpoint hit: "[^"]*", ([\w.$]+)\(', line)
    return m and m.group(1)


def count(port, out):
    """Counts with jdb breakpoints: ART method tracing records every call in the app, 3.4 GB for two taps, and a
    sampling profile cannot count."""
    jdb = subprocess.Popen(["jdb", "-attach", f"localhost:{port}"], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                           stderr=subprocess.STDOUT, text=True, errors="replace", bufsize=1)
    counts = dict.fromkeys(METHODS, 0)
    placed = 0

    def finish(*_, failed=None):
        Path(out).write_text(json.dumps(counts))
        jdb.kill()
        sys.exit(f"bench.py: no breakpoint: {failed}" if failed else 0)

    signal.signal(signal.SIGTERM, finish)
    jdb.stdin.write("".join(f"stop in {m}\n" for m in METHODS) + "resume\n")
    for line in jdb.stdout:
        if method := breakpoint_hit(line):
            counts[method] += 1
            jdb.stdin.write("cont\n")
        elif "Set breakpoint" in line or "Deferring breakpoint" in line:
            placed += 1
            if placed == len(METHODS):  # every breakpoint is set or waits for its class: bench.sh may start
                Path(f"{out}.ready").touch()
        elif "Unable to set" in line or "overloaded" in line:
            finish(failed=line)
    finish(failed="jdb ended before the run did")


def starts(text):
    """The launch times in `am start -W` output, in ms."""
    return [int(t) for t in re.findall(r"TotalTime: (\d+)", text)]


def frames(text):
    """One row per `iteration` block of `dumpsys gfxinfo`: frames, janky %, then the 50th, 90th, 95th, 99th ms."""
    rows = []
    for run in text.split("iteration")[1:]:
        def get(pattern):
            return float(re.search(pattern, run).group(1))

        rows.append([get(r"Total frames rendered: (\d+)"), get(r"Janky frames: \d+ \(([\d.]+)%")]
                    + [get(rf"{p}th percentile: (\d+)ms") for p in (50, 90, 95, 99)])
    return rows


def scenario(file):
    return file.name.split(".")[0]


def report(path):
    print("calls (each status also runs one computeTimeline, counted in its column)")
    print(f"{'':24}" + "".join(f"{m.rsplit('.', 1)[1]:>16}" for m in METHODS))
    for f in sorted(Path(path).glob("*.counts.json")):
        print(f"{scenario(f):24}" + "".join(f"{v:>16}" for v in json.loads(f.read_text()).values()))
    ms = starts(Path(path, "coldStart.times.txt").read_text())
    print(f"\ncold start to first screen: median {statistics.median(ms):.0f} ms, {min(ms)} to {max(ms)} "
          f"over {len(ms)} starts")
    print(f"\n{'frames (median of runs)':24}{'frames':>8}{'janky':>8}{'P50':>6}{'P90':>6}{'P95':>6}{'P99':>6}  ms")
    for f in sorted(Path(path).glob("*.frames.txt")):
        m = [statistics.median(c) for c in zip(*frames(f.read_text()))]
        print(f"{scenario(f):24}{m[0]:8.0f}{m[1]:7.1f}%" + "".join(f"{v:6.0f}" for v in m[2:]))


if __name__ == "__main__":
    {"history": history, "count": count, "report": report}[sys.argv[1]](*sys.argv[2:])
