#!/usr/bin/env python3
"""Merge ko-syms tables with a consistent header (thin wrapper over port.py)."""
from __future__ import annotations

import argparse
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import port  # noqa: E402


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", required=True)
    ap.add_argument("inputs", nargs="+")
    args = ap.parse_args()
    return port.union_syms(args)


if __name__ == "__main__":
    raise SystemExit(main())
