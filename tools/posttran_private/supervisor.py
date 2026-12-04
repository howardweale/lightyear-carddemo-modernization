"""Pin and inspect the one local Engine sandbox; measure the executing guest itself."""
from datetime import datetime, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import resource
import subprocess

from tools import intcalc_private_reference_host as h1
from tools.posttran_private.admission import canonical, require, sha
from tools.posttran_private.exporter import volatile_root
from tools.posttran_private.production import BIN
from tools.posttran_private.staging import WINDOWS_SCOPE, window


def measure_libraries(root, closure):
    loader = "/lib64/ld-linux-x86-64.so.2"
    for binary in ("oracle","ACCTFILE","TCATBALF","TRANFILE","XREFFILE"):
        path = root / binary
        with path.open("rb") as stream:
            require(hashlib.file_digest(stream,"sha256").hexdigest() == BIN[binary], "oracle-closure")
        name = "twin" if binary == "oracle" else binary
        expected = closure["shared_library_sha256"]["POSTTRAN/bin/" + name]
        require(sha(Path(loader).read_bytes()) == expected[Path(loader).name], "libraries")
        listing = subprocess.check_output([loader, "--list", str(path)], env={"LC_ALL":"C"},
                                          stderr=subprocess.DEVNULL, timeout=10).decode("ascii")
        observed = {}
        for line in listing.splitlines():
            tokens = line.strip().split()
            if tokens and tokens[0] == "linux-vdso.so.1":
                continue
            if len(tokens) == 4 and tokens[1] == "=>":
                library, location = tokens[0], tokens[2]
            else:
                require(len(tokens) == 2 and tokens[0].startswith("/"), "libraries")
                location = tokens[0]
                library = Path(location).name
            require(Path(location).is_absolute() and library not in observed, "libraries")
            with Path(location).open("rb") as stream:
                observed[library] = hashlib.file_digest(stream,"sha256").hexdigest()
        require(observed == expected, "libraries")


def measure(control, day, root, scratch):
    require(os.geteuid() != 0 and os.statvfs("/").f_flag & os.ST_RDONLY and
            os.statvfs(root).f_flag & os.ST_RDONLY, "sandbox")
    require(set(os.listdir("/sys/class/net")) == {"lo"}, "sandbox")
    status = dict(line.split(":",1) for line in Path("/proc/self/status").read_text().splitlines() if ":" in line)
    require(all(int(status[k].strip(),16) == 0 for k in ("CapEff","CapPrm","CapBnd")) and
            status["NoNewPrivs"].strip() == "1", "sandbox")
    scratch.mkdir(mode=0o700)
    volatile_root(scratch)
    require(not any(scratch.iterdir()) and resource.getrlimit(resource.RLIMIT_CORE) == (0,0),
            "core-limit")
    closure = (root/"runtime_closure").read_bytes()
    require(sha(closure) == BIN["runtime_closure"], "runtime_closure-closure")
    measure_libraries(root, h1.strict(closure))
    key_raw = h1.read(control/"KEY-CONTINUITY.json")
    key = h1.strict(key_raw)
    require(key["operation"] == day["operation"] and key["removed"] is True and
            key["firewall_disabled_attested"] is True, "key-removal")
    report = {"operation":day["operation"],"image":day["image"],"network":"none","readonly_root":True,
              "guest_swap_entries":0,"core_limits":[0,0],"core_handler_piped":False,
              "scratch":"fresh-owner-0700-tmpfs","key_absent":True,"usbip_rules_disabled":True,
              "key_continuity_sha256":sha(key_raw),"libraries_exact":True,"runtime_closure":sha(closure),
              "windows_scope":WINDOWS_SCOPE,"windows_record_sha256":day["files"]["WINDOWS-RECORD.txt"]}
    h1.exclusive(control/"RUNTIME-READBACK.json",canonical(report))
    print("RUNTIME READY guest swap=0 core=0/0 pipe=false scratch=0700/tmpfs",sha(canonical(report)),flush=True)


def sandbox(day, profile, repo, run):
    entry = profile["binaries"]["docker"]
    docker = Path(entry["path"])
    require(docker.resolve(strict=True) == docker and sha(docker.read_bytes()) == entry["sha256"], "host-cli")
    uid,gid = os.getuid(),os.getgid()
    client = [str(docker),"--config",profile["client_config"],"--host","unix:///var/run/docker.sock"]
    args = ["create","--interactive","--tty","--pull=never","--network=none","--read-only",
            "--cap-drop=ALL","--security-opt=no-new-privileges","--log-driver=none",
            "--ulimit","core=0:0","--user",f"{uid}:{gid}","--workdir","/controls",
            "--tmpfs",f"/volatile:rw,noexec,nosuid,nodev,size=256m,mode=0700,uid={uid},gid={gid}"]
    mounts = ((repo/"tools","/app/tools",True),(repo/"src","/app/src",True),
              (Path(day["members"]),"/members",True),(run/"controls","/controls",False),
              (run/"output","/output",False))
    for source,target,readonly in mounts:
        require(source.resolve(strict=True) == source and "," not in str(source), "staging-paths")
        args += ["--mount",f"type=bind,src={source},dst={target}" + (",readonly" if readonly else "")]
    code = ("import runpy,sys;sys.path[:0]=['/app','/app/src'];"
            "runpy.run_module('tools.posttran_private.guest',run_name='__main__')")
    args += ["--entrypoint","/usr/bin/python3",day["image"],"-I","-B","-c",code]
    env = {"PATH":"/usr/bin:/bin","LC_ALL":"C","HOME":profile["client_config"]}
    def read(*command):
        return subprocess.check_output(client+list(command),env=env,stderr=subprocess.DEVNULL,timeout=30).strip()
    cid = read(*args).decode("ascii")
    require(re.fullmatch("[0-9a-f]{64}",cid), "sandbox")
    try:
        info, = json.loads(read("inspect",cid))
        options = info["HostConfig"]
        require(info["Id"] == cid and info["Image"] == day["image"] and options["NetworkMode"] == "none"
                and options["ReadonlyRootfs"] is True and options["CapDrop"] == ["ALL"] and
                not options["Privileged"] and not info["Config"].get("Volumes") and
                not options.get("Devices"), "sandbox")
        actual = {(m["Source"],m["Destination"],m["RW"]) for m in info["Mounts"] if m["Type"] == "bind"}
        require(actual == {(str(src),dst,not ro) for src,dst,ro in mounts} and
                all(m["Type"] in ("bind","tmpfs") for m in info["Mounts"]), "sandbox")
        remaining = (window(day)[1]-datetime.now(timezone.utc)).total_seconds()
        subprocess.run(client+["start","--attach","--interactive",cid], check=True, env=env, timeout=remaining)
        state = json.loads(read("inspect","--format","{{json .State}}",cid))
        require(state["Status"] == "exited" and state["ExitCode"] == 0, "sandbox")
    finally:
        # Only the newly created, exact container ID; retained bind mounts survive removal.
        read("rm","--force",cid)
