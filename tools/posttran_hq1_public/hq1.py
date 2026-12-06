"""Disposable booking-store probe. It never opens a Tower or verification database."""
from contextlib import closing
from hashlib import sha256
import importlib.util
import json
import os
from pathlib import Path
import stat
import subprocess
import sys
import time

BASENAME = "Lightyear-Public-Booking-HQ1-20261206-r1"
BOOKING_SHA = "a1e14a91c27c3f69cc38d95b148c027b1a3647d68b89b9d2c74353a2e2e994a2"


def need(value, code):
    if not value:
        raise ValueError(code)


def load_booking():
    path = Path(__file__).with_name("booking.py")
    data = path.read_bytes()
    need(sha256(data).hexdigest() == BOOKING_SHA, "booking-source")
    # Execute the same verified public bytes. No kit directory is put on sys.path.
    spec = importlib.util.spec_from_file_location("booking_hq1_reviewed", path)
    module = importlib.util.module_from_spec(spec)
    sys.modules[spec.name] = module
    exec(compile(data, str(path), "exec"), module.__dict__)
    return module


b = load_booking()


def store(root, at):
    schedule = b.Schedule(b.fingerprint("HQ1 synthetic host"), 0, 200, ((100, 150),))
    return b.Bookings(root / "booking.sqlite", schedule, lambda:(at, b.fingerprint("HQ1 synthetic epoch")))


def write(root, name, data):
    with (root/name).open("xb") as out:
        out.write(data)
        out.flush()
        os.fsync(out.fileno())


def child(root, verb, role):
    need(root.name == BASENAME and root.is_absolute() and root.resolve(strict=True) == root, "scratch")
    need(role in ("one", "two"), "role")
    key = b.fingerprint(role)
    db = store(root, 10)
    if verb == "race":
        write(root, role+".ready", b"PUBLIC READY\n")
        limit = time.monotonic()+40
        while not (root/"race.go").is_file():
            need(time.monotonic()<limit, "release-timeout")
            time.sleep(0.02)
        try:
            db.admit("dummy", key, 100)
        except b.Refused as e:
            if str(e) == "occupied":
                return 12
            raise
        return 0
    need(verb == "crash", "child-mode")
    def interrupted():
        write(root, "fixture-effect.marker", b"PUBLIC SYNTHETIC EFFECT\n")
        os._exit(73)  # Exits only this helper, after the committed B3 intent.
    db.effect(key, b.fingerprint("public effect"), interrupted)
    raise ValueError("crash-cut-missed")


def spawn(root, verb, role):
    return subprocess.Popen([sys.executable, "-I", "-B", str(Path(__file__).resolve()),
                             "child", str(root), verb, role], stdin=subprocess.DEVNULL,
                            stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)


def run_disposable(root):
    need(root.name == BASENAME and root.is_absolute() and root.parent.resolve(strict=True) == root.parent,
         "scratch-parent")
    root.mkdir(exist_ok=False)
    db = store(root, 10)
    db.initialize()
    children = []
    try:
        with closing(db.connect()) as lock:
            lock.execute("BEGIN IMMEDIATE")
            for role in ("one", "two"):
                children.append((role, spawn(root, "race", role)))
            limit = time.monotonic()+30
            while not all((root/(role+".ready")).is_file() for role, _ in children):
                need(time.monotonic() < limit and all(proc.poll() is None for _,proc in children),
                     "barrier-timeout")
                time.sleep(0.02)
            write(root,"race.go",b"PUBLIC RELEASE\n")
            lock.commit()
        codes = {role:proc.wait(timeout=10) for role,proc in children}
        need(sorted(codes.values()) == [0,12], "race-result")
        winner = next(role for role in codes if codes[role] == 0)
        proc = spawn(root, "crash", winner)
        children.append(("crash", proc))
        need(proc.wait(timeout=10) == 73, "crash-result")
    finally:
        for _, proc in children:
            if proc.poll() is None:
                proc.kill()
            proc.wait(timeout=10)
    key = b.fingerprint(winner)
    need((root/"fixture-effect.marker").read_bytes() == b"PUBLIC SYNTHETIC EFFECT\n", "marker")
    reopened = store(root, 100)
    def refusal(code, action):
        try:
            action()
        except b.Refused as e:
            need(str(e) == code, "unexpected-refusal")
            return code
        raise ValueError("missing-refusal")
    overlap = refusal("occupied", lambda:reopened.admit("verification", b.fingerprint("verification"), 150))
    cleanup = refusal("uncertain-effect", lambda:reopened.close(key, lambda _:None))
    with closing(reopened.connect()) as conn:
        leases = conn.execute("SELECT id,phase FROM lease").fetchall()
        effects = conn.execute("SELECT id,lease,result FROM effect").fetchall()
        need(leases == [(key,"CLEANUP")] and effects == [(b.fingerprint("public effect"),key,None)], "residue")
    result = dict(schema="public-booking-hq1/1", race=codes, child_exit=73, verification=overlap,
                  cleanup=cleanup, leases=1, intents=1, results=0, children_reaped=True)
    raw = (json.dumps(result, sort_keys=True, separators=(",",":"))+"\n").encode("ascii")
    write(root,"HQ1-RESULT.json",raw)
    need((root/"HQ1-RESULT.json").read_bytes() == raw,"readback")
    return sha256(raw).hexdigest()


def native_parent():
    import ctypes
    from ctypes import wintypes
    need(os.name == "nt", "windows")
    parent = Path(os.environ["LOCALAPPDATA"])
    need(parent.is_absolute() and parent.drive and not parent.drive.startswith("\\\\")
         and parent.resolve(strict=True) == parent, "local-parent")
    for path in (parent, *parent.parents):
        need(not (path.lstat().st_file_attributes & stat.FILE_ATTRIBUTE_REPARSE_POINT), "reparse")
    kernel = ctypes.WinDLL("kernel32", use_last_error=True)
    volume = ctypes.create_unicode_buffer(1024)
    filesystem = ctypes.create_unicode_buffer(64)
    kernel.GetVolumePathNameW.argtypes = [wintypes.LPCWSTR,wintypes.LPWSTR,wintypes.DWORD]
    kernel.GetDriveTypeW.argtypes = [wintypes.LPCWSTR]
    kernel.GetVolumeInformationW.argtypes = [wintypes.LPCWSTR,wintypes.LPWSTR,wintypes.DWORD,
        ctypes.POINTER(wintypes.DWORD),ctypes.POINTER(wintypes.DWORD),ctypes.POINTER(wintypes.DWORD),
        wintypes.LPWSTR,wintypes.DWORD]
    need(kernel.GetVolumePathNameW(str(parent),volume,len(volume)) and kernel.GetDriveTypeW(volume.value)==3,
         "fixed-volume")
    need(kernel.GetVolumeInformationW(volume.value,None,0,None,None,None,filesystem,len(filesystem))
         and filesystem.value.upper()=="NTFS", "filesystem")
    return parent


if __name__ == "__main__":
    try:
        if len(sys.argv)==5 and sys.argv[1]=="child":
            sys.exit(child(Path(sys.argv[2]), sys.argv[3], sys.argv[4]))
        need(sys.argv[1:]==["public-booking"], "usage")
        result = run_disposable(native_parent()/BASENAME)
        print("HQ1 PUBLIC BOOKING VERIFIED", result)
    except (OSError, ValueError, RuntimeError, subprocess.SubprocessError) as e:
        print("HQ1 REFUSED", type(e).__name__)
        sys.exit(2)
