"""Physical topology and public sentinel tables. SQL observations go over local sockets."""
import json
import time

from contract import pos, require
from platforms import PORT


def until(probe, label, seconds=30):
    end = time.monotonic() + seconds
    while True:
        value = probe()
        if value:
            return value
        if time.monotonic() >= end:
            raise TimeoutError(label)
        time.sleep(0.15)


class Topology:
    def __init__(self, host):
        self.host = host

    def command(self, node, stmt, db="postgres", user="postgres", check=True):
        return self.host.tool("psql", "-XAtqw", "-P", "pager=off", "-v", "ON_ERROR_STOP=1",
                              "-h", self.host.sock, "-p", str(PORT[node]), "-U", user, "-d", db,
                              stdin=stmt + "\n", check=check, timeout=15)

    def value(self, node, stmt, db="postgres", user="postgres"):
        return json.loads(self.command(node, stmt, db, user).stdout.strip())

    def ping(self, n):
        return self.host.tool("pg_isready", "-q", "-h", self.host.sock, "-p", str(PORT[n]),
                              "-d", "postgres", "-U", "postgres", "-t", "1", check=False).returncode

    def configure(self, n):
        opts = dict(port=str(PORT[n]), unix_socket_directories=self.host.sock,
                    unix_socket_permissions="0700", listen_addresses="", wal_level="replica",
                    max_wal_senders="8", wal_keep_size="128MB", hot_standby="on", fsync="on",
                    full_page_writes="on", synchronous_commit="on", restart_after_crash="off",
                    max_connections="180", wal_log_hints="on", shared_buffers="32MB", lc_messages="C",
                    synchronous_standby_names="FIRST 1 (c2_spare)" if n == "candidate" else "")
        if n != "primary":
            parent = "primary" if n == "candidate" else "candidate"
            opts["recovery_target_timeline"] = "latest"
            opts["primary_conninfo"] = (f"host={self.host.sock} port={PORT[parent]} user=c2_stream "
                                        f"application_name=c2_{n} connect_timeout=2")
            self.host.write(self.host.data[n] + "/standby.signal", "")
        self.host.write(self.host.data[n] + "/postgresql.auto.conf",
                        "".join(f"{k} = '{v}'\n" for k, v in opts.items()))

    def start(self, n):
        self.host.start(n)
        until(lambda: self.ping(n) == 0, n + " ready")

    def setup(self):
        h = self.host
        h.tool("initdb", "-D", h.data["primary"], "-U", "postgres", "--auth-local=trust",
               "--auth-host=reject", "--locale=C", "--encoding=UTF8")
        self.configure("primary")
        self.start("primary")
        self.command("primary", "CREATE ROLE c2_stream REPLICATION LOGIN; CREATE ROLE c2_worker LOGIN;")
        for db, table in (("c2_control", "admissions"), ("c2_endpoint", "effects")):
            self.command("primary", "CREATE DATABASE " + db)
            self.command("primary", f"CREATE TABLE {table}(id integer PRIMARY KEY); "
                         f"GRANT SELECT,INSERT ON {table} TO c2_worker; "
                         "CREATE TABLE durability_marker(id integer PRIMARY KEY);", db)
        for n in ("candidate", "spare"):
            h.tool("pg_basebackup", "-h", h.sock, "-p", str(PORT["primary"]), "-U", "c2_stream",
                   "-D", h.data[n], "--wal-method=stream", "--checkpoint=fast", "--no-slot", "-w")
            self.configure(n)
            self.start(n)
        self.command("primary", "ALTER SYSTEM SET synchronous_standby_names = 'FIRST 1 (c2_candidate)';")
        self.command("primary", "SELECT pg_reload_conf()")
        until(lambda: any(r["name"] == "c2_candidate" and r["sync"] == "sync"
                          for r in self.observe("primary")["senders"]), "named synchronous candidate")
        # Public committed origin markers in both databases. Application tables start empty.
        for db in ("c2_control", "c2_endpoint"):
            self.marker("primary", db, 1)

    def marker(self, n, db, i):
        self.command(n, f"BEGIN; SET LOCAL synchronous_commit=on; INSERT INTO durability_marker "
                        f"VALUES({i}); COMMIT;", db)

    def observe(self, n):
        query = """
        SELECT json_build_object('system',s.system_identifier::text,'data',current_setting('data_directory'),
        'boot',pg_postmaster_start_time()::text,'port',current_setting('port')::int,
        'socket',current_setting('unix_socket_directories'),'listen',current_setting('listen_addresses'),
        'version',current_setting('server_version_num'),'fsync',current_setting('fsync'),
        'full_page_writes',current_setting('full_page_writes'),'commit',current_setting('synchronous_commit'),
        'standby',pg_is_in_recovery(),'sync_names',current_setting('synchronous_standby_names'),
        'checkpoint_tli',c.timeline_id,'timeline',CASE WHEN pg_is_in_recovery() THEN c.timeline_id
         ELSE ('x'||left(pg_walfile_name(pg_current_wal_lsn()),8))::bit(32)::int END,
        'flush',CASE WHEN NOT pg_is_in_recovery() THEN pg_current_wal_flush_lsn() END,
        'receive',pg_last_wal_receive_lsn(),'replay',pg_last_wal_replay_lsn(),
        'rx',(SELECT json_build_object('status',status,'host',sender_host,'port',sender_port,
            'timeline',received_tli,'flush',flushed_lsn) FROM pg_stat_wal_receiver),
        'senders',COALESCE((SELECT json_agg(json_build_object('name',application_name,'state',state,
            'sync',sync_state,'flush',flush_lsn) ORDER BY application_name) FROM pg_stat_replication),'[]'))
        FROM pg_control_system() s, pg_control_checkpoint() c"""
        row = self.value(n, query)
        require((row["version"], row["listen"], row["fsync"], row["full_page_writes"], row["commit"],
                 row["data"], row["port"], row["socket"]) ==
                ("170012", "", "on", "on", "on", self.host.data[n], PORT[n], self.host.sock), "server-pin")
        return dict(row, node=n, storage=self.host.identity(n))

    def snapshot(self, n):
        rows = {}
        for db, table in (("c2_control", "admissions"), ("c2_endpoint", "effects")):
            rows[table] = self.value(n, f"SELECT coalesce(json_agg(id ORDER BY id),'[]') FROM {table}", db)
            rows[db] = self.value(n, "SELECT coalesce(json_agg(id ORDER BY id),'[]') FROM durability_marker", db)
        return rows

    def fence(self, death, withdrawn):
        return dict(death=death, withdrawn=withdrawn, dead=self.host.down(), ready_rc=self.ping("primary"),
                    sql_rc=self.command("primary", "SELECT current_setting('transaction_read_only')",
                                        check=False).returncode)

    def lineage(self, leader):
        tli = leader["timeline"]
        raw = self.value("candidate", f"SELECT to_json(pg_read_file('pg_wal/{tli:08X}.history'))")
        parts = [x.split(None, 2) for x in raw.splitlines() if x.strip() and not x.startswith("#")]
        parent, fork, _ = parts[-1]
        pos(fork)
        return dict(child=tli, parent=int(parent), fork=fork, raw=raw)

    def dump(self, n, path):
        for db in ("c2_control", "c2_endpoint"):
            r = self.host.tool("pg_dump", "-h", self.host.sock, "-p", str(PORT[n]), "-U", "postgres",
                               "-d", db, "--no-owner", "--no-privileges", "--schema=public", "-w")
            with (path / (db + ".sql")).open("x", encoding="utf8", newline="\n") as f:
                f.write(r.stdout)
