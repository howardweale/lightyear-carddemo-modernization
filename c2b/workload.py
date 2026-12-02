"""One stable, private Unix-socket route for the accepted B worker processes."""
from contextlib import contextmanager
import os
from pathlib import Path

from paths import A, B
from contract import require
from measured_postgres import Topology
from platforms import PORT
from monitor import prefix


class WorkTopology(Topology):
    def __init__(self, host):
        super().__init__(host)
        self.writer = host.root / "work-route"
        self.writer.mkdir(mode=0o700)
        self.leaf = self.writer / ".s.PGSQL.5432"
        self.directory = host.root / "socket-bind" if host.kind == "docker" else Path(host.sock)
        self.readers = {}
        for n in PORT:
            dest = host.root / ("observe-" + n)
            dest.mkdir(mode=0o700)
            (dest / self.leaf.name).symlink_to(self.socket(n))
            self.readers[n] = dest

    def socket(self, n):
        return self.directory / (".s.PGSQL." + str(PORT[n]))

    def start(self, n):
        super().start(n)
        if self.host.kind == "docker":
            # Every ancestor on the host sits inside this reviewer's fresh 0700 cell.
            # Keep postgres as owner. Grant only traversal and socket access to the reviewer's group.
            host = self.host
            sock = host.sock + "/.s.PGSQL." + str(PORT[n])
            for path, mode in ((host.sock, "0710"), (sock, "0760")):
                host.docker("exec", host.util, "chgrp", str(os.getgid()), path)
                host.docker("exec", host.util, "chmod", mode, path)
        require(self.socket(n).is_socket(), "socket not visible in private cell")

    def route(self, n):
        require(self.socket(n).is_socket() and not os.path.lexists(self.leaf), "route collision")
        self.leaf.symlink_to(self.socket(n))
        require(self.leaf.is_socket() and self.leaf.samefile(self.socket(n)), "route readback")

    def withdraw(self):
        require(self.leaf.is_symlink() and self.leaf.readlink() == self.socket("primary"), "old route")
        self.leaf.unlink()
        require(not os.path.lexists(self.leaf), "withdrawal failed")

    @contextmanager
    def observing(self, n):
        # Process-local to the supervisor at an acknowledged park or after all children exit.
        old = os.environ["PARITY_SOCKET"]
        require(old == str(self.writer), "observer route nesting")
        os.environ["PARITY_SOCKET"] = str(self.readers[n])
        try:
            yield
        finally:
            os.environ["PARITY_SOCKET"] = old

    def prefix_at(self, n):
        with self.observing(n):
            return prefix()

    def schemas(self, variant):
        control, endpoint = "a_mixed_" + variant, "b_endpoint_" + variant
        os.environ.update(PARITY_SOCKET=str(self.writer), PARITY_DATABASE=control, ENDPOINT_DATABASE=endpoint)
        for db, roles, ddl in (
            (control, ["a_worker0","a_worker1","a_scheduler","a_reader"], A / "control.sql"),
            (endpoint, ["b_t0","b_t1","b_coordinator","b_reader"], B / "endpoint.sql")
        ):
            for role in roles:
                self.command("primary", f"CREATE ROLE {role} LOGIN NOSUPERUSER NOBYPASSRLS;")
            self.command("primary", f"CREATE DATABASE {db}")
            self.command("primary", f"REVOKE ALL ON DATABASE {db} FROM PUBLIC; GRANT CONNECT ON DATABASE "
                         f"{db} TO {','.join(roles)}")
            self.command("primary", ddl.read_text(), db)

    def workload_dumps(self, variant, node):
        directory = self.host.root / (node + "-dumps")
        directory.mkdir(mode=0o700)
        for store, db, schema in (("control","a_mixed_"+variant,"ctl"),("endpoint","b_endpoint_"+variant,"ep")):
            r = self.host.tool("pg_dump", "-h", self.host.sock, "-p", str(PORT[node]), "-U",
                               "postgres", "-d", db, "-n", schema, "--no-owner", "--no-privileges", "-w")
            with (directory/(store+"-dump.sql")).open("x", encoding="utf8", newline="\n") as f:
                f.write(r.stdout)
