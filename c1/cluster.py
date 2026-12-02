"""Disposable Linux PostgreSQL instances owned by this reviewer process."""
import ctypes
import json
import os
from pathlib import Path
import re
import shlex
import signal
import subprocess
import time
import uuid

import psycopg

IMAGE = "docker.io/library/postgres@sha256:c7a16500f728a9c09731e772f228ee7a29615585e8019772f05b620522f62d03"
SETTINGS = ["-c", "listen_addresses=", "-c", "max_connections=160", "-c", "port=5432",
            "-c", "fsync=on", "-c", "full_page_writes=on", "-c", "synchronous_commit=on",
            "-c", "restart_after_crash=off"]
BASE = Path(__file__).resolve().parent / "accepted_b"


def require(ok, message):
    if not ok:
        raise ValueError(message)


def cmd(*args, timeout=90):
    return subprocess.run(args, check=True, text=True, stdout=subprocess.PIPE,
                          timeout=timeout).stdout.strip()


def identity_matches(expected, actual):
    require(expected == actual, "storage or system identifier mismatch")


class Cluster:
    def __init__(self, root, bindir):
        self.root = root
        self.bindir = bindir
        self.nonce = uuid.uuid4().hex
        self.sock = root / "sock"
        require(len(os.fsencode(self.sock)) < 85, "use a short output path")
        self.sock.mkdir(mode=0o700)
        os.environ["PARITY_SOCKET"] = str(self.sock)
        self.data = root / "data"
        self.log = root / "postgres.log"
        self.cid = None

    def initialize(self):
        bindir = self.bindir
        if bindir:
            require(os.getuid() != 0, "initdb requires an ordinary user")
            require(re.search(r"\b17\.12(?:\s|$)", cmd(bindir / "postgres", "--version")), "server version")
            # pg_ctl daemonizes. Become its Linux subreaper so waitpid reports the
            # real postmaster signal and the dead PID can be reaped before restart.
            require(ctypes.CDLL(None).prctl(36, 1, 0, 0, 0) == 0, "child subreaper")
            cmd(bindir / "initdb", "-A", "trust", "-U", "postgres", "--locale=C",
                "--encoding=UTF8", "-D", self.data)
            self.start()
        else:
            require(not os.environ.get("DOCKER_HOST") and not os.environ.get("DOCKER_CONTEXT"),
                    "ambient engine override")
            require(cmd("docker", "context", "inspect", "--format", "{{.Endpoints.docker.Host}}")
                    == "unix:///var/run/docker.sock", "local disposable engine required")
            image = json.loads(cmd("docker", "image", "inspect", IMAGE))[0]
            require(IMAGE.split("@")[1] in [s.split("@")[-1] for s in image["RepoDigests"]]
                    and (image["Os"], image["Architecture"]) == ("linux", "amd64"), "image pin")
            self.volume = "c1-" + self.nonce
            cmd("docker", "volume", "create", "--label", "c1=" + self.nonce, self.volume)
            self.cid = cmd("docker", "create", "--pull=never", "--network=none", "--restart=no",
                           "--label", "c1=" + self.nonce, "--mount",
                           f"type=volume,src={self.volume},dst=/var/lib/postgresql/data",
                           "--mount", f"type=bind,src={self.sock},dst=/var/run/postgresql",
                           "-e", "POSTGRES_HOST_AUTH_METHOD=trust",
                           "-e", "POSTGRES_INITDB_ARGS=--locale=C --encoding=UTF8", IMAGE, *SETTINGS)
            require(re.fullmatch(r"[0-9a-f]{64}", self.cid), "container identity")
            self.start()
        self.await_ready()

    def shutdown_owned(self):
        # Preserve PGDATA, logs and all partial outputs, including on startup refusal.
        if self.cid:
            if self.inspect()["State"]["Running"]:
                self.stop()
            elif not self.log.exists():
                with self.log.open("xb") as out:
                    subprocess.run(["docker", "logs", self.cid], stdout=out, stderr=out,
                                   check=True, timeout=30)
        elif self.bindir and (self.data / "postmaster.pid").exists():
            result = subprocess.run([self.bindir / "pg_ctl", "-D", self.data, "status"],
                                    capture_output=True, timeout=15)
            if result.returncode == 0:
                self.stop()
            elif result.returncode != 3:
                raise ValueError("could not establish server stop")

    def db(self, name="postgres"):
        return psycopg.connect(host=str(self.sock), port=5432, user="postgres", dbname=name,
                               autocommit=True, connect_timeout=2,
                               options="-c statement_timeout=15s")

    def inspect(self):
        row = json.loads(cmd("docker", "inspect", self.cid))[0]
        require(row["Id"] == self.cid and row["Config"]["Labels"]["c1"] == self.nonce
                and row["HostConfig"]["RestartPolicy"]["Name"] == "no"
                and row["HostConfig"]["NetworkMode"] == "none", "owned container")
        return row

    def storage(self):
        if self.bindir:
            s = self.data.stat()
            require(self.data.resolve() == self.data and s.st_uid == os.getuid(), "owned PGDATA")
            return ["native", str(self.data), s.st_dev, s.st_ino]
        row = self.inspect()
        mounts = [m for m in row["Mounts"] if m["Destination"] == "/var/lib/postgresql/data"]
        v = json.loads(cmd("docker", "volume", "inspect", self.volume))[0]
        require(len(mounts) == 1 and mounts[0]["Name"] == self.volume
                and v["Labels"]["c1"] == self.nonce, "owned volume")
        return ["docker", self.cid, self.volume, v["CreatedAt"], v["Mountpoint"]]

    def start(self):
        self.storage()
        if self.bindir:
            opts = shlex.join(["-k", str(self.sock), *SETTINGS])
            cmd(self.bindir / "pg_ctl", "-D", self.data, "-l", self.log, "-o", opts,
                "-w", "-t", "60", "start")
        else:
            cmd("docker", "start", self.cid)

    def await_ready(self):
        limit = time.monotonic() + 60
        while True:
            try:
                if self.cid and cmd("docker", "exec", self.cid, "cat", "/proc/1/comm") != "postgres":
                    raise ConnectionError("initializing")
                with self.db() as db:
                    db.execute("SELECT 1")
                return
            except (psycopg.OperationalError, ConnectionError, subprocess.CalledProcessError):
                if time.monotonic() >= limit:
                    raise
                time.sleep(0.2)

    def observe(self):
        with self.db() as db:
            sid, start, lsn, ver, fs, fp, sc, ro, recovering, addr, data = db.execute("""
                SELECT system_identifier::text, pg_postmaster_start_time()::text,
                pg_current_wal_flush_lsn()::text,current_setting('server_version_num'),
                current_setting('fsync'),current_setting('full_page_writes'),
                current_setting('synchronous_commit'),current_setting('transaction_read_only'),
                pg_is_in_recovery(),inet_server_addr(),current_setting('data_directory')
                FROM pg_control_system()""").fetchone()
        require((ver, fs, fp, sc, ro, recovering, addr) ==
                ("170012", "on", "on", "on", "off", False, None), "server settings")
        require(data == (str(self.data) if self.bindir else "/var/lib/postgresql/data"), "data path")
        return dict(storage=self.storage(), system=sid, start=start, flush=lsn,
                    data=data, server=ver, fsync=fs, full_page_writes=fp, synchronous_commit=sc)

    def crash(self):
        self.storage()
        if self.cid:
            require(cmd("docker", "exec", self.cid, "cat", "/proc/1/comm") == "postgres",
                    "postmaster must be PID 1")
            cmd("docker", "kill", "--signal=KILL", self.cid)
            state = self.inspect()["State"]
            require(state["Status"] == "exited" and state["ExitCode"] == 137
                    and not state["OOMKilled"], "signal exit")
            return {"signal": 9, "status": 137, "container": self.cid}
        lines = (self.data / "postmaster.pid").read_text().splitlines()
        pid = int(lines[0])
        fd = os.pidfd_open(pid)
        try:
            require(lines[1] == str(self.data) and
                    Path(f"/proc/{pid}/exe").resolve() == (self.bindir / "postgres").resolve()
                    and os.getpgid(pid) == pid and os.getsid(pid) == pid, "postmaster target")
            # waitid with WNOWAIT proves it is our child before delivering a signal.
            require(os.waitid(os.P_PID, pid, os.WEXITED | os.WNOHANG | os.WNOWAIT) is None,
                    "postmaster already exited")
            children = [int(n) for n in Path(f"/proc/{pid}/task/{pid}/children").read_text().split()]
            signal.pidfd_send_signal(fd, signal.SIGKILL)
            _, status = os.waitpid(pid, 0)
            require(os.waitstatus_to_exitcode(status) == -9, "missing signal exit")
        finally:
            os.close(fd)
        # Backends can lead independent process groups. As subreaper, wait
        # specifically for the observed postmaster children, never for a worker.
        limit = time.monotonic() + 20
        for child in children:
            while True:
                try:
                    done, _ = os.waitpid(child, os.WNOHANG)
                except ChildProcessError:
                    require(not Path(f"/proc/{child}").exists(), "unaccounted postgres child")
                    break
                if done:
                    break
                if time.monotonic() >= limit:
                    raise TimeoutError("postgres backend still alive")
                time.sleep(0.02)
        return {"signal": 9, "status": -9, "pid": pid}

    def dump(self, database, schema, path):
        args = ([str(self.bindir / "pg_dump"), "-h", str(self.sock)] if self.bindir else
                ["docker", "exec", self.cid, "pg_dump"])
        with path.open("xb") as out:
            subprocess.run([*args, "-U", "postgres", "--no-owner", "--no-privileges", "-n",
                            schema, database], stdout=out, check=True, timeout=60)

    def stop(self):
        self.storage()
        if self.cid:
            cmd("docker", "stop", "--timeout", "45", self.cid)
            with self.log.open("xb") as out:
                subprocess.run(["docker", "logs", self.cid], stdout=out, stderr=out,
                               timeout=30, check=True)
        else:
            cmd(self.bindir / "pg_ctl", "-D", self.data, "-m", "fast", "-w", "stop")

    def setup(self, variant):
        control, endpoint = "a_mixed_" + variant, "b_endpoint_" + variant
        os.environ.update(PARITY_DATABASE=control, ENDPOINT_DATABASE=endpoint)
        with self.db() as db:
            for name, roles, script in [
                (control, ["a_worker0", "a_worker1", "a_scheduler", "a_reader"],
                 BASE / "accepted_a/control.sql"),
                (endpoint, ["b_t0", "b_t1", "b_coordinator", "b_reader"], BASE / "endpoint.sql")
            ]:
                for role in roles:
                    db.execute(f"CREATE ROLE {role} LOGIN NOSUPERUSER NOBYPASSRLS")
                db.execute(f"CREATE DATABASE {name}")
                db.execute(f"REVOKE ALL ON DATABASE {name} FROM PUBLIC")
                db.execute(f"GRANT CONNECT ON DATABASE {name} TO {','.join(roles)}")
                with self.db(name) as dest:
                    dest.execute(script.read_text("utf8"))
