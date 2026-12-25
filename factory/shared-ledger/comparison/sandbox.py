"""Disposable containers. Only three source files enter each container."""
import os
from pathlib import Path
import re
import resource
import select
import subprocess
import tempfile
import time
import uuid

HERE = Path(__file__).resolve().parent
IMAGE = "eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630"


class BadReply(Exception):
    """Only constant labels from the driver, never candidate messages."""


def demand(ok, label):
    if not ok:
        raise BadReply(label)


def limit_files():
    resource.setrlimit(resource.RLIMIT_FSIZE, (4 << 20, 4 << 20))


class Box:
    def __init__(self, source):
        self.name = "cc-" + uuid.uuid4().hex
        self.files = [source, HERE.parent / "Port.java", HERE / "Bridge.java"]
        self.exec = ["docker", "exec", "-i", self.name]
        self.java = self.exec + ["java", "-XX:TieredStopAtLevel=1", "-Xmx256m", "-cp", "/tmp", "Bridge"]

    def __enter__(self):
        args = ["docker", "run", "--detach", "--init", "--rm", "--pull=never", "--name", self.name,
                "--user", "10001:10001", "--network", "none", "--read-only", "--log-driver", "none",
                "--tmpfs", "/tmp:rw,nosuid,nodev,noexec,size=64m,mode=1777", "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges", "--cpus", "1", "--memory", "1g",
                "--memory-swap", "1g", "--pids-limit", "128", "--workdir", "/tmp"]
        for src in self.files:
            args.extend(["--mount", f"type=bind,src={src},dst=/src/{src.name},readonly"])
        subprocess.run(args + [IMAGE, "sleep", "1800"], stdin=subprocess.DEVNULL,
                       capture_output=True, check=True, timeout=40)
        return self

    def __exit__(self, *_):
        subprocess.run(["docker", "rm", "-f", self.name], capture_output=True, check=True, timeout=30)

    def compile(self):
        args = self.exec + ["javac", "-proc:none", "--release", "21", "-encoding", "US-ASCII",
                            "-d", "/tmp"] + ["/src/" + p.name for p in self.files]
        r = subprocess.run(args, stdin=subprocess.DEVNULL, capture_output=True, timeout=45)
        assert r.returncode in (0, 1), "compiler infrastructure"
        return r.returncode == 0

    def batch(self, inputs, fault=False):
        data = "".join(row + "\n" for row in inputs).encode("ascii")
        with tempfile.TemporaryFile() as out, tempfile.TemporaryFile() as err:
            try:
                cmd = self.java + (["fault"] if fault else [])
                p = subprocess.run(cmd, input=data, stdout=out, stderr=err, timeout=100,
                                   preexec_fn=limit_files)
                assert p.returncode not in (125, 126, 127), "batch launch"
                status = "exit" if p.returncode else "stderr" if err.tell() else "ok"
            except subprocess.TimeoutExpired:
                status = "timeout"
            out.seek(0)
            return out.read(4 << 20), status


class Client:
    """One apply() per fresh JVM. A killed call never receives a success signal."""
    def __init__(self, box):
        self.box = box

    def __enter__(self):
        self.error = tempfile.TemporaryFile()
        self.p = subprocess.Popen(self.box.java + ["apply"], stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                  stderr=self.error, bufsize=0)
        return self

    def __exit__(self, *_):
        if self.p.poll() is None:
            self.p.kill()
            self.p.wait(timeout=8)
        self.p.stdout.close()
        self.p.stdin.close()
        self.error.close()

    def send(self, s):
        try:
            demand(self.p.stdin.write((s + "\n").encode("ascii")) == len(s) + 1, "short-write")
        except BrokenPipeError as exc:
            raise BadReply("closed-input") from exc

    def read(self):
        data = bytearray()
        deadline = time.monotonic() + 10
        while len(data) < 128:
            if not select.select([self.p.stdout], [], [], max(0, deadline - time.monotonic()))[0]:
                raise BadReply("partial" if data else "timeout")
            b = os.read(self.p.stdout.fileno(), 1)
            demand(b, "partial" if data else "missing")
            if b == b"\n":
                demand(data.isascii(), "invalid-encoding")
                return data.decode("ascii")
            data.extend(b)
        raise BadReply("long-frame")

    def start(self, command, counts):
        hello = self.read()
        assert re.fullmatch(r"PID [1-9][0-9]{0,7}", hello), "bridge launch"
        self.pid = hello[4:]
        assert int(self.pid) > 1
        self.send(command)
        counts["started"] += 1
        demand(self.read() == "L", "lock-required")

    def finish(self, cut=False):
        if cut:
            subprocess.run(self.box.exec + ["sh", "-c", 'kill -9 "$1"', "bridge", self.pid],
                           stdin=subprocess.DEVNULL, capture_output=True, check=True, timeout=10)
        self.p.stdin.close()
        try:
            code = self.p.wait(timeout=10)
        except subprocess.TimeoutExpired as exc:
            raise BadReply("exit-timeout") from exc
        assert code not in (125, 126, 127), "JVM launch"
        if cut:
            assert code == 137, "unverified process kill"
        else:
            demand(code == 0, "stream-exit")
        demand(not self.p.stdout.read(1) and self.error.tell() == 0, "unexpected-output")
