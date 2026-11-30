"""Attended external launcher for the frozen dual-HOST verifier. Linux only."""
import argparse
from contextlib import ExitStack
from datetime import datetime, timedelta, timezone
import hashlib
import json
import os
from pathlib import Path
import re
import stat
import subprocess
import sys
import time

KIT = Path(__file__).resolve().parent
COMMIT = "e2dcf33c294b8517eedcdf7d920c8ec466d8a166"
TREE = "de3213a69dee288a9c1b8f77fc7bfafd42dffe45"
PROFILE = "143800f79d8705bff134f2864af36b0276d182b686188c35c7148cef1af3fee2"
H2 = "a654d880542c9f87428fcf8aac17cb2f8bf42e482925b752c3b4b6695b37b0b1"
COMPLETION = "541d2a0ad7844a924eb897a15d220d93e0d9b0bf3fe12c3633dc9bb69e7c609b"
HANDOFF = "76528a54939791caf3ac9fe5a36690da74f7ca1c0a95c0f23cafd8c461591dc8"
AGE = "eb7dd1b518f0a307c99cd97782623c5321da049154b04acd2d98d21aa7bc9b2c"
RECIPIENT = "16b83eb531b8f5515466f259be25633da296e5477bb8d2c78ca42cd41fd1f773"
LOCAL = {
    "h2_origin_host": ("H2-HOST.json", "8c596ef8139a46e1800c5cd522e12cb7561b1ce8ad39d90cbf29a8866aa8515a"),
    "verifier_host": ("HOST.json", "15b60d90347fb86a4fbb131337b465aff1d3f3b03e9594a27b266ae49ea4a1fa"),
    "image_binding": ("IMAGE.json", "128eca3af1f46d36a61a81d86708fbe92bc67d7a57e386b27e3ac4202a4dfa23"),
    "image_manifest": ("manifest.json", "5cbbc80ec3f79faeba17a0551a77b260040da7a9e3b398dac0e681e84a4d8032"),
    "image_config": ("config.json", "605296a112703cf91247c29e4f709efd91afd3e1b108d6861ba02f130ea732b3"),
    "licences": ("licences.json", "e8e28b4213f235f934f6a0a2be54692415f2c54e4d398a5451ee1eefc9bdab31"),
    "native_qualification": ("NATIVE.json", "2efc879a0891c3ed71ba6577969a1161ac2ca42f7c6e811d70c4b9b1d0f61fd1"),
    "route_qualification": ("ROUTE.json", "ea56f684e13c9477067e99aae56bab41a7b88aac6c1a12a34fab859dbdf6c3a0"),
}
DURATION = timedelta(hours=2)


def need(value):
    if not value:
        raise ValueError("session6-refused")


def sha(raw):
    return hashlib.sha256(raw).hexdigest()


def now():
    return datetime.now(timezone.utc)


def pinned(raw, expected):
    need(sha(raw) == expected)
    return raw


def bootstrap():
    need(sys.platform == "linux" and os.getuid() == os.geteuid() != 0)
    need(sys.flags.isolated and sys.flags.no_site and sys.dont_write_bytecode)
    need(all(s.isatty() for s in (sys.stdin, sys.stdout, sys.stderr)))
    with open("/dev/tty", "r", encoding="ascii") as tty:
        need(os.tcgetpgrp(tty.fileno()) == os.getpgrp())
    root = Path.cwd()
    need(root not in KIT.parents and root != KIT)
    def git(*args):
        return subprocess.check_output(["/usr/bin/git", "--no-optional-locks", *args], cwd=root,
                                       env={"PATH": "/usr/bin:/bin", "GIT_CONFIG_NOSYSTEM": "1",
                                            "GIT_CONFIG_GLOBAL": "/dev/null", "GIT_NO_REPLACE_OBJECTS": "1"},
                                       stderr=subprocess.DEVNULL, timeout=60).decode().strip()
    need(git("rev-parse", "--show-toplevel") == str(root))
    need(git("rev-parse", "HEAD", "HEAD^{tree}", "refs/heads/main").splitlines() == [COMMIT, TREE, COMMIT])
    need(not git("status", "--porcelain", "--untracked-files=no") and not git("ls-files", "--others"))
    sys.path.extend([str(root), str(root / "src"), str(KIT)])


def extract_digests(raw, expected):
    from tools.intcalc_heldout_encrypted_stream import checked_binding

    # Authenticate the original byte stream, including all framing, before decoding.
    row = json.loads(pinned(raw, expected))
    need(row["schema"] == "heldout-private-completion/1" and row["count"] == 64 and row["cleanup"] is True)
    value = row["bindings"]["input_commitment_sha256"]
    need(isinstance(value, str) and re.fullmatch("[0-9a-f]{64}", value))
    return {"input_sha256": value, "bindings_sha256": checked_binding(row["bindings"])}


def check_origin(row, metadata, writer):
    # The witness comes from the authenticated completion, independently of the proposal.
    need(writer.checked_binding(row["h2_origin_bindings"]) == metadata["bindings_sha256"])
    need(row["receiver"]["bindings_sha256"] == metadata["bindings_sha256"] and
         row["receiver"]["input_sha256"] == metadata["input_sha256"])


def completion_leaf(root, operation):
    # All descendants are fixed. The ciphertext name is never opened or enumerated.
    flags = os.O_RDONLY | os.O_DIRECTORY | os.O_NOFOLLOW
    with ExitStack() as files:
        parent = os.open(root, flags)
        files.callback(os.close, parent)
        for name in ("answers-" + operation, "encrypted"):
            parent = os.open(name, flags, dir_fd=parent)
            files.callback(os.close, parent)
            st = os.fstat(parent)
            need(st.st_uid == os.getuid() and stat.S_IMODE(st.st_mode) == 0o700)
        fd = os.open("completion.json", os.O_RDONLY | os.O_NOFOLLOW | os.O_NONBLOCK, dir_fd=parent)
        with os.fdopen(fd, "rb") as stream:
            st = os.fstat(fd)
            need(stat.S_ISREG(st.st_mode) and stat.S_IMODE(st.st_mode) == 0o600 and
                 st.st_uid == os.getuid() and st.st_nlink == 1 and 0 < st.st_size <= 65536)
            raw = stream.read(65537)
            need(len(raw) == st.st_size)
            return raw


def private_read(directory, name, cap=4194304):
    import paid_handoff as transfer
    return transfer.read(directory / name, cap)


def profile_for(directory, h):
    p = h.strict(pinned(private_read(directory, "PROFILE.json"), PROFILE))
    h.profile(p)
    need(p["source_commit"] == COMMIT and p["source_tree"] == TREE)
    need(h.private_directory(p["private_root"]) == directory.parent and h.hashed(directory.name))
    return p


def checked_custody(directory, p, h):
    raw = private_read(directory, "CUSTODY.json")
    row = h.strict(raw)
    h.custody(row, directory.name, PROFILE, COMMIT, TREE)
    need(row["public_host_qualification"] == "PASSED" and
         row["qualification_receipt_sha256"] == LOCAL["verifier_host"][1])
    start = h.aware(row["observed_at_with_offset"])
    need(start <= now() < start + DURATION)
    return raw, start


def collect(directory, bundle, b):
    import paid_handoff as transfer
    b.h1.private_directory(bundle)
    evidence = transfer.inspect_bundle(bundle, HANDOFF, True)
    intent = evidence.pop("paid_intent")
    for role, (name, digest) in LOCAL.items():
        evidence[role] = pinned(private_read(directory, name), digest)
    need(b.h1.strict(evidence["verifier_host"])["all_probes_match"] is False)
    evidence["custody"] = private_read(directory, "CUSTODY.json")
    evidence["runtime_policy"] = pinned((KIT / "RUNTIME-POLICY.json").read_bytes(),
        "63841896dc182dfc4930ed5082aecf42895a05e543de50a07b641e741ca834a2")
    source = json.loads(pinned((KIT / "H2-SOURCE-PINS.json").read_bytes(),
        "5d3598fb122b3ac7f6ae830950afd97b4dd6fae0fd50389b6aa8b84a77b21b60"))
    evidence["source_manifest"] = b.rx.writer.canonical(source["generator_sources"])
    need(set(evidence) == b.V2_PINS and len(evidence["jar"]) == 26195)
    return evidence, intent, source


def guard_absence(parent, keys):
    for key in keys:
        try:
            (parent / ("public-repair-" + key)).lstat()
        except FileNotFoundError:
            continue
        raise ValueError("guard-present")


def make_row(directory, evidence, intent, source, start, mount, device, b, metadata):
    paid = json.loads(pinned((KIT / "PAID-RUN-JOINS.json").read_bytes(),
        "dd090797f321eb50689fd69049b333632d4bbb7fa6f3d462edb2ce44a53385f5"))
    ob = paid["original_publication"]
    published = {k: ob[k] for k in ("tag", "release_id", "asset_id", "published_at",
                                      "asset_created_at", "asset_updated_at")}
    published.update(repository=b.admission.REPOSITORY, draft=False, public=True, asset_sha256=ob["sha256"])
    input_digest = metadata["input_sha256"]
    need(b.ctl.hash_ok(input_digest))
    origin = dict(source_commit=source["source_commit"], source_tree=source["source_tree"],
                  generator_sha256=source["generator_sources"]["generator_sha256"],
                  reference_sha256=source["reference_binding"]["sha256"],
                  profile_sha256="6113b8db9e981c81120a86d27845d75b0f9fa0e9f54fc8f48d930d947e569a14",
                  host_qualification_sha256=LOCAL["h2_origin_host"][1], input_commitment_sha256=input_digest,
                  recipient_sha256=RECIPIENT, encryptor_sha256=AGE,
                  policy_sha256="45092877a058b1dc51065b9479d97e06bcba8df4071b8a4ace16d6e5bef63f5d",
                  authority_sha256="1929c06de5e4f5aa55e6f550b59f0720c9b6ad585454f2aa4903d5c3796422c4")
    pins = {k: sha(v) for k, v in evidence.items()}
    paid_source = dict(operation_id=paid["paid_operation"], source_commit=paid["source_commit"],
                       source_tree=paid["source_tree"], modules_sha256=b.admission.record(intent)["modules_sha256"])
    receiver = dict(operation_id=directory.name, stage1_sha256=pins["result"], jar_sha256=pins["jar"],
                    completion_sha256=COMPLETION, bindings_sha256=metadata["bindings_sha256"],
                    input_sha256=input_digest, age_sha256=AGE, source_manifest_sha256=pins["source_manifest"],
                    count=64, plaintext_cap=b.rx.writer.STREAM_CAP)
    return dict(schema=b.V2, operator="Howard", mode="EXACT_SELECTED_JAR_ONCE", operation_id=directory.name,
                valid_from=start.isoformat(), expires_at=(start + DURATION).isoformat(), source_commit=COMMIT,
                source_tree=TREE, host_profile_sha256=PROFILE, h2_operation_id=H2, receiver=receiver, pins=pins,
                usb_mount_id=mount, usb_device=device, h2_origin_bindings=origin, paid_source=paid_source,
                publication_observation=published)


def mounted_pair(mount, device):
    for line in Path("/proc/self/mountinfo").read_text().splitlines():
        fields = line.split()
        if fields[0] == str(mount) and fields[2] == device:
            return "ro" in fields[5].split(",") and line.split(" - ", 1)[1].split()[0] == "vfat"
    return False


def preview(raw, expected, evidence, intent, p, b, route, metadata):
    row, remaining = b.approve(raw, expected, evidence, now())
    check_origin(row, metadata, b.rx.writer)
    need(row["schema"] == b.V2 and mounted_pair(row["usb_mount_id"], row["usb_device"]))
    commands = b.h1.Commands(p["binaries"], time.monotonic() + remaining, b.staged.instant(row["expires_at"]).timestamp())
    host = b.h1.Host(p, commands)
    b.h1.source_identity(commands, p)
    host.observe()
    material = b.join(row, evidence, host, paid_intent=intent)
    need(route.verify_route(material, host) is True)
    guard_absence(b.replay_parent(host), (b.replay_key(material.binding),
        b.ctl.digest(dict(schema="stage2-once-per-commitment/1", commitment=COMPLETION))))
    return row, host


def confirm_once(expected, confirm, invoke):
    need(re.fullmatch("[0-9a-f]{64}", expected) and confirm() == expected)
    return invoke()


def terminal_input():
    import termios
    with open("/dev/tty", "r", encoding="ascii") as terminal:
        need(terminal.isatty() and os.tcgetpgrp(terminal.fileno()) == os.getpgrp())
        termios.tcflush(terminal.fileno(), termios.TCIFLUSH)
        print("Enter the issued digest now:", flush=True)
        line = terminal.readline(66)
        need(len(line) == 65 and line.endswith("\n"))
        return line[:-1]


def attended(raw, expected, evidence, intent, p, b, route, age, start, metadata):
    row, host = preview(raw, expected, evidence, intent, p, b, route, metadata)
    need(age is not None and age.is_absolute() and age == age.resolve(strict=True))
    info = age.stat()
    need(stat.S_ISREG(info.st_mode) and info.st_uid in (0, os.getuid()) and
         info.st_nlink == 1 and info.st_mode & 0o111 and not info.st_mode & 0o022)
    pinned(b.h1.read(age, 67108864), AGE)
    print("ADMISSION READY; NO CLAIM")
    for name, value in (("operation", row["operation_id"]), ("approval", expected),
                        ("jar", row["pins"]["jar"]), ("completion", COMPLETION), ("recipient", RECIPIENT),
                        ("age", AGE), ("H2-HOST", row["pins"]["h2_origin_host"]),
                        ("verifier-HOST", row["pins"]["verifier_host"]), ("route", row["pins"]["route_qualification"])):
        print(name, value)
    print("Type the independently issued approval SHA-256 to continue once:", flush=True)
    def invoke():
        need(now() < start + DURATION and mounted_pair(row["usb_mount_id"], row["usb_device"]))
        return route.evaluate_private(raw, expected, evidence, host, age, paid_intent=intent)
    return confirm_once(expected, terminal_input, invoke)


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("mode", choices=("custody", "metadata", "propose", "launch", "close"))
    parser.add_argument("directory", type=Path)
    parser.add_argument("--bundle", type=Path)
    parser.add_argument("--approval-sha")
    parser.add_argument("--age", type=Path)
    args = parser.parse_args()
    os.umask(0o077)
    bootstrap()
    from tools import h1_operator_controls as controls
    from tools import intcalc_stage2_admission as b
    from tools import intcalc_stage2_memory_route as route
    h = b.h1
    directory = h.private_directory(args.directory)
    p = profile_for(directory, h)
    if args.mode in ("custody", "close"):
        post = args.mode == "close"
        pinned(private_read(directory, "HOST.json"), LOCAL["verifier_host"][1])
        previous = h.strict(private_read(directory, "CUSTODY.json")) if post else None
        state = input("Observed docker-users group state (PRESENT or ABSENT): ")
        if post:
            h.custody(previous, directory.name, PROFILE, COMMIT, TREE)
            need(state == previous["docker_users_group_state"])
        row = controls.receipt(p, directory.name, state, controls.observed_checks(input, post), now(), post)
        row.update(public_host_qualification="PASSED", qualification_receipt_sha256=LOCAL["verifier_host"][1])
        h.custody(row, directory.name, PROFILE, COMMIT, TREE, post=post)
        controls.emit(directory, "POSTFLIGHT.json" if post else "CUSTODY.json", h.canonical(row))
        return
    _, start = checked_custody(directory, p, h)
    if args.mode == "metadata":
        root = h.private_directory(p["private_root"])
        metadata = extract_digests(completion_leaf(root, H2), COMPLETION)
        need(now() < start + DURATION)
        h.exclusive(directory / "H2-DIGESTS.json", h.canonical(metadata))
        print("H2 DIGESTS STAGED")
        return
    metadata = h.strict(private_read(directory, "H2-DIGESTS.json", 256))
    need(set(metadata) == {"input_sha256", "bindings_sha256"} and all(b.ctl.hash_ok(v) for v in metadata.values()))
    evidence, intent, source = collect(directory, args.bundle, b)
    if args.mode == "propose":
        mount = int(input("Observed read-only mount ID: "))
        device = input("Observed major:minor: ")
        row = make_row(directory, evidence, intent, source, start, mount, device, b, metadata)
        check_origin(row, metadata, b.rx.writer)
        raw = h.canonical(row)
        b.approve(raw, sha(raw), evidence, now())
        need(mounted_pair(mount, device))
        controls.emit(directory, "PROPOSED.json", raw)
        return
    raw = pinned(private_read(directory, "APPROVAL.json", 65536), args.approval_sha)
    need(raw == private_read(directory, "PROPOSED.json", 65536))
    supplied = h.strict(raw)
    wanted = make_row(directory, evidence, intent, source, start, supplied["usb_mount_id"], supplied["usb_device"], b, metadata)
    need(raw == h.canonical(wanted))
    result = attended(raw, args.approval_sha, evidence, intent, p, b, route, args.age, start, metadata)
    need(result in ({"status": "PASS"}, {"status": "FAIL"}))
    print(json.dumps(result, separators=(",", ":")))


if __name__ == "__main__":
    try:
        main()
    except (Exception, KeyboardInterrupt):
        print("session6-refused; preserve state and stop", file=sys.stderr)
        sys.exit(2)
