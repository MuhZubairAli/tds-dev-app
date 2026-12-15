#!/usr/bin/env python3
"""Checks docs/MASTER_CONTEXT.md and docs/topics/: every index link and every repo path named in a topic exists,
every topic is in the index, and no topic is over the size limit. Run from the repository root before committing
changes to the topics:  python3 scripts/check_context.py   (exit code 1 when something is wrong)."""
import os
import re
import sys

MAX_LINES = 150
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
INDEX = os.path.join(ROOT, "docs", "MASTER_CONTEXT.md")
TOPICS = os.path.join(ROOT, "docs", "topics")
# repo paths written in backticks, e.g. `docs/STORAGE.md`; patterns (`...`, `NNN`, `<name>`, `*`, `…`) are skipped
PATH = re.compile(r"`((?:docs|app|modules|scripts)/[^`*…\s]+)`")
LINK = re.compile(r"\]\(([^)#]+)(?:#[^)]*)?\)")

problems = []


def check_paths(file, text):
    base = os.path.dirname(file)
    for target in LINK.findall(text):
        if target.startswith("http") or "<" in target:
            continue
        if not os.path.exists(os.path.normpath(os.path.join(base, target))):
            problems.append(f"{os.path.relpath(file, ROOT)}: link to missing {target}")
    for path in PATH.findall(text):
        if "..." in path or "NNN" in path or "<" in path:
            continue  # a pattern, not a file
        if not os.path.exists(os.path.join(ROOT, path.rstrip("/.,"))):
            problems.append(f"{os.path.relpath(file, ROOT)}: names missing path {path}")


index = open(INDEX, encoding="utf-8").read()
check_paths(INDEX, index)
for name in sorted(os.listdir(TOPICS)):
    file = os.path.join(TOPICS, name)
    text = open(file, encoding="utf-8").read()
    check_paths(file, text)
    if f"topics/{name}" not in index:
        problems.append(f"docs/topics/{name}: not in the index")
    lines = text.count("\n")
    if lines > MAX_LINES:
        problems.append(f"docs/topics/{name}: {lines} lines (limit {MAX_LINES}; split it into sub-topics)")

print("\n".join(problems) if problems else "context ok")
sys.exit(1 if problems else 0)
