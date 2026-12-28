"""Fail when a change adds imports that go up the layers in ARCHITECTURE.md.

Reads two reports from repo_metrics.py, both made with the same layer map.
Existing upward imports may stay. Their total may only stay level or fall.
"""
import argparse
from collections import Counter
import json
from pathlib import Path
import sys


def problems(before, after):
    found = []
    old, new = before['layer_violations'], after['layer_violations']
    if len(new) > len(old):
        known = Counter((row['path'], row['to']) for row in old)
        found.append(f'Upward imports rose from {len(old)} to {len(new)}. Files that gained one:')
        for row in new:
            key = row['path'], row['to']
            if known[key]:
                known[key] -= 1
            else:
                found.append(f"  {row['path']} imports {row['to']} (line {row['line']} or another line in the file)")
    for package in sorted(set(after['unclassified_packages']) - set(before['unclassified_packages'])):
        found.append(f'New package {package} has no layer. Add it to LAYERS in tools/ci/repo_metrics.py.')
    return found


def main(argv=None):
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('before', type=Path)
    parser.add_argument('after', type=Path)
    args = parser.parse_args(argv)
    before, after = (json.loads(path.read_bytes()) for path in (args.before, args.after))
    found = problems(before, after)
    print('\n'.join(found) if found else f"Upward imports: {after['layer_violation_count']}, none added.")
    return 1 if found else 0


if __name__ == '__main__':
    sys.exit(main())
