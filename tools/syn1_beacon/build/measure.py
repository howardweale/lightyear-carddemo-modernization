"""Hosted x86-64 qualification. Acquisition is confined to the build, before the dummy."""
import hashlib
import json
import os
from pathlib import Path
import platform
import shutil
import subprocess
import sys
import urllib.request
import zipfile

HERE = Path(__file__).resolve().parent
ROOT = HERE.parents[2]
LOCK = json.loads((HERE / "inputs.json").read_bytes())
TARGET = sys.platform
EXE = ".exe" if TARGET == "win32" else ""


def check(ok, label):
    if not ok:
        raise ValueError(label)


def pin(path):
    with path.open("rb") as stream:
        return hashlib.file_digest(stream, "sha256").hexdigest()


def write(path, obj):
    path.write_bytes((json.dumps(obj, sort_keys=True, separators=(",", ":"))+"\n").encode())


def inventory(root):
    return {p.relative_to(root).as_posix(): [p.stat().st_size, pin(p)]
            for p in sorted(root.rglob("*")) if p.is_file()}


def acquire(inputs):
    inputs.mkdir()
    wheels = LOCK["wheels"] | LOCK[TARGET]["wheels"]
    urls = dict(LOCK[TARGET]["archives"])
    for name, sha in wheels.items():
        pkg, ver = name.split("-")[:2]
        with urllib.request.urlopen(f"https://pypi.org/pypi/{pkg}/{ver}/json", timeout=30) as r:
            release = json.load(r)
        entry, = [f for f in release["urls"] if f["filename"] == name and f["digests"]["sha256"] == sha]
        check(entry["url"].startswith("https://files.pythonhosted.org/"), "wheel-host")
        urls[entry["url"]] = sha
    for url, sha in urls.items():
        path = inputs / url.split("/")[-1]
        with urllib.request.urlopen(url, timeout=90) as r, path.open("xb") as out:
            shutil.copyfileobj(r, out)
        check(pin(path) == sha, "download-pin")


def build(inputs, work, out):
    work.mkdir()
    out.mkdir()
    for url, sha in LOCK[TARGET]["archives"].items():
        archive = inputs / url.split("/")[-1]
        check(pin(archive) == sha, "toolchain-archive")
        subprocess.run(["tar", "-xf", str(archive), "-C", str(work)], check=True)
    go = work / "go/bin" / ("go"+EXE)
    zig, = work.glob("zig-*/zig"+EXE)
    module = work / "quicknet"
    with zipfile.ZipFile(out/"clients.zip", "x") as z:
        for name, sha in sorted(LOCK["source"].items()):
            src = ROOT / name
            if name.startswith("tools/posttran_beacon/quicknet/"):
                dest = module / src.relative_to(ROOT/"tools/posttran_beacon/quicknet")
                dest.parent.mkdir(parents=True, exist_ok=True)
                data = subprocess.check_output(["git", "show", "HEAD:"+name], cwd=ROOT)
                check(hashlib.sha256(data).hexdigest() == sha, "quicknet-source")
                dest.write_bytes(data)
            else:
                check(pin(src) == sha, "checked-out-source: "+name)
                z.writestr(zipfile.ZipInfo(name), src.read_bytes())
        for name, sha in sorted((LOCK["wheels"] | LOCK[TARGET]["wheels"]).items()):
            path = inputs / name
            check(pin(path) == sha, "client-wheel")
            z.writestr(zipfile.ZipInfo("wheels/"+name), path.read_bytes())
    env = dict(os.environ, GOENV="off", GOWORK="off", GOTOOLCHAIN="local", GOFLAGS="",
               GOROOT=str(work/"go"), GOPATH=str(work/"gp"), GOCACHE=str(work/"gc"),
               GOMODCACHE=str(work/"gm"), CGO_ENABLED="1", GOAMD64="v1",
               PATH=str(zig.parent)+os.pathsep+os.environ["PATH"],
               CC="zig cc -target "+("x86_64-windows-gnu" if EXE else "x86_64-linux-gnu"), CGO_CFLAGS="-O2 -g0 -D__BLST_PORTABLE__",
               CGO_CPPFLAGS="", CGO_LDFLAGS="", ZIG_GLOBAL_CACHE_DIR=str(work/"zc"),
               ZIG_LOCAL_CACHE_DIR=str(work/"zl"), SOURCE_DATE_EPOCH="0")
    def run(*args):
        return subprocess.check_output([str(go), *args], cwd=module, env=env, text=True).strip()
    check(run("env", "GOVERSION") == "go1.25.0", "go-version")
    run("mod", "download")
    run("mod", "verify")
    env["GOPROXY"] = "off"
    flags = ["-mod=readonly", "-trimpath", "-buildvcs=false"]
    ld = "-Wl,--no-insert-timestamp" if EXE else "-Wl,--build-id=none"
    binary = out / ("quicknet"+EXE)
    run("build", *flags, "-ldflags", "-s -w -buildid= -linkmode=external -extldflags="+ld,
        "-o", str(binary), "./cmd/derive")
    binding = Path(run("list", *flags, "-export", "-f", "{{.Export}}", "github.com/supranational/blst/bindings/go"))
    objdump = shutil.which("objdump")
    if not objdump and TARGET == "win32":
        objdump = "C:/msys64/mingw64/bin/objdump.exe"
    check(objdump and Path(objdump).is_file(), "native-import-reader")
    deps = subprocess.check_output([objdump, "-p", str(binary)], text=True)
    imports = sorted(line.strip() for line in deps.splitlines() if "DLL Name:" in line or "NEEDED" in line)
    check(imports, "native-import-inventory")
    write(out/"go_toolchain.json", {"version":"go1.25.0", "files":inventory(work/"go")})
    write(out/"blst_native_closure.json", {"version":"v0.3.16", "go_sum":pin(module/"go.sum"),
          "compiler":pin(zig), "compiler_archives":LOCK[TARGET]["archives"], "cflags":env["CGO_CFLAGS"],
          "ldflags":ld, "binding":pin(binding), "linked_into":pin(binary), "imports":imports})
    tools = {name:pin(Path(shutil.which(name))) for name in ("openssl", "git")}
    tools["build_python"] = pin(Path(sys.executable))
    write(out/"client-runtime.json", tools)
    with zipfile.ZipFile(out/"clients.zip", "a") as z:
        z.writestr(zipfile.ZipInfo("host-runtime.json"), (out/"client-runtime.json").read_bytes())


def main():
    check(os.environ.get("GITHUB_ACTIONS") == "true" and TARGET in ("linux","win32")
          and platform.machine().lower() in ("x86_64","amd64") and sys.version_info[:3] == (3,12,10),
          "hosted-build-platform")
    base = Path(sys.argv[1]).resolve()
    base.mkdir()
    inputs = base/"inputs"
    acquire(inputs)
    products = []
    for ordinal in ("a","b"):
        out = base/ordinal
        build(inputs, base/("work-"+ordinal), out)
        products.append(inventory(out))
    check(products[0] == products[1], "double-build-mismatch")
    write(base/"BUILDS.json", {"platform":TARGET, "inputs":pin(HERE/"inputs.json"),
                               "first":products[0], "second":products[1]})
    print("TWO CLEAN BUILDS MATCH", TARGET, pin(base/"BUILDS.json"))


if __name__ == "__main__":
    main()
