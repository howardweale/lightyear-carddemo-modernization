"""Darwin offline precheck and child launcher. Physical isolation is operator-attended."""
import errno
import ipaddress
from pathlib import Path
import socket
from tools.posttran_pair.cli import Refusal
import subprocess
import sys

PROFILE = "(version 1)(allow default)(deny network*)"


def route_snapshot():
    if sys.platform != "darwin":
        raise Refusal("requires-macos")
    snapshots = {}
    for family in ("inet","inet6"):
        text = subprocess.check_output(["/usr/sbin/netstat","-rn","-f",family], text=True, timeout=5)
        rows = text.splitlines()
        idx = next(i for i,row in enumerate(rows) if row.split()[:2] == ["Destination","Gateway"])
        header = rows[idx].split()
        netif = header.index("Netif")
        stable = []
        for line in rows[idx+1:]:
            cells = line.split()
            if not cells:
                continue
            if len(cells) <= netif or cells[netif] != "lo0":
                raise Refusal("usable-route-or-unknown-interface")
            stable.append(tuple(cells[:netif+1]))
            dest = cells[0].split("%")[0]
            # A loopback interface alone is insufficient: an on-host relay is still reachable.
            if dest == "default":
                raise Refusal("default-route")
        snapshots[family] = sorted(stable)
    return snapshots


def denied_sockets():
    for family, addresses in ((socket.AF_INET, ("127.0.0.1","192.0.2.1")),
                              (socket.AF_INET6, ("::1","2001:db8::1"))):
        for address in addresses:
            try:
                with socket.socket(family,socket.SOCK_STREAM) as s:
                    s.settimeout(1)
                    s.connect((str(ipaddress.ip_address(address)), 9))
            except OSError as exc:
                if exc.errno in (errno.EPERM,errno.EACCES):
                    continue
            raise Refusal("kernel-deny-unproved")


def sandbox_command(python, script, *args):
    if not Path("/usr/bin/sandbox-exec").is_file():
        raise Refusal("built-in-sandbox-unavailable")
    return ["/usr/bin/sandbox-exec","-p",PROFILE,str(python),"-I","-B",str(script),*map(str,args)]
