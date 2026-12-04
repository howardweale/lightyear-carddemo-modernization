"""Production-facing round labels for the qualified worker's unchanged container boundary."""
import re
from pathlib import Path
from types import SimpleNamespace
from time import monotonic
from tools.posttran_pair.protocol import require, sha
from tools.posttran_pair.evaluate import public_feedback

WORKER = "6152d7b3f06406a411d309b3974517680ab5ea10fc520d9666e9619d56af67fa"


class Worker:
    def __init__(self, root, pinned_worker, feedback, cases):
        require(sha(Path(pinned_worker.__file__).read_bytes()) == WORKER,"worker-code")
        self.root,self.w,self.fb,self.cases = root,pinned_worker,feedback,cases

    def __call__(self, source, index, deadline):
        w,fb = self.w,self.fb
        from tools.posttran_pair.wire import exclusions
        raw = source.encode("utf-8")
        candidate = sha(raw)
        require(len(raw)<=65536 and candidate not in exclusions(),"excluded-source")
        work = self.root/f"round-{index}"
        work.mkdir()
        src,out = work/"source",work/"build"
        src.mkdir()
        src.chmod(0o755)
        out.mkdir()
        out.chmod(0o777)
        helper = (Path(w.__file__).parent/"RecordNumbers.java").read_bytes()
        require(sha(helper)==w.HELPER,"helper-pin")
        w.fresh_file(src/"Main.java",raw,0o444)
        w.fresh_file(src/"RecordNumbers.java",helper,0o444)
        cmd = ('set -eu; umask 022; cd /build; '
               f'echo "{w.JAVAC}  /opt/java/openjdk/bin/javac" | sha256sum -c -; '
               f'echo "{w.JAR_TOOL}  /opt/java/openjdk/bin/jar" | sha256sum -c -; '
               'mkdir classes; /opt/java/openjdk/bin/javac -XDrawDiagnostics -proc:none --release 21 -encoding UTF-8 '
               '-d classes /src/RecordNumbers.java /src/Main.java || exit 41; '
               '/opt/java/openjdk/bin/jar --create --date=2000-01-01T00:00:00Z '
               '--file candidate.jar --main-class Main -C classes .')
        require(monotonic()<deadline,"worker-deadline")
        rc,_,err=w.container(w.JDK,"/bin/sh",["-c",cmd],"/build",{"/src":(src,False),"/build":(out,True)})
        if rc == 41:
            # Use only the frozen compiler-feedback schema and reviewed public-safe diagnostics.
            entries = set()
            for line in err[:65536].splitlines():
                m = re.fullmatch(rb"(?:Main\.java):(\d+):(\d+): (compiler\.[a-z0-9_.-]+)(?::.*)?",line)
                if m:
                    entries.add((int(m[1]),int(m[2]),m[3].decode("ascii")))
            ordered = sorted(entries,key=lambda d:(d[0],d[1],sha(d[2].encode())))
            row = dict(schema="public-repair-feedback/1",kind="COMPILE_FAILED",candidate_sha256=candidate,
                       public_suite_sha256=fb.SUITE,divergences=[],truncated=True,
                       diagnostics=[dict(line=n,column=c,message=msg) for n,c,msg in ordered[:4]])
            return SimpleNamespace(matches=None,jar_sha256=None,feedback=fb.validate(row,candidate,fb.SUITE,row["kind"]))
        require(rc==0,"build-fault")
        jar = w.leaf(out/"candidate.jar")
        require(sha(jar) not in exclusions(),"excluded-jar")
        sealed = work/"sealed.jar"
        w.fresh_file(sealed,jar,0o444)
        recorded = {}
        for case in fb.IDS:
            require(monotonic()<deadline and sha(w.leaf(sealed))==sha(jar),"worker-deadline-or-jar")
            before,expected,expected_rc=self.cases[case]
            case_dir=work/case
            case_dir.mkdir()
            inp,run=case_dir/"input",case_dir/"work"
            inp.mkdir()
            inp.chmod(0o755)
            for dd,data in before.items():
                w.fresh_file(inp/(dd+".fb"),data,0o444)
            run.mkdir()
            run.chmod(0o777)
            after=run/"after"
            after.mkdir()
            after.chmod(0o777)
            rc,stdout,stderr=w.container(w.JRE,"/opt/java/openjdk/bin/java",
                ["-Xmx192m","-Xlog:os+container=off","-XX:-UsePerfData","-Dfile.encoding=UTF-8",
                 "-jar","/candidate.jar"],"/work",{"/candidate.jar":(sealed,False),"/input":(inp,False),"/work":(run,True)})
            require({p.name for p in run.iterdir()}=={"after"} and not after.is_symlink() and after.is_dir()
                    and all(p.name in {k+".fb" for k in fb.WIDTH} for p in after.iterdir()),"worker-output")
            actual = dict(stdout=stdout,stderr=stderr)
            for dd,width in fb.WIDTH.items():
                path = after/(dd+".fb")
                actual[dd]=w.leaf(path) if path.exists() or path.is_symlink() else None
                require(actual[dd] is None or len(actual[dd])%width==0,"truncated-record")
            recorded[case]=(expected,actual,expected_rc,rc)
        require(monotonic()<deadline,"worker-deadline")
        matches,feedback=public_feedback(fb,candidate,recorded)
        return SimpleNamespace(matches=matches,jar_sha256=sha(jar),feedback=feedback)
