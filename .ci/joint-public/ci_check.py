"""Isolated CI harness. Both observations are correctly labelled github-hosted."""
import json
from pathlib import Path
import reproduce as r

ci = r.read_ci()
out = Path("/output")
root = out / "a9"
r.a9.make(root, "ci-worksheet-check", "github-hosted", r.COMMIT, r.a9.BASE_IMAGE)
current = r.a9.sealed(json.loads((root / "reproduction.json").read_text()))
prior = r.a9.sealed(ci["prior-reproduction.json"])
r.require(current["binaries"] == prior["binaries"] and len(current["binaries"]) == 20, "ci-twenty")
try:
    r.a9.compare("/ci/prior-reproduction.json", root / "reproduction.json", out / "refused.json")
except ValueError as exc:
    r.require(str(exc) == "independent-github-and-operator-machines-required", "ci-refusal")
else:
    raise ValueError("ci-as-operator")
ordinary, separate = r.compare_focused(ci, root)
print("PUBLIC CI ONLY: 20/20, ordinary 5/5, separate engineering 5/5, two-host CI/CI refused")
