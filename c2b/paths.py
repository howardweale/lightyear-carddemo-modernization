"""Use the two reviewed source packets. The C1 audit module owns the name 'audit'."""
from pathlib import Path
import sys

HERE = Path(__file__).resolve().parent
C1 = HERE / "accepted_c1"
B = C1 / "accepted_b"
A = B / "accepted_a"
C2A = HERE / "accepted_c2a"
sys.path.extend(map(str, (C1, B, A, C2A)))
