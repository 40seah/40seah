#!/usr/bin/env python3
"""ui.py ls | tap <query> [n] | pos <query> [n] | type <text>: drive the emulator by on-screen text.

A query is on-screen text or @name, a string resource in the app's current language."""
import html
import os
import re
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from pathlib import Path
from typing import NamedTuple

MODULES = ("ui", "design", "calendar-ui", "zmanim-ui", "diagnostics", "shell", "luach-ui")
VALUES_DIR = {"en": "values", "he": "values-he", "yi": "values-yi"}
LANG_OF_LOCALE = {"iw": "he", "he": "he", "ji": "yi", "yi": "yi"}
PLACEHOLDER = re.compile(r"%(\d+\$)?[sd]")
SHELL_META = set("\\'\"`$&|;<>()*?[]{}~#!^")


class Node(NamedTuple):
    label: str
    x: int
    y: int
    clickable: bool
    bounds: tuple[int, int, int, int]


def parse_nodes(xml: str) -> list[Node]:
    nodes = []
    for tag in re.findall(r"<node [^>]*>", xml):
        def attr(name: str) -> str:
            m = re.search(rf'\b{name}="([^"]*)"', tag)
            return html.unescape(m.group(1)) if m else ""
        b = re.search(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", attr("bounds"))
        if not b:
            continue
        x1, y1, x2, y2 = map(int, b.groups())
        nodes.append(Node(attr("text") or attr("content-desc"), (x1 + x2) // 2, (y1 + y2) // 2,
                          attr("clickable") == "true", (x1, y1, x2, y2)))
    return nodes


def load_strings(root: Path, lang: str) -> dict[str, str]:
    strings: dict[str, str] = {}
    for module in MODULES:
        path = root / module / "src/commonMain/composeResources" / VALUES_DIR[lang] / "strings.xml"
        if path.exists():
            for el in ET.parse(path).getroot().iter("string"):
                strings[el.get("name")] = "".join(el.itertext()).replace("\\'", "'").replace('\\"', '"')
    return strings


def resolve(query: str, strings: dict[str, str]) -> str:
    if not query.startswith("@"):
        return query
    name = query[1:]
    if name not in strings:
        raise KeyError(f"no string named {name}")
    return PLACEHOLDER.split(strings[name], maxsplit=1)[0]


def find(nodes: list[Node], text: str, n: int = 0) -> Node:
    hits = [x for x in nodes if x.label == text]
    if len(hits) <= n:
        hits = [x for x in nodes if text.lower() in x.label.lower()]
    if len(hits) <= n:
        raise LookupError(f"not found: {text!r} #{n}")
    return hits[n]


def app_lang(output: str) -> str:
    m = re.search(r"\[([^\]]*)\]", output)
    code = m.group(1).split(",")[0].split("-")[0].strip() if m else ""
    return LANG_OF_LOCALE.get(code, "en")


def input_text_arg(text: str) -> str:
    if not text.isascii():
        raise ValueError(f"input text takes ASCII only: {text!r}")
    return "".join("%s" if c == " " else "\\" + c if c in SHELL_META else c for c in text)


def adb(*args: str) -> str:
    return subprocess.run(["adb", *args], capture_output=True, text=True, check=True).stdout


def screen_nodes() -> list[Node]:
    for _ in range(4):
        dump = adb("exec-out", "uiautomator", "dump", "/dev/tty")
        if "<node" in dump:
            return parse_nodes(dump)
        time.sleep(0.5)
    raise RuntimeError("uiautomator dump returned no nodes")


def target(args: list[str]) -> Node:
    root = Path(os.environ["WORKTREE"])
    lang = app_lang(adb("shell", "cmd", "locale", "get-app-locales", os.environ["APP_ID"]))
    return find(screen_nodes(), resolve(args[0], load_strings(root, lang)), int(args[1]) if len(args) > 1 else 0)


def main(argv: list[str]) -> None:
    cmd, args = argv[0], argv[1:]
    if cmd == "ls":
        for n in screen_nodes():
            if n.label or n.clickable:
                print(f"{n.x:5d},{n.y:5d} {'C' if n.clickable else ' '} {n.label!r} {n.bounds}")
    elif cmd == "tap":
        n = target(args)
        adb("shell", "input", "tap", str(n.x), str(n.y))
        print("tapped", n.label, n.x, n.y)
    elif cmd == "pos":
        n = target(args)
        print(n.x, n.y)
    elif cmd == "type":
        adb("shell", "input", "text", input_text_arg(args[0]))
    else:
        sys.exit("usage: ui.py ls | tap <query> [n] | pos <query> [n] | type <text>")


if __name__ == "__main__":
    try:
        main(sys.argv[1:])
    except (LookupError, ValueError, subprocess.CalledProcessError) as e:
        sys.exit(str(e))
