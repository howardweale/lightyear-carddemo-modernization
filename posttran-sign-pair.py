"""Single entry point for Howard's reviewed, local pair-signing sitting."""
from pathlib import Path
import runpy
import sys

if not sys.flags.isolated or not sys.dont_write_bytecode:
    print("PAIR-SIGNING-REFUSED interpreter", file=sys.stderr)
    raise SystemExit(2)
root = Path(__file__).resolve().parent
sys.path[:0] = [str(root), str(root / "src")]
try:
    runpy.run_module("tools.posttran_pair.sign_pair", run_name="__main__")
except Exception:  # A bootstrap/import failure can include a local path.
    print("PAIR-SIGNING-REFUSED operation-fault", file=sys.stderr)
    raise SystemExit(2) from None
