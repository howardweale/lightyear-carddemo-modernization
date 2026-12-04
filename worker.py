"""Public Java 21 worker. The runtime accepts only a built arm-local jar and case before-images."""
import hashlib
import json
import os
from pathlib import Path
import selectors
import stat
import subprocess
import time

REPO = "docker.io/library/eclipse-temurin@sha256:"
JDK = REPO + "8def71d61fd7f95b08480f51e8ac35e37ec87a0aaad6950a6f1e35c771de5b2d"
JRE = REPO + "3d25d5cb6ca22137a17d2aeddc7b965027ce1e404d52c5c92a8796cece4d7b07"
JAVAC = "1c6a574beed14cd3c5a48218359fbdb2c6be775ef777cf8338f080213187c0dc"
JAR_TOOL = "1998d56064b12968a9dd4f62bf787a3e30c9fc8a46614437361e18bed45cc444"
HELPER = "29f64d3880135bef87c1744970e0aa71569023115d17b9f5d9477bb798a93133"
WIDTH = dict(ACCTFILE=300, DALYREJS=430, DALYTRAN=350, TCATBALF=50, TRANFILE=350, XREFFILE=50)
LIMIT = 8*1024*1024
HERE = Path(__file__).resolve().parent


def require(ok, message):
    if not ok:
        raise ValueError(message)


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def canonical(obj):
    return (json.dumps(obj, sort_keys=True, separators=(",", ":"))+"\n").encode()


def fresh_file(path, data, mode):
    with path.open("xb") as f:
        f.write(data)
        os.fchmod(f.fileno(), mode)


def leaf(path):
    # Candidate is stopped before collection. Refuse special files without opening them.
    st = path.lstat()
    require(stat.S_ISREG(st.st_mode) and st.st_nlink == 1 and st.st_size <= LIMIT, "unsafe-or-capped-leaf")
    with path.open("rb") as f:
        raw = f.read(LIMIT+1)
    require(len(raw) == st.st_size, "leaf-length")
    return raw


def cli(*args):
    return subprocess.check_output(["docker", *map(str,args)], stdin=subprocess.DEVNULL, timeout=90)


def attached(cid, deadline):
    streams = [bytearray(), bytearray()]
    with subprocess.Popen(["docker", "start", "-a", cid], stdin=subprocess.DEVNULL,
                          stdout=subprocess.PIPE, stderr=subprocess.PIPE) as proc:
        try:
            with selectors.DefaultSelector() as sel:
                for index, pipe in enumerate((proc.stdout, proc.stderr)):
                    sel.register(pipe, selectors.EVENT_READ, index)
                while sel.get_map():
                    left = deadline - time.monotonic()
                    require(left > 0, "deadline")
                    for key, _ in sel.select(left):
                        chunk = os.read(key.fd, 65536)
                        if not chunk:
                            sel.unregister(key.fd)
                            continue
                        target = streams[key.data]
                        require(len(target)+len(chunk) <= LIMIT, "stream-cap")
                        target.extend(chunk)
            rc = proc.wait(timeout=max(0.01,deadline-time.monotonic()))
        finally:
            if proc.poll() is None:
                proc.kill()
    return rc, bytes(streams[0]), bytes(streams[1])


def container(image, entry, args, work, mounts):
    cmd = ["create","--pull=never","--platform=linux/arm64","--network=none","--read-only",
           "--user=65534:65534","--cap-drop=ALL","--security-opt=no-new-privileges",
           "--memory=384m","--memory-swap=384m","--cpus=1","--pids-limit=80",
           "--log-driver=none","--ulimit","nofile=128:128","--ulimit","fsize=8388608:8388608",
           "--tmpfs","/tmp:rw,nosuid,nodev,noexec,size=32m","--workdir",work,
           "--env","TZ=UTC","--env","LANG=C","--entrypoint",entry]
    for dst,(src,rw) in mounts.items():
        cmd.extend(["--mount",f"type=bind,source={src.resolve()},target={dst}"+("" if rw else ",readonly")])
    cid = cli(*cmd,image,*args).decode().strip()
    try:
        info = json.loads(cli("inspect",cid))[0]
        h = info["HostConfig"]
        require(h["NetworkMode"]=="none" and h["ReadonlyRootfs"] and info["Config"]["User"]=="65534:65534"
                and h["CapDrop"]==["ALL"] and not h["Privileged"] and info["Platform"]=="linux", "isolation")
        require({m["Destination"]:(Path(m["Source"]),m["RW"]) for m in info["Mounts"] if m["Type"]=="bind"}
                == mounts and all(m["Type"]=="bind" or (m["Type"]=="tmpfs" and m["Destination"]=="/tmp")
                                   for m in info["Mounts"]), "mount-readback")
        rc,out,err = attached(cid,time.monotonic()+60)
        state = json.loads(cli("inspect",cid))[0]["State"]
        require(state["Status"]=="exited" and state["ExitCode"]==rc and not state["OOMKilled"]
                and not state["Error"] and 0<=rc<125, "process-termination")
        return rc,out,err
    finally:
        cli("rm","-f",cid)


def new_arm(root, arm):
    require(arm in ("graph-on","graph-off"),"arm")
    path = root/arm
    path.mkdir(mode=0o700)
    return path


def build(arm, label, source):
    require(arm.name in ("graph-on","graph-off") and label in ("positive","mismatch","isolation"),"build-scope")
    require(len(source)<=65536,"source-size")
    build_dir=arm/label
    build_dir.mkdir()
    inputs=build_dir/"source"
    inputs.mkdir(mode=0o755)
    inputs.chmod(0o755)
    helper=(HERE/"RecordNumbers.java").read_bytes()
    require(sha(helper)==HELPER,"helper-pin")
    for name,raw in (("Main.java",source),("RecordNumbers.java",helper)):
        fresh_file(inputs/name,raw,0o444)
    output=build_dir/"out"
    output.mkdir()
    output.chmod(0o777)
    # All shell text is trusted and fixed; no candidate string is interpolated.
    script = ('set -eu; umask 022; cd /build; '
              f'echo "{JAVAC}  /opt/java/openjdk/bin/javac" | sha256sum -c -; '
              f'echo "{JAR_TOOL}  /opt/java/openjdk/bin/jar" | sha256sum -c -; '
              'mkdir classes; /opt/java/openjdk/bin/javac -proc:none --release 21 -encoding UTF-8 '
              '-d classes /src/RecordNumbers.java /src/Main.java; '
              '/opt/java/openjdk/bin/jar --create --date=2000-01-01T00:00:00Z '
              '--file fixture.jar --main-class Main -C classes .')
    rc,_,err=container(JDK,"/bin/sh",["-c",script],"/build",{"/src":(inputs,False),"/build":(output,True)})
    require(rc==0,"compile-exit-"+str(rc)+"-diagnostics-"+sha(err))
    data=leaf(output/"fixture.jar")
    jar=build_dir/"sealed.jar"
    fresh_file(jar,data,0o444)
    record = dict(arm=arm.name,label=label,jar_sha256=sha(data),source_sha256=sha(source),
                worker_sha256=sha(Path(__file__).read_bytes()),helper_sha256=HELPER,
                compiler_image=JDK,javac_sha256=JAVAC,jar_tool_sha256=JAR_TOOL)
    fresh_file(build_dir/'BUILD.json',canonical(record),0o400)
    return record


def observe(arm, build_record, case, before):
    require(arm.name==build_record["arm"] and case in [f"W{i:02}" for i in range(1,17)],"arm-or-witness")
    label=build_record["label"]
    require(label in ("positive","mismatch","isolation"),"build-label")
    require(leaf(arm/label/"BUILD.json")==canonical(build_record),"build-receipt")
    catalog=(HERE/"public"/"catalog.json").read_bytes()
    require(sha(catalog)=="27375794db91d981b22fd7c7af1212d230c30676fdf187a9a261b5342b47c4e1","catalog-pin")
    public=json.loads(catalog)["cases"][case]["dds"]
    require(set(before)==set(public) and all(len(v)==public[k]["bytes"] and sha(v)==public[k]["sha256"]
                                            for k,v in before.items()),"public-input-join")
    jar=arm/label/"sealed.jar"
    require(sha(leaf(jar))==build_record["jar_sha256"],"jar-pin")
    require(set(before)<=set(WIDTH) and all(len(v)<=LIMIT and len(v)%WIDTH[k]==0 for k,v in before.items()),"inputs")
    folder=arm/label/case
    folder.mkdir()
    inp=folder/"input"
    inp.mkdir()
    inp.chmod(0o755)
    for dd,raw in before.items():
        fresh_file(inp/(dd+".fb"),raw,0o444)
    work=folder/"run"
    work.mkdir()
    work.chmod(0o777)
    after=work/"after"
    after.mkdir()
    after.chmod(0o777)
    rc,out,err=container(JRE,"/opt/java/openjdk/bin/java",
                         ["-Xmx192m","-Xlog:os+container=off","-XX:-UsePerfData","-Dfile.encoding=UTF-8","-jar","/candidate.jar"],
                         "/work",{"/candidate.jar":(jar,False),"/input":(inp,False),"/work":(work,True)})
    require({x.name for x in work.iterdir()}=={"after"}, "extra-output")
    require(stat.S_ISDIR(after.lstat().st_mode),"after-directory")
    require(all(f.name in {k+".fb" for k in WIDTH} for f in after.iterdir()),"extra-output")
    files={}
    for dd,width in WIDTH.items():
        path=after/(dd+".fb")
        if not os.path.lexists(path):
            files[dd]=None
        else:
            raw=leaf(path)
            require(len(raw)%width==0,"truncated-record")
            files[dd]=raw
    return files,out,err,rc
