"""Unprivileged one-source Java execution. No mounts for the host ledger or test sets."""
import os
import re
import resource
import select
import subprocess
import tempfile
import time
import uuid

from stores import require

IMAGE = "eclipse-temurin:21-jdk-noble@sha256:94b1944cddd1829ecf6adec6f7b0dd9eb8727320d91309cf053ee9429baf5630"


class InvalidOutput(Exception):
    pass


def limit_file():
    resource.setrlimit(resource.RLIMIT_FSIZE, (4 << 20, 4 << 20))


class Sandbox:
    def __init__(self, source):
        self.source = source
        self.name = "meridian-" + uuid.uuid4().hex
        self.child = None
        self.args = ["docker", "exec", "-i", self.name, "java", "-XX:TieredStopAtLevel=1",
                     "-Xmx256m", "-cp", "/tmp", "Candidate"]

    def __enter__(self):
        args = ["docker", "run", "--detach", "--init", "--rm", "--pull=never", "--name", self.name,
                "--user", "10001:10001", "--network", "none", "--read-only", "--log-driver", "none",
                "--tmpfs", "/tmp:rw,nosuid,nodev,noexec,size=64m,mode=1777", "--cap-drop", "ALL",
                "--security-opt", "no-new-privileges", "--cpus", "1", "--memory", "1g",
                "--memory-swap", "1g", "--pids-limit", "128", "--workdir", "/tmp",
                "--mount", f"type=bind,src={self.source},dst=/src/Candidate.java,readonly",
                IMAGE, "sleep", "1800"]
        subprocess.run(args, stdin=subprocess.DEVNULL, capture_output=True, check=True, timeout=40)
        return self

    def __exit__(self, *_):
        try:
            subprocess.run(["docker", "rm", "-f", self.name], capture_output=True, check=True, timeout=30)
        finally:
            if self.child is not None:
                self.child.kill()
                self.child.wait(timeout=10)
                self.child = None

    def compile(self):
        r = subprocess.run(["docker", "exec", self.name, "javac", "-proc:none", "--release", "21",
                            "-encoding", "US-ASCII", "-d", "/tmp", "/src/Candidate.java"],
                           stdin=subprocess.DEVNULL, capture_output=True, timeout=45)
        require(r.returncode in (0, 1), "compiler infrastructure")
        return r.returncode == 0

    def batch(self, rows):
        data = "".join(row[2] + "\n" for row in rows).encode("ascii")
        with tempfile.TemporaryFile() as out, tempfile.TemporaryFile() as err:
            r = subprocess.run(self.args, input=data, stdout=out, stderr=err, timeout=75,
                               preexec_fn=limit_file)
            require(r.returncode not in (125, 126, 127, -25), "batch environment")
            out.seek(0)
            blob = out.read(4 << 20)
            lines = blob.split(b"\n")
            framed = lines[-1] == b""
            if framed:
                lines.pop()
            replies = [line.decode("ascii", "replace") for line in lines]
            if not framed:
                replies[-1] = ""
            return replies, r.returncode, err.tell() > 0

    def ask(self, inp):
        if self.child is None:
            self.child = subprocess.Popen(self.args, stdin=subprocess.PIPE, stdout=subprocess.PIPE,
                                          stderr=subprocess.DEVNULL, bufsize=0)
        proc = self.child
        try:
            if proc.stdin.write((inp + "\n").encode("ascii")) != 158:
                raise InvalidOutput("incomplete_input")
        except BrokenPipeError as ex:
            raise InvalidOutput("closed_input") from ex
        buf = bytearray()
        deadline = time.monotonic() + 8
        while len(buf) < 112:
            if not select.select([proc.stdout], [], [], max(0, deadline-time.monotonic()))[0]:
                raise InvalidOutput("malformed" if buf else "timeout")
            part = os.read(proc.stdout.fileno(), 112 - len(buf))
            if not part:
                raise InvalidOutput("malformed" if buf else "missing")
            buf.extend(part)
            if b"\n" in buf and len(buf) != 112:
                raise InvalidOutput("malformed")
        if not re.fullmatch(rb"[A-Z]{4}[XDOK][A-Z0-9]{106}\n", buf):
            raise InvalidOutput("malformed")
        return buf[:-1].decode("ascii")

    def finish(self):
        proc = self.child
        if proc is None:
            return
        proc.stdin.close()
        try:
            rc = proc.wait(timeout=8)
        except subprocess.TimeoutExpired as ex:
            raise InvalidOutput("stream_timeout") from ex
        trailing = proc.stdout.read(1)
        proc.stdout.close()
        self.child = None
        require(rc not in (125, 126, 127), "JVM launch failure")
        if rc or trailing:
            raise InvalidOutput("stream_exit" if rc else "extra")
