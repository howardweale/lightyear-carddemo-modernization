"""CI cache inputs for the two pinned JARs and the two offline Maven consumers."""
import argparse
import hashlib
import json
import os
from pathlib import Path
import re
import shutil
import subprocess
import tempfile
import time
from email.utils import parsedate_to_datetime
from urllib.error import HTTPError
from urllib.request import urlopen

from central_retry_mirror import central_mirror
from cloudbank_maven_cache import prepare_work, stage_seed
from qualify_maven_http_retries import distribution, qualify

CENTRAL = "https://repo.maven.apache.org/maven2/"
JARS = {
    "otel": ("io/opentelemetry/javaagent/opentelemetry-javaagent/2.18.1/opentelemetry-javaagent-2.18.1.jar",
             "f5fafdc5684139b04db461c420a46630acf598b44de951efd756e68a73778cfa", None),
    "equinox": ("org/eclipse/platform/org.eclipse.osgi/3.18.500/org.eclipse.osgi-3.18.500.jar",
                "80b275d58379723b291ea650249cc3809c8f10b34f78aaf988132cd6d434ab4e", 1541578),
}
POMS = {"judge": "candidate-java/pom.xml", "format": "java-format-unfenced.pom.xml"}
SPOTLESS = "com.diffplug.spotless:spotless-maven-plugin:2.43.0:"
MAX_JAR = 64 * 1024 * 1024


def delay(header, now):
    if header is None:
        return 60
    value = header.strip()
    if value.isascii() and value.isdigit():
        seconds = int(value)
    else:
        seconds = parsedate_to_datetime(value).timestamp() - now
    return max(60, seconds)


def jar(name, target, *, hit, opener=urlopen, sleep=time.sleep, clock=time.time):
    path, pin, size = JARS[name]
    def check(data):
        if len(data) > MAX_JAR or (size is not None and len(data) != size) or hashlib.sha256(data).hexdigest() != pin:
            raise ValueError("Central dependency length or SHA-256")
    if hit:
        if target.is_symlink() or not target.is_file() or target.stat().st_size > MAX_JAR:
            raise ValueError("invalid cached dependency")
        check(target.read_bytes())
        return
    target.parent.mkdir(parents=True, exist_ok=True)
    if target.exists() or target.is_symlink():
        # A partial cache restore is never a hit. Preserve residue for diagnosis.
        target.rename(target.with_suffix(".unused-restore"))
    limit = size or MAX_JAR
    for attempt in range(2):
        try:
            with opener(CENTRAL + path, timeout=60) as reply:
                data = reply.read(limit + 1)
            break
        except HTTPError as err:
            err.close()
            if err.code != 429 or attempt:
                raise
            wait = delay(err.headers.get("Retry-After"), clock())
            if wait > 120:
                raise
            sleep(wait)
    check(data)
    with tempfile.NamedTemporaryFile(dir=target.parent, delete=False) as f:
        f.write(data)
    os.replace(f.name, target)


def single_retry_policy():
    transporter, _, baseline = distribution()
    prefix = baseline.split(".retryHandler.", 1)[0]
    settings = {"count": "1", "interval": "60000", "intervalMax": "120000", "serviceUnavailable": "429"}
    policy = " ".join(f"{prefix}.retryHandler.{k}={v}" for k,v in settings.items())
    env = dict(os.environ, MAVEN_ARGS=policy)
    with tempfile.TemporaryDirectory() as temp:
        for label, sequence, after in (("recover", [429,200], None), ("persistent", [429,429], None),
                                       ("short-retry-after", [429,200], "1"),
                                       ("forbidden", [403], None), ("server-error", [500], None),
                                       ("over-budget", [429], "121"), ("retry-after", [429,200], "65")):
            qualify(Path(temp)/label, label, sequence, transporter, env, retry_after=after,
                    repository_id="central", minimum_gap=60, timeout=105, route=central_mirror)
    return policy


def qualify_closure(job, repository, pom, *, online):
    # Resolve the actual lifecycle and lazy provider/formatter dependencies with
    # public synthetic sources. Never run a PR's real tests or formatter twice.
    policy = single_retry_policy() if online else ""
    env = dict(os.environ, MAVEN_ARGS=policy)
    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        shutil.copyfile(pom, root/"pom.xml")
        if job == "judge":
            sources = {"src/main/java/probe/Main.java": "package probe; public class Main { public static void main(String[] a) {} }",
                       "src/test/java/probe/ProbeTest.java": "package probe; class ProbeTest { @org.junit.jupiter.api.Test void loads() {} }"}
            goal = "package"
        else:
            sources = {"factory/carddemo-web/service/src/main/java/ai/lightyear/carddemo/AccountEditState.java": "class AccountEditState{}"}
            goal = SPOTLESS + "apply"
        for name, text in sources.items():
            f=root/name
            f.parent.mkdir(parents=True, exist_ok=True)
            f.write_text(text+"\n", encoding="utf-8")
        args=["mvn","-B","-C",f"-Dmaven.repo.local={repository}"]
        if online:
            with central_mirror() as url:
                settings = root / "prefetch-settings.xml"
                settings.write_text(
                    "<settings><mirrors><mirror><id>central</id><mirrorOf>*</mirrorOf>"
                    f"<url>{url}</url></mirror></mirrors></settings>", encoding="utf-8")
                # Ignore host mirrors in global settings, as in the transport probe.
                global_settings = root / "empty-global.xml"
                global_settings.write_text("<settings/>", encoding="utf-8")
                subprocess.run([*args, "-gs", str(global_settings), "-s", str(settings), goal],
                               cwd=root, env=env, check=True)
        subprocess.run([*args,"-o",goal],cwd=root,env=env,check=True)


def maven_seed_key(target, pom, helpers, distribution_sha512, jdk_release, maven_banner, runner_os, runner_arch):
    """Bind the verified distribution and actual JDK, independent of runner installation paths."""
    if not re.fullmatch(r"[0-9a-f]{128}", distribution_sha512):
        raise ValueError("Missing or invalid verified Maven distribution SHA-512")
    banner = re.sub(r"\x1b\[[0-9;]*m", "", maven_banner)
    release = re.search(r"^Apache Maven (\S+) \(([0-9a-f]{40})\)[ \t]*$", banner, re.MULTILINE)
    if not release:
        raise ValueError("Maven release and revision unavailable")

    jdk = {}
    for line in jdk_release.splitlines():
        field, _, value = line.partition("=")
        if field in ("IMPLEMENTOR", "JAVA_RUNTIME_VERSION"):
            if field in jdk or not re.fullmatch(r'"[^"]+"', value):
                raise ValueError(f"Invalid JDK release field: {field}")
            jdk[field] = value[1:-1]
    if not jdk.get("IMPLEMENTOR", "").strip() or not re.search(r"\+[0-9]+(?:-|$)", jdk.get("JAVA_RUNTIME_VERSION", "")):
        raise ValueError("JDK vendor and exact runtime build required")

    identity = {
        "pom_sha256": hashlib.sha256(pom.read_bytes()).hexdigest(),
        "helpers_sha256": {p.name: hashlib.sha256(p.read_bytes()).hexdigest() for p in helpers},
        "maven_distribution_sha512": distribution_sha512,
        "maven_release": release.group(1),
        "maven_revision": release.group(2),
        "jdk": jdk,
    }
    raw = json.dumps(identity, sort_keys=True, separators=(",", ":")).encode("utf-8")
    return f"central-v2-{target}-{runner_os}-{runner_arch}-{hashlib.sha256(raw).hexdigest()}"


def main():
    p=argparse.ArgumentParser()
    p.add_argument("step",choices=("key","jar","prepare","prefetch","stage"))
    p.add_argument("target",choices=tuple(POMS)+tuple(JARS))
    args=p.parse_args()
    name=args.target
    root=Path(os.environ["RUNNER_TEMP"])/("central-"+name)
    hit=os.environ.get("EXACT_HIT")=="true"
    if args.step=="jar":
        jar(name,root/"artifact.jar",hit=hit)
        var={"otel":"CI_OTEL_AGENT","equinox":"B06_REHEARSAL_EQUINOX"}[name]
        with open(os.environ["GITHUB_ENV"],"a",encoding="utf-8") as f:
            print(f"{var}={root/'artifact.jar'}",file=f)
    elif args.step=="key":
        if name in JARS:
            digest = hashlib.sha256(JARS[name][1].encode()).hexdigest()
            key = "-".join(["central-v1", name, os.environ["RUNNER_OS"], os.environ["RUNNER_ARCH"], digest])
        else:
            helpers = [Path(__file__).with_name(filename) for filename in (
                "central_inputs.py", "cloudbank_maven_cache.py", "central_retry_mirror.py",
                "qualify_maven_http_retries.py",
            )]
            key = maven_seed_key(
                name, Path(POMS[name]), helpers, os.environ["CENTRAL_MAVEN_DISTRIBUTION_SHA512"],
                (Path(os.environ["JAVA_HOME"]) / "release").read_text(encoding="utf-8"),
                subprocess.check_output(["mvn", "--version"], text=True),
                os.environ["RUNNER_OS"], os.environ["RUNNER_ARCH"],
            )
        with open(os.environ["GITHUB_OUTPUT"],"a",encoding="utf-8") as f:print(f"key={key}",file=f)
    elif args.step=="prepare":
        prepare_work(root,hit)
    elif args.step=="prefetch":
        qualify_closure(name,root/"work",Path(POMS[name]),online=not hit)
    else:
        count=stage_seed(root)
        if not count: raise ValueError("empty dependency seed")
        with tempfile.TemporaryDirectory(dir=root) as probe:
            trial = Path(probe)/"m2"
            shutil.copytree(root/"seed", trial)
            qualify_closure(name,trial,Path(POMS[name]),online=False)


if __name__=="__main__":
    main()
