#!/usr/bin/env python3
"""Lists the slowest tests of this run, in the log and in the job summary, so a slow test is seen when it lands."""
import glob
import os
import xml.etree.ElementTree as ET

tests = []
for path in glob.glob("**/build/test-results/**/*.xml", recursive=True):
    try:
        root = ET.parse(path).getroot()
    except ET.ParseError:
        continue
    module = path.split("/build/")[0]
    task = path.split("/test-results/")[1].split("/")[0]
    for case in root.iter("testcase"):
        name = f"{case.get('classname', '').rsplit('.', 1)[-1]}.{case.get('name')}"
        tests.append((float(case.get("time") or 0), f"{module}:{task}", name))

if tests:
    tests.sort(reverse=True)
    total = sum(t[0] for t in tests)
    lines = [f"{seconds:7.2f} s  {where:28} {name}" for seconds, where, name in tests[:15]]
    print(f"Slowest tests ({len(tests)} tests, {total:.1f} s in all):")
    print("\n".join(lines))
    summary = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary:
        with open(summary, "a", encoding="utf-8") as out:
            out.write(f"### Slowest tests\n\n{len(tests)} tests, {total:.1f} s in all.\n\n```\n")
            out.write("\n".join(lines) + "\n```\n")
