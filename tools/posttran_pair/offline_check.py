"""Offline serialization/containment checkpoint. Output is deliberately not a live authority."""
import json
import os
from pathlib import Path
import selectors
import subprocess
import sys
import time
if __package__ in (None, ""):
    sys.path.insert(0,str(Path(__file__).resolve().parents[2]))
from tools.posttran_pair.cli import Arguments, Refusal, command
from tools.posttran_pair.launcher_codes import LAUNCHER_CODES
from tools.posttran_pair.mac_containment import denied_sockets, route_snapshot, sandbox_command
from tools.posttran_pair.protocol import CAPS, canonical, hold, require, sha
from tools.posttran_pair.wire import exclusions
from tools.posttran_pair.isolation import admit_static

REHEARSAL = "8173facac8376b245e6b41413f8cfa2778b42776cc814c0f0cc77fd38a1abd7a"
SIZING = "00d6d77cae1e6f1d0527383822435a9fcc52451398d9288c17c1fb6ceed2ef54"


def replay(freeze, script):
    denied_sockets()
    require(sha(script.read_bytes()) == REHEARSAL, "rehearsal-pin")
    blocked = exclusions()
    admit_static("model-context",(freeze/"CURRENT-CONTEXT.json").read_bytes(),blocked)
    admit_static("graph-retrieval",(freeze/"projection.json").read_bytes(),blocked)
    result = subprocess.run([sys.executable,"-I","-B",str(script),str(freeze)],
                            stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,stderr=subprocess.DEVNULL,check=True,timeout=120)
    require(sha(result.stdout) == SIZING,"wire-replay")
    rows = json.loads(result.stdout)
    holds = [sum(hold(CAPS[item["slot"]]) for item in rows["arms"][arm]["slots"]) for arm in ("on","off")]
    require(holds == [37664000,37664000] and sum(holds) == 75328000,"hold-readback")
    require(rows["provider_requests"] == rows["count_requests"] == rows["spend_microdollars"] == 0,"sends")
    return {"schema":"posttran-offline-wire-check/1","holds_micro_usd":holds,"sizing_sha256":SIZING,
            "kernel_socket_denial":True,"spend":0}


def child_refusal(stderr):
    # Treat child output as untrusted. Return only a constant from the public vocabulary.
    for code in LAUNCHER_CODES:
        if stderr == ("MAC-CHECK-REFUSED " + code + "\n").encode("ascii"):
            return code
    return "sandbox-child"


def supervise(root):
    require(sys.platform == "darwin","requires-macos")
    route_snapshot()
    child = None
    with subprocess.Popen(["/sbin/route","-n","monitor"],stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,
                          stderr=subprocess.PIPE,bufsize=0) as monitor:
        try:
            with selectors.DefaultSelector() as poll:
                poll.register(monitor.stdout,selectors.EVENT_READ)
                poll.register(monitor.stderr,selectors.EVENT_READ)
                before = route_snapshot()
                command = sandbox_command(sys.executable,Path(__file__).resolve(),"--child",root)
                child = subprocess.Popen(command,stdin=subprocess.DEVNULL,stdout=subprocess.PIPE,
                                         stderr=subprocess.PIPE,env={"PATH":"/usr/bin:/bin","LC_ALL":"C"},
                                         start_new_session=True)
                end = time.monotonic()+130
                while child.poll() is None:
                    require(time.monotonic() < end and monitor.poll() is None, "monitor-deadline")
                    require(not poll.select(.1),"route-event")
                    require(route_snapshot() == before,"route-change")
                if child.returncode != 0:
                    raise Refusal(child_refusal(child.stderr.read(256)))
                require(monitor.poll() is None and not poll.select(0)
                        and route_snapshot() == before,"closing-network-check")
                return json.loads(child.stdout.read(8192))
        finally:
            if child is not None and child.poll() is None:
                import signal
                os.killpg(child.pid,signal.SIGKILL)
                child.wait()
            monitor.terminate()
            monitor.wait(timeout=5)


def main():
    # In isolated script mode the interpreter omits the reviewed repo from sys.path.
    # The root-level entry copies only this bootstrapping step before importing the module.
    parser = Arguments()
    parser.add_argument("--child",action="store_true")
    parser.add_argument("public_stage",type=Path)
    args = parser.parse_args()
    value = replay(args.public_stage/"freeze",args.public_stage/"rehearse.py") if args.child else supervise(args.public_stage)
    print(canonical(value).decode("ascii").strip())


if __name__ == "__main__":
    sys.exit(command("MAC-CHECK-REFUSED", main, LAUNCHER_CODES))
