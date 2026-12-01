#!/usr/bin/env python3
"""Download the jars this mod compiles against into libs/, as listed in libs.json.

    python fetch_libs.py

libs.json is written by the pack repo's tools/mod_libs.py from the pack's theme
entries, so libs/ holds exactly the jars the pack ships. Every jar is checked
against its SHA-1. GITHUB_TOKEN is used for private GitHub release assets.
Standard library only; copied here by tools/mod_libs.py (don't edit the copy).
"""

from __future__ import annotations

import hashlib
import json
import os
import sys
from pathlib import Path
from urllib.request import Request, urlopen

HERE = Path(__file__).resolve().parent
LIBS = HERE / "libs"


def sha1(path: Path) -> str:
    digest = hashlib.sha1()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(1 << 20), b""):
            digest.update(chunk)
    return digest.hexdigest()


def main() -> int:
    entries = json.loads((HERE / "libs.json").read_text(encoding="utf-8"))["libs"]
    LIBS.mkdir(exist_ok=True)
    failed = 0
    for e in entries:
        dest = LIBS / e["file_name"]
        if dest.exists() and (not e.get("sha1") or sha1(dest) == e["sha1"]):
            print(f"[ok] {e['file_name']}")
            continue
        headers = {"User-Agent": "fetch-libs/1.0"}
        if "github.com" in e["download_url"] and os.environ.get("GITHUB_TOKEN"):
            headers["Authorization"] = f"Bearer {os.environ['GITHUB_TOKEN']}"
        with urlopen(Request(e["download_url"], headers=headers), timeout=120) as r:
            dest.write_bytes(r.read())
        if e.get("sha1") and sha1(dest) != e["sha1"]:
            dest.unlink()
            print(f"[error] {e['file_name']}: SHA-1 mismatch, deleted")
            failed += 1
        else:
            print(f"[download] {e['file_name']}")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
