"""Build the translator's folder: the COBOL source and the contract, never the expected results."""
import argparse
import hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
SPEC = ROOT / 'spec/modernization/big-iron-inn'
SOURCE = 'upstream/cobol-cics-vsam/'
CONTRACTS = {1: 'CONTRACT.md', 2: 'CONTRACT-STAGE-2.md', 3: 'CONTRACT-STAGE-3.md'}
EXTRA = {'upstream/LICENSE.md': 'LICENSE.md', 'upstream/common/unload/layouts.json': 'layouts.json'}
# This comment tells the reader which screen is not tested.
WITHHELD = {'source/cobol/bive00.cbl': (b'Acceptance scenarios never compare this screen.', b'')}


def contents(stage):
    """Map each path in the pack to its bytes. Only files listed in SHA256SUMS can enter."""
    files = {'CONTRACT.md': (ROOT / 'factory/big-iron-inn' / CONTRACTS[stage]).read_bytes()}
    for line in (SPEC / 'SHA256SUMS').read_text(encoding='ascii').splitlines():
        digest, name = line.split('  ', 1)
        inside = name.removeprefix(SOURCE)
        if name in EXTRA:
            target = EXTRA[name]
        elif name.startswith(SOURCE) and '/' in inside:
            target = 'source/' + inside
        else:
            continue
        data = (SPEC / name).read_bytes()
        if (SPEC / name).is_symlink() or hashlib.sha256(data).hexdigest() != digest:
            raise ValueError('not the reviewed file: ' + name)
        if target in WITHHELD:
            old, new = WITHHELD[target]
            if data.count(old) != 1:
                raise ValueError('withheld text not found once in ' + target)
            data = data.replace(old, new)
        files[target] = data
    return files


def build(target, stage=1):
    files = contents(stage)
    target.mkdir(parents=True)
    for name, data in files.items():
        (target / name).parent.mkdir(parents=True, exist_ok=True)
        (target / name).write_bytes(data)
    return {name: hashlib.sha256(data).hexdigest() for name, data in sorted(files.items())}


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('target', type=Path, help='a folder that does not exist yet')
    parser.add_argument('--stage', type=int, default=1, choices=CONTRACTS)
    args = parser.parse_args()
    for path, value in build(args.target, args.stage).items():
        print(f'{value}  {path}')
