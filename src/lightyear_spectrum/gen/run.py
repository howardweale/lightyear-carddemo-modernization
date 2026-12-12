"""Bounded Linux/Docker harness, separate reference and attribution builds."""
from hashlib import sha256
import json
import os
from pathlib import Path
import re
import shlex
import subprocess
import time
import uuid

from .model import ModelError, canonical, dependency_closure, lex, write_json
from .indexed import converter, indexed_layouts
from .modules import caller
from .probes import member, mutate

TOOLCHAIN = "sha256:136a79c0b2f5a5faea2eda93ccf2709a6ede3397d4058fbb910a9ee99ccbcda7"
POSTGRES = "sha256:97fb53376be3e4fb1a8a61421daa69dcc3bf2fa39bda3259f5245f9a455af1a9"


def shell(argv):
    return " ".join(shlex.quote(str(x)) for x in argv)


def identifier(value):
    if not re.fullmatch(r"[A-Za-z_][A-Za-z0-9_]*", value):
        raise ModelError("invalid-sql-identifier")
    return '"' + value + '"'


class Harness:
    def __init__(self, workspace, source, kit, model):
        self.wsl = ["wsl", "-d", "Ubuntu", "--"] if os.name == "nt" else []
        if self.wsl:
            self.operator_uid = int(subprocess.run(self.wsl + ["id", "-u"], capture_output=True, check=True).stdout)
            self.operator_gid = int(subprocess.run(self.wsl + ["id", "-g"], capture_output=True, check=True).stdout)
        else:
            self.operator_uid, self.operator_gid = os.getuid(), os.getgid()
        self.root = Path(workspace).resolve()
        self.root.mkdir(parents=True, exist_ok=True)
        self.source, self.kit, self.model = source, kit, model
        self.indexes = {p["program"]: indexed_layouts(p) for p in model["programs"]}
        self.profile = json.loads(member(kit, "REFERENCE-BUILD-PROFILE.json"))
        if self.profile["toolchain_image_id"] != TOOLCHAIN or self.profile["postgres_image_id"] != POSTGRES:
            raise ModelError("unqualified-platform")
        self.uid = str(self.operator_uid) + ":" + str(self.operator_gid)
        self.docker_cli = os.environ.get("SPECTRUM_DOCKER", "docker")
        self.label = "spectrum-gen-" + uuid.uuid4().hex[:12]
        self.pg = None
        self.volume = None
        self.tables = []
        self.removed = []
        self.stage = self.root / "inputs"
        self.stage.mkdir(exist_ok=True)
        for name, raw in sorted(source.items()):
            path = self.stage / name
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(raw)
        for name, raw in sorted(kit.items()):
            if name.startswith("probes/"):
                path = self.stage / name
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_bytes(raw)

    def idle(self):
        deadline = time.monotonic() + 600
        while True:
            result = subprocess.run(self.wsl + ["pgrep", "-u", "cycagent"], capture_output=True, timeout=10)
            if result.returncode == 1 and not result.stdout and not result.stderr:
                return
            if result.returncode not in (0, 1) or result.stderr:
                raise ModelError("cycagent-idle-check-failed")
            if time.monotonic() >= deadline:
                raise ModelError("cycagent-busy-ten-minutes")
            time.sleep(1)

    def docker(self, argv, *, data=None, timeout=120, check=True):
        self.idle()
        result = subprocess.run([self.docker_cli, *map(str, argv)], input=data,
                                capture_output=True, timeout=timeout)
        if check and result.returncode:
            raise ModelError("docker-step-failed:" + str(result.returncode) + ":" +
                             (result.stdout + result.stderr).decode("utf-8", "replace")[-3000:])
        return result

    def host_path(self, path):
        value = str(path)
        if os.name == "nt":
            return Path(path).as_posix()
        if self.docker_cli.lower().endswith(".exe"):
            match = re.fullmatch(r"/mnt/([a-z])/(.+)", value)
            if not match:
                raise ModelError("windows-docker-requires-drive-mounted-workspace")
            return match[1].upper() + ":/" + match[2]
        return value

    def container(self, name, out, command, *, image=TOOLCHAIN, extra=(), timeout=120, check=True):
        out.mkdir(parents=True, exist_ok=True)
        args = ["run", "--rm", "--pull", "never", "--network", "none", "--name", self.label + "-" + name,
                "--user", self.uid, "--cpus", "1", "--memory", "768m", "--pids-limit", "128",
                "--cap-drop", "ALL", "--security-opt", "no-new-privileges", "--read-only",
                "--mount", f"type=bind,src={self.host_path(self.stage)},dst=/spectrum,readonly",
                "--mount", f"type=bind,src={self.host_path(out)},dst=/run", "--tmpfs", "/tmp:rw,nosuid,nodev,size=256m,mode=1777",
                "--workdir", "/run", *extra, "--entrypoint", "/usr/bin/timeout", image,
                "--kill-after=3s", str(timeout - 10) + "s", *command]
        result = self.docker(args, timeout=timeout, check=check)
        self.removed.append(self.label + "-" + name)
        return result

    def compile(self):
        for image in (TOOLCHAIN, POSTGRES):
            actual = self.docker(["image", "inspect", image, "--format", "{{.Id}}"], timeout=30).stdout.decode().strip()
            if actual != image:
                raise ModelError("pinned-image-mismatch")
        template = self.profile["cobc_argv_template"]
        for mode in ("reference", "trace"):
            prefix = list(template["prefix"])
            if mode == "trace":
                prefix.insert(prefix.index("cobc") + 1, "-ftraceall")
            lines = ["set -eu", "mkdir -p /run/bin-reference /run/esql-reference /run/build-fixed"]
            lines.append("test " + shlex.quote(self.profile["gixpp_sha256"]) + ' = "$(sha256sum /opt/gixsql/bin/gixpp | cut -d\' \' -f1)"')
            for program in self.model["programs"]:
                name = program["program"]
                if not re.fullmatch(r"[A-Z0-9-]+", name):
                    raise ModelError("invalid-program-id")
                if program["sql"]:
                    lines.append(shell([s.replace("<NAME>", name) for s in self.profile["gixpp_argv_template"]]))
                    args = template["sql_main"]
                else:
                    args = template["module" if " USING " in program["procedure_header"] else "non_sql_main"]
                lines.append(shell(prefix + [s.replace("<NAME>", name) for s in args]))
            for name, raw in sorted(self.kit.items()):
                if name.startswith("probes/") and Path(name).suffix.lower() in (".cob", ".cbl"):
                    match = re.search(rb"PROGRAM-ID\.\s*([\w-]+)", raw, re.I)
                    if not match:
                        raise ModelError("missing-helper-id")
                    lines.append(shell(prefix + ["-free", "-x", "/spectrum/" + name, "-o", "/run/bin-reference/" + match[1].decode().upper()]))
            index_helpers = {v["helper"]: v for layouts in self.indexes.values() for v in layouts.values()}
            for name, layout in sorted(index_helpers.items()):
                (self.stage / (name + ".cob")).write_text(converter(layout), newline="\n")
                lines.append(shell(prefix + ["-free", "-x", "/spectrum/" + name + ".cob", "-o", "/run/bin-reference/" + name]))
                flat = {**layout, "helper": name + "-F"}
                (self.stage / (flat["helper"] + ".cob")).write_text(converter(flat, from_flat=True), newline="\n")
                lines.append(shell(prefix + ["-free", "-x", "/spectrum/" + flat["helper"] + ".cob", "-o", "/run/bin-reference/" + flat["helper"]]))
            for program in self.model["programs"]:
                if " USING " in program["procedure_header"]:
                    name, text = caller(program)
                    (self.stage / (name + ".cob")).write_text(text, newline="\n")
                    lines.append(shell(prefix + ["-free", "-x", "/spectrum/" + name + ".cob", "-o", "/run/bin-reference/" + name]))
            (self.stage / "build.sh").write_text("\n".join(lines) + "\n", newline="\n")
            out = self.root / "builds" / mode
            result = self.container("build-" + mode, out, ["/bin/sh", "/spectrum/build.sh"])
            (out / "build.sh").write_bytes((self.stage / "build.sh").read_bytes())
            (out / "stdout").write_bytes(result.stdout)
            (out / "stderr").write_bytes(result.stderr)
            write_json(out / "build.json", {"image": TOOLCHAIN, "profile_sha256": sha256(self.kit["REFERENCE-BUILD-PROFILE.json"]).hexdigest(),
                                           "script_sha256": sha256((out / "build.sh").read_bytes()).hexdigest(),
                                           "binaries": {p.name: sha256(p.read_bytes()).hexdigest() for p in sorted((out / "bin-reference").iterdir())}})

    def acquire_copybooks(self):
        required = set()
        for name, raw in self.source.items():
            if Path(name).suffix.lower() not in (".cbl", ".cob", ".cobol"):
                continue
            tokens = [t.text for t in lex(raw, name)]
            required.update(tokens[i + 3].strip("\"'") for i in range(len(tokens) - 3) if tokens[i:i + 3] == ["EXEC", "SQL", "INCLUDE"])
        result = dict(self.source)
        acquired = []
        for name in sorted(required):
            if any(Path(path).stem.upper() == name for path in result):
                continue
            if not re.fullmatch(r"[A-Z0-9-]+", name):
                raise ModelError("invalid-platform-copybook")
            path = "/opt/gixsql/share/gixsql/copy/" + name + ".cpy"
            raw = self.container("acquire-" + name.lower(), self.root / "acquisition", ["/bin/cat", path], timeout=30).stdout
            if not 0 < len(raw) <= 1024 * 1024:
                raise ModelError("platform-copybook-size")
            result["platform/copy/" + name + ".cpy"] = raw
            acquired.append({"image": TOOLCHAIN, "path": path, "sha256": sha256(raw).hexdigest()})
        write_json(self.root / "acquisition.json", acquired)
        return result

    def pgsql(self, sql):
        return self.docker(["exec", "-i", self.pg, "psql", "-X", "-qAt", "-h", "/scratch/socket@local",
                            "-U", "postgres", "-d", self.database, "-v", "ON_ERROR_STOP=1"], data=sql.encode()).stdout

    def start_database(self):
        env = self.profile["runtime_settings"]["database_environment"]
        old = next(v for k, v in env.items() if k.endswith("DB_NAME"))
        self.database = old.split("/", 3)[-1].split("?", 1)[0]
        self.role = next(v for k, v in env.items() if k.endswith("DB_USER"))
        identifier(self.database)
        identifier(self.role)
        self.volume = self.label + "-database"
        self.docker(["volume", "create", "--driver", "local", "--opt", "type=tmpfs", "--opt", "device=tmpfs",
                     "--opt", f"o=size=128m,uid={self.operator_uid},gid={self.operator_gid},mode=0700", self.volume])
        passwd = self.stage / "passwd"
        passwd.write_text(f"root:x:0:0:root:/root:/bin/sh\nspectrumgen:x:{self.operator_uid}:{self.operator_gid}:Spectrum:/tmp:/bin/sh\n", newline="\n")
        name = self.label + "-postgres"
        self.docker(["run", "--rm", "-d", "--pull", "never", "--network", "none", "--name", name, "--user", self.uid,
                     "--mount", f"type=volume,src={self.volume},dst=/scratch",
                     "--mount", f"type=bind,src={self.host_path(passwd)},dst=/etc/passwd,readonly", "--entrypoint", "/bin/sh", POSTGRES,
                     "-c", "mkdir /scratch/socket@local; initdb -D /scratch/data -U postgres --no-locale -E UTF8 --auth=trust >/scratch/init.log 2>&1; exec timeout 3600 postgres -D /scratch/data -k /scratch/socket@local -c listen_addresses= -c fsync=off >/scratch/server.log 2>&1"])
        self.pg = name
        for _ in range(40):
            if self.docker(["exec", name, "pg_isready", "-h", "/scratch/socket@local", "-U", "postgres"], check=False).returncode == 0:
                break
            time.sleep(0.2)
        else:
            raise ModelError("private-postgres-not-ready")
        database = self.database
        self.database = "postgres"
        self.pgsql("CREATE DATABASE " + identifier(database) + ";")
        self.database = database
        ddl = [raw.decode() for name, raw in self.source.items() if Path(name).suffix.lower() == ".sql"]
        if not ddl:
            raise ModelError("missing-database-ddl")
        for text in ddl:
            self.pgsql(text)
        self.pgsql("CREATE ROLE " + identifier(self.role) + " LOGIN;")
        for text in ddl:
            for grant in re.findall(r"(?im)^\s*--\s*(GRANT .+? TO )\w+\s*;", text):
                self.pgsql(grant + identifier(self.role) + ";")
        self.tables = self.pgsql("SELECT tablename FROM pg_tables WHERE schemaname='public' ORDER BY tablename;").decode().splitlines()

    def reset_sql(self, snapshot):
        statements = []
        if self.tables:
            statements.append("TRUNCATE " + ",".join(identifier(t) for t in self.tables) + ";")
        for key, rows in sorted(snapshot.items()):
            if not rows:
                continue
            matches = [t for t in self.tables if t.lower() == key.lower() or t.lower().endswith("_" + key.lower())]
            if len(matches) != 1:
                raise ModelError("snapshot-table-not-unique")
            table = identifier(matches[0])
            literal = json.dumps(rows, sort_keys=True).replace("'", "''")
            statements.append(f"INSERT INTO {table} SELECT * FROM json_populate_recordset(NULL::{table}, '{literal}');")
        return "BEGIN;\n" + "\n".join(statements) + "\nCOMMIT;\n"

    def snapshot_sql(self):
        entries = [f"'{table}',(SELECT coalesce(jsonb_agg(to_jsonb(t) ORDER BY to_jsonb(t)::text),'[]'::jsonb) FROM {identifier(table)} t)" for table in self.tables]
        return "SELECT jsonb_build_object(" + ",".join(entries) + ");"

    def execute(self, probe, mode):
        out = self.root / "runs" / probe["probe_id"] / mode
        out.mkdir(parents=True)
        work = out / "probe"
        work.mkdir()
        (work / "dd").mkdir()
        (work / "gen.tmp").mkdir()
        env = dict(self.profile["runtime_settings"]["environment"])
        bindings, aliases = {}, {}
        temporary, published = probe["bindings"].get("CYC_GENTMP"), probe["bindings"].get("CYC_GENPUB")
        for key, old in sorted(probe["bindings"].items()):
            if old.startswith("/run/"):
                value = old
                first = value.removeprefix("/run/").split("/", 1)[0]
                if first in ("bin-reference", "stdout", "stderr", "trace.txt", "captures", "receipt.json"):
                    raise ModelError("binding-collides-with-harness")
            else:
                value = aliases.setdefault(old, "/run/probe/dd/" + key + "/" + Path(old).name)
            if ".." in value.split("/") or not re.fullmatch(r"[A-Z0-9_]+", key):
                raise ModelError("noncanonical-probe-binding")
            bindings[key] = value
        temporary, published = bindings.get("CYC_GENTMP"), bindings.get("CYC_GENPUB")
        if temporary:
            (out / temporary.removeprefix("/run/")).mkdir(parents=True, exist_ok=True)
        for dd, item in sorted(probe["inputs"].items()):
            raw = bytes.fromhex(item["hex"]) if "hex" in item else member(self.kit, item["member"])
            if probe["mutation"] and probe["mutation"]["dd"] == dd:
                raw = mutate(raw, probe["mutation"])
            if raw is not None:
                target = out / bindings[dd].removeprefix("/run/")
                target.parent.mkdir(parents=True, exist_ok=True)
                target.write_bytes(raw)
        before = {dd: {"present": (out / path.removeprefix("/run/")).is_file(),
                       "sha256": sha256((out / path.removeprefix("/run/")).read_bytes()).hexdigest()
                       if (out / path.removeprefix("/run/")).is_file() else None}
                  for dd, path in bindings.items() if dd.startswith("DD_")}
        env.update(bindings)
        sql = "database_before" in probe
        if sql:
            (self.stage / "reset.sql").write_text(self.reset_sql(probe["database_before"]), newline="\n")
            database_env = dict(self.profile["runtime_settings"]["database_environment"])
            for key in database_env:
                if key.endswith("DB_NAME"):
                    database_env[key] = f"pgsql://{self.role}.x@/scratch/socket@local/{self.database}"
            env.update(database_env)
        index_layouts = {}
        for name in dependency_closure(self.model, probe.get("programs", [probe["program"]])):
            for dd, layout in self.indexes.get(name, {}).items():
                if dd in index_layouts and layout != index_layouts[dd]:
                    raise ModelError("conflicting-transitive-index-layout")
                index_layouts[dd] = layout
        index_layouts = {dd: layout for dd, layout in index_layouts.items() if dd in bindings}
        rebuilds = []
        for dd, layout in sorted(index_layouts.items()):
            if dd not in probe["inputs"]:
                continue
            actual = out / bindings[dd].removeprefix("/run/")
            if actual.is_file():
                seed_path = out / "index-seed" / dd / actual.name
                seed_path.parent.mkdir(parents=True, exist_ok=True)
                seed_path.write_bytes(actual.read_bytes())
                rebuilds.append((dd, layout, "/run/" + seed_path.relative_to(out).as_posix()))
        trace = mode == "trace"
        if trace:
            env.update(COB_SET_TRACE="Y", COB_TRACE_FILE="/tmp/trace.pipe")
        executable = "/run/bin-reference/" + probe["program"]
        lines = ["set -eu"]
        psql = ["psql", "-X", "-qAt", "-h", "/scratch/socket@local", "-U", "postgres", "-d", getattr(self, "database", ""), "-v", "ON_ERROR_STOP=1"]
        if sql:
            lines += [shell(psql + ["-f", "/spectrum/reset.sql"]) + " > /run/database-setup.log 2>&1",
                      shell(psql + ["-c", self.snapshot_sql()]) + " > /run/database.before.json"]
        for name in ("index-records-before", "index-records-after", "physical-before", "index-after"):
            (out / name).mkdir()

        def conversion(layout, input_path, output_path, flat_path):
            argv = ["env", "-i", *(f"{k}={v}" for k, v in sorted(env.items()) if k in ("PATH", "COB_LIBRARY_PATH", "LD_LIBRARY_PATH")),
                    "DD_GENINDEXIN=" + input_path, "DD_GENINDEXOUT=" + output_path,
                    "DD_GENFLAT=" + flat_path, "/run/bin-reference/" + layout["helper"]]
            return shell(argv) + " >> /run/index.log 2>&1"

        for dd, layout, seed_path in rebuilds:
            helper = {**layout, "helper": layout["helper"] + "-F"} if probe["inputs"][dd].get("representation") == "flat-indexed-records" else layout
            lines.append(conversion(helper, seed_path, bindings[dd], "/run/index-records-before/" + dd))
            for suffix in ("", *("." + str(i) for i in range(1, len(layout["keys"])))):
                lines.append(shell(["cp", bindings[dd] + suffix, "/run/physical-before/" + dd + suffix]))
        if trace:
            lines += ["mkfifo /tmp/trace.pipe", "awk '!seen[$0]++' < /tmp/trace.pipe > /run/trace.txt &", "collector=$!"]
        lines += ["touch /run/executed", "set +e", shell(["env", "-i", *(f"{k}={v}" for k, v in sorted(env.items())), executable]) + " > /run/stdout 2> /run/stderr", "code=$?", "set -e"]
        if trace:
            lines.append('wait "$collector"')
        for dd, layout in sorted(index_layouts.items()):
            path = bindings[dd]
            if temporary and published and path.startswith(temporary + "/"):
                path = '"${index_path}"'
                lines.append("index_path=" + shlex.quote(bindings[dd]))
                alternate = published + bindings[dd][len(temporary):]
                lines.append(f'if test ! -f "$index_path"; then index_path={shlex.quote(alternate)}; fi')
            target = "/run/index-after/" + dd
            lines.append(shell(["mkdir", "-p", target]))
            command = conversion(layout, bindings[dd], target + "/rebuilt", "/run/index-records-after/" + dd)
            if path != bindings[dd]:
                command = command.replace(shlex.quote("DD_GENINDEXIN=" + bindings[dd]), '"DD_GENINDEXIN=$index_path"')
            lines.append(f"if test -f {path}; then {command} || touch /run/index-error-{dd}; fi")
        if sql:
            lines.append(shell(psql + ["-c", self.snapshot_sql()]) + " > /run/database.after.json")
        lines.append('exit "$code"')
        (self.stage / "execute.sh").write_text("\n".join(lines) + "\n", newline="\n")
        extra = ["--mount", f"type=bind,src={self.host_path(self.root / 'builds' / mode / 'bin-reference')},dst=/run/bin-reference,readonly"]
        if sql:
            extra += ["--mount", f"type=volume,src={self.volume},dst=/scratch"]
        result = self.container("probe-" + mode, out, ["/bin/sh", "/spectrum/execute.sh"], extra=extra, timeout=70, check=False)
        observations = {}
        captures = out / "captures"
        captures.mkdir()
        for dd, path in bindings.items():
            if not dd.startswith("DD_"):
                continue
            actual = out / path.removeprefix("/run/")
            if not actual.is_file() and temporary and published and path.startswith(temporary + "/"):
                actual = out / (published + path[len(temporary):]).removeprefix("/run/")
            if actual.is_file():
                normalized = out / "index-records-after" / dd
                if dd in index_layouts and not normalized.is_file():
                    observations[dd] = {"normalization_error": True}
                    continue
                raw = normalized.read_bytes() if dd in index_layouts else actual.read_bytes()
                (captures / dd).write_bytes(raw)
                observations[dd] = {"sha256": sha256(raw).hexdigest(), "bytes": len(raw),
                                    "representation": "indexed-records" if dd in index_layouts else "file-bytes"}
        for dd, _, _ in rebuilds:
            normalized = out / "index-records-before" / dd
            if normalized.is_file():
                before[dd] = {"present": True, "sha256": sha256(normalized.read_bytes()).hexdigest(),
                              "source_seed_sha256": probe["inputs"][dd]["sha256"], "representation": "indexed-records"}
        write_json(out / "physical-input-audit.json", {p.name: sha256(p.read_bytes()).hexdigest()
                                                      for p in sorted((out / "physical-before").iterdir())})
        for name in ("stdout", "stderr"):
            path = out / name
            if not path.exists():
                path.write_bytes(result.stdout if name == "stdout" else result.stderr)
            raw = path.read_bytes()
            observations[name] = {"sha256": sha256(raw).hexdigest(), "bytes": len(raw)}
        reached = []
        if trace and (out / "trace.txt").exists():
            reached = sorted(set(re.findall(r"Program-Id:\s+(\S+)\s+Paragraph:\s+(\S+)", (out / "trace.txt").read_text())))
            entries = set(re.findall(r"Program-Id:\s+(\S+)\s+Entry:\s+\S+", (out / "trace.txt").read_text()))
            reached.extend((p["program"], "<entry>") for p in self.model["programs"] if p["program"] in entries and any(q["name"] == "<entry>" for q in p["paragraphs"]))
        receipt = {"schema": "spectrum-gen/receipt/1", "probe_id": probe["probe_id"], "build": mode,
                   "program": probe["program"], "exit": result.returncode, "inputs": before,
                   "outputs": observations, "reached": [list(x) for x in reached], "image": TOOLCHAIN,
                   "executed": (out / "executed").exists(), "profile_sha256": sha256(self.kit["REFERENCE-BUILD-PROFILE.json"]).hexdigest()}
        if sql:
            try:
                receipt.update(database_before=json.loads((out / "database.before.json").read_bytes()),
                               database_after=json.loads((out / "database.after.json").read_bytes()))
            except (OSError, ValueError) as error:
                raise ModelError("incomplete-database-snapshot") from error
        write_json(out / "receipt.json", receipt)
        return receipt

    def close(self):
        if self.pg:
            self.docker(["rm", "-f", self.pg], check=False)
            self.removed.append(self.pg)
            self.pg = None
        if self.volume:
            self.docker(["volume", "rm", self.volume])
            self.volume = None

    def run(self, probes):
        receipts = []
        try:
            self.compile()
            if any("database_before" in p for p in probes["probes"]):
                self.start_database()
            for index, probe in enumerate(probes["probes"]):
                pair = [self.execute(probe, mode) for mode in ("reference", "trace")]
                receipts.append({"probe_id": probe["probe_id"], "reference": pair[0], "trace": pair[1]})
                if index == 0 or (index + 1) % 10 == 0 or index + 1 == len(probes["probes"]):
                    print(json.dumps({"completed_probes": index + 1, "total_probes": len(probes["probes"])}), flush=True)
        finally:
            self.close()
        return {"schema": "spectrum-gen/runs/1", "runs": receipts}
