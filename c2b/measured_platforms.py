"""Owned, Unix-socket-only disposable PostgreSQL 17.12 clusters for the C2a drill."""
import ctypes
import hashlib
import json
import os
from pathlib import Path
import re
import signal
import subprocess
import time

NODES = ("primary", "candidate", "spare")
PORT = dict(zip(NODES, (55431, 55432, 55433)))
IMAGE = "docker.io/library/postgres@sha256:c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03"


def need(ok, reason):
    if not ok:
        raise ValueError(reason)


def process(args, *, stdin=None, check=True, timeout=60):
    r = subprocess.run(args, input=stdin, text=True, capture_output=True, timeout=timeout)
    if check and r.returncode:
        raise RuntimeError(f"{args[0]} exit {r.returncode}: {r.stderr[-1600:]}")
    return r


def sha(path):
    with path.open("rb") as f:
        return hashlib.file_digest(f, "sha256").hexdigest()


class Native:
    kind = "native"

    def __init__(self, root, nonce, binaries):
        self.root, self.bin = root, binaries
        self.sock = str(root / "sock")
        self.data = {n: str(root / n / "db") for n in NODES}
        self.running = set()
        self.boots = {}
        self.nonce = nonce

    def setup(self):
        need(ctypes.CDLL(None).prctl(36, 1, 0, 0, 0) == 0, "linux subreaper")
        need(re.search(r"\b17\.12(?:\s|$)", self.tool("postgres", "--version").stdout), "version")
        Path(self.sock).mkdir(mode=0o700)
        for n in NODES:
            (self.root / n).mkdir(mode=0o700)
        return {"binaries": {n: sha(self.bin / n) for n in
                ("postgres", "initdb", "pg_ctl", "pg_basebackup", "psql", "pg_isready", "pg_dump")}}

    def tool(self, name, *args, **kwargs):
        return process([self.bin / name, *args], **kwargs)

    def write(self, path, value):
        Path(path).write_text(value, encoding="ascii")

    def identity(self, n):
        p = Path(self.data[n])
        s = p.stat()
        need(p.resolve() == p and s.st_uid == os.getuid(), "owned data directory")
        return [self.kind, str(p), s.st_dev, s.st_ino]

    def start(self, n):
        self.identity(n)
        self.running.add(n)
        self.tool("pg_ctl", "-D", self.data[n], "-l", str(self.root / n / "postgres.log"),
                  "-w", "-t", "45", "start")
        self.boots[n] = int((Path(self.data[n]) / "postmaster.pid").read_text().splitlines()[0])

    def stop(self, n):
        self.tool("pg_ctl", "-D", self.data[n], "-m", "fast", "-w", "-t", "30", "stop")
        self.running.remove(n)

    def kill_primary(self, expected):
        n = "primary"
        need(self.identity(n) == expected, "kill storage binding")
        lines = (Path(self.data[n]) / "postmaster.pid").read_text().splitlines()
        pid = int(lines[0])
        fd = os.pidfd_open(pid)
        try:
            need(pid == self.boots[n] and lines[1] == self.data[n]
                 and Path(f"/proc/{pid}/exe").resolve() == (self.bin / "postgres").resolve()
                 and os.getsid(pid) == pid, "postmaster identity")
            need(os.waitid(os.P_PID, pid, os.WEXITED | os.WNOHANG | os.WNOWAIT) is None,
                 "owned subreaper child")
            children = Path(f"/proc/{pid}/task/{pid}/children").read_text().split()
            signal.pidfd_send_signal(fd, signal.SIGKILL)
            _, status = os.waitpid(pid, 0)
            need(os.waitstatus_to_exitcode(status) == -9, "observed SIGKILL")
        finally:
            os.close(fd)
        self.running.remove(n)
        deadline = time.monotonic() + 20
        for child in map(int, children):
            while True:
                try:
                    done, _ = os.waitpid(child, os.WNOHANG)
                except ChildProcessError:
                    need(not Path(f"/proc/{child}").exists(), "unaccounted backend")
                    break
                if done:
                    break
                if time.monotonic() >= deadline:
                    raise TimeoutError("postmaster descendants")
                time.sleep(0.04)
        return dict(node=n, storage=expected, pid=pid, signal=9, status=-9)

    def down(self):
        return self.tool("pg_ctl", "-D", self.data["primary"], "status", check=False).returncode == 3

    def close(self):
        for n in reversed(NODES):
            if n in self.running:
                if self.tool("pg_ctl", "-D", self.data[n], "status", check=False).returncode == 0:
                    self.stop(n)
        stopped = []
        for n in NODES:
            log = self.root / n / "postgres.log"
            if log.is_file():
                with (self.root / (n + ".log")).open("xb") as f:
                    f.write(log.read_bytes())
            if Path(self.data[n]).is_dir() and self.tool(
                    "pg_ctl", "-D", self.data[n], "status", check=False).returncode == 3:
                stopped.append(n)
        return dict(stopped=stopped, old_storage=self.identity("primary") if "primary" in self.boots else None)


class Engine:
    kind = "docker"

    def __init__(self, root, nonce, unused):
        self.root, self.nonce = root, nonce
        self.sock = "/c2/sock"
        self.data = {n: "/c2/" + n + "/db" for n in NODES}
        self.vol = {n: f"c2a-{nonce}-{n}" for n in (*NODES, "sock")}
        self.ids = {}
        self.util = None

    def docker(self, *args, **kwargs):
        return process(["docker", *args], **kwargs)

    def mount(self, n):
        return ["--mount", f"type=volume,src={self.vol[n]},dst=/c2/{n}"]

    def create(self, name, names, entry, args, user):
        opts = ["--name", f"c2a-{self.nonce}-{name}", "--label", "c2a=" + self.nonce,
                "--network=none", "--restart=no", "--pull=never", "--tmpfs", "/var/lib/postgresql/data",
                "--user", user]
        for n in names:
            opts.extend(self.mount(n))
        cid = self.docker("create", *opts, "--entrypoint", entry, IMAGE, *args).stdout.strip()
        need(re.fullmatch(r"[0-9a-f]{64}", cid), "container id")
        return cid

    def setup(self):
        need(not os.getenv("DOCKER_HOST") and not os.getenv("DOCKER_CONTEXT"), "ambient engine")
        need(self.docker("context", "inspect", "--format", "{{.Endpoints.docker.Host}}").stdout.strip()
             == "unix:///var/run/docker.sock", "local engine")
        img = json.loads(self.docker("image", "inspect", IMAGE).stdout)[0]
        need((img["Os"], img["Architecture"]) == ("linux", "amd64") and
             IMAGE.split("@")[1] in [v.split("@")[-1] for v in img["RepoDigests"]], "image")
        existing = set(self.docker("volume", "ls", "-q").stdout.splitlines())
        need(existing.isdisjoint(self.vol.values()), "fresh volumes")
        for v in self.vol.values():
            options = []
            if v == self.vol["sock"]:
                bind = self.root / "socket-bind"
                bind.mkdir(mode=0o700)
                options = ["--opt", "type=none", "--opt", "o=bind", "--opt", "device=" + str(bind)]
            self.docker("volume", "create", *options, "--label", "c2a=" + self.nonce, v)
            meta = json.loads(self.docker("volume", "inspect", v).stdout)[0]
            need(meta["Labels"]["c2a"] == self.nonce, "new volume label")
            if options:
                need(meta["Driver"] == "local" and meta["Options"] ==
                     {"type": "none", "o": "bind", "device": str(bind)}, "socket mount binding")
        self.util = self.create("tools", self.vol, "sleep", ["infinity"], "root")
        self.docker("start", self.util)
        for n in self.vol:
            # Each mount belongs only to this random cell. Database leaves start absent.
            self.docker("exec", self.util, "chown", "postgres:postgres", "/c2/" + n)
            self.docker("exec", self.util, "chmod", "700", "/c2/" + n)
        return {"image": IMAGE, "volumes": self.vol, "tool_container": self.util}

    def tool(self, name, *args, **kwargs):
        return self.docker("exec", "-i", "-u", "postgres", self.util, name, *args, **kwargs)

    def write(self, path, value):
        self.tool("tee", path, stdin=value)

    def identity(self, n):
        v = json.loads(self.docker("volume", "inspect", self.vol[n]).stdout)[0]
        need(v["Labels"]["c2a"] == self.nonce and v["Name"] == self.vol[n], "volume ownership")
        inode = self.tool("stat", "-c", "%d:%i", self.data[n]).stdout.strip()
        return [self.kind, v["Name"], v["CreatedAt"], inode]

    def inspect(self, n):
        row = json.loads(self.docker("inspect", self.ids[n]).stdout)[0]
        need(row["Id"] == self.ids[n] and row["Config"]["Labels"]["c2a"] == self.nonce and
             row["HostConfig"]["NetworkMode"] == "none" and row["HostConfig"]["RestartPolicy"]["Name"] == "no"
             and {(m["Name"], m["Destination"]) for m in row["Mounts"] if m["Destination"].startswith("/c2/")}
             == {(self.vol[k], "/c2/" + k) for k in (n, "sock")}, "container binding")
        return row["State"]

    def start(self, n):
        if n not in self.ids:
            self.ids[n] = self.create(n, (n, "sock"), "postgres", ["-D", self.data[n]], "postgres")
        self.inspect(n)
        self.docker("start", self.ids[n])

    def stop(self, n):
        self.inspect(n)
        self.docker("stop", "--signal=SIGINT", "--timeout=30", self.ids[n])
        state = self.inspect(n)
        need(not state["Running"] and state["ExitCode"] == 0, "fast postgres shutdown")

    def kill_primary(self, expected):
        n = "primary"
        need(self.identity(n) == expected and self.inspect(n)["Running"] and
             self.docker("exec", self.ids[n], "cat", "/proc/1/comm").stdout.strip() == "postgres",
             "owned postmaster")
        self.docker("kill", "--signal=KILL", self.ids[n])
        state = self.inspect(n)
        need(state["Status"] == "exited" and state["ExitCode"] == 137 and not state["OOMKilled"],
             "observed SIGKILL")
        return dict(node=n, storage=expected, cid=self.ids[n], signal=9, status=137)

    def down(self):
        return self.inspect("primary")["Status"] == "exited"

    def close(self):
        errors, stopped = [], []
        for n in reversed(NODES):
            if n not in self.ids:
                continue
            try:
                if self.inspect(n)["Running"]:
                    self.stop(n)
                if self.inspect(n)["Status"] == "exited":
                    stopped.append(n)
            except Exception as exc:
                errors.append(f"{n}: {exc}")
            try:
                r = self.docker("logs", self.ids[n])
                (self.root / (n + ".log")).write_text(r.stdout + r.stderr)
            except Exception as exc:
                errors.append(f"{n} log: {exc}")
        try:
            storage = self.identity("primary") if "primary" in self.ids else None
        finally:
            if self.util:
                self.docker("stop", self.util)
        need(not errors, "cleanup: " + "; ".join(errors))
        return dict(stopped=[n for n in NODES if n in stopped], old_storage=storage)
