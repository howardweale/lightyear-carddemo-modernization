"""Run the pinned ordinary ELF and indexed helpers in externally qualified volatile scratch."""
import base64
import os
import resource
import stat
import subprocess
from pathlib import Path
from tempfile import TemporaryDirectory

from lightyear_mainframe import posttran_invariants as invariants
from lightyear_mainframe import legacy_twin as twin
from tools.posttran_private.admission import HELPERS, require, sha

WIDTH = {"ACCTFILE": 300, "DALYTRAN": 350, "DALYREJS": 430,
         "TCATBALF": 50, "TRANFILE": 350, "XREFFILE": 50}
RC = (0, 0, 0, 0, 0, 0, 4, 4, 0, 4, 0, 4, 4, 4, 12, 12)
CLOCK = "2022-07-18-00.00.00.000000"
LIMIT = 2**20
ABEND_STREAMS = {14: ('ab2b0c7fa2819ba9209549da16df90b729dc0791f029dbb63f0c8807d78adea5', '1485433f80ceae4a0038f22fd135855f0352db3afd4dd24ebb6b3ecc12e586e8'), 15: ('cce02858794a9f9e5891a17b609d7db8fb23d044278ac9d882b82900519a961d', 'caa274b2ccc906f55ab194a194fdd9ce7f2939be379b1a20aa2b325ae881131c')}


def volatile_root(root):
    root = Path(root).resolve(strict=True)
    st = root.stat()
    require(stat.S_ISDIR(st.st_mode) and st.st_uid == os.getuid() and
            stat.S_IMODE(st.st_mode) == 0o700, "scratch-owner")
    # Find the most specific enclosing mount. Reject ambiguous/escaped paths.
    mounts = [line.split(" - ", 1) for line in Path("/proc/self/mountinfo").read_text().splitlines()]
    choices = [(len(mp.parts), tail.split()[0]) for head, tail in mounts
               for mp in [Path(head.split()[4])] if root == mp or mp in root.parents]
    require(choices and max(choices)[1] == "tmpfs", "scratch-tmpfs")
    require(len(Path("/proc/swaps").read_text().splitlines()) == 1, "swap-active")
    require(resource.getrlimit(resource.RLIMIT_CORE)[1] == 0, "core-limit")
    require(not Path("/proc/sys/kernel/core_pattern").read_text().startswith("|"), "core-pipe")
    return root


def sample(raw):
    return base64.b64encode(raw).decode("ascii")


def invoke(exe, args, cwd, tag, env):
    fd = exe.fileno()
    out = cwd / (tag + ".out")
    err = cwd / (tag + ".err")
    def limits():
        resource.setrlimit(resource.RLIMIT_FSIZE, (LIMIT, LIMIT))
    with out.open("xb") as stdout, err.open("xb") as stderr:
        p = subprocess.run([f"/proc/self/fd/{fd}", *map(str, args)], cwd=cwd, pass_fds=(fd,),
                           env=env, stdin=subprocess.DEVNULL, stdout=stdout, stderr=stderr,
                           preexec_fn=limits, timeout=90, check=False)
    require(out.stat().st_size < LIMIT and err.stat().st_size < LIMIT, "stream-limit")
    return p.returncode, out.read_bytes(), err.read_bytes()


def capture(root, handles, inputs, stratum):
    root = volatile_root(root)
    require(type(stratum) is int and 0 <= stratum < 16, "stratum")
    names = set(WIDTH) - ({"DALYTRAN"} if stratum == 15 else set())
    require(set(inputs) == names, "input-allocations")
    with TemporaryDirectory(dir=root) as tmp:
        cwd = Path(tmp)
        (cwd / "files").mkdir()
        env = {"LC_ALL": "C", "TZ": "UTC", **twin.runtime_clock("POSTTRAN", {"candidate_timestamp": CLOCK})}
        before = {}
        for dd, width in WIDTH.items():
            physical = Path("files") / dd
            env["DD_" + dd] = str(physical)
            if dd not in inputs:
                continue
            raw = inputs[dd].decode("cp037").encode("ascii")
            require(len(raw) < LIMIT and raw.decode("ascii").encode("cp037") == inputs[dd], "input-codec")
            before[dd] = twin.frame(raw, width)
            if dd in HELPERS:
                flat = cwd / ("load-" + dd)
                flat.write_bytes(raw)
                rc, _, _ = invoke(handles[dd], ["load", flat, physical], cwd, dd + "-load", env)
                require(rc == 0, "load-helper")
            else:
                (cwd / physical).write_bytes(raw)
        if stratum != 15:
            invariants.require_collation_independent(before)
        rc, stdout, stderr = invoke(handles["oracle"], [], cwd, "step15", env)
        require(rc == RC[stratum], "unexpected-application-rc")
        after, output = {}, {}
        for dd, width in WIDTH.items():
            physical = cwd / "files" / dd
            if dd not in names:
                require(not os.path.lexists(physical), "unexpected-allocation")
                output[dd] = None
                continue
            require(physical.is_file(), "missing-export")
            flat = physical
            if dd in HELPERS:
                flat = cwd / ("dump-" + dd)
                helper_rc, _, _ = invoke(handles[dd], ["dump", flat, physical], cwd, dd + "-dump", env)
                require(helper_rc == 0, "invalid-numeric-export" if helper_rc == 66 else "dump-helper")
            require(flat.stat().st_size < LIMIT, "export-limit")
            raw = flat.read_bytes()
            after[dd] = twin.frame(raw, width)
            output[dd] = sample(raw.decode("ascii").encode("cp037"))
        if stratum != 15:
            result = invariants.check(before, after, timestamp=CLOCK, returncode=rc)
            require(result["passed"] and not any(r["observed_rejection_ids"]
                    for r in result["unresolved_register"]), "reference-invariant-or-109")
        if stratum in (14, 15):
            # Includes the GNU runtime's six implicit-CLOSE warnings on W15.
            stdout_sha, stderr_sha = ABEND_STREAMS[stratum]
            require((sha(stdout), sha(stderr)) == (stdout_sha, stderr_sha), "abend-streams")
            if stratum == 15:
                require(before == after, "missing-daily-changed-file")
        return {"dds": output, "stdout": sample(stdout), "stderr": sample(stderr), "rc": rc}
