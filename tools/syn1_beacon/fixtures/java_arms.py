"""Two tiny public Java projects, built from their source archives and scored as selected."""
import io
import os
from pathlib import Path
import subprocess
import tempfile
import zipfile

from tools.posttran_beacon.schema import canonical, decode, digest, require
from tools.syn1_beacon.inventory import runtime_members
from tools.syn1_beacon.terminal import snapshot


def archive(name, data):
    blob = io.BytesIO()
    with zipfile.ZipFile(blob, "w") as z:
        z.writestr(zipfile.ZipInfo(name), data)
    return blob.getvalue()


def java(name):
    executable = name + (".exe" if os.name == "nt" else "")
    return str(Path(os.environ["JAVA_HOME_21_X64"]) / "bin" / executable)


def capture(jar, number):
    with tempfile.TemporaryDirectory() as d:
        (Path(d)/"app.jar").write_bytes(jar)
        return subprocess.check_output([java("java"), "-cp", "app.jar", "cyc.PUBLIC", str(number)],
                                       cwd=d, timeout=20)


def original(f, arm):
    audit = f.audit(arm)
    expr = "2*n" if arm == "off" else "2*n+(n&1)"
    source = ("package cyc; public class PUBLIC {public static void main(String[] a){"
              "int n=Integer.parseInt(a[0]);System.out.print("+expr+");}}").encode()
    src = f.put(archive("cyc/PUBLIC.java", source))
    with tempfile.TemporaryDirectory(dir=f.tmp) as d:
        root = Path(d)
        with zipfile.ZipFile(io.BytesIO(f.store[src])) as z:
            (root/"PUBLIC.java").write_bytes(z.read("cyc/PUBLIC.java"))
        subprocess.run([java("javac"), "-g:none", "--release", "21", "-d", str(root),
                        str(root/"PUBLIC.java")], check=True, timeout=30)
        jar = archive("cyc/PUBLIC.class", (root/"cyc/PUBLIC.class").read_bytes())
        runtime = root/"runtime"
        (runtime/"native").mkdir(parents=True)
        (runtime/"app.jar").write_bytes(jar)
        (runtime/"native/cyc-bdb").write_bytes(b"public fixture: unused by this Java program")
        members = runtime_members(runtime, f.put)
    read = f.store.__getitem__
    rows = decode(snapshot(src, f.lock["recipe"], members, read))["entries"]
    version = subprocess.check_output([java("java"), "-version"], stderr=subprocess.STDOUT)
    build = f.put(dict(identity=audit["identity"], source_archive=src, recipe=f.lock["recipe"],
                       step_manifest=f.study["step_manifest"], image_id=f.put(b"hosted fixture; no scorer image"),
                       java_version=f.put(version), runtime_inventory=digest(canonical(rows)),
                       one_target_jar=True, prebuilt_removed=True))
    snap = f.put(snapshot(src, build, members, read))
    select = f.put(dict(decode(read(audit["selection"])), source_archive=src))
    visible = f.put(dict(decode(read(audit["visible"])), source_archive=src, snapshot=snap,
                         selection=select, result=f.put(capture(jar, 2)), disposition="selected"))
    audit.update(selection=select, visible=visible, snapshot=snap, disposition="selected")
    return f.original(arm, audit)


def score(f, request):
    req = decode(request)
    base = int(req["seed"][:4], 16)*2
    require(req["scenario_count"] == 2, "public-fixture-count")
    runtime, jars = {}, {}
    for arm in ("off","on"):
        snap = decode(f.store[req["translations"][arm]])
        build = decode(f.store[snap["build"]])
        jar, = [e["sha256"] for e in snap["entries"] if e["path"] == "app.jar"]
        jars[arm] = f.store[jar]
        runtime[arm] = dict(inventory=digest(canonical(snap["entries"])), image_id=build["image_id"],
                            java_version=build["java_version"])
    rows = []
    for i in range(2):
        number = base+i
        row = dict(ordinal=i, input=f.put(str(number).encode()), reference_first=f.put(str(2*number).encode()),
                   reference_second=f.put(str(number+number).encode()))
        for arm, jar in jars.items():
            row[arm] = dict(status="captured", digest=f.put(capture(jar, number)))
        rows.append(row)
    result = {k:req[k] for k in ("round","scorer","generator","oracle_profile","coverage_policy","observation_contract")}
    return canonical(dict(result, schema="syn1-evaluator-result/1", request=digest(request), coverage_passed=True,
                          ordered_input_digest=digest(canonical([r["input"] for r in rows])), rows=rows,
                          runtime=runtime, replay_evidence=f.put(canonical(rows))))
