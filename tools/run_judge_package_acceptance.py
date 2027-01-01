"""Root test supervisor only: install the judge package alone and grade with it.

Nothing here runs the judge as root. The judge runs as user 1000 from an empty
folder, and only public practice records are used. The programs it grades are small
stand-ins that write known answers, so this proves the package, not a translation.
"""

import argparse
import base64
from contextlib import contextmanager
import importlib.util
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import time
from urllib.request import Request, urlopen
import uuid
from zipfile import ZipFile

ROOT = Path(__file__).resolve().parents[1]
FIXTURE = ROOT / "tests/mainframe/fixtures/arrival-rehearsal/INTCALC-run1-2026-10-05"
JUDGE, AGENT = 1000, 65534
TASK = "package-intcalc"
AS_JUDGE = ["setpriv", "--reuid", str(JUDGE), "--regid", str(JUDGE), "--clear-groups"]
STAND_IN = """
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public class StandIn {
  public static void main(String[] args) throws Exception {
    String output = null;
    for (String arg : args) {
      if (arg.startsWith("--carddemo.output-dir=")) output = arg.substring(arg.indexOf('=') + 1);
    }
    for (String name : new String[] {"acctdata.txt", "transactions.txt"}) {
      try (InputStream answer = StandIn.class.getResourceAsStream("/" + name)) {
        Files.write(Path.of(output, name), answer.readAllBytes());
      }
    }
    System.exit(StandIn.class.getResource("/fail") == null ? 0 : 3);
  }
}
"""


def require(condition, message):
    """Stop with a plain message; unlike assert, this also runs under -O."""
    if not condition:
        raise SystemExit("Judge package check failed: " + message)


def install(package, base):
    """Unpack the package and install only that, then check its own checksums."""
    target = base / "lightyear-judge"
    with ZipFile(package) as archive:
        archive.extractall(target)
    subprocess.run(["sha256sum", "--check", "--strict", "--quiet", "SHA256SUMS"],
                   cwd=target, check=True)
    subprocess.run([sys.executable, "-m", "venv", str(base / "venv")], check=True)
    subprocess.run([str(base / "venv/bin/pip"), "install", "--quiet", "-e", str(target)],
                   check=True)
    return target


FIND = """
import importlib.util, json, sys

def present(name):
    try:
        return importlib.util.find_spec(name) is not None
    except ModuleNotFoundError:  # The package it belongs to is not there either.
        return False

print(json.dumps([name for name in json.load(sys.stdin) if present(name)]))
"""


def modules(source):
    """Name every project module under a source folder."""
    parts = (path.relative_to(source).with_suffix("").parts for path in source.rglob("*.py"))
    return sorted({".".join(p[:-1] if p[-1] == "__init__" else p) for p in parts})


def check_alone(base, target, empty):
    """Confirm no other project code can be imported and no left-out command is offered."""
    names, packed = modules(ROOT / "src"), modules(target / "src")
    found = json.loads(subprocess.check_output(
        [str(base / "venv/bin/python"), "-c", FIND], cwd=empty, input=json.dumps(names).encode()))
    require(found == packed, "unexpected project code is importable: "
            + ", ".join(sorted(set(found) ^ set(packed))))
    require(not {"lightyear_factory", "lightyear_mainframe.legacy_twin"} & set(found),
            "it holds code that writes or alters programs")
    offered = subprocess.check_output([str(base / "venv/bin/lightyear-judge"), "--help"],
                                      cwd=empty, text=True)
    require("serve" in offered and "graph-project" not in offered and "rule-check" not in offered,
            "the command list is not the package's own")


def check_known_answers(command, empty):
    """Confirm the judge's own self-test passes for its user, outside the repository."""
    done = subprocess.run([*AS_JUDGE, command, "self-test"], cwd=empty, capture_output=True,
                          text=True, timeout=60)
    passed = json.dumps({"status": "passed", "cases": 7})
    require((done.returncode, done.stdout.strip()) == (0, passed),
            "the self-test did not pass: " + (done.stdout + done.stderr)[-1000:])


def answers(target):
    """Turn the recorded results into the text files a rewritten program would write."""
    sys.dont_write_bytecode = True
    sys.path.insert(0, str(target / "src"))
    from lightyear_mainframe.records import load_copybook, to_ascii_fixed

    accounts = load_copybook(target / "spec/mainframe/copybooks/CVACT01Y.cpy")
    transactions = load_copybook(target / "spec/mainframe/copybooks/CVTRA05Y.cpy")
    raw = bytearray((FIXTURE / "after/TRANSACT.bin").read_bytes())
    right = {
        "acctdata.txt": to_ascii_fixed(accounts, (FIXTURE / "after/ACCTFILE.bin").read_bytes()),
        "transactions.txt": to_ascii_fixed(transactions, bytes(raw)),
    }
    amount = next(f for f in transactions.fields if f.path.endswith("TRAN-AMT"))
    raw[amount.offset + amount.length - 1] ^= 1  # The last digit: one cent on one record.
    return right, {**right, "transactions.txt": to_ascii_fixed(transactions, bytes(raw))}


def stand_ins(base, target):
    """Build three programs: right, one cent wrong, and right but reporting failure."""
    folder = base / "stand-ins"
    folder.mkdir()
    (folder / "StandIn.java").write_text(STAND_IN)
    subprocess.run(["javac", "--release", "17", "StandIn.java"], cwd=folder, check=True)
    right, wrong = answers(target)
    cases = {"right": right, "one-cent": wrong, "fails": {**right, "fail": b""}}
    for name, files in cases.items():
        held = folder / name
        held.mkdir()
        for file, content in files.items():
            (held / file).write_bytes(content)
        subprocess.run(["jar", "--create", "--file", name + ".jar", "--main-class", "StandIn",
                        "StandIn.class", "-C", name, "."], cwd=folder, check=True)
    return {name: (folder / (name + ".jar")).read_bytes() for name in cases}


def prepare(base):
    """Give the judge's user a private folder, the practice delivery and a task."""
    private, tower = base / "operator", base / "tower"
    shutil.copytree(FIXTURE, private / "evaluation" / FIXTURE.name)
    tower.mkdir()
    config = {
        "task_id": TASK, "agent_uid": AGENT, "fixture": True,
        "evaluation": str(private / "evaluation"),
        "exports": str(tower / "exports"), "tower_workspace": str(tower),
        "submissions": 3, "attempt_slots": 3,
        "public_task": {"source": "CBACT04C", "target": "Java"},
    }
    (private / "config.json").write_text(json.dumps(config))
    for path in (tower, private, *private.rglob("*")):
        os.chown(path, JUDGE, JUDGE)
    private.chmod(0o700)
    (private / "evaluation").chmod(0o700)
    return private


@contextmanager
def serving(command, session, empty):
    """Run the judge's service as its own user and yield a function that calls it."""
    process = subprocess.Popen(
        [*AS_JUDGE, command, "serve", "--data-root", str(session), "--task", TASK, "--port", "0"],
        cwd=empty, stdout=subprocess.PIPE)
    try:
        started = process.stdout.readline()
        require(started, "the judge did not start")
        address = "http://127.0.0.1:%d/" % json.loads(started)["port"]
        token = (session / "token").read_text().strip()

        def call(method, **values):
            request = Request(address + method, json.dumps(values).encode(), {
                "Authorization": "Bearer " + token, "Content-Type": "application/json"})
            with urlopen(request, timeout=30) as reply:
                result = json.load(reply)
            require(result["ok"], method + " was refused")
            return result

        yield call
    finally:
        process.terminate()
        process.wait(timeout=30)
        process.stdout.close()


def grade(call, program):
    """Submit one program and wait for its verdict."""
    attempt = call("submit_candidate", request_id=str(uuid.uuid4()),
                   artifact=base64.b64encode(program).decode("ascii"))["attempt_id"]
    deadline = time.monotonic() + 340
    while time.monotonic() < deadline:
        result = call("get_verdict", attempt_id=attempt)
        if result["verdict"] != "pending":
            return result["verdict"], result["diagnostics"]
        time.sleep(1)
    raise SystemExit("Judge package check failed: no verdict in time")


def check_verdicts(call, programs):
    """The right program matches, one cent is caught, and a failed run is never a pass."""
    require(grade(call, programs["right"]) == ("equivalent", []), "the right program did not match")
    verdict, found = grade(call, programs["one-cent"])
    require(verdict == "divergent" and len(found) == 1
            and found[0]["dataset"] == "STEP15/TRANSACT"
            and found[0]["field"].endswith("TRAN-AMT")
            and found[0]["count_band"] == "1", "one wrong cent was not reported exactly")
    verdict, found = grade(call, programs["fails"])
    require(verdict == "indeterminate"
            and [item["kind"] for item in found] == ["nonzero-return-code"],
            "a failed run was not reported as inconclusive")


def check_replay(command, session, empty):
    """Recheck the signed record with no network, then prove a changed record is refused."""
    head = json.loads(max((session / "journal").glob("*.json")).read_bytes())["content_sha256"]

    def replay():
        return subprocess.run(
            ["unshare", "--net", *AS_JUDGE, command, "replay", "--data-root", str(session),
             "--public-key", str(session / "authority.public.pem"), "--journal-head", head],
            cwd=empty, capture_output=True, text=True)

    first = replay()
    require(first.returncode == 0, "offline replay failed: " + first.stderr[-500:])
    result = json.loads(first.stdout)
    require((result["status"], result["attempts"], result["native_verdicts_replayed"])
            == ("verified", 3, 3), "offline replay did not cover all three attempts")
    changed = min((session / "arrivals").rglob("candidate/outputs/transactions.txt"))
    kept = changed.read_bytes()
    changed.write_bytes(bytes([kept[0] ^ 1]) + kept[1:])
    second = replay()
    require(second.returncode != 0 and "Candidate output bytes changed" in second.stderr,
            "a changed record was not refused for that reason")
    changed.write_bytes(kept)
    require(replay().returncode == 0, "the restored record did not verify")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("package", type=Path)
    package = parser.parse_args().package.resolve()
    if sys.platform != "linux" or os.geteuid() != 0:
        raise SystemExit("Run the package check on Linux as root")
    require(importlib.util.find_spec("lightyear_judge") is None,
            "the project is already installed, so this would prove nothing")
    os.umask(0o022)
    # Hosted images let anyone write to /opt, which the judge rightly refuses.
    with tempfile.TemporaryDirectory(prefix="judge-package-", dir="/var/lib") as scratch:
        base = Path(scratch)
        base.chmod(0o755)
        empty = base / "empty"
        empty.mkdir()
        target = install(package, base)
        check_alone(base, target, empty)
        programs = stand_ins(base, target)
        private = prepare(base)
        command, session = str(base / "venv/bin/lightyear-judge"), private / "session"
        check_known_answers(command, empty)
        subprocess.run([*AS_JUDGE, command, "init", "--data-root", str(session),
                        "--config", str(private / "config.json")], cwd=empty, check=True)
        with serving(command, session, empty) as call:
            check_verdicts(call, programs)
        check_replay(command, session, empty)
    print("JUDGE_PACKAGE: installed alone; self-test, match, one-cent difference, failed run, "
          "offline replay and refused change all as expected")


if __name__ == "__main__":
    main()
