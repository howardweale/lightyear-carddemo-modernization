"""Build the translator's folder: the COBOL source and the contract, never the expected results."""
import argparse
from pathlib import Path
import shutil

HERE = Path(__file__).resolve().parent
UPSTREAM = HERE.parents[1] / 'spec/modernization/big-iron-inn/upstream'
SOURCE = ('bms', 'cobol', 'copybook', 'csd', 'idcams', 'jcl')


def contents():
    """Map each path in the pack to the file it comes from."""
    files = {'CONTRACT.md': HERE / 'CONTRACT.md', 'LICENSE.md': UPSTREAM / 'LICENSE.md',
             'layouts.json': UPSTREAM / 'common/unload/layouts.json'}
    for folder in SOURCE:
        for path in sorted((UPSTREAM / 'cobol-cics-vsam' / folder).iterdir()):
            files[f'source/{folder}/{path.name}'] = path
    return files


def build(target):
    target.mkdir(parents=True)
    for name, path in contents().items():
        (target / name).parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(path, target / name)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('target', type=Path, help='a folder that does not exist yet')
    build(parser.parse_args().target)
